package org.bxkr.octodiary

import android.content.Context
import androidx.annotation.Keep
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

@Keep
data class BellSlot(
    val number: Int,
    val start: String,
    val end: String,
)

data class BellCountdownStatus(
    val active: Boolean,
    val isBreak: Boolean,
    val slotNumber: Int,
    val minutesLeft: Int,
    val labelRu: String,
)

fun parseTimeToMinutes(hhmm: String): Int? {
    val parts = hhmm.trim().split(":")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
}

fun computeBellCountdown(
    nowMinutes: Int,
    bells: List<BellSlot>,
): BellCountdownStatus {
    val sorted = bells.mapNotNull { slot ->
        val s = parseTimeToMinutes(slot.start) ?: return@mapNotNull null
        val e = parseTimeToMinutes(slot.end) ?: return@mapNotNull null
        if (e <= s) return@mapNotNull null
        Triple(slot, s, e)
    }.sortedBy { it.second }

    for (i in sorted.indices) {
        val (slot, start, end) = sorted[i]
        if (nowMinutes in start until end) {
            val left = (end - nowMinutes).coerceAtLeast(1)
            return BellCountdownStatus(
                active = true,
                isBreak = false,
                slotNumber = slot.number,
                minutesLeft = left,
                labelRu = "Урок ${slot.number} · до звонка $left мин"
            )
        }
        val next = sorted.getOrNull(i + 1)
        if (next != null && nowMinutes in end until next.second) {
            val left = (next.second - nowMinutes).coerceAtLeast(1)
            return BellCountdownStatus(
                active = true,
                isBreak = true,
                slotNumber = next.first.number,
                minutesLeft = left,
                labelRu = "Перемена · до урока ${next.first.number} — $left мин"
            )
        }
    }
    val first = sorted.firstOrNull()
    if (first != null && nowMinutes < first.second) {
        val left = first.second - nowMinutes
        return if (left <= 90) {
            BellCountdownStatus(
                active = true,
                isBreak = true,
                slotNumber = first.first.number,
                minutesLeft = left,
                labelRu = "До 1 урока $left мин"
            )
        } else {
            BellCountdownStatus(
                active = false,
                isBreak = true,
                slotNumber = first.first.number,
                minutesLeft = left,
                labelRu = "Первый урок в ${first.first.start}"
            )
        }
    }
    return BellCountdownStatus(
        active = false,
        isBreak = false,
        slotNumber = 0,
        minutesLeft = 0,
        labelRu = "Звонки на сегодня завершены"
    )
}

@Keep
data class FocusStats(
    val dateKey: String = "",
    val sessionsToday: Int = 0,
    val minutesToday: Int = 0,
    val streakDays: Int = 0,
)

object LocalNotesStore {
    private const val PREF_NAME = "local_notes_and_bells"
    private const val KEY_NOTES_MAP = "notes_map_v1"
    private const val KEY_BELLS = "bell_schedule_v1"
    private const val KEY_FOCUS_STATS = "focus_stats_v1"
    private val gson = Gson()

    fun defaultBells(): List<BellSlot> = listOf(
        BellSlot(1, "08:30", "09:15"),
        BellSlot(2, "09:25", "10:10"),
        BellSlot(3, "10:30", "11:15"),
        BellSlot(4, "11:35", "12:20"),
        BellSlot(5, "12:30", "13:15"),
        BellSlot(6, "13:25", "14:10"),
        BellSlot(7, "14:20", "15:05"),
    )

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun loadAllNotes(context: Context): Map<String, String> {
        val raw = prefs(context).getString(KEY_NOTES_MAP, null) ?: return emptyMap()
        return runCatching {
            val type = object : TypeToken<Map<String, String>>() {}.type
            gson.fromJson<Map<String, String>>(raw, type).orEmpty()
        }.getOrDefault(emptyMap())
    }

    fun getNote(context: Context, key: String): String =
        loadAllNotes(context)[key].orEmpty()

    fun setNote(context: Context, key: String, text: String) {
        val updated = loadAllNotes(context).toMutableMap()
        val trimmed = text.trim()
        if (trimmed.isEmpty()) updated.remove(key) else updated[key] = trimmed
        prefs(context).edit().putString(KEY_NOTES_MAP, gson.toJson(updated)).apply()
    }

    fun loadBells(context: Context): List<BellSlot> {
        val raw = prefs(context).getString(KEY_BELLS, null) ?: return defaultBells()
        return runCatching {
            val type = object : TypeToken<List<BellSlot>>() {}.type
            gson.fromJson<List<BellSlot>>(raw, type)?.takeIf { it.isNotEmpty() } ?: defaultBells()
        }.getOrDefault(defaultBells())
    }

    fun saveBells(context: Context, bells: List<BellSlot>) {
        prefs(context).edit().putString(KEY_BELLS, gson.toJson(bells)).apply()
    }

    fun clearNotes(context: Context) {
        prefs(context).edit().remove(KEY_NOTES_MAP).apply()
    }

    fun loadFocusStats(context: Context, todayKey: String = java.util.Date().formatToDay()): FocusStats {
        val raw = prefs(context).getString(KEY_FOCUS_STATS, null) ?: return FocusStats(dateKey = todayKey)
        val parsed = runCatching { gson.fromJson(raw, FocusStats::class.java) }.getOrNull()
            ?: return FocusStats(dateKey = todayKey)
        return if (parsed.dateKey == todayKey) {
            parsed
        } else {
            val yesterdayKey = java.util.Calendar.getInstance().apply {
                add(java.util.Calendar.DAY_OF_YEAR, -1)
            }.time.formatToDay()
            FocusStats(
                dateKey = todayKey,
                sessionsToday = 0,
                minutesToday = 0,
                streakDays = if (parsed.dateKey == yesterdayKey) parsed.streakDays else 0
            )
        }
    }

    fun recordFocusSession(
        context: Context,
        minutes: Int,
        todayKey: String = java.util.Date().formatToDay(),
    ): FocusStats {
        val current = loadFocusStats(context, todayKey)
        val nextStreak = if (current.sessionsToday == 0) current.streakDays + 1 else current.streakDays.coerceAtLeast(1)
        val updated = FocusStats(
            dateKey = todayKey,
            sessionsToday = current.sessionsToday + 1,
            minutesToday = current.minutesToday + minutes.coerceAtLeast(1),
            streakDays = nextStreak
        )
        prefs(context).edit().putString(KEY_FOCUS_STATS, gson.toJson(updated)).apply()
        return updated
    }

    fun clearFocusStats(context: Context) {
        prefs(context).edit().remove(KEY_FOCUS_STATS).apply()
    }
}
