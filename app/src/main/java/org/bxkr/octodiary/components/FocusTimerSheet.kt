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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.bxkr.octodiary.LocalAppCustomization
import org.bxkr.octodiary.audio.CosmicSound
import org.bxkr.octodiary.audio.rememberSoundPlayer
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
    val soundPlayer = rememberSoundPlayer()
    val presetsMin = remember { listOf(15, 25, 45) }
    var totalMinutes by remember { mutableIntStateOf(25) }
    var remainingSec by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running && remainingSec > 0) {
            delay(1000L)
            remainingSec--
            if (remainingSec == 0) {
                running = false
                soundPlayer.play(CosmicSound.CosmicChime)
            }
        }
    }

    val mm = (remainingSec / 60).toString().padStart(2, '0')
    val ss = (remainingSec % 60).toString().padStart(2, '0')
    val showMascot = LocalAppCustomization.current.showMascot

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
                if (!linkedTitle.isNullOrBlank()) {
                    Text(
                        text = linkedTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF888888),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (showMascot) {
                MascotLum(mood = if (running) LumMood.FOCUSED else LumMood.IDLE, size = 48.dp)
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
                timeText = "$mm:$ss",
                dotSize = 4.6.dp,
                gap = 2.4.dp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (remainingSec == 0) "Сессия завершена" else if (running) "Идёт фокус-сессия" else "Готов к запуску",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFFA3A3A3)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            presetsMin.forEach { m ->
                LiquidGlassPill(
                    selected = totalMinutes == m && !running,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                    onClick = {
                        running = false
                        totalMinutes = m
                        remainingSec = m * 60
                    }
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
                text = if (running) "Пауза" else "Старт",
                modifier = Modifier.weight(1.3f),
                onClick = {
                    if (remainingSec == 0) remainingSec = totalMinutes * 60
                    running = !running
                }
            )
            LiquidGlassButton(
                text = "Сброс",
                modifier = Modifier.weight(1f),
                onClick = {
                    running = false
                    remainingSec = totalMinutes * 60
                }
            )
        }
        Spacer(Modifier.height(10.dp))
    }
}
