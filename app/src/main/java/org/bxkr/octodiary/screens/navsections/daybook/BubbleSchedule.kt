package org.bxkr.octodiary.screens.navsections.daybook

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.bxkr.octodiary.FeaturePrefs
import org.bxkr.octodiary.LocalAppCustomization
import org.bxkr.octodiary.R
import org.bxkr.octodiary.audio.CosmicSound
import org.bxkr.octodiary.audio.rememberSoundPlayer
import org.bxkr.octodiary.formatToTime
import org.bxkr.octodiary.isDemo
import org.bxkr.octodiary.models.events.Event
import org.bxkr.octodiary.parseLongDateOrNull
import org.bxkr.octodiary.resolveCustomShape
import org.bxkr.octodiary.toFontFamily
import org.bxkr.octodiary.ui.cosmic.LiquidGlassCard
import org.bxkr.octodiary.ui.cosmic.LocalGyroTilt
import org.bxkr.octodiary.ui.cosmic.RubberMass
import org.bxkr.octodiary.ui.cosmic.WaterRippleOverlay
import org.bxkr.octodiary.ui.cosmic.chaosDetachable
import org.bxkr.octodiary.ui.cosmic.computeRubberPull
import org.bxkr.octodiary.ui.cosmic.rememberWaterRippleController
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

