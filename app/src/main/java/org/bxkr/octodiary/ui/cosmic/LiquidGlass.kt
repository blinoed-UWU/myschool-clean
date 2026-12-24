package org.bxkr.octodiary.ui.cosmic

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.bxkr.octodiary.ButtonVisualStyle
import org.bxkr.octodiary.CustomShapePreset
import org.bxkr.octodiary.LocalAppCustomization
import org.bxkr.octodiary.audio.CosmicSound
import org.bxkr.octodiary.audio.rememberSoundPlayer
import org.bxkr.octodiary.resolveCustomShape
import org.bxkr.octodiary.toFontFamily

/**
 * Draws a subtle outer optical refraction rim when `liquidGlassOverflow` > 0.
 * Kept crisp and restrained so it complements the internal frosted glass body instead of
 * looking like a flat glowing outline.
 */
fun Modifier.liquidGlassOverflowRim(
    shape: Shape,
    overflowStrength: Float,
    pressed: Boolean = false,
): Modifier {
    val strength = overflowStrength.coerceIn(0f, 1.5f)
    if (strength <= 0.05f) return this
    return this.drawBehind {
        val expandPx = (2.6f * strength).dp.toPx()
        val alphaBoost = if (pressed) 1.35f else 1.0f

        when (val outline = shape.createOutline(size, layoutDirection, this)) {
            is Outline.Rounded -> {
                val r = outline.roundRect
                val cr = r.topLeftCornerRadius
                drawRoundRect(
                    color = Color.White.copy(alpha = (0.045f * strength * alphaBoost).coerceAtMost(0.12f)),
                    topLeft = Offset(-expandPx, -expandPx),
                    size = Size(size.width + expandPx * 2f, size.height + expandPx * 2f),
                    cornerRadius = CornerRadius(cr.x + expandPx, cr.y + expandPx),
                    style = Stroke(width = (1.6f * strength).dp.toPx())
                )
            }
            else -> {
                val path = Path().apply {
                    when (outline) {
                        is Outline.Rectangle -> addRect(outline.rect)
                        is Outline.Generic -> addPath(outline.path)
                        else -> Unit
                    }
                }
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = (0.05f * strength * alphaBoost).coerceAtMost(0.14f)),
                    style = Stroke(width = expandPx * 1.4f)
                )
            }
        }
    }
}

/**
 * True layered optical frosted glass surface:
 * 1. Translucent smoked body (`#0D0F14` semi-transparent) letting ambient backdrop tint through.
 * 2. Vertical refractive frost gradient (bright top lens catch -> calm core -> soft bottom bounce).
 * 3. Gyro-reactive diagonal internal specular sheen.
 * 4. Multi-stop directional bevel border (strong top-left light catch, subtle side, crisp bottom-right bounce).
 * 5. Crisp 1dp top inner lens highlight line.
 */
@Composable
private fun Modifier.opticalGlassSurface(
    shape: Shape,
    overflowStrength: Float,
    pressed: Boolean = false,
    selected: Boolean = false,
    cardDensity: Boolean = false,
): Modifier {
    val gyro = LocalGyroTilt.current
    val custom = LocalAppCustomization.current
    val gyroShift = if (custom.effects.gyroscopeEnabled) gyro.x * 0.24f else 0f
    val gyroShiftY = if (custom.effects.gyroscopeEnabled) gyro.y * 0.18f else 0f
    val pressBoost = if (pressed) 1.32f else 1.0f

    val baseFill = when {
        selected -> Color(0xEAF5F7FA)
        cardDensity -> Color(0xBD0D0F14)
        else -> Color(0xAA101319)
    }

    val verticalGradient = if (selected) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = 0.96f),
                0.38f to Color(0xFFECEFF4).copy(alpha = 0.92f),
                1.0f to Color(0xFFD5DBE4).copy(alpha = 0.88f)
            )
        )
    } else {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = ((if (cardDensity) 0.14f else 0.22f) * pressBoost).coerceAtMost(0.36f)),
                0.32f to Color.White.copy(alpha = ((if (cardDensity) 0.055f else 0.09f) * pressBoost).coerceAtMost(0.18f)),
                0.72f to Color.White.copy(alpha = if (cardDensity) 0.02f else 0.035f),
                1.0f to Color.White.copy(alpha = ((if (cardDensity) 0.075f else 0.12f) * pressBoost).coerceAtMost(0.22f))
            )
        )
    }

    val bevelBrush = if (selected) {
        Brush.linearGradient(
            colors = listOf(
                Color.White,
                Color.White.copy(alpha = 0.65f),
                Color(0xFFB8C0CC).copy(alpha = 0.72f)
            ),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    } else {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = (0.58f * pressBoost).coerceAtMost(0.86f)),
                0.35f to Color.White.copy(alpha = (0.18f * pressBoost).coerceAtMost(0.35f)),
                0.68f to Color.White.copy(alpha = 0.09f),
                1.0f to Color.White.copy(alpha = (0.34f * pressBoost).coerceAtMost(0.58f))
            ),
            start = Offset.Zero,
            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
    }

    return this
        .liquidGlassOverflowRim(shape = shape, overflowStrength = overflowStrength * 0.65f, pressed = pressed)
        .clip(shape)
        .background(baseFill)
        .background(verticalGradient)
        .drawWithContent {
            val w = size.width
            val h = size.height
            if (w > 4f && h > 4f) {
                // Internal diagonal specular refraction sheen shifting with device tilt
                val sheenStartX = w * (0.08f + gyroShift)
                val sheenStartY = h * (-0.15f + gyroShiftY)
                drawRect(
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.36f to Color.White.copy(alpha = if (selected) 0.25f else (if (cardDensity) 0.055f else 0.11f) * pressBoost),
                            0.50f to Color.White.copy(alpha = if (selected) 0.42f else (if (cardDensity) 0.09f else 0.18f) * pressBoost),
                            0.64f to Color.White.copy(alpha = if (selected) 0.10f else 0.025f),
                            1.0f to Color.Transparent
                        ),
                        start = Offset(sheenStartX, sheenStartY),
                        end = Offset(sheenStartX + w * 0.72f, sheenStartY + h * 1.15f)
                    )
                )
            }
            drawContent()
            if (w > 12f && h > 8f) {
                // Top inner glass catch edge
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (selected) 0.85f else (if (cardDensity) 0.24f else 0.42f)),
                            Color.Transparent
                        )
                    ),
                    start = Offset(w * 0.12f, 1.1.dp.toPx()),
                    end = Offset(w * 0.88f, 1.1.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
                // Soft inner bottom refraction line
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (selected) 0.35f else 0.11f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(w * 0.18f, h - 1.dp.toPx()),
                    end = Offset(w * 0.82f, h - 1.dp.toPx()),
                    strokeWidth = 0.8.dp.toPx()
                )
            }
        }
        .border(width = if (pressed) 1.25.dp else 1.dp, brush = bevelBrush, shape = shape)
}

