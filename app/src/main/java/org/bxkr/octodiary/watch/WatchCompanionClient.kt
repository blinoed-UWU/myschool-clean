package org.bxkr.octodiary.watch

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.bxkr.octodiary.Diary
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Validates that [host] is strictly a private RFC1918 IPv4 LAN address
 * so watch pairing traffic never leaves the local Wi-Fi network.
 */
fun isPrivateLanIpv4(host: String): Boolean {
    val parts = host.trim().split('.')
    if (parts.size != 4) return false
    val octets = parts.map { it.toIntOrNull() ?: return false }
    if (octets.any { it !in 0..255 }) return false
    val a = octets[0]
    val b = octets[1]
    return a == 10 ||
        (a == 192 && b == 168) ||
        (a == 172 && b in 16..31)
}

object WatchCompanionClient {
    /**
     * Scans the active local /24 Wi-Fi subnet in parallel for a running MySchool Watch
     * pairing server (`GET /ping` on [port], default 8788).
     */
    suspend fun discoverWatchIpOnLan(port: Int = 8788): String? = withContext(Dispatchers.IO) {
        val myIp = findLocalWifiIp() ?: return@withContext null
        if (!isPrivateLanIpv4(myIp)) return@withContext null
        val prefix = myIp.substringBeforeLast('.')
        val myLastOctet = myIp.substringAfterLast('.').toIntOrNull() ?: -1

        coroutineScope {
            val found = (1..254)
                .filter { it != myLastOctet }
                .chunked(48)
            for (batch in found) {
                val results = batch.map { last ->
                    async(Dispatchers.IO) {
                        val candidate = "$prefix.$last"
                        if (probeWatchPing(candidate, port)) candidate else null
                    }
                }.awaitAll()
                val hit = results.firstOrNull { it != null }
                if (hit != null) return@coroutineScope hit
            }
            null
        }
    }

    private fun probeWatchPing(ip: String, port: Int): Boolean {
        return runCatching {
            Socket().use { s ->
                s.connect(InetSocketAddress(ip, port), 260)
                s.soTimeout = 350
                val req = "GET /ping HTTP/1.1\r\nHost: $ip:$port\r\nConnection: close\r\n\r\n"
                s.getOutputStream().write(req.toByteArray(StandardCharsets.US_ASCII))
                s.getOutputStream().flush()
                val buf = ByteArray(512)
                val n = s.getInputStream().read(buf)
                if (n <= 0) return false
                val resp = String(buf, 0, n, StandardCharsets.UTF_8)
                resp.contains("myschool-watch")
            }
        }.getOrDefault(false)
    }

    /**
     * Pushes the currently signed-in phone session directly to the Wear OS watch over LAN Wi-Fi.
     */
    suspend fun pushAccountToWatch(
        host: String,
        port: Int = 8788,
        pin: String,
        diary: Diary,
        token: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanHost = host.trim().removePrefix("http://").removePrefix("https://").substringBefore(':')
        val cleanPin = pin.trim()
        if (!isPrivateLanIpv4(cleanHost)) {
            return@withContext Result.failure(IllegalArgumentException("Укажите локальный Wi-Fi IP часов (например, 192.168.0.74)"))
        }
        if (cleanPin.length < 4) {
            return@withContext Result.failure(IllegalArgumentException("Введите 4-значный PIN с экрана часов"))
        }
        if (token.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Нет активного токена для передачи"))
        }

        runCatching {
            val diaryKey = if (diary == Diary.MES) "mes" else "myschool"
            val enc = StandardCharsets.UTF_8.name()
            val body = "pin=${URLEncoder.encode(cleanPin, enc)}" +
                "&diary=${URLEncoder.encode(diaryKey, enc)}" +
                "&secret=${URLEncoder.encode(token, enc)}"
            val bodyBytes = body.toByteArray(StandardCharsets.UTF_8)

            val conn = (URL("http://$cleanHost:$port/pair").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 5000
                readTimeout = 8000
                doOutput = true
                setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=utf-8")
                setRequestProperty("Content-Length", bodyBytes.size.toString())
            }
            try {
                conn.outputStream.use { it.write(bodyBytes) }
                val code = conn.responseCode
                if (code in 200..299) {
                    "Аккаунт передан на часы ($cleanHost)"
                } else {
                    throw IllegalStateException("Часы отклонили вход (HTTP $code). Проверьте PIN.")
                }
            } finally {
                conn.disconnect()
            }
        }
    }
}
