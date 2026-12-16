package org.bxkr.octodiary.screens.navsections.marks

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.bxkr.octodiary.R
import org.bxkr.octodiary.components.MarkComp
import org.bxkr.octodiary.components.MarkConfig
import org.bxkr.octodiary.get
import org.bxkr.octodiary.mainPrefs
import org.bxkr.octodiary.models.events.Mark.MarkCompanion.fromMarkListSubject
import org.bxkr.octodiary.models.marklistsubject.Mark
import org.bxkr.octodiary.models.marklistsubject.Period
import org.bxkr.octodiary.save
import org.bxkr.octodiary.simpleMark
import org.bxkr.octodiary.times
import org.bxkr.octodiary.ui.cosmic.DraggableLiquidGlassBar
import org.bxkr.octodiary.ui.cosmic.LiquidGlassPill
import kotlin.math.round
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MarkCalculator(
    period: Period,
    subjectId: Long,
    subjectName: String,
    markConfig: MarkConfig,
) {
    var textValue by remember { mutableStateOf("") }
    var marks by remember(period) { mutableStateOf(period.marks) }
    var marksAll by remember(period) { mutableStateOf(period.marks) }
    var targetAvg by remember { mutableDoubleStateOf(4.5) }
    var plannedWeight by remember { mutableIntStateOf(1) }
    val mainPrefs = LocalContext.current.mainPrefs
    LaunchedEffect(Unit) { mainPrefs.save("show_calc_hint" to false) }
    var choice by remember { mutableStateOf(mainPrefs.get<String>("calculator_mode") ?: "buttons") }
    Box(Modifier.fillMaxWidth()) {
        Helper(choice, Modifier.align(Alignment.TopEnd))
        Column(Modifier.padding(16.dp)) {
            Text(
                stringResource(R.string.mark_calculator),
                style = MaterialTheme.typography.titleMedium
            )
            Text("$subjectName, ${period.title.lowercase()}")
            val avg = calculateMarkAverage(marks)
            AnimatedVisibility(marks.isValid() && marks.isNotEmpty() && avg != null) {
                val safeAvg = avg ?: 0.0
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        AverageChip(safeAvg.toString(), period.dynamic) {}
                        FinalChip(safeAvg.roundToInt().toString())
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(4.5, 4.0, 3.5).forEach { goal ->
                            LiquidGlassPill(
                                selected = targetAvg == goal,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                onClick = { targetAvg = goal }
                            ) {
                                Text("Цель $goal", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        listOf(1, 2, 3).forEach { w ->
                            LiquidGlassPill(
                                selected = plannedWeight == w,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                onClick = { plannedWeight = w }
                            ) {
                                Text("×$w", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    val addedGrade = if (targetAvg >= 4.0) 5 else 4
                    val needed = computeMarksNeededWithWeight(marks, targetAvg, addedGrade, plannedWeight)
                    val targetHint = when {
                        safeAvg >= targetAvg -> "Цель $targetAvg достигнута"
                        needed != null -> "До $targetAvg: нужно ещё $needed×«$addedGrade» (вес ×$plannedWeight)"
                        else -> null
                    }
                    if (!targetHint.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = targetHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }
            }
            AnimatedVisibility(!marks.isValid()) {
                Text(
                    stringResource(R.string.remove_non_numeric_marks),
                    color = MaterialTheme.colorScheme.error
                )
            }
            FlowRow {
                marksAll.forEach { mark ->
                    AnimatedVisibility(mark.id in marks.map { it.id }) {
                        MarkComp(
                            fromMarkListSubject(mark),
                            subjectId = subjectId,
                            markConfig = markConfig
                        ) { _, _ ->
                            marks = marks.filter { it.id != mark.id }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            val modeLabels = listOf(stringResource(R.string.buttons), stringResource(R.string.keyboard))
            DraggableLiquidGlassBar(
                itemCount = modeLabels.size,
                selectedIndex = if (choice == "keyboard") 1 else 0,
                onSelect = { idx ->
                    choice = if (idx == 1) "keyboard" else "buttons"
                    mainPrefs.save("calculator_mode" to choice)
                },
                modifier = Modifier.fillMaxWidth(),
                barHeight = 40.dp,
                cornerRadius = 20.dp
            ) { idx, isSelected, lensProximity ->
                Text(
                    text = modeLabels[idx],
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = Color.White.copy(alpha = 0.58f + 0.42f * lensProximity),
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(8.dp))
            AnimatedContent(choice, label = "mode_anim") { mode ->
                when (mode) {
                    "buttons" -> {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            listOf(5, 4, 3, 2).forEach {
                                MarkComp(
                                    fromMarkListSubject(simpleMark(it)),
                                    subjectId = subjectId,
                                    markConfig = markConfig,
                                    showPlus = true
                                ) { _, _ ->
                                    val newMark = listOf(simpleMark(it))
                                    marks += newMark
                                    marksAll += newMark
                                }
                            }
                        }
                    }

                    "keyboard" -> OutlinedTextField(
                        textValue,
                        { textValue = it },
                        Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(stringResource(R.string.add_mark)) },
                        trailingIcon = {
                            IconButton({
                                val newMarks = parseMarksInput(textValue)
                                marks += newMarks
                                marksAll += newMarks
                                textValue = ""
                            }) {
                                Icon(
                                    Icons.Rounded.ArrowUpward,
                                    stringResource(R.string.add)
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Helper(choice: String, modifier: Modifier = Modifier) {
    val tooltipState = rememberTooltipState(isPersistent = true)
    val coroutineScope = rememberCoroutineScope()
    Box(modifier.padding(8.dp)) {
        TooltipBox(
            TooltipDefaults.rememberPlainTooltipPositionProvider(),
            {
                PlainTooltip {
                    Text(
                        stringResource(if (choice == "keyboard") R.string.add_mark_help_keyboard else R.string.add_mark_help_buttons)
                    )
                }
            },
            tooltipState
        ) {
            IconButton({
                coroutineScope.launch { tooltipState.show() }
            }) {
                Icon(
                    Icons.AutoMirrored.Rounded.HelpOutline,
                    stringResource(R.string.help),
                    tint = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

internal fun List<Mark>.isValid(): Boolean = all { it.value.toIntOrNull() != null }

internal fun calculateMarkAverage(marks: List<Mark>): Double? {
    if (!marks.isValid() || marks.isEmpty()) return null
    val weighted = marks.flatMap { listOf(it.value.toInt()) * it.weight.coerceIn(1, 100) }
    if (weighted.isEmpty()) return null
    val avg = weighted.sum().toDouble() / weighted.size
    if (avg.isNaN() || avg.isInfinite()) return null
    return round(avg * 100.0) / 100.0
}

/**
 * Computes the minimum number of weight-1 [addedMarkValue] marks required
 * for the rounded average of [marks] to reach at least [targetAvg].
 */
internal fun computeMarksNeededForTarget(
    marks: List<Mark>,
    targetAvg: Double,
    addedMarkValue: Int,
    maxAdditional: Int = 30,
): Int? = computeMarksNeededWithWeight(marks, targetAvg, addedMarkValue, weight = 1, maxAdditional = maxAdditional)

internal fun computeMarksNeededWithWeight(
    marks: List<Mark>,
    targetAvg: Double,
    addedMarkValue: Int,
    weight: Int = 1,
    maxAdditional: Int = 30,
): Int? {
    val currentAvg = calculateMarkAverage(marks) ?: return null
    if (currentAvg >= targetAvg) return 0
    if (addedMarkValue.toDouble() <= targetAvg) return null
    val wAdd = weight.coerceIn(1, 10)
    var totalWeightedSum = 0.0
    var totalWeight = 0
    marks.forEach { m ->
        val w = m.weight.coerceIn(1, 100)
        totalWeightedSum += m.value.toInt() * w
        totalWeight += w
    }
    for (n in 1..maxAdditional) {
        val nextAvg = round(((totalWeightedSum + n * wAdd * addedMarkValue) / (totalWeight + n * wAdd)) * 100.0) / 100.0
        if (nextAvg >= targetAvg) return n
    }
    return null
}

internal fun parseMarksInput(input: String): List<Mark> {
    val normalized = input.trim().replace(Regex("\\s+"), " ")
    if (normalized.isBlank()) return emptyList()
    val result = mutableListOf<Mark>()
    normalized.split(' ').forEach { token ->
        if ("^" !in token) {
            val value = token.toIntOrNull()
            if (value != null && value in 1..100) {
                result.add(simpleMark(value))
            }
        } else {
            val components = token.split('^')
            if (components.size == 2) {
                val value = components[0].toIntOrNull()
                val weight = components[1].toIntOrNull()
                if (value != null && weight != null && value in 1..100 && weight in 1..100) {
                    result.add(simpleMark(value, weight))
                }
            }
        }
    }
    return result
}
