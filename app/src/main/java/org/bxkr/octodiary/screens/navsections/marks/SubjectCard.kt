package org.bxkr.octodiary.screens.navsections.marks

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.bxkr.octodiary.CloverShape
import org.bxkr.octodiary.DataService
import org.bxkr.octodiary.R
import org.bxkr.octodiary.audio.CosmicSound
import org.bxkr.octodiary.components.MarkComp
import org.bxkr.octodiary.components.MarkConfig
import org.bxkr.octodiary.components.settings.CommonPrefs
import org.bxkr.octodiary.get
import org.bxkr.octodiary.mainPrefs
import org.bxkr.octodiary.modalBottomSheetContentLive
import org.bxkr.octodiary.modalBottomSheetStateLive
import org.bxkr.octodiary.models.events.Mark
import org.bxkr.octodiary.models.marklistsubject.Period
import org.bxkr.octodiary.pxToDp
import org.bxkr.octodiary.ui.cosmic.LiquidGlassCard
import org.bxkr.octodiary.ui.cosmic.LiquidGlassIconButton
import org.bxkr.octodiary.ui.cosmic.LiquidGlassPill
import org.bxkr.octodiary.ui.theme.amoled.LocalAmoledGlow
import kotlin.math.roundToInt

enum class DragValue { Start, Center, End }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SubjectCard(
    period: Period,
    subjectId: Long,
    subjectName: String,
    showRating: Boolean,
    markConfig: MarkConfig,
    showHint: Boolean = false,
    showHintOnce: Boolean = false,
) {
    val density = LocalDensity.current
    val draggableAnchors = remember(density) {
        with(density) {
            DraggableAnchors {
                DragValue.Start at 56.dp.toPx()
                DragValue.Center at 0f
                DragValue.End at -56.dp.toPx()
            }
        }
    }
    var blockShowingSheet by remember { mutableStateOf(showHintOnce) }
    val anchoredDraggableState = remember(period, subjectId, showHint) {
        AnchoredDraggableState(
            initialValue = DragValue.Center,
            anchors = draggableAnchors,
            positionalThreshold = { distance -> distance * .5f },
            velocityThreshold = { with(density) { 56.dp.toPx() } },
            animationSpec = tween(if (showHint) 800 else 500),
            confirmValueChange = {
                if ((it == DragValue.Start || it == DragValue.End) && !showHint && !blockShowingSheet) {
                    modalBottomSheetContentLive.value =
                        { MarkCalculator(period, subjectId, subjectName, markConfig) }
                    modalBottomSheetStateLive.postValue(true)
                }
                if (blockShowingSheet) blockShowingSheet = false
                false
            }
        )
    }
    if (showHint) {
        LaunchedEffect(Unit) {
            while (true) {
                delay(800)
                anchoredDraggableState.animateTo(DragValue.End)
                delay(1600)
                anchoredDraggableState.animateTo(DragValue.Center)
            }
        }
    }
    if (showHintOnce) {
        LaunchedEffect(Unit) {
            delay(2000)
            anchoredDraggableState.animateTo(DragValue.End)
            delay(500)
            anchoredDraggableState.animateTo(DragValue.Center)
        }
    }
    val isGlow = subjectId == scrollToSubjectIdLive.value
    var size by remember { mutableStateOf(IntSize(0, 0)) }
    AnimatedContent(targetState = isGlow, label = "glow_anim") { isGlowA ->
        Box {
            Row(
                Modifier
                    .padding(4.dp)
                    .size(size.width.pxToDp(), size.height.pxToDp())
                    .fillMaxWidth()
                    .padding(8.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.Calculate,
                    stringResource(R.string.mark_calculator),
                    Modifier.padding(horizontal = 16.dp),
                    MaterialTheme.colorScheme.outline
                )
                Icon(
                    Icons.Rounded.Calculate,
                    stringResource(R.string.mark_calculator),
                    Modifier.padding(horizontal = 16.dp),
                    MaterialTheme.colorScheme.outline
                )
            }
            LiquidGlassCard(
                modifier = Modifier
                    .padding(vertical = 3.dp, horizontal = 2.dp)
                    .offset {
                        IntOffset(
                            x = anchoredDraggableState
                                .requireOffset()
                                .roundToInt(),
                            y = 0
                        )
                    }
                    .onGloballyPositioned { size = it.size }
                    .anchoredDraggable(anchoredDraggableState, Orientation.Horizontal)
                    .fillMaxWidth()
                    .then(
                        if (isGlowA) {
                            Modifier.border(
                                1.5.dp,
                                Brush.linearGradient(
                                    0f to LocalAmoledGlow.current.primaryGlow,
                                    1f to LocalAmoledGlow.current.tertiaryGlow
                                ),
                                RoundedCornerShape(20.dp)
                            )
                        } else Modifier
                    ),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
            ) {
                CardContent(period, subjectId, subjectName, showRating, markConfig)
            }
        }
    }
}

