package org.bxkr.octodiary.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.bxkr.octodiary.LocalAppCustomization
import org.bxkr.octodiary.audio.CosmicSound
import org.bxkr.octodiary.audio.rememberSoundPlayer
import org.bxkr.octodiary.domain.FocusTimerController
import org.bxkr.octodiary.ui.cosmic.LiquidGlassButton
import org.bxkr.octodiary.ui.cosmic.LiquidGlassPill
import org.bxkr.octodiary.ui.cosmic.LiquidGlassPrimaryButton
import org.bxkr.octodiary.ui.cosmic.LumMood
import org.bxkr.octodiary.ui.cosmic.MascotLum
import org.bxkr.octodiary.ui.cosmic.NothingDotMatrixClock

@Composable
fun FocusTimerSheet(
    linkedTitle: String? = null,
) {
    val context = LocalContext.current
    val soundPlayer = rememberSoundPlayer()
    val state by FocusTimerController.state.collectAsState()
    val showMascot = LocalAppCustomization.current.showMascot

    LaunchedEffect(Unit) {
        FocusTimerController.hydrate(context)
        if (!linkedTitle.isNullOrBlank()) {
            FocusTimerController.setLinkedTitle(linkedTitle)
        }
    }

    LaunchedEffect(state.finishedPulse) {
        if (state.finishedPulse > 0) {
            soundPlayer.play(CosmicSound.CosmicChime)
        }
    }

    val activeTitle = linkedTitle?.takeIf { it.isNotBlank() } ?: state.linkedTitle

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "Фокус-таймер",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                if (!activeTitle.isNullOrBlank()) {
                    Text(
                        text = activeTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF888888),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (showMascot) {
                MascotLum(mood = if (state.running) LumMood.FOCUSED else LumMood.IDLE, size = 48.dp)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0C0C0C))
                .border(1.dp, Color(0xFF242424), RoundedCornerShape(16.dp))
                .padding(vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NothingDotMatrixClock(
                timeText = state.formattedTime,
                dotSize = 4.6.dp,
                gap = 2.4.dp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = when {
                    state.remainingSec == 0 -> "Сессия завершена"
                    state.running -> "Идет фокус-сессия (работает в фоне)"
                    else -> "Готов к запуску"
                },
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFA3A3A3)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FocusStatBox(
                modifier = Modifier.weight(1f),
                value = "${state.completedToday}",
                label = "Сессий сегодня"
            )
            FocusStatBox(
                modifier = Modifier.weight(1f),
                value = "${state.focusedMinutesToday} м",
                label = "В фокусе"
            )
            FocusStatBox(
                modifier = Modifier.weight(1f),
                value = "${state.streakDays} дн",
                label = "Серия"
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FocusTimerController.PRESETS_MIN.forEach { m ->
                LiquidGlassPill(
                    selected = state.totalMinutes == m && !state.running,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                    onClick = { FocusTimerController.selectPreset(m) }
                ) {
                    Text("$m мин", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidGlassPrimaryButton(
                text = if (state.running) "Пауза" else "Старт",
                modifier = Modifier.weight(1.3f),
                onClick = { FocusTimerController.toggleStartPause(context, linkedTitle) }
            )
            LiquidGlassButton(
                text = "Сброс",
                modifier = Modifier.weight(1f),
                onClick = { FocusTimerController.reset() }
            )
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun FocusStatBox(
    modifier: Modifier,
    value: String,
    label: String,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0A0A0A))
            .border(1.dp, Color(0xFF1F1F1F), RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF888888),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
