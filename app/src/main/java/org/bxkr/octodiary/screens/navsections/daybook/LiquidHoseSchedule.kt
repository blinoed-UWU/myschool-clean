package org.bxkr.octodiary.screens.navsections.daybook

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.bxkr.octodiary.R
import org.bxkr.octodiary.audio.CosmicSound
import org.bxkr.octodiary.audio.rememberSoundPlayer
import org.bxkr.octodiary.formatToTime
import org.bxkr.octodiary.isDemo
import org.bxkr.octodiary.models.events.Event
import org.bxkr.octodiary.parseLongDate
import org.bxkr.octodiary.parseLongDateOrNull
import org.bxkr.octodiary.ui.theme.amoled.LocalAmoledGlow
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

internal data class HoseBulge(
    val event: Event,
    val lessonIndex: Int?,
    val centerX: Float,
    val topY: Float,
    val bottomY: Float,
    val halfWidth: Float,
    val startMs: Long,
    val finishMs: Long,
)

internal data class HoseWaist(
    val centerX: Float,
    val topY: Float,
    val bottomY: Float,
    val halfWidth: Float,
    val breakInfo: BreakInfo,
)

/**
 * Computes continuous chronological water fill fraction (0f..1f) along the hose segments
 * for [bulges] and [waists] at [nowMillis].
 */