internal data class BubbleLessonNode(
    val event: Event,
    val orderNumber: Int,
    val center: Offset,
    val radiusPx: Float,
    val startMs: Long,
    val finishMs: Long,
    val isFocus: Boolean,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BubbleSchedule(
    dayEvents: List<Event>,
    dayKey: String,
    showLessonNumbers: Boolean,
    showBreaks: Boolean,
    customMode: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val featureConfig by FeaturePrefs.state(context).collectAsState()
    val customization = LocalAppCustomization.current
    val lessonLayout = customization.lessonCustomLayout
    val fontFamily = customization.fontPreset.toFontFamily()
    val soundPlayer = rememberSoundPlayer()
    val gyroTilt = LocalGyroTilt.current
    val waterController = rememberWaterRippleController()
    val density = LocalDensity.current

    var selectedEvent by remember { mutableStateOf<Event?>(null) }
    var nowMillis by remember(dayKey, context.isDemo) {
        mutableStateOf(
            if (context.isDemo) {
                dayEvents.firstOrNull()?.startAt?.parseLongDateOrNull()?.let { it.time + 20 * 60_000L }
                    ?: System.currentTimeMillis()
            } else {
                System.currentTimeMillis()
            }
        )
    }

    LaunchedEffect(dayKey, context.isDemo) {
        if (!context.isDemo) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                delay(30_000L)
            }
        }
    }

    val sortedEvents = remember(dayEvents) {
        dayEvents.sortedBy { it.startAt.parseLongDateOrNull()?.time ?: Long.MAX_VALUE }
    }

    val activeIndex = remember(sortedEvents, nowMillis) {
        val liveIdx = sortedEvents.indexOfFirst { ev ->
            val s = ev.startAt.parseLongDateOrNull()?.time ?: 0L
            val f = ev.finishAt.parseLongDateOrNull()?.time ?: 0L
            nowMillis in s..f
        }
        if (liveIdx >= 0) liveIdx else {
            val nextIdx = sortedEvents.indexOfFirst { ev ->
                (ev.startAt.parseLongDateOrNull()?.time ?: 0L) > nowMillis
            }
            if (nextIdx >= 0) nextIdx else 0
        }
    }

    val dayProgress = remember(sortedEvents, nowMillis) {
        if (sortedEvents.isEmpty()) 0f else {
            val firstStart = sortedEvents.first().startAt.parseLongDateOrNull()?.time ?: 0L
            val lastFinish = sortedEvents.last().finishAt.parseLongDateOrNull()?.time ?: firstStart + 1L
            ((nowMillis - firstStart).toFloat() / (lastFinish - firstStart).coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
        }
    }

    val dragOffsets = remember(dayKey) { mutableStateMapOf<Long, Offset>() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 86.dp)
    ) {
        // Nothing-style compact status header
        val activeEvent = sortedEvents.getOrNull(activeIndex)
        val isCurrentlyInLesson = activeEvent?.let { ev ->
            val s = ev.startAt.parseLongDateOrNull()?.time ?: 0L
            val f = ev.finishAt.parseLongDateOrNull()?.time ?: 0L
            nowMillis in s..f
        } ?: false

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black)
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (isCurrentlyInLesson) "СЕЙЧАС" else "УРОКИ",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = Color.White
                    )
                }
                Text(
                    text = if (isCurrentlyInLesson && activeEvent != null) {
                        activeEvent.subjectName ?: activeEvent.title ?: ""
                    } else {
                        "${sortedEvents.size} ур. · по порядку 01–${sortedEvents.size.toString().padStart(2, '0')}"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = fontFamily),
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = ":: ${if (customMode) "СВОЙ" else "ПУЗЫРИ"}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp
                ),
                color = Color.White.copy(alpha = 0.45f)
            )
        }

        if (!customMode || lessonLayout.showDayProgress) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(dayProgress.coerceAtLeast(0.03f))
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                )
            }
        }

        val rippleMaxRadiusPx = with(density) { 175.dp.toPx() }
        val gyroShiftPx = with(density) { 7.dp.toPx() }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(dayKey, featureConfig.interactiveEffectsEnabled) {
                    if (!featureConfig.interactiveEffectsEnabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        waterController.spawn(down.position)
                    }
                }
        ) {
            val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

            val nodes = remember(sortedEvents, widthPx, heightPx, activeIndex) {
                computeConnectedBubbleNodes(
                    events = sortedEvents,
                    widthPx = widthPx,
                    heightPx = heightPx,
                    focusIndex = activeIndex,
                    densityScale = density.density
                )
            }

            // Connected lines, metaball bridges, break labels, and Liquid Glass wave
            Canvas(modifier = Modifier.fillMaxSize()) {
                val gx = gyroTilt.x * gyroShiftPx
                val gy = gyroTilt.y * gyroShiftPx

                fun effectiveCenter(node: BubbleLessonNode): Offset {
                    val drag = dragOffsets[node.event.id] ?: Offset.Zero
                    val wavePush = if (featureConfig.interactiveEffectsEnabled) {
                        waterController.computeDisplacementFor(
                            targetCenter = node.center,
                            maxRadiusPx = rippleMaxRadiusPx,
                            maxPushPx = 22f
                        )
                    } else Offset.Zero
                    return Offset(
                        x = node.center.x + gx + drag.x + wavePush.x,
                        y = node.center.y + gy + drag.y + wavePush.y
                    )
                }

                val centers = nodes.map { effectiveCenter(it) }

                // Draw sequential connector lines & metaball bridges between consecutive lessons
                if ((!customMode || lessonLayout.showConnectorLines) && nodes.size > 1) {
                    for (i in 0 until nodes.size - 1) {
                        val a = nodes[i]
                        val b = nodes[i + 1]
                        val ca = centers[i]
                        val cb = centers[i + 1]
                        val dx = cb.x - ca.x
                        val dy = cb.y - ca.y
                        val dist = hypot(dx, dy).coerceAtLeast(1f)
                        val ux = dx / dist
                        val uy = dy / dist
                        val px = -uy
                        val py = ux

                        // Gooey white metaball bridge if bubbles are close, plus crisp connector line
                        val gap = dist - a.radiusPx - b.radiusPx
                        if (gap < a.radiusPx * 0.95f && !customMode) {
                            val neckHalf = (minOf(a.radiusPx, b.radiusPx) * 0.30f).coerceAtLeast(7f)
                            val p1 = Offset(ca.x + px * a.radiusPx * 0.62f, ca.y + py * a.radiusPx * 0.62f)
                            val p2 = Offset(cb.x + px * b.radiusPx * 0.62f, cb.y + py * b.radiusPx * 0.62f)
                            val p3 = Offset(cb.x - px * b.radiusPx * 0.62f, cb.y - py * b.radiusPx * 0.62f)
                            val p4 = Offset(ca.x - px * a.radiusPx * 0.62f, ca.y - py * a.radiusPx * 0.62f)
                            val mid = Offset((ca.x + cb.x) * 0.5f, (ca.y + cb.y) * 0.5f)
                            val bridge = Path().apply {
                                moveTo(p1.x, p1.y)
                                quadraticBezierTo(mid.x + px * neckHalf * 0.45f, mid.y + py * neckHalf * 0.45f, p2.x, p2.y)
                                lineTo(p3.x, p3.y)
                                quadraticBezierTo(mid.x - px * neckHalf * 0.45f, mid.y - py * neckHalf * 0.45f, p4.x, p4.y)
                                close()
                            }
                            drawPath(bridge, color = Color.White.copy(alpha = 0.88f))
                        }

                        // Always draw crisp sequential order line so "what follows what" is unmistakable
                        drawLine(
                            color = Color.White.copy(alpha = 0.45f),
                            start = ca,
                            end = cb,
                            strokeWidth = 2.2f,
                            cap = StrokeCap.Round,
                            pathEffect = if (showBreaks && (!customMode || lessonLayout.showBreakLine)) {
                                PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            } else null
                        )

                        // Small directional arrowhead dot near target bubble
                        val arrowCenter = Offset(
                            x = cb.x - ux * (b.radiusPx + 7f),
                            y = cb.y - uy * (b.radiusPx + 7f)
                        )
                        drawCircle(color = Color.White, radius = 3.2f, center = arrowCenter)
                    }
                }
            }

            // Liquid Glass shockwave overlay
            WaterRippleOverlay(
                controller = waterController,
                enabled = featureConfig.interactiveEffectsEnabled
            )

            // Interactive Lesson Bubbles / Custom Nodes
            val customShape = remember(
                lessonLayout.shapePreset,
                lessonLayout.cornerRadiusDp,
                customization.drawnPolygon
            ) {
                resolveCustomShape(
                    preset = lessonLayout.shapePreset,
                    cornerDp = lessonLayout.cornerRadiusDp,
                    drawnPolygon = customization.drawnPolygon
                )
            }

            nodes.forEachIndexed { idx, node ->
                val ev = node.event
                var isDraggingNode by remember(ev.id) { mutableStateOf(false) }
                var rawDrag by remember(ev.id) { mutableStateOf(Offset.Zero) }
                val maxStretchPx = with(density) { RubberMass.CableNode.maxStretchDp.dp.toPx() }
                val targetPull = if (featureConfig.rubberPhysicsEnabled && isDraggingNode) {
                    Offset(
                        computeRubberPull(rawDrag.x, maxStretchPx, RubberMass.CableNode.resistance),
                        computeRubberPull(rawDrag.y, maxStretchPx, RubberMass.CableNode.resistance)
                    )
                } else Offset.Zero

                val animPullX by animateFloatAsState(
                    targetValue = targetPull.x,
                    animationSpec = spring(
                        dampingRatio = RubberMass.CableNode.damping,
                        stiffness = RubberMass.CableNode.stiffness
                    ),
                    label = "bubble_pull_x"
                )
                val animPullY by animateFloatAsState(
                    targetValue = targetPull.y,
                    animationSpec = spring(
                        dampingRatio = RubberMass.CableNode.damping,
                        stiffness = RubberMass.CableNode.stiffness
                    ),
                    label = "bubble_pull_y"
                )
                LaunchedEffect(animPullX, animPullY) {
                    val cur = Offset(animPullX, animPullY)
                    if (cur == Offset.Zero) dragOffsets.remove(ev.id) else dragOffsets[ev.id] = cur
                }

                val wavePush = if (featureConfig.interactiveEffectsEnabled) {
                    waterController.computeDisplacementFor(
                        targetCenter = node.center,
                        maxRadiusPx = rippleMaxRadiusPx,
                        maxPushPx = 22f
                    )
                } else Offset.Zero

                val scale by animateFloatAsState(
                    targetValue = if (isDraggingNode) 1.08f else 1f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 360f),
                    label = "bubble_press_scale"
                )

                val cx = node.center.x + gyroTilt.x * gyroShiftPx + animPullX + wavePush.x
                val cy = node.center.y + gyroTilt.y * gyroShiftPx + animPullY + wavePush.y
                val boxSizeDp = with(density) { (node.radiusPx * 2f).toDp() }
                val leftPx = (cx - node.radiusPx).roundToInt()
                val topPx = (cy - node.radiusPx).roundToInt()
                val touchSlopPx = with(density) { 8.dp.toPx() }

                val startStr = ev.startAt.parseLongDateOrNull()?.formatToTime() ?: ""
                val room = ev.roomNumber?.takeIf { it.isNotBlank() } ?: ev.place?.takeIf { it.isNotBlank() } ?: ""
                val titleText = ev.subjectName ?: ev.title ?: stringResource(R.string.event)
                val firstMark = ev.marks?.firstOrNull()?.value
                val shape = if (customMode) customShape else CircleShape

                Box(
                    modifier = Modifier
                        .offset { IntOffset(leftPx, topPx) }
                        .size(boxSizeDp)
                        .chaosDetachable("lesson_${dayKey}_${ev.id}")
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                ) {
                    // Subtle outer focus halo for the active/center lesson
                    if (node.isFocus) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .graphicsLayer {
                                    scaleX = 1.13f
                                    scaleY = 1.13f
                                }
                                .border(
                                    width = 1.1.dp,
                                    color = Color.White.copy(alpha = 0.45f),
                                    shape = shape
                                )
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(shape)
                            .background(if (customMode) Color(0xFF0A0A0A) else Color(0xFFF6F6F6))
                            .border(
                                width = if (customMode) 1.3.dp else 1.dp,
                                color = Color.White,
                                shape = shape
                            )
                            .pointerInput(ev.id, featureConfig.rubberPhysicsEnabled) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    var totalDrag = Offset.Zero
                                    var moved = false
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                        if (change == null || !change.pressed) break
                                        val delta = change.position - change.previousPosition
                                        totalDrag += delta
                                        if (!moved && hypot(totalDrag.x, totalDrag.y) > touchSlopPx) {
                                            moved = true
                                            if (featureConfig.rubberPhysicsEnabled) isDraggingNode = true
                                        }
                                        if (moved && featureConfig.rubberPhysicsEnabled) {
                                            rawDrag = totalDrag
                                            change.consume()
                                        }
                                    }
                                    isDraggingNode = false
                                    rawDrag = Offset.Zero
                                    if (!moved) {
                                        soundPlayer.play(CosmicSound.WaterSpread)
                                        selectedEvent = ev
                                    }
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val inkColor = if (customMode) Color.White else Color.Black
                        val subInkColor = if (customMode) Color.White.copy(alpha = 0.68f) else Color.Black.copy(alpha = 0.64f)

                        if (customMode) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                if (lessonLayout.numberSlot.visible && showLessonNumbers) {
                                    Text(
                                        text = node.orderNumber.toString().padStart(2, '0'),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = (9f * lessonLayout.numberSlot.scale).sp
                                        ),
                                        color = subInkColor,
                                        modifier = Modifier.graphicsLayer {
                                            translationX = lessonLayout.numberSlot.offsetX * node.radiusPx * 1.4f
                                            translationY = lessonLayout.numberSlot.offsetY * node.radiusPx * 1.4f
                                        }
                                    )
                                }
                                if (lessonLayout.titleSlot.visible) {
                                    Text(
                                        text = titleText,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = fontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = (11f * lessonLayout.titleSlot.scale).sp
                                        ),
                                        color = inkColor,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.graphicsLayer {
                                            translationX = lessonLayout.titleSlot.offsetX * node.radiusPx * 1.4f
                                            translationY = lessonLayout.titleSlot.offsetY * node.radiusPx * 1.4f
                                        }
                                    )
                                }
                                if (lessonLayout.roomSlot.visible && room.isNotBlank()) {
                                    Text(
                                        text = "каб. $room",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = fontFamily,
                                            fontSize = (9f * lessonLayout.roomSlot.scale).sp
                                        ),
                                        color = subInkColor,
                                        maxLines = 1,
                                        modifier = Modifier.graphicsLayer {
                                            translationX = lessonLayout.roomSlot.offsetX * node.radiusPx * 1.4f
                                            translationY = lessonLayout.roomSlot.offsetY * node.radiusPx * 1.4f
                                        }
                                    )
                                }
                                if (lessonLayout.timeSlot.visible && startStr.isNotBlank()) {
                                    Text(
                                        text = startStr,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = (9f * lessonLayout.timeSlot.scale).sp
                                        ),
                                        color = subInkColor,
                                        maxLines = 1,
                                        modifier = Modifier.graphicsLayer {
                                            translationX = lessonLayout.timeSlot.offsetX * node.radiusPx * 1.4f
                                            translationY = lessonLayout.timeSlot.offsetY * node.radiusPx * 1.4f
                                        }
                                    )
                                }
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                if (showLessonNumbers) {
                                    Text(
                                        text = node.orderNumber.toString().padStart(2, '0'),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = subInkColor
                                    )
                                }
                                Text(
                                    text = titleText,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = fontFamily,
                                        fontSize = if (node.isFocus) 14.sp else 11.5.sp,
                                        lineHeight = if (node.isFocus) 16.sp else 13.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = inkColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                val meta = listOfNotNull(
                                    startStr.takeIf { it.isNotBlank() },
                                    room.takeIf { it.isNotBlank() }?.let { "каб.$it" }
                                ).joinToString(" · ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = if (node.isFocus) 10.sp else 8.5.sp
                                        ),
                                        color = subInkColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    // Mark badge on rim
                    if (!firstMark.isNullOrBlank() && (!customMode || lessonLayout.showHomeworkBadge)) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.Black)
                                .border(1.2.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = firstMark,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                ),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }

    selectedEvent?.let { ev ->
        DropletSpreadOverlay(
            event = ev,
            nowMillis = nowMillis,
            onDismiss = { selectedEvent = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListSchedule(
    dayEvents: List<Event>,
    dayKey: String,
    showLessonNumbers: Boolean,
    showBreaks: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val customization = LocalAppCustomization.current
    val fontFamily = customization.fontPreset.toFontFamily()
    val soundPlayer = rememberSoundPlayer()
    var selectedEvent by remember { mutableStateOf<Event?>(null) }

    val sortedEvents = remember(dayEvents) {
        dayEvents.sortedBy { it.startAt.parseLongDateOrNull()?.time ?: Long.MAX_VALUE }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(sortedEvents, key = { idx, ev -> "${dayKey}_${ev.id}_$idx" }) { idx, ev ->
            val startStr = ev.startAt.parseLongDateOrNull()?.formatToTime() ?: ""
            val finishStr = ev.finishAt.parseLongDateOrNull()?.formatToTime() ?: ""
            val room = ev.roomNumber?.takeIf { it.isNotBlank() } ?: ev.place?.takeIf { it.isNotBlank() }
            val firstMark = ev.marks?.firstOrNull()?.value

            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .chaosDetachable("list_${dayKey}_${ev.id}"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                onClick = {
                    soundPlayer.play(CosmicSound.WaterSpread)
                    selectedEvent = ev
                }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (showLessonNumbers) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .padding(2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = (idx + 1).toString().padStart(2, '0'),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.Black
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = ev.subjectName ?: ev.title ?: stringResource(R.string.event),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = fontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val meta = listOfNotNull(
                                "$startStr–$finishStr".takeIf { startStr.isNotBlank() && finishStr.isNotBlank() },
                                room?.let { "каб. $it" }
                            ).joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = Color.White.copy(alpha = 0.62f)
                                )
                            }
                        }
                    }

                    if (!firstMark.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .border(1.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = firstMark,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                        }
                    }
                }
            }

            if (showBreaks && idx < sortedEvents.size - 1) {
                val curFinish = ev.finishAt.parseLongDateOrNull()?.time
                val nextStart = sortedEvents[idx + 1].startAt.parseLongDateOrNull()?.time
                if (curFinish != null && nextStart != null && nextStart > curFinish) {
                    val mins = ((nextStart - curFinish) / 60_000L).toInt()
                    if (mins in 1..120) {
                        Text(
                            text = "перемена $mins мин",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = Color.White.copy(alpha = 0.36f),
                            modifier = Modifier.padding(start = 16.dp, top = 2.dp)
                        )
                    }
                }
            }
        }
    }

    selectedEvent?.let { ev ->
        DropletSpreadOverlay(
            event = ev,
            nowMillis = System.currentTimeMillis(),
            onDismiss = { selectedEvent = null }
        )
    }
}