@Composable
private fun resolveButtonShape(defaultShape: Shape): Shape {
    val custom = LocalAppCustomization.current
    return when (custom.buttons.style) {
        ButtonVisualStyle.CUSTOM -> resolveCustomShape(
            preset = CustomShapePreset.ROUNDED_RECT,
            cornerDp = custom.buttons.cornerRadiusDp,
            drawnPolygon = custom.drawnPolygon
        )
        else -> defaultShape
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    @Suppress("UNUSED_PARAMETER") accentGlow: Color? = null,
    sound: CosmicSound = CosmicSound.SoftTap,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val custom = LocalAppCustomization.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bw_card_scale"
    )
    val feedback = rememberSoundPlayer()
    val effectiveShape = resolveButtonShape(shape)
    val isNothing = custom.buttons.style == ButtonVisualStyle.NOTHING_DOTS || !custom.effects.liquidGlassEnabled
    val animEnabled = custom.effects.animationsEnabled

    val clickableMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null
        ) {
            feedback.play(sound)
            onClick()
        }
    } else Modifier

    val surfaceMod = if (isNothing) {
        Modifier
            .clip(effectiveShape)
            .background(Color.Black)
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = if (pressed && onClick != null) 0.56f else 0.28f),
                shape = effectiveShape
            )
    } else {
        Modifier.opticalGlassSurface(
            shape = effectiveShape,
            overflowStrength = custom.buttons.liquidGlassOverflow * 0.55f,
            pressed = pressed && onClick != null,
            selected = false,
            cardDensity = true
        )
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                val s = if (animEnabled) scale else 1f
                scaleX = s
                scaleY = s
            }
            .then(surfaceMod)
            .then(clickableMod)
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    @Suppress("UNUSED_PARAMETER") accentGlow: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val custom = LocalAppCustomization.current
    val effectiveShape = resolveButtonShape(shape)
    val isNothing = custom.buttons.style == ButtonVisualStyle.NOTHING_DOTS || !custom.effects.liquidGlassEnabled
    val surfaceMod = if (isNothing) {
        Modifier
            .clip(effectiveShape)
            .background(Color(0xF5050505))
            .border(1.dp, Color.White.copy(alpha = 0.26f), effectiveShape)
    } else {
        Modifier.opticalGlassSurface(
            shape = effectiveShape,
            overflowStrength = custom.buttons.liquidGlassOverflow * 0.5f,
            pressed = false,
            selected = false,
            cardDensity = true
        )
    }
    Box(modifier = modifier.then(surfaceMod)) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            content()
        }
    }
}

