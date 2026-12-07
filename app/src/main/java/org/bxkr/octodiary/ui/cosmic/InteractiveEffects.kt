package org.bxkr.octodiary.ui.cosmic

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.hypot
import kotlin.random.Random

internal data class WaterRipple(
    val origin: Offset,
    val startNanos: Long,
    val durationNanos: Long = 650_000_000L,
)

class WaterRippleController {
    internal val ripples = mutableStateListOf<WaterRipple>()

    fun spawn(origin: Offset) {
        if (ripples.size >= 8) {
            ripples.removeAt(0)
        }
        ripples.add(WaterRipple(origin = origin, startNanos = System.nanoTime()))
    }
}

@Composable
fun rememberWaterRippleController(): WaterRippleController = remember { WaterRippleController() }

/**
 * Renders concentric double-ring monochrome water ripples on touch.
 * Zero frame ticks run when no ripples are active.
 */
@Composable
fun WaterRippleOverlay(
    controller: WaterRippleController,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!enabled) return

    var frameNanos by remember { mutableLongStateOf(System.nanoTime()) }
    val hasActive = controller.ripples.isNotEmpty()
    LaunchedEffect(hasActive) {
        while (controller.ripples.isNotEmpty()) {
            withFrameNanos { now ->
                frameNanos = now
                controller.ripples.removeAll { now - it.startNanos > it.durationNanos }
            }
        }
    }

    val density = LocalDensity.current
    val maxRadiusPx = with(density) { 105.dp.toPx() }

    Canvas(modifier = modifier.fillMaxSize()) {
        val now = frameNanos
        controller.ripples.forEach { ripple ->
            val rawT = ((now - ripple.startNanos).toFloat() / ripple.durationNanos.toFloat()).coerceIn(0f, 1f)
            val eased = 1f - (1f - rawT) * (1f - rawT) * (1f - rawT)
            val fade = (1f - rawT)
            val r1 = (maxRadiusPx * eased).coerceAtLeast(2f)
            drawCircle(
                color = Color.White.copy(alpha = 0.42f * fade),
                radius = r1,
                center = ripple.origin,
                style = Stroke(width = (2.2f - 1.2f * rawT).coerceAtLeast(0.8f))
            )
            if (rawT > 0.14f) {
                val innerT = ((rawT - 0.14f) / 0.86f).coerceIn(0f, 1f)
                val innerEased = 1f - (1f - innerT) * (1f - innerT) * (1f - innerT)
                val r2 = (maxRadiusPx * 0.65f * innerEased).coerceAtLeast(1f)
                drawCircle(
                    color = Color.White.copy(alpha = 0.24f * (1f - innerT)),
                    radius = r2,
                    center = ripple.origin,
                    style = Stroke(width = 1.1f)
                )
            }
        }
    }
}

private data class StarFieldPoint(
    val xFrac: Float,
    val yFrac: Float,
    val radiusPx: Float,
    val baseAlpha: Float,
    val depthLayer: Float,
)

/**
 * Interactive deep-space starfield for the Solar System:
 * - Subtle 3D parallax driven by [gyroTilt]
 * - Touch-and-hold gravitational Black Hole well at [wellPosition] pulling stars smoothly toward the finger
 *   and releasing them cleanly back to home positions on lift.
 */
