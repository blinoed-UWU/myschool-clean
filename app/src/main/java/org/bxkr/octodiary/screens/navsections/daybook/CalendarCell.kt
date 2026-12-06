package org.bxkr.octodiary.screens.navsections.daybook

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.bxkr.octodiary.ui.theme.amoled.LocalAmoledGlow
import java.util.Calendar

@Composable
fun CalendarCell(
    date: Calendar,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    val configuration = LocalConfiguration.current
    val glow = LocalAmoledGlow.current
    val number = date.get(Calendar.DAY_OF_MONTH).toString()
    val shortName =
        date.getDisplayName(
            Calendar.DAY_OF_WEEK, Calendar.SHORT, configuration.locales[0]
        ) ?: ""
    Column(modifier.padding(vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(26.dp)
                .background(
                    if (selected) glow.waterSurface.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.85f),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
        Text(
            text = shortName,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) glow.waterSurface else Color.White.copy(alpha = 0.62f)
        )
    }
}