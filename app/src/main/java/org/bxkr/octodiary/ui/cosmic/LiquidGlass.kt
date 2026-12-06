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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.bxkr.octodiary.audio.CosmicSound
import org.bxkr.octodiary.audio.rememberSoundPlayer
import org.bxkr.octodiary.ui.theme.amoled.LocalAmoledGlow

/**
 * Refined Apple Liquid Glass card on AMOLED obsidian:
 * Uses [drawWithCache] to pre-compute surface sheen and specular border without per-frame allocations.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    accentGlow: Color? = null,
    sound: CosmicSound = CosmicSound.SoftTap,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glow = LocalAmoledGlow.current
    val resolvedAccent = accentGlow ?: glow.primaryGlow
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.976f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_card_scale"
    )
    val feedback = rememberSoundPlayer()

    val borderBrush = remember(resolvedAccent, pressed) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (pressed) 0.38f else 0.24f),
                resolvedAccent.copy(alpha = if (pressed) 0.20f else 0.10f),
                Color.White.copy(alpha = 0.06f)
            )
        )
    }

    val clickableMod = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null
        ) {
            feedback.play(sound)
            onClick()
        }
    } else Modifier

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .drawWithCache {
                val bgBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xEE11151E),
                        Color(0xF707090E)
                    ),
                    startY = 0f,
                    endY = size.height.coerceAtLeast(1f)
                )
                val sheenBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.08f),
                        resolvedAccent.copy(alpha = 0.03f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = (size.height * 0.34f).coerceAtLeast(1f)
                )
                onDrawBehind {
                    drawRect(brush = bgBrush)
                    drawRoundRect(
                        brush = sheenBrush,
                        cornerRadius = CornerRadius(40f, 40f)
                    )
                }
            }
            .border(width = 0.85.dp, brush = borderBrush, shape = shape)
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
    shape: Shape = RoundedCornerShape(22.dp),
    accentGlow: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val glow = LocalAmoledGlow.current
    val resolvedAccent = accentGlow ?: glow.primaryGlow
    val specularBorder = remember(resolvedAccent) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.26f),
                resolvedAccent.copy(alpha = 0.12f),
                Color.White.copy(alpha = 0.06f)
            )
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .drawWithCache {
                val bg = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xF010151F),
                        Color(0xFA06080D)
                    ),
                    startY = 0f,
                    endY = size.height.coerceAtLeast(1f)
                )
                val topRim = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.09f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = (size.height * 0.30f).coerceAtLeast(1f)
                )
                onDrawBehind {
                    drawRect(brush = bg)
                    drawRect(brush = topRim)
                }
            }
            .border(0.85.dp, specularBorder, shape)
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            content()
        }
    }
}

@Composable
fun LiquidGlassPill(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    accentGlow: Color? = null,
    sound: CosmicSound = CosmicSound.WaterDrop,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val glow = LocalAmoledGlow.current
    val resolvedAccent = accentGlow ?: glow.primaryGlow
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pill_scale"
    )
    val feedback = rememberSoundPlayer()
    val shape = CircleShape

    val borderBrush = remember(selected, resolvedAccent) {
        Brush.verticalGradient(
            colors = if (selected) {
                listOf(
                    Color.White.copy(alpha = 0.55f),
                    resolvedAccent.copy(alpha = 0.45f)
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.18f),
                    Color.White.copy(alpha = 0.06f)
                )
            }
        )
    }

    val bgBrush = remember(selected, resolvedAccent) {
        Brush.verticalGradient(
            colors = if (selected) {
                listOf(
                    resolvedAccent.copy(alpha = 0.24f),
                    resolvedAccent.copy(alpha = 0.10f)
                )
            } else {
                listOf(
                    Color(0xE0111622),
                    Color(0xEC080B12)
                )
            }
        )
    }

    val clickMod = if (onClick != null) {
        Modifier.clickable(interactionSource = interactionSource, indication = null) {
            feedback.play(sound)
            onClick()
        }
    } else Modifier

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bgBrush)
            .border(0.85.dp, borderBrush, shape)
            .then(clickMod)
            .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        content = {
            CompositionLocalProvider(
                LocalContentColor provides if (selected) Color.White else Color.White.copy(alpha = 0.78f)
            ) {
                content()
            }
        }
    )
}

/**
 * High-contrast Apple-style primary CTA pill on AMOLED black (luminous silver-white glass with crisp dark ink).
 */
@Composable
fun LiquidGlassPrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "primary_btn_scale"
    )
    val feedback = rememberSoundPlayer()
    val shape = RoundedCornerShape(16.dp)
    val surfaceBrush = remember(pressed) {
        Brush.verticalGradient(
            colors = if (pressed) {
                listOf(Color(0xFFE6ECF4), Color(0xFFD2DCE8))
            } else {
                listOf(Color(0xFFFDFEFF), Color(0xFFE6EDF5))
            }
        )
    }

    Row(
        modifier = modifier
            .height(52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.45f
            }
            .clip(shape)
            .background(surfaceBrush)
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
            CompositionLocalProvider(LocalContentColor provides Color(0xFF0A0D12)) {
                leadingIcon()
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF0A0D12),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Translucent obsidian glass secondary CTA button.
 */
@Composable
fun LiquidGlassButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentGlow: Color? = null,
    sound: CosmicSound = CosmicSound.SoftTap,
    onClick: () -> Unit,
) {
    val glow = LocalAmoledGlow.current
    val resolvedAccent = accentGlow ?: glow.primaryGlow
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_btn_scale"
    )
    val feedback = rememberSoundPlayer()
    val shape = RoundedCornerShape(16.dp)
    val bgBrush = remember(resolvedAccent, pressed) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xE8161C28),
                Color(0xF50B0E16)
            )
        )
    }
    val borderBrush = remember(resolvedAccent, pressed) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (pressed) 0.40f else 0.24f),
                resolvedAccent.copy(alpha = 0.14f)
            )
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
            .clip(shape)
            .background(bgBrush)
            .border(width = 0.85.dp, brush = borderBrush, shape = shape)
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
            style = MaterialTheme.typography.labelLarge,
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
    accentGlow: Color? = null,
    sound: CosmicSound = CosmicSound.SoftTap,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val glow = LocalAmoledGlow.current
    val resolvedAccent = accentGlow ?: glow.primaryGlow
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_icon_btn"
    )
    val feedback = rememberSoundPlayer()
    val bgBrush = remember {
        Brush.verticalGradient(
            colors = listOf(Color(0xE0161C28), Color(0xF0090C12))
        )
    }
    val borderBrush = remember(resolvedAccent, pressed) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (pressed) 0.42f else 0.26f),
                resolvedAccent.copy(alpha = 0.14f)
            )
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(bgBrush)
            .border(0.85.dp, borderBrush, CircleShape)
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
    accentGlow: Color? = null,
) {
    val glow = LocalAmoledGlow.current
    val accent = accentGlow ?: glow.primaryGlow
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(0.75.dp)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.18f),
                        accent.copy(alpha = 0.28f),
                        Color.White.copy(alpha = 0.18f),
                        Color.Transparent
                    )
                )
            )
    )
}
