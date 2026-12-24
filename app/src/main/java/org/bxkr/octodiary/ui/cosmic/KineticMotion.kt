package org.bxkr.octodiary.ui.cosmic

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.bxkr.octodiary.LocalAppCustomization
import org.bxkr.octodiary.PerformanceProfile
import org.bxkr.octodiary.TextAnimationStyle
import org.bxkr.octodiary.ui.adaptive.LocalAdaptiveMetrics

/** Strong UI ease-out curve (Emil Kowalski design-eng standard). */
val EaseOutStrong = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

/** Smooth drawer / sheet curve. */
val EaseDrawer = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

private val DECODE_GLYPHS = charArrayOf('·', ':', '▫', '+', '·', '▪')

private fun buildDecodedFrame(target: String, progress: Float): String {
    if (progress >= 0.995f || target.isEmpty()) return target
    val len = target.length
    val sb = StringBuilder(len)
    val sweep = progress * (len + 3.2f)
    for (i in 0 until len) {
        val ch = target[i]
        when {
            ch.isWhitespace() || ch == '·' || ch == ',' || ch == '.' || ch == ':' || ch == '—' || ch == '-' -> sb.append(ch)
            i < sweep - 2.6f -> sb.append(ch)
            i < sweep -> {
                val glyphIdx = (i * 7 + (progress * 23f).toInt()) and Int.MAX_VALUE
                sb.append(DECODE_GLYPHS[glyphIdx % DECODE_GLYPHS.size])
            }
            else -> sb.append('·')
        }
    }
    return sb.toString()
}

/**
 * Renders crisp native typography (preserving Cyrillic kerning and line wrapping) while playing
 * the user-selected text entrance style ([TextAnimationStyle]) whenever [triggerKey] changes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KineticLetterText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    triggerKey: Any? = text,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    @Suppress("UNUSED_PARAMETER") perLetterMaxLength: Int = 34,
) {
    if (text.isEmpty()) return
    val custom = LocalAppCustomization.current
    val metrics = LocalAdaptiveMetrics.current
    val animEnabled = custom.effects.animationsEnabled &&
        metrics.effectiveTier != PerformanceProfile.ECO &&
        custom.effects.textAnimationStyle != TextAnimationStyle.OFF

    if (!animEnabled) {
        Text(
            text = text,
            style = style,
            color = color,
            fontWeight = fontWeight,
            maxLines = maxLines,
            overflow = overflow,
            modifier = modifier
        )
        return
    }

    when (custom.effects.textAnimationStyle) {
        TextAnimationStyle.OFF -> {
            Text(
                text = text,
                style = style,
                color = color,
                fontWeight = fontWeight,
                maxLines = maxLines,
                overflow = overflow,
                modifier = modifier
            )
        }
        TextAnimationStyle.SLIDE_MASK -> {
            val anim = remember(triggerKey) { Animatable(0f) }
            LaunchedEffect(triggerKey) {
                anim.snapTo(0f)
                anim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 250, easing = EaseOutStrong)
                )
            }
            Box(modifier = modifier.clipToBounds()) {
                Text(
                    text = text,
                    style = style,
                    color = color,
                    fontWeight = fontWeight,
                    maxLines = maxLines,
                    overflow = overflow,
                    modifier = Modifier.graphicsLayer {
                        val p = anim.value
                        alpha = (p * 1.15f).coerceIn(0f, 1f)
                        translationY = (1f - p) * 20f
                    }
                )
            }
        }
        TextAnimationStyle.DOT_DECODE -> {
            var decodeProgress by remember(triggerKey) { mutableFloatStateOf(0f) }
            LaunchedEffect(triggerKey) {
                val anim = Animatable(0f)
                decodeProgress = 0f
                anim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 290, easing = EaseOutStrong)
                ) {
                    decodeProgress = value
                }
                decodeProgress = 1f
            }
            val displayText = buildDecodedFrame(text, decodeProgress)
            Text(
                text = displayText,
                style = style,
                color = color,
                fontWeight = fontWeight,
                maxLines = maxLines,
                overflow = overflow,
                modifier = modifier.graphicsLayer {
                    alpha = (0.55f + 0.45f * decodeProgress).coerceIn(0f, 1f)
                }
            )
        }
        TextAnimationStyle.CASCADE -> {
            val words = remember(text) { text.split(' ').filter { it.isNotEmpty() } }
            val useWordCascade = maxLines == 1 && words.size in 2..6 && text.length <= 36
            val anim = remember(triggerKey) { Animatable(0f) }
            LaunchedEffect(triggerKey) {
                anim.snapTo(0f)
                anim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 320, easing = EaseOutStrong)
                )
            }
            if (useWordCascade) {
                FlowRow(
                    modifier = modifier,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    words.forEachIndexed { idx, word ->
                        val start = (idx * 0.14f).coerceAtMost(0.55f)
                        val span = (1f - start).coerceAtLeast(0.35f)
                        Text(
                            text = word,
                            style = style,
                            color = color,
                            fontWeight = fontWeight,
                            maxLines = 1,
                            overflow = overflow,
                            modifier = Modifier.graphicsLayer {
                                val raw = ((anim.value - start) / span).coerceIn(0f, 1f)
                                val p = 1f - (1f - raw) * (1f - raw)
                                alpha = p
                                translationY = (1f - p) * 14f
                            }
                        )
                    }
                }
            } else {
                Text(
                    text = text,
                    style = style,
                    color = color,
                    fontWeight = fontWeight,
                    maxLines = maxLines,
                    overflow = overflow,
                    modifier = modifier.graphicsLayer {
                        val p = anim.value
                        alpha = p.coerceIn(0f, 1f)
                        translationY = (1f - p) * 12f
                        val s = 0.96f + 0.04f * p
                        scaleX = s
                        scaleY = s
                    }
                )
            }
        }
    }
}

/**
 * Rolling odometer counter for numeric KPI values (GPA, lesson count, rank place, homework count).
 * Falls back cleanly to a plain static [Text] when animations are disabled or in ECO mode.
 */
