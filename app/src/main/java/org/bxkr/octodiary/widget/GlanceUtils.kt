package org.bxkr.octodiary.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.glance.GlanceModifier
import androidx.glance.text.FontStyle
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextDefaults
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

private val WIDGET_TEXT_COLOR = ColorProvider(Color.White)

@Composable
fun ThemedText(
    text: String,
    modifier: GlanceModifier = GlanceModifier,
    style: TextStyle = TextDefaults.defaultTextStyle,
    maxLines: Int = Int.MAX_VALUE,
    fontStyle: FontStyle = FontStyle.Normal
) {
    Text(text, modifier, style.copy(WIDGET_TEXT_COLOR, fontStyle = fontStyle), maxLines)
}

fun androidx.compose.ui.text.TextStyle.toGlanceStyle(): TextStyle = TextStyle(
    fontSize = fontSize,
    fontWeight = fontWeight?.run {
        when (weight) {
            500 -> FontWeight.Medium
            700 -> FontWeight.Bold
            else -> FontWeight.Normal
        }
    },
)