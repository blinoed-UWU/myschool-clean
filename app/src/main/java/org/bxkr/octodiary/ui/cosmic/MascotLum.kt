package org.bxkr.octodiary.ui.cosmic

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.bxkr.octodiary.audio.CosmicSound
import org.bxkr.octodiary.audio.rememberSoundPlayer

enum class LumMood {
    IDLE,
    PROUD,
    SLEEPING,
    FOCUSED,
    DIZZY,
    LOCKED,
}

private val ANGEL_STATIC_QUIPS = listOf(
    "Ангел: весы настроены, день под контролем",
    "Ангел: каждая пятёрка перевешивает чашу",
    "Ангел: кэш сохранён, интернет необязателен",
    "Ангел: до перемены ближе, чем кажется",
    "Ангел: включи прогулку в настройках — побегаю!",
    "Ангел: фокус-таймер ждёт тебя",
)

fun pickLumMoodForContext(
    avgMark: Double?,
    isWeekendOrHoliday: Boolean,
    isChaos: Boolean,
): LumMood = when {
    isChaos -> LumMood.DIZZY
    isWeekendOrHoliday -> LumMood.SLEEPING
    avgMark != null && avgMark >= 4.5 -> LumMood.PROUD
    else -> LumMood.IDLE
}

private fun LumMood.toAngelMood(): AngelMood = when (this) {
    LumMood.IDLE -> AngelMood.IDLE
    LumMood.PROUD -> AngelMood.HAPPY
    LumMood.SLEEPING -> AngelMood.IDLE
    LumMood.FOCUSED -> AngelMood.STUDY
    LumMood.DIZZY -> AngelMood.DIZZY
    LumMood.LOCKED -> AngelMood.STUDY
}

/**
 * Compatibility wrapper rendering the real drawn **Ангел справедливости** chibi illustration
 * across Login, PIN dialog, Focus sheet, and tablet nav rail.
 */
@Composable
fun MascotLum(
    mood: LumMood,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    @Suppress("UNUSED_PARAMETER") lookTarget: Offset = Offset.Zero,
    onEasterEgg: ((String) -> Unit)? = null,
) {
    val soundPlayer = rememberSoundPlayer()
    var tapCount by remember { mutableIntStateOf(0) }

    val clickMod = if (onEasterEgg != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
        ) {
            tapCount++
            soundPlayer.play(CosmicSound.StarChime)
            onEasterEgg(ANGEL_STATIC_QUIPS[tapCount % ANGEL_STATIC_QUIPS.size])
        }
    } else Modifier

    JusticeAngelSprite(
        mood = mood.toAngelMood(),
        size = size,
        modifier = modifier.then(clickMod)
    )
}