private fun computeConnectedBubbleNodes(
    events: List<Event>,
    widthPx: Float,
    heightPx: Float,
    focusIndex: Int,
    densityScale: Float,
): List<BubbleLessonNode> {
    if (events.isEmpty()) return emptyList()
    val count = events.size
    val cx = widthPx * 0.5f
    val cy = heightPx * 0.48f

    val baseR = (minOf(widthPx, heightPx) * when {
        count <= 4 -> 0.145f
        count <= 6 -> 0.125f
        else -> 0.108f
    }).coerceIn(28f * densityScale, 52f * densityScale)

    // Place the focus lesson near the center-top/mid like the Nothing Bubbles reference,
    // and arrange all remaining lessons in an orbital/serpentine connected loop around it.
    val safeFocus = focusIndex.coerceIn(0, count - 1)
    val othersCount = (count - 1).coerceAtLeast(1)
    val orbitRx = (widthPx * 0.31f).coerceAtLeast(baseR * 2.1f)
    val orbitRy = (heightPx * 0.30f).coerceAtLeast(baseR * 2.1f)

    var otherCursor = 0
    return events.mapIndexed { idx, ev ->
        val s = ev.startAt.parseLongDateOrNull()?.time ?: 0L
        val f = ev.finishAt.parseLongDateOrNull()?.time ?: 0L
        val isFocus = idx == safeFocus
        val r = if (isFocus) baseR * 1.24f else baseR * 0.92f
        val pos = if (isFocus) {
            Offset(cx, cy)
        } else {
            val frac = otherCursor.toFloat() / othersCount.toFloat()
            otherCursor++
            val angle = -Math.PI * 0.72 + frac * Math.PI * 2.0
            val px = (cx + cos(angle).toFloat() * orbitRx).coerceIn(r + 12f, widthPx - r - 12f)
            val py = (cy + sin(angle).toFloat() * orbitRy).coerceIn(r + 12f, heightPx - r - 12f)
            Offset(px, py)
        }
        BubbleLessonNode(
            event = ev,
            orderNumber = idx + 1,
            center = pos,
            radiusPx = r,
            startMs = s,
            finishMs = f,
            isFocus = isFocus
        )
    }
}
