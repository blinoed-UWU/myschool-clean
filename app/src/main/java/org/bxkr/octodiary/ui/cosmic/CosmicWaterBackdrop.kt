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
 * Restrained True AMOLED #000000 backdrop with subtle silver-graphite star dust and zero
 * neon color washes, pre-cached via [drawWithCache] for zero idle GPU cost.
 */
@Composable
fun CosmicWaterBackdrop(
    modifier: Modifier = Modifier,
    starCount: Int = 48,
    content: @Composable BoxScope.() -> Unit,
) {
    val context = LocalContext.current
    val intensity = remember(context) {
        (context.mainPrefs.get<Float>(PREF_COSMIC_INTENSITY) ?: 0.85f).coerceIn(0.25f, 1.3f)
    }
    val glow = LocalAmoledGlow.current

    val stars = remember(starCount) {
        val rng = Random(2026042)
        List(starCount) { i ->
            StarParticle(
                xFrac = rng.nextFloat(),
                yFrac = rng.nextFloat(),
                radiusPx = 0.65f + rng.nextFloat() * 1.35f,
                alpha = 0.10f + rng.nextFloat() * 0.34f,
                isAccent = i % 8 == 0,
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

                // Subtle zenith atmospheric depth (monochrome obsidian-silver sheen, not neon)
                val topRad = (maxOf(w, h) * 0.65f).coerceAtLeast(1f)
                val topCenter = Offset(w * 0.50f, -h * 0.08f)
                val topWash = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF141B24).copy(alpha = (0.36f * intensity).coerceAtMost(0.42f)),
                        Color.Transparent
                    ),
                    center = topCenter,
                    radius = topRad
                )

                onDrawBehind {
                    drawCircle(brush = topWash, radius = topRad, center = topCenter)
                    stars.forEach { star ->
                        val a = (star.alpha * intensity).coerceIn(0.03f, 0.45f)
                        val color = if (star.isAccent) glow.primaryGlow.copy(alpha = a * 0.75f)
                        else Color.White.copy(alpha = a)
                        drawCircle(
                            color = color,
                            radius = star.radiusPx,
                            center = Offset(star.xFrac * w, star.yFrac * h)
                        )
                    }
                }
            }
    ) {
        content()
    }
}
