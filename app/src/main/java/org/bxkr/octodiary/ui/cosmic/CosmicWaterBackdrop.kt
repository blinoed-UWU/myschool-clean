package org.bxkr.octodiary.ui.cosmic

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import org.bxkr.octodiary.get
import org.bxkr.octodiary.mainPrefs
import org.bxkr.octodiary.ui.theme.amoled.LocalAmoledGlow
import kotlin.random.Random

const val PREF_COSMIC_INTENSITY = "cosmic_visual_intensity"

private data class StarParticle(
    val xFrac: Float,
    val yFrac: Float,
    val radiusPx: Float,
    val alpha: Float,
    val isAccent: Boolean,
)

/**
 * Zero-jank AMOLED black backdrop: shaders and star coordinates are cached once per viewport
 * via [drawWithCache] so there are zero idle frame redraws or per-frame allocations.
 */
@Composable
fun CosmicWaterBackdrop(
    modifier: Modifier = Modifier,
    starCount: Int = 56,
    content: @Composable BoxScope.() -> Unit,
) {
    val context = LocalContext.current
    val intensity = remember(context) {
        (context.mainPrefs.get<Float>(PREF_COSMIC_INTENSITY) ?: 1f).coerceIn(0.25f, 1.4f)
    }
    val glow = LocalAmoledGlow.current

    val stars = remember(starCount) {
        val rng = Random(2026042)
        List(starCount) { i ->
            StarParticle(
                xFrac = rng.nextFloat(),
                yFrac = rng.nextFloat(),
                radiusPx = 0.7f + rng.nextFloat() * 1.6f,
                alpha = 0.14f + rng.nextFloat() * 0.48f,
                isAccent = i % 6 == 0,
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .drawWithCache {
                val w = size.width
                val h = size.height
                if (w <= 1f || h <= 1f) {
                    return@drawWithCache onDrawBehind {}
                }

                val r1 = (maxOf(w, h) * 0.62f).coerceAtLeast(1f)
                val c1 = Offset(w * 0.16f, h * 0.12f)
                val neb1 = Brush.radialGradient(
                    colors = listOf(
                        glow.nebulaPrimary.copy(alpha = (glow.nebulaPrimary.alpha * 0.65f * intensity).coerceAtMost(0.18f)),
                        Color.Transparent
                    ),
                    center = c1,
                    radius = r1
                )

                val r2 = (maxOf(w, h) * 0.56f).coerceAtLeast(1f)
                val c2 = Offset(w * 0.86f, h * 0.44f)
                val neb2 = Brush.radialGradient(
                    colors = listOf(
                        glow.nebulaSecondary.copy(alpha = (glow.nebulaSecondary.alpha * 0.60f * intensity).coerceAtMost(0.16f)),
                        Color.Transparent
                    ),
                    center = c2,
                    radius = r2
                )

                val waterHorizon = Path().apply {
                    val yBase = h * 0.90f
                    moveTo(0f, yBase)
                    cubicTo(w * 0.30f, yBase - 14f, w * 0.65f, yBase + 14f, w, yBase - 6f)
                }
                val horizonBrush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        glow.waterSurface.copy(alpha = (0.14f * intensity).coerceIn(0.03f, 0.22f)),
                        Color.White.copy(alpha = 0.10f),
                        glow.waterSurface.copy(alpha = (0.14f * intensity).coerceIn(0.03f, 0.22f)),
                        Color.Transparent
                    )
                )

                onDrawBehind {
                    drawCircle(brush = neb1, radius = r1, center = c1)
                    drawCircle(brush = neb2, radius = r2, center = c2)

                    stars.forEach { star ->
                        val a = (star.alpha * intensity).coerceIn(0.04f, 0.72f)
                        val color = if (star.isAccent) glow.primaryGlow.copy(alpha = a)
                        else Color.White.copy(alpha = a)
                        drawCircle(
                            color = color,
                            radius = star.radiusPx,
                            center = Offset(star.xFrac * w, star.yFrac * h)
                        )
                    }

                    drawPath(
                        path = waterHorizon,
                        brush = horizonBrush,
                        style = Stroke(width = 1.4f, cap = StrokeCap.Round)
                    )
                }
            }
    ) {
        content()
    }
}
