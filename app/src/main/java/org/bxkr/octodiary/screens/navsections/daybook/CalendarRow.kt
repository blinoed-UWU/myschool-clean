package org.bxkr.octodiary.screens.navsections.daybook

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import org.bxkr.octodiary.audio.CosmicSound
import org.bxkr.octodiary.audio.rememberSoundPlayer
import org.bxkr.octodiary.components.settings.CommonPrefs
import org.bxkr.octodiary.formatToDay
import org.bxkr.octodiary.get
import org.bxkr.octodiary.mainPrefs
import org.bxkr.octodiary.ui.theme.amoled.LocalAmoledGlow
import java.util.Calendar
import java.util.Date
import kotlin.math.roundToInt

@Composable
fun CalendarRow(
    date: Calendar,
    daySelected: State<Date>,
    onDaySelect: (Date) -> Unit,
    modifier: Modifier = Modifier,
) {
    val weekStartsAlwaysMonday =
        LocalContext.current.mainPrefs.get(CommonPrefs.weekStartsAlwaysMonday.prefKey) ?: false
    val glow = LocalAmoledGlow.current
    val soundPlayer = rememberSoundPlayer()

    val weekdays = remember(date.firstDayOfWeek, weekStartsAlwaysMonday) {
        val first = if (weekStartsAlwaysMonday) Calendar.MONDAY else date.firstDayOfWeek
        (0..6).map { offset -> ((first + offset - 1) % 7) + 1 }
    }
    var selectedPositionX by remember { mutableFloatStateOf(0f) }
    val selectedPosition by animateFloatAsState(
        targetValue = selectedPositionX,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "calendar_pos"
    )
    var cellSize by remember { mutableStateOf<IntSize?>(null) }

    Box(modifier.padding(horizontal = 6.dp)) {
        val density = LocalDensity.current
        val indicatorShape = RoundedCornerShape(16.dp)
        Box(
            Modifier
                .offset { IntOffset(selectedPosition.roundToInt(), 0) }
                .size(with(density) { (cellSize ?: IntSize(0, 0)).toSize().toDpSize() })
                .clip(indicatorShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            glow.waterSurface.copy(alpha = 0.28f),
                            glow.primaryGlow.copy(alpha = 0.12f)
                        )
                    )
                )
                .border(
                    1.dp,
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.65f),
                            glow.waterSurface.copy(alpha = 0.45f)
                        )
                    ),
                    indicatorShape,
                )
        )
        Row {
            weekdays.forEach { weekday ->
                val cellDate = (date.clone() as Calendar).apply {
                    if (weekStartsAlwaysMonday) firstDayOfWeek = Calendar.MONDAY
                    set(Calendar.DAY_OF_WEEK, weekday)
                }
                val isSelected = daySelected.value.formatToDay() == cellDate.time.formatToDay()
                CalendarCell(
                    date = cellDate,
                    selected = isSelected,
                    modifier = Modifier
                        .clip(indicatorShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            soundPlayer.play(CosmicSound.WaterDrop)
                            onDaySelect(cellDate.time)
                        }
                        .weight(1f)
                        .onPlaced { coordinates ->
                            cellSize = coordinates.size
                            if (isSelected) {
                                selectedPositionX = coordinates.positionInParent().x
                            }
                        }
                )
            }
        }
    }
}