@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    @Suppress("UNUSED_PARAMETER") accentGlow: Color? = null,
    sound: CosmicSound = CosmicSound.WaterDrop,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val custom = LocalAppCustomization.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val baseScale = custom.buttons.scale.coerceIn(0.75f, 1.35f)
    val scale by animateFloatAsState(
        targetValue = (if (pressed && onClick != null) 0.94f else 1f) * baseScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bw_pill_scale"
    )
    val feedback = rememberSoundPlayer()
    val shape = resolveButtonShape(CircleShape)
    val isNothing = custom.buttons.style == ButtonVisualStyle.NOTHING_DOTS || !custom.effects.liquidGlassEnabled

    val clickMod = if (onClick != null) {
        Modifier.clickable(interactionSource = interactionSource, indication = null) {
            feedback.play(sound)
            onClick()
        }
    } else Modifier

    val surfaceMod = if (isNothing) {
        Modifier
            .clip(shape)
            .background(if (selected) Color.White else Color.Black)
            .border(
                width = 1.dp,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.28f),
                shape = shape
            )
    } else {
        Modifier.opticalGlassSurface(
            shape = shape,
            overflowStrength = custom.buttons.liquidGlassOverflow * (if (selected) 0.85f else 0.6f),
            pressed = pressed && onClick != null,
            selected = selected,
            cardDensity = false
        )
    }

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(surfaceMod)
            .then(clickMod)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        content = {
            CompositionLocalProvider(
                LocalContentColor provides if (selected) Color.Black else Color.White.copy(alpha = 0.94f)
            ) {
                content()
            }
        }
    )
}

@Composable
fun LiquidGlassPrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val custom = LocalAppCustomization.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val baseScale = custom.buttons.scale.coerceIn(0.75f, 1.35f)
    val scale by animateFloatAsState(
        targetValue = (if (pressed && enabled) 0.95f else 1f) * baseScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bw_primary_btn"
    )
    val feedback = rememberSoundPlayer()
    val shape = resolveButtonShape(RoundedCornerShape(custom.buttons.cornerRadiusDp.coerceIn(4f, 32f).dp))
    val isNothing = custom.buttons.style == ButtonVisualStyle.NOTHING_DOTS || !custom.effects.liquidGlassEnabled

    val surfaceMod = if (isNothing) {
        Modifier
            .clip(shape)
            .background(if (pressed) Color(0xFFE2E2E2) else Color.White)
    } else {
        Modifier.opticalGlassSurface(
            shape = shape,
            overflowStrength = custom.buttons.liquidGlassOverflow,
            pressed = pressed && enabled,
            selected = true,
            cardDensity = false
        )
    }

    Row(
        modifier = modifier
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.45f
            }
            .then(surfaceMod)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null
            ) {
                feedback.play(CosmicSound.SoftTap)
                onClick()
            }
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            CompositionLocalProvider(LocalContentColor provides Color.Black) {
                leadingIcon()
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = custom.fontPreset.toFontFamily()),
            fontWeight = FontWeight.SemiBold,
            color = Color.Black,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LiquidGlassButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @Suppress("UNUSED_PARAMETER") accentGlow: Color? = null,
    sound: CosmicSound = CosmicSound.SoftTap,
    onClick: () -> Unit,
) {
    val custom = LocalAppCustomization.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val baseScale = custom.buttons.scale.coerceIn(0.75f, 1.35f)
    val scale by animateFloatAsState(
        targetValue = (if (pressed && enabled) 0.95f else 1f) * baseScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bw_secondary_btn"
    )
    val feedback = rememberSoundPlayer()
    val shape = resolveButtonShape(RoundedCornerShape(custom.buttons.cornerRadiusDp.coerceIn(4f, 32f).dp))
    val isNothing = custom.buttons.style == ButtonVisualStyle.NOTHING_DOTS || !custom.effects.liquidGlassEnabled

    val surfaceMod = if (isNothing) {
        Modifier
            .clip(shape)
            .background(Color.Black)
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = if (pressed) 0.85f else 0.30f),
                shape = shape
            )
    } else {
        Modifier.opticalGlassSurface(
            shape = shape,
            overflowStrength = custom.buttons.liquidGlassOverflow,
            pressed = pressed && enabled,
            selected = false,
            cardDensity = false
        )
    }

    Box(
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.45f
            }
            .then(surfaceMod)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null
            ) {
                feedback.play(sound)
                onClick()
            }
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = custom.fontPreset.toFontFamily()),
            fontWeight = FontWeight.Medium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LiquidGlassIconButton(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    @Suppress("UNUSED_PARAMETER") accentGlow: Color? = null,
    sound: CosmicSound = CosmicSound.SoftTap,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val custom = LocalAppCustomization.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val baseScale = custom.buttons.scale.coerceIn(0.75f, 1.35f)
    val scale by animateFloatAsState(
        targetValue = (if (pressed) 0.90f else 1f) * baseScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bw_icon_btn"
    )
    val feedback = rememberSoundPlayer()
    val isNothing = custom.buttons.style == ButtonVisualStyle.NOTHING_DOTS || !custom.effects.liquidGlassEnabled

    val surfaceMod = if (isNothing) {
        Modifier
            .clip(CircleShape)
            .background(Color.Black)
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = if (pressed) 0.85f else 0.30f),
                shape = CircleShape
            )
    } else {
        Modifier.opticalGlassSurface(
            shape = CircleShape,
            overflowStrength = custom.buttons.liquidGlassOverflow,
            pressed = pressed,
            selected = false,
            cardDensity = false
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(surfaceMod)
            .clickable(interactionSource = interactionSource, indication = null) {
                feedback.play(sound)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            icon()
        }
    }
}

@Composable
fun LiquidGlassDivider(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") accentGlow: Color? = null,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(0.75.dp)
            .background(Color.White.copy(alpha = 0.14f))
    )
}