internal fun computeHoseWaterPositionY(
    bulges: List<HoseBulge>,
    waists: List<HoseWaist>,
    nowMillis: Long,
): Float? {
    if (bulges.isEmpty()) return null
    val firstStart = bulges.first().startMs
    val lastFinish = bulges.last().finishMs
    if (nowMillis <= firstStart) return bulges.first().topY
    if (nowMillis >= lastFinish) return bulges.last().bottomY

    bulges.forEachIndexed { idx, b ->
        if (nowMillis in b.startMs..b.finishMs) {
            val frac = computeLessonProgress(b.startMs, b.finishMs, nowMillis)
            return b.topY + (b.bottomY - b.topY) * frac
        }
        if (idx < waists.size) {
            val w = waists[idx]
            val nextB = bulges[idx + 1]
            if (nowMillis in b.finishMs..nextB.startMs) {
                val span = (nextB.startMs - b.finishMs).coerceAtLeast(1L)
                val frac = ((nowMillis - b.finishMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                return w.topY + (w.bottomY - w.topY) * frac
            }
        }
    }
    return bulges.first().topY
}

/**
 * Single-screen continuous seamless organic glass-and-water hose:
 * lessons are wide smooth ampoule bulges, breaks are seamless pinched necks,
 * with zero gaps and zero vertical scrolling.
 */
@Composable
fun LiquidHoseSchedule(
    dayEvents: List<Event>,
    dayKey: String,
    showLessonNumbers: Boolean,
    showBreaks: Boolean,
) {
    val context = LocalContext.current
    val soundPlayer = rememberSoundPlayer()
    val glow = LocalAmoledGlow.current
    val isDemo = context.isDemo

    var nowMillis by remember(dayKey, isDemo) {
        mutableLongStateOf(
            if (isDemo) {
                dayEvents.firstOrNull()?.startAt?.parseLongDateOrNull()?.time?.plus(30 * 60_000L)
                    ?: System.currentTimeMillis()
            } else {
                System.currentTimeMillis()
            }
        )
    }

    LaunchedEffect(dayKey, isDemo) {
        if (!isDemo) {
            while (true) {
                delay(15_000L)
                nowMillis = System.currentTimeMillis()
            }
        }
    }

    var selectedEvent by remember { mutableStateOf<Event?>(null) }

    val planEvents = remember(dayEvents) {
        dayEvents.filter { it.source == "PLAN" }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 86.dp)
    ) {
        val density = LocalDensity.current
        val w = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val h = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        val count = dayEvents.size.coerceAtLeast(1)
        val breakCount = if (showBreaks && count > 1) {
            (0 until dayEvents.lastIndex).count { i ->
                val f = dayEvents[i].finishAt.parseLongDateOrNull()?.time ?: 0L
                val s = dayEvents[i + 1].startAt.parseLongDateOrNull()?.time ?: 0L
                computeBreakInfo(f, s, nowMillis) != null
            }
        } else 0

        val topPad = with(density) { 4.dp.toPx() }
        val botPad = with(density) { 4.dp.toPx() }
        val usableH = (h - topPad - botPad).coerceAtLeast(1f)
        val neckWeight = 0.28f
        val totalUnits = count.toFloat() + breakCount * neckWeight
        val bulgeH = (usableH / totalUnits).coerceAtLeast(36f)
        val neckH = (bulgeH * neckWeight).coerceAtLeast(14f)

        val bulges = remember(dayEvents, w, h, showBreaks, showLessonNumbers) {
            val list = mutableListOf<HoseBulge>()
            var y = topPad
            dayEvents.forEachIndexed { idx, ev ->
                val startMs = ev.startAt.parseLongDateOrNull()?.time ?: 0L
                val finishMs = ev.finishAt.parseLongDateOrNull()?.time ?: 0L
                val sway = sin(idx * 1.15f) * (w * 0.032f)
                val halfW = (w * 0.43f).coerceAtMost(with(density) { 176.dp.toPx() })
                val num = if (showLessonNumbers) {
                    val pIdx = planEvents.indexOf(ev)
                    if (pIdx >= 0) pIdx + 1 else null
                } else null
                list.add(
                    HoseBulge(
                        event = ev,
                        lessonIndex = num,
                        centerX = w * 0.5f + sway,
                        topY = y,
                        bottomY = y + bulgeH,
                        halfWidth = halfW,
                        startMs = startMs,
                        finishMs = finishMs
                    )
                )
                y += bulgeH
                if (showBreaks && idx < dayEvents.lastIndex) {
                    val nextStart = dayEvents[idx + 1].startAt.parseLongDateOrNull()?.time ?: 0L
                    if (computeBreakInfo(finishMs, nextStart, nowMillis) != null) {
                        y += neckH
                    }
                }
            }
            list
        }

        val waists = remember(bulges, nowMillis, showBreaks) {
            if (!showBreaks || bulges.size < 2) emptyList()
            else {
                (0 until bulges.lastIndex).mapNotNull { idx ->
                    val curr = bulges[idx]
                    val next = bulges[idx + 1]
                    val brk = computeBreakInfo(curr.finishMs, next.startMs, nowMillis) ?: return@mapNotNull null
                    HoseWaist(
                        centerX = (curr.centerX + next.centerX) * 0.5f,
                        topY = curr.bottomY,
                        bottomY = next.topY,
                        halfWidth = (w * 0.17f).coerceAtLeast(with(density) { 54.dp.toPx() }),
                        breakInfo = brk
                    )
                }
            }
        }

        val isAnythingLive = remember(bulges, waists, nowMillis) {
            bulges.any { nowMillis in it.startMs..it.finishMs } ||
                waists.any { it.breakInfo.isActive }
        }

        val wavePhase = if (isAnythingLive) {
            val inf = rememberInfiniteTransition(label = "hose_meniscus_wave")
            val p by inf.animateFloat(
                initialValue = 0f,
                targetValue = (2.0 * PI).toFloat(),
                animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
                label = "wave"
            )
            p
        } else 0.6f

        val waterY = computeHoseWaterPositionY(bulges, waists, nowMillis) ?: topPad
        val hosePath = remember { Path() }
        val waterFillPath = remember { Path() }

        Canvas(modifier = Modifier.fillMaxSize()) {
            if (bulges.isEmpty()) return@Canvas

            buildContinuousHosePath(hosePath, bulges, waists)

            // 1. Dark smoked obsidian glass interior
            drawPath(
                path = hosePath,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xF00D1118), Color(0xF507090E))
                )
            )

            // 2. Continuous liquid progress inside the hose
            val topY = bulges.first().topY
            val botY = bulges.last().bottomY
            if (waterY > topY + 1f) {
                clipPath(hosePath) {
                    waterFillPath.reset()
                    waterFillPath.moveTo(0f, topY)
                    waterFillPath.lineTo(w, topY)
                    val clampedWaterY = waterY.coerceIn(topY, botY)
                    val waveAmp = if (isAnythingLive) 3.5f else 0f
                    val steps = 16
                    for (s in steps downTo 0) {
                        val t = s / steps.toFloat()
                        val x = w * t
                        val yWave = clampedWaterY + sin(wavePhase + t * 2.5f * PI.toFloat()) * waveAmp
                        waterFillPath.lineTo(x, yWave)
                    }
                    waterFillPath.close()

                    drawPath(
                        path = waterFillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                glow.waterDeep.copy(alpha = 0.42f),
                                glow.waterSurface.copy(alpha = 0.28f),
                                Color.White.copy(alpha = 0.14f)
                            ),
                            startY = topY,
                            endY = clampedWaterY.coerceAtLeast(topY + 1f)
                        )
                    )

                    // Crisp silver liquid meniscus line at current progress
                    if (clampedWaterY < botY - 2f) {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.72f),
                                    glow.waterSurface.copy(alpha = 0.85f),
                                    Color.White.copy(alpha = 0.72f),
                                    Color.Transparent
                                )
                            ),
                            start = Offset(w * 0.08f, clampedWaterY),
                            end = Offset(w * 0.92f, clampedWaterY),
                            strokeWidth = 2.0f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // 3. Outer Fresnel glass rim along the continuous hose
            drawPath(
                path = hosePath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.34f),
                        Color.White.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.09f)
                    )
                ),
                style = Stroke(width = 1.6f, cap = StrokeCap.Round)
            )
        }

        // Lesson bulge interactive overlays
        bulges.forEach { bulge ->
            val ev = bulge.event
            val isLive = nowMillis in bulge.startMs..bulge.finishMs
            val isDone = nowMillis > bulge.finishMs
            val boxW = with(density) { (bulge.halfWidth * 2f).toDp() }
            val boxH = with(density) { (bulge.bottomY - bulge.topY).toDp() }
            val leftPx = (bulge.centerX - bulge.halfWidth).roundToInt()
            val topPx = bulge.topY.roundToInt()

            val startStr = ev.startAt.parseLongDate().formatToTime()
            val finishStr = ev.finishAt.parseLongDate().formatToTime()
            val room = ev.roomNumber?.takeIf { it.isNotBlank() } ?: ev.place?.takeIf { it.isNotBlank() }
            val firstMark = ev.marks?.firstOrNull()?.value
            val compactMode = bulgeH < with(density) { 54.dp.toPx() }

            Row(
                modifier = Modifier
                    .offset { IntOffset(leftPx, topPx) }
                    .size(boxW, boxH)
                    .clip(RoundedCornerShape(28.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        soundPlayer.play(CosmicSound.WaterSpread)
                        selectedEvent = ev
                    }
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (bulge.lessonIndex != null) {
                        Text(
                            text = "${bulge.lessonIndex}",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFeatureSettings = "tnum",
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (isLive) Color.White else Color.White.copy(alpha = 0.42f),
                            modifier = Modifier.width(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ev.subjectName ?: ev.title ?: stringResource(R.string.event),
                            style = (if (compactMode) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleSmall)
                                .copy(fontWeight = FontWeight.SemiBold),
                            color = when {
                                isLive -> Color.White
                                isDone -> Color.White.copy(alpha = 0.88f)
                                else -> Color.White.copy(alpha = 0.78f)
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = buildString {
                            append("$startStr–$finishStr")
                            if (!room.isNullOrBlank()) {
                                append(" · ")
                                append(room)
                            }
                        }
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = if (compactMode) 10.sp else 11.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (isLive) glow.waterSurface else Color.White.copy(alpha = 0.52f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (!firstMark.isNullOrBlank()) {
                    val markColor = when (firstMark.trim()) {
                        "5" -> Color(0xFF69F0AE)
                        "4" -> Color(0xFF88CCFF)
                        "3" -> Color(0xFFF5C842)
                        else -> Color(0xFFFF6B81)
                    }
                    Box(
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .size(if (compactMode) 24.dp else 28.dp)
                            .clip(CircleShape)
                            .background(markColor.copy(alpha = 0.16f))
                            .border(0.75.dp, markColor.copy(alpha = 0.50f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = firstMark,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = markColor
                        )
                    }
                }
            }
        }

        // Seamless break neck labels
        waists.forEach { waist ->
            val boxW = with(density) { (waist.halfWidth * 2f).toDp() }
            val boxH = with(density) { (waist.bottomY - waist.topY).toDp() }
            val leftPx = (waist.centerX - waist.halfWidth).roundToInt()
            val topPx = waist.topY.roundToInt()
            val brk = waist.breakInfo
            val label = if (brk.isActive) {
                "${brk.durationMinutes}м · ${formatRemainingBreakShort(brk.remainingSeconds)}"
            } else {
                "${brk.durationMinutes} мин"
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(leftPx, topPx) }
                    .size(boxW, boxH),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (brk.isActive) glow.waterSurface else Color.White.copy(alpha = 0.45f),
                    maxLines = 1
                )
            }
        }
    }

    val activeEvent = selectedEvent
    if (activeEvent != null) {
        DropletSpreadOverlay(
            event = activeEvent,
            nowMillis = nowMillis,
            onDismiss = {
                soundPlayer.play(CosmicSound.SoftTap)
                selectedEvent = null
            }
        )
    }
}

private fun buildContinuousHosePath(
    path: Path,
    bulges: List<HoseBulge>,
    waists: List<HoseWaist>,
) {
    path.reset()
    val first = bulges.first()
    val last = bulges.last()
    val capCurve = ((first.bottomY - first.topY) * 0.28f).coerceAtMost(24f)

    // Start at top-center dome of first bulge
    path.moveTo(first.centerX, first.topY)
    path.cubicTo(
        first.centerX + first.halfWidth * 0.65f, first.topY,
        first.centerX + first.halfWidth, first.topY + capCurve * 0.4f,
        first.centerX + first.halfWidth, first.topY + capCurve
    )

    // Trace RIGHT wall down through every bulge and waist seamlessly
    for (i in bulges.indices) {
        val b = bulges[i]
        val bMidY = (b.topY + b.bottomY) * 0.5f
        val bRight = b.centerX + b.halfWidth
        val endCurveY = b.bottomY - capCurve * 0.6f

        path.lineTo(bRight, endCurveY.coerceAtLeast(bMidY))

        if (i < bulges.lastIndex) {
            val next = bulges[i + 1]
            val waist = waists.getOrNull(i)
            val neckX = (waist?.centerX ?: ((b.centerX + next.centerX) * 0.5f)) +
                (waist?.halfWidth ?: (b.halfWidth * 0.40f))
            val neckMidY = ((waist?.topY ?: b.bottomY) + (waist?.bottomY ?: next.topY)) * 0.5f

            // Pinch inward into break neck
            path.cubicTo(
                bRight, b.bottomY,
                neckX, (b.bottomY + neckMidY) * 0.5f,
                neckX, neckMidY
            )
            // Expand outward into next lesson bulge
            val nextRight = next.centerX + next.halfWidth
            path.cubicTo(
                neckX, (neckMidY + next.topY) * 0.5f,
                nextRight, next.topY,
                nextRight, next.topY + capCurve * 0.6f
            )
        }
    }

    // Bottom rounded dome
    val botCapY = last.bottomY
    path.cubicTo(
        last.centerX + last.halfWidth, botCapY - capCurve * 0.3f,
        last.centerX + last.halfWidth * 0.65f, botCapY,
        last.centerX, botCapY
    )
    path.cubicTo(
        last.centerX - last.halfWidth * 0.65f, botCapY,
        last.centerX - last.halfWidth, botCapY - capCurve * 0.3f,
        last.centerX - last.halfWidth, botCapY - capCurve * 0.6f
    )

    // Trace LEFT wall back up through every bulge and waist seamlessly
    for (i in bulges.lastIndex downTo 0) {
        val b = bulges[i]
        val bLeft = b.centerX - b.halfWidth
        val bMidY = (b.topY + b.bottomY) * 0.5f
        val topCurveY = b.topY + capCurve * 0.6f

        path.lineTo(bLeft, topCurveY.coerceAtMost(bMidY))

        if (i > 0) {
            val prev = bulges[i - 1]
            val waist = waists.getOrNull(i - 1)
            val neckX = (waist?.centerX ?: ((prev.centerX + b.centerX) * 0.5f)) -
                (waist?.halfWidth ?: (b.halfWidth * 0.40f))
            val neckMidY = ((waist?.topY ?: prev.bottomY) + (waist?.bottomY ?: b.topY)) * 0.5f

            path.cubicTo(
                bLeft, b.topY,
                neckX, (b.topY + neckMidY) * 0.5f,
                neckX, neckMidY
            )
            val prevLeft = prev.centerX - prev.halfWidth
            path.cubicTo(
                neckX, (neckMidY + prev.bottomY) * 0.5f,
                prevLeft, prev.bottomY,
                prevLeft, prev.bottomY - capCurve * 0.6f
            )
        }
    }

    // Close top-left dome back to top-center
    path.cubicTo(
        first.centerX - first.halfWidth, first.topY + capCurve * 0.4f,
        first.centerX - first.halfWidth * 0.65f, first.topY,
        first.centerX, first.topY
    )
    path.close()
}