@Composable
fun BlackHoleStarfieldCanvas(
    wellPosition: Offset?,
    wellActive: Boolean,
    gyroTilt: GyroTilt,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val stars = remember {
        val rng = Random(20264001)
        List(110) {
            StarFieldPoint(
                xFrac = rng.nextFloat(),
                yFrac = rng.nextFloat(),
                radiusPx = 0.8f + rng.nextFloat() * 1.4f,
                baseAlpha = 0.16f + rng.nextFloat() * 0.44f,
                depthLayer = 0.45f + rng.nextFloat() * 0.85f,
            )
        }
    }

    val wellStrength by animateFloatAsState(
        targetValue = if (enabled && wellActive && wellPosition != null) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 260f),
        label = "black_hole_well_strength"
    )
    val density = LocalDensity.current
    val parallaxMaxPx = with(density) { 10.dp.toPx() }
    val wellRadiusPx = with(density) { 210.dp.toPx() }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        stars.forEach { star ->
            val homeX = star.xFrac * w + gyroTilt.x * parallaxMaxPx * star.depthLayer
            val homeY = star.yFrac * h + gyroTilt.y * parallaxMaxPx * star.depthLayer
            val (px, py) = if (wellPosition != null && wellStrength > 0.005f) {
                computeBlackHoleDisplacedPoint(
                    homeX = homeX,
                    homeY = homeY,
                    wellX = wellPosition.x,
                    wellY = wellPosition.y,
                    radiusPx = wellRadiusPx,
                    strength = wellStrength
                )
            } else {
                homeX to homeY
            }
            drawCircle(
                color = Color.White.copy(alpha = star.baseAlpha),
                radius = star.radiusPx,
                center = Offset(px, py)
            )
        }

        if (wellPosition != null && wellStrength > 0.04f) {
            val horizonR = with(density) { 22.dp.toPx() } * (0.75f + 0.35f * wellStrength)
            drawCircle(
                color = Color.Black.copy(alpha = 0.72f * wellStrength),
                radius = horizonR * 0.75f,
                center = wellPosition
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.34f * wellStrength),
                radius = horizonR,
                center = wellPosition,
                style = Stroke(width = 1.0f)
            )
        }
    }
}

/**
 * Interactive constellation backdrop for Homeworks:
 * Background star specks shift with [gyroTilt] and weave razor-thin white constellation threads
 * toward the user's touch point.
 */
@Composable
fun ConstellationTouchCanvas(
    touchPos: Offset?,
    gyroTilt: GyroTilt,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val stars = remember {
        val rng = Random(20264002)
        List(78) {
            StarFieldPoint(
                xFrac = rng.nextFloat(),
                yFrac = rng.nextFloat(),
                radiusPx = 0.8f + rng.nextFloat() * 1.2f,
                baseAlpha = 0.14f + rng.nextFloat() * 0.38f,
                depthLayer = 0.4f + rng.nextFloat() * 0.8f,
            )
        }
    }

    val strength by animateFloatAsState(
        targetValue = if (enabled && touchPos != null) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 320f),
        label = "constellation_strength"
    )
    val density = LocalDensity.current
    val parallaxMaxPx = with(density) { 9.dp.toPx() }
    val threadRadiusPx = with(density) { 170.dp.toPx() }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@Canvas

        val positions = stars.map { star ->
            val hx = star.xFrac * w + gyroTilt.x * parallaxMaxPx * star.depthLayer
            val hy = star.yFrac * h + gyroTilt.y * parallaxMaxPx * star.depthLayer
            Triple(hx, hy, star)
        }

        if (touchPos != null && strength > 0.02f) {
            positions
                .map { (hx, hy, star) ->
                    val d = hypot(touchPos.x - hx, touchPos.y - hy)
                    Triple(Offset(hx, hy), d, star)
                }
                .filter { it.second <= threadRadiusPx }
                .sortedBy { it.second }
                .take(5)
                .forEach { (pt, dist, _) ->
                    val prox = (1f - dist / threadRadiusPx).coerceIn(0f, 1f)
                    val pulled = Offset(
                        x = pt.x + (touchPos.x - pt.x) * prox * 0.24f * strength,
                        y = pt.y + (touchPos.y - pt.y) * prox * 0.24f * strength
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.36f * prox * strength),
                        start = touchPos,
                        end = pulled,
                        strokeWidth = 0.85f
                    )
                }
        }

        positions.forEach { (hx, hy, star) ->
            drawCircle(
                color = Color.White.copy(alpha = star.baseAlpha),
                radius = star.radiusPx,
                center = Offset(hx, hy)
            )
        }
    }
}