@Composable
private fun CardContent(
    period: Period,
    subjectId: Long,
    subjectName: String,
    showRating: Boolean,
    markConfig: MarkConfig,
) {
    val glow = LocalAmoledGlow.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                subjectName,
                Modifier
                    .weight(1f)
                    .padding(end = 6.dp),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LiquidGlassPill(
                    selected = true,
                    accentGlow = if (period.dynamic == "UP") glow.waterSurface else glow.tertiaryGlow,
                    sound = CosmicSound.SoftTap,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 3.dp),
                    onClick = {
                        modalBottomSheetContentLive.value =
                            { MarkCalculator(period, subjectId, subjectName, markConfig) }
                        modalBottomSheetStateLive.postValue(true)
                    }
                ) {
                    Icon(
                        imageVector = if (period.dynamic == "UP") Icons.Rounded.ArrowDropUp else Icons.Rounded.ArrowDropDown,
                        contentDescription = period.dynamic,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = period.value,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (period.fixedValue != null) {
                    LiquidGlassPill(
                        selected = true,
                        accentGlow = Color(0xFFFFD070),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                        onClick = null
                    ) {
                        Icon(
                            Icons.Rounded.Done,
                            contentDescription = stringResource(R.string.final_mark),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(period.fixedValue, style = MaterialTheme.typography.labelMedium)
                    }
                }
                if ((LocalContext.current.mainPrefs.get<Boolean>(CommonPrefs.subjectRating.prefKey) != false) && showRating) {
                    DataService.subjectRanking.firstOrNull { it.subjectId == subjectId }?.let { rankItem ->
                        LiquidGlassIconButton(
                            size = 28.dp,
                            accentGlow = glow.secondaryGlow,
                            sound = CosmicSound.CosmicChime,
                            onClick = {
                                modalBottomSheetStateLive.postValue(true)
                                modalBottomSheetContentLive.postValue {
                                    SubjectRatingBottomSheet(subjectId, subjectName)
                                }
                            }
                        ) {
                            Text(
                                text = "#${rankItem.rank.rankPlace}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = glow.secondaryGlow
                            )
                        }
                    }
                }
            }
        }
        LazyRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(period.marks) {
                MarkComp(
                    Mark.fromMarkListSubject(it),
                    subjectId = subjectId,
                    markConfig = markConfig
                )
            }
        }
    }
}

@Composable
fun AverageChip(value: String, dynamic: String, showArrow: Boolean = true, onClick: () -> Unit) {
    FilterChip(
        onClick = onClick,
        label = {
            AnimatedContent(value, label = "average_anim") { newValue ->
                Text(
                    newValue,
                    color = when (dynamic) {
                        "UP" -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onTertiaryContainer
                    }
                )
            }
        },
        selected = true,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = if (dynamic == "UP") {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.tertiaryContainer
            }
        ),
        leadingIcon = {
            if (showArrow) {
                if (dynamic == "UP") {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropUp,
                        contentDescription = dynamic,
                        tint = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDropDown,
                        contentDescription = dynamic,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        },
        modifier = Modifier.padding(start = 16.dp)
    )
}

@Composable
fun FinalChip(fixedValue: String) {
    FilterChip(
        selected = true,
        onClick = {},
        label = {
            AnimatedContent(fixedValue, label = "fixed_anim") { newValue ->
                Text(newValue)
            }
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Done,
                contentDescription = stringResource(id = R.string.final_mark),
                modifier = Modifier.size(FilterChipDefaults.IconSize)
            )
        },
        modifier = Modifier.padding(start = 16.dp)
    )
}