@Composable
fun AnimatedCounterText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    maxLines: Int = 1,
) {
    val custom = LocalAppCustomization.current
    val metrics = LocalAdaptiveMetrics.current
    val animEnabled = custom.effects.animationsEnabled && metrics.effectiveTier != PerformanceProfile.ECO
    val effectiveStyle = style.copy(fontFeatureSettings = "tnum")

    if (!animEnabled) {
        Text(
            text = text,
            modifier = modifier,
            style = effectiveStyle,
            color = color,
            fontWeight = fontWeight,
            maxLines = maxLines
        )
        return
    }

    AnimatedContent(
        targetState = text,
        modifier = modifier.clipToBounds(),
        transitionSpec = {
            val prevNum = initialState.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.').toDoubleOrNull()
            val nextNum = targetState.filter { it.isDigit() || it == '.' || it == ',' }.replace(',', '.').toDoubleOrNull()
            val goingUp = if (prevNum != null && nextNum != null) nextNum >= prevNum else true
            val enter = slideInVertically(tween(240, easing = EaseOutStrong)) { h ->
                if (goingUp) h / 2 else -h / 2
            } + fadeIn(tween(200, easing = EaseOutStrong))
            val exit = slideOutVertically(tween(180, easing = EaseOutStrong)) { h ->
                if (goingUp) -h / 2 else h / 2
            } + fadeOut(tween(140))
            enter togetherWith exit
        },
        label = "odometer_counter"
    ) { value ->
        Text(
            text = value,
            style = effectiveStyle,
            color = color,
            fontWeight = fontWeight,
            maxLines = maxLines
        )
    }
}

/**
 * Spring entrance wrapper for centered modal dialogs and sheets.
 * Never scales from 0 — starts from 0.93f with slight vertical rise for tactile weight.
 */
@Composable
fun AnimatedModalSurface(
    visible: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val custom = LocalAppCustomization.current
    val metrics = LocalAdaptiveMetrics.current
    val animate = custom.effects.windowAnimationsEnabled &&
        custom.effects.animationsEnabled &&
        metrics.effectiveTier != PerformanceProfile.ECO

    if (!animate) {
        if (visible) Box(modifier = modifier) { content() }
        return
    }

    val progress = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.80f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        } else {
            progress.animateTo(0f, tween(150, easing = EaseOutStrong))
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value
            alpha = p.coerceIn(0f, 1f)
            val s = 0.93f + 0.07f * p
            scaleX = s
            scaleY = s
            translationY = (1f - p) * 24.dp.toPx()
        }
    ) {
        content()
    }
}

/**
 * Lightweight asymmetric spring entrance for cards and controls without sluggish multi-second delays.
 */
@Composable
fun OrganicAppear(
    visible: Boolean,
    index: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val custom = LocalAppCustomization.current
    val metrics = LocalAdaptiveMetrics.current
    if (!custom.effects.animationsEnabled || metrics.effectiveTier == PerformanceProfile.ECO) {
        if (visible) Box(modifier = modifier) { content() }
        return
    }
    val cappedDelay = (index * 22).coerceAtMost(110)
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(durationMillis = 200, delayMillis = cappedDelay, easing = EaseOutStrong)) +
            scaleIn(
                initialScale = 0.955f,
                transformOrigin = TransformOrigin(0.5f, 0.35f),
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) +
            slideInVertically(
                initialOffsetY = { 18 },
                animationSpec = tween(durationMillis = 230, delayMillis = cappedDelay, easing = EaseOutStrong)
            ),
        exit = fadeOut(tween(140, easing = EaseOutStrong)) +
            scaleOut(targetScale = 0.96f, animationSpec = tween(140))
    ) {
        content()
    }
}
