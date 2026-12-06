package org.bxkr.octodiary.screens.navsections.marks

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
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
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    AverageChip(safeAvg.toString(), period.dynamic) {}
                    FinalChip(safeAvg.roundToInt().toString())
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
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(
                    choice == "buttons",
                    {
                        choice = "buttons"
                        mainPrefs.save("calculator_mode" to choice)
                    },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text(stringResource(R.string.buttons)) }
                SegmentedButton(
                    choice == "keyboard",
                    {
                        choice = "keyboard"
                        mainPrefs.save("calculator_mode" to choice)
                    },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text(stringResource(R.string.keyboard)) }
            }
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
