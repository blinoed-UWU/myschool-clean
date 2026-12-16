package org.bxkr.octodiary.watch

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.bxkr.octodiary.LocalAppCustomization
import org.bxkr.octodiary.models.events.Event
import org.bxkr.octodiary.parseLongDateOrNull
import org.bxkr.octodiary.ui.adaptive.LocalAdaptiveMetrics
import org.bxkr.octodiary.ui.cosmic.NothingDotMatrixClock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class WristChronographPhase(val labelRu: String) {
    IN_LESSON("УРОК"),
    BREAK("ПЕРЕМЕНА"),
    BEFORE_SCHOOL("ДО УРОКОВ"),
    AFTER_SCHOOL("УРОКИ ОКОНЧЕНЫ"),
}

data class WristChronographState(
    val phase: WristChronographPhase,
    val progress: Float,
    val remainingSec: Long,
    val primaryTitle: String,
    val roomLabel: String?,
    val nextLabel: String?,
    val lessonIndexLabel: String?,
    val eventBoundaryId: Long,
)

/**
 * Pure domain state engine for the Wear OS Wrist Lesson Chronograph.
 * Computes exact phase, circular bezel progress [0f..1f], and MM:SS countdown.
 */
fun computeWristChronographState(
    nowMs: Long,
    dayEvents: List<Event>,
): WristChronographState {
    val timed = dayEvents
        .mapNotNull { ev ->
            val s = ev.startAt.parseLongDateOrNull()?.time ?: return@mapNotNull null
            val f = ev.finishAt.parseLongDateOrNull()?.time ?: return@mapNotNull null
            if (f <= s) null else Triple(ev, s, f)
        }
        .sortedBy { it.second }

    if (timed.isEmpty()) {
        return WristChronographState(
            phase = WristChronographPhase.AFTER_SCHOOL,
            progress = 0f,
            remainingSec = 0L,
            primaryTitle = "Свободный день",
            roomLabel = null,
            nextLabel = null,
            lessonIndexLabel = null,
            eventBoundaryId = 0L,
        )
    }

    val total = timed.size
    val liveIdx = timed.indexOfFirst { (_, s, f) -> nowMs in s..f }
    if (liveIdx >= 0) {
        val (ev, s, f) = timed[liveIdx]
        val duration = (f - s).coerceAtLeast(1L)
        val progress = ((nowMs - s).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        val remainingSec = ((f - nowMs) / 1000L).coerceAtLeast(0L)
        val room = ev.roomNumber?.takeIf { it.isNotBlank() } ?: ev.place?.takeIf { it.isNotBlank() }
        val nextTriple = timed.getOrNull(liveIdx + 1)
        val nextText = nextTriple?.let { (nev, _, _) ->
            val nName = nev.subjectName ?: nev.title ?: "Урок"
            val nRoom = nev.roomNumber?.takeIf { it.isNotBlank() }
            if (nRoom != null) "Далее: $nName · $nRoom" else "Далее: $nName"
        }
        return WristChronographState(
            phase = WristChronographPhase.IN_LESSON,
            progress = progress,
            remainingSec = remainingSec,
            primaryTitle = ev.subjectName ?: ev.title ?: "Урок",
            roomLabel = room?.let { "КАБ. $it" },
            nextLabel = nextText,
            lessonIndexLabel = "${(liveIdx + 1).toString().padStart(2, '0')}/${total.toString().padStart(2, '0')}",
            eventBoundaryId = f,
        )
    }

    val firstStart = timed.first().second
    if (nowMs < firstStart) {
        val (firstEv, s, _) = timed.first()
        val remainingSec = ((s - nowMs) / 1000L).coerceAtLeast(0L)
        val windowSec = 3600f
        val progress = (1f - (remainingSec.toFloat() / windowSec)).coerceIn(0f, 1f)
        val room = firstEv.roomNumber?.takeIf { it.isNotBlank() }
        return WristChronographState(
            phase = WristChronographPhase.BEFORE_SCHOOL,
            progress = progress,
            remainingSec = remainingSec,
            primaryTitle = firstEv.subjectName ?: firstEv.title ?: "Первый урок",
            roomLabel = room?.let { "КАБ. $it" },
            nextLabel = "Всего уроков: $total",
            lessonIndexLabel = "01/${total.toString().padStart(2, '0')}",
            eventBoundaryId = s,
        )
    }

    val nextIdx = timed.indexOfFirst { (_, s, _) -> s > nowMs }
    if (nextIdx > 0) {
        val prevFinish = timed[nextIdx - 1].third
        val (nextEv, nextStart, _) = timed[nextIdx]
        val breakDur = (nextStart - prevFinish).coerceAtLeast(1L)
        val progress = ((nowMs - prevFinish).toFloat() / breakDur.toFloat()).coerceIn(0f, 1f)
        val remainingSec = ((nextStart - nowMs) / 1000L).coerceAtLeast(0L)
        val room = nextEv.roomNumber?.takeIf { it.isNotBlank() } ?: nextEv.place?.takeIf { it.isNotBlank() }
        return WristChronographState(
            phase = WristChronographPhase.BREAK,
            progress = progress,
            remainingSec = remainingSec,
            primaryTitle = nextEv.subjectName ?: nextEv.title ?: "Следующий урок",
            roomLabel = room?.let { "КАБ. $it" },
            nextLabel = "До звонка",
            lessonIndexLabel = "${(nextIdx + 1).toString().padStart(2, '0')}/${total.toString().padStart(2, '0')}",
            eventBoundaryId = nextStart,
        )
    }

    return WristChronographState(
        phase = WristChronographPhase.AFTER_SCHOOL,
        progress = 1f,
        remainingSec = 0L,
        primaryTitle = "Уроки завершены",
        roomLabel = null,
        nextLabel = "Пройдено уроков: $total",
        lessonIndexLabel = "$total/$total",
        eventBoundaryId = 0L,
    )
}

fun formatChronographCountdown(remainingSec: Long): String {
    val safe = remainingSec.coerceAtLeast(0L)
    val mins = safe / 60L
    val secs = safe % 60L
    return if (mins >= 60L) {
        val hrs = mins / 60L
        val remMins = mins % 60L
        String.format(Locale.US, "%02d:%02d", hrs, remMins)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

private fun triggerSilentWristBellPulse(context: Context) {
    runCatching {
        val pattern = longArrayOf(0L, 35L, 70L, 45L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } else {
            @Suppress("DEPRECATION")
            val vib = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib?.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vib?.vibrate(pattern, -1)
            }
        }
    }
}

/**
 * Pure #000000 AMOLED circular wrist chronograph ("Циферблат урока"):
 * draws a radial lesson/break progress ring around the circular watch bezel,
 * center Nothing dot-matrix countdown, cabinet badge, keep-awake toggle,
 * and optional silent 2-minute wrist vibration alert.
 */
@Composable
fun WatchLessonChronographModal(
    dayEvents: List<Event>,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val metrics = LocalAdaptiveMetrics.current
    val hapticsEnabled = LocalAppCustomization.current.wristBellHapticsEnabled
    var keepAwake by remember { mutableStateOf(true) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var lastPulsedBoundary by remember { mutableLongStateOf(-1L) }

    DisposableEffect(view, keepAwake) {
        val previous = view.keepScreenOn
        view.keepScreenOn = keepAwake
        onDispose {
            view.keepScreenOn = previous
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val state = remember(nowMs, dayEvents) { computeWristChronographState(nowMs, dayEvents) }

    LaunchedEffect(state.remainingSec, state.eventBoundaryId, hapticsEnabled) {
        if (hapticsEnabled &&
            state.eventBoundaryId > 0L &&
            state.eventBoundaryId != lastPulsedBoundary &&
            state.remainingSec in 118L..120L &&
            (state.phase == WristChronographPhase.IN_LESSON || state.phase == WristChronographPhase.BREAK)
        ) {
            lastPulsedBoundary = state.eventBoundaryId
            triggerSilentWristBellPulse(context)
        }
    }

    val displayClock = remember(nowMs, state.phase, state.remainingSec) {
        if (state.phase == WristChronographPhase.AFTER_SCHOOL) {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMs))
        } else {
            formatChronographCountdown(state.remainingSec)
        }
    }

    WatchFullScreenModal(
        title = state.lessonIndexLabel ?: "Циферблат",
        onDismiss = onDismiss
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            // Radial circular progress arc hugging the round Xiaomi Watch 2 bezel
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val ringRadius = min(cx, cy) - 5.dp.toPx()
                val strokePx = 3.2.dp.toPx()
                val arcTopLeft = Offset(cx - ringRadius, cy - ringRadius)
                val arcSize = Size(ringRadius * 2f, ringRadius * 2f)

                drawArc(
                    color = Color.White.copy(alpha = 0.12f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                val sweep = (state.progress * 360f).coerceIn(0f, 360f)
                if (sweep > 1f) {
                    val arcColor = if (state.phase == WristChronographPhase.BREAK) {
                        Color.White.copy(alpha = 0.65f)
                    } else {
                        Color.White
                    }
                    drawArc(
                        color = arcColor,
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    val headRad = ((sweep - 90f) * PI / 180.0)
                    val hx = cx + (cos(headRad) * ringRadius).toFloat()
                    val hy = cy + (sin(headRad) * ringRadius).toFloat()
                    drawCircle(
                        color = Color.White,
                        radius = 3.8.dp.toPx(),
                        center = Offset(hx, hy)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .padding(horizontal = if (metrics.isWatch) 20.dp else 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (metrics.isWatch) 5.dp else 8.dp)
            ) {
                Text(
                    text = state.phase.labelRu,
                    color = Color.White.copy(alpha = 0.56f),
                    fontSize = if (metrics.isWatch) 9.sp else 11.sp,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.6.sp
                )

                NothingDotMatrixClock(
                    timeText = displayClock,
                    dotSize = if (metrics.isWatch) 3.1.dp else 5.2.dp,
                    gap = if (metrics.isWatch) 1.5.dp else 2.4.dp
                )

                Text(
                    text = state.primaryTitle,
                    color = Color.White,
                    fontSize = if (metrics.isWatch) 12.sp else 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )

                if (!state.roomLabel.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = state.roomLabel,
                            color = Color.Black,
                            fontSize = if (metrics.isWatch) 9.sp else 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                if (!state.nextLabel.isNullOrBlank()) {
                    Text(
                        text = state.nextLabel,
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = if (metrics.isWatch) 9.sp else 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Bottom-arc Keep-Awake toggle pill strictly inside circular chord
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
                    .widthIn(max = 112.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (keepAwake) Color.White else Color(0xFF141414))
                    .border(0.75.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(50))
                    .clickable { keepAwake = !keepAwake }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (keepAwake) Icons.Rounded.LightMode else Icons.Rounded.NightlightRound,
                    contentDescription = null,
                    tint = if (keepAwake) Color.Black else Color.White,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = if (keepAwake) "Экран вкл" else "Автосон",
                    color = if (keepAwake) Color.Black else Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}
