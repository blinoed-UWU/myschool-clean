package org.bxkr.octodiary.watch

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.bxkr.octodiary.DataService
import org.bxkr.octodiary.ui.adaptive.LocalAdaptiveMetrics
import java.util.Locale
import kotlin.math.ceil

data class SimulatedGradeResult(
    val currentAvg: Double,
    val projectedAvg: Double,
    val delta: Double,
    val nextTarget: Double,
    val neededFivesForTarget: Int,
)

/**
 * Pure weighted grade calculator for Wear OS & Phone:
 * [existingMarks] contains (markValue, weight) pairs; [hypotheticalMarks] assumes weight 1.
 */
fun simulateWeightedAverage(
    existingMarks: List<Pair<Int, Int>>,
    hypotheticalMarks: List<Int>,
): SimulatedGradeResult {
    var baseSum = 0.0
    var baseWeight = 0.0
    existingMarks.forEach { (v, w) ->
        if (v in 1..5 && w > 0) {
            baseSum += v * w
            baseWeight += w
        }
    }
    val currentAvg = if (baseWeight > 0.0) baseSum / baseWeight else 0.0

    var simSum = baseSum
    var simWeight = baseWeight
    hypotheticalMarks.forEach { v ->
        if (v in 1..5) {
            simSum += v
            simWeight += 1.0
        }
    }
    val projectedAvg = if (simWeight > 0.0) simSum / simWeight else 0.0
    val delta = projectedAvg - currentAvg

    val nextTarget = when {
        projectedAvg < 3.5 -> 3.5
        projectedAvg < 4.5 -> 4.5
        else -> 5.0
    }
    val needed = if (simWeight <= 0.0 || projectedAvg >= nextTarget || nextTarget >= 5.0) {
        0
    } else {
        // (simSum + 5*n) / (simWeight + n) >= nextTarget => n >= (nextTarget * simWeight - simSum) / (5 - nextTarget)
        val raw = (nextTarget * simWeight - simSum) / (5.0 - nextTarget)
        ceil(raw).toInt().coerceAtLeast(1)
    }

    return SimulatedGradeResult(
        currentAvg = currentAvg,
        projectedAvg = projectedAvg,
        delta = delta,
        nextTarget = nextTarget,
        neededFivesForTarget = needed,
    )
}

@Composable
fun WatchGradeSimulatorModal(
    initialSubjectId: Long? = null,
    onDismiss: () -> Unit,
) {
    val metrics = LocalAdaptiveMetrics.current
    val subjects = remember(DataService.marksSubject) {
        if (DataService.hasMarksSubject) {
            DataService.marksSubject.filter { it.currentPeriod != null }
        } else emptyList()
    }
    val initialIdx = remember(subjects, initialSubjectId) {
        if (initialSubjectId == null) 0
        else subjects.indexOfFirst { it.subjectId == initialSubjectId }.coerceAtLeast(0)
    }
    var subjectIdx by remember(subjects.size) { mutableIntStateOf(initialIdx) }
    val addedMarks = remember { mutableStateListOf<Int>() }
    val scrollState = rememberScrollState()

    val activeSubject = subjects.getOrNull(subjectIdx)
    val existingPairs = remember(activeSubject) {
        val marks = activeSubject?.currentPeriod?.marks.orEmpty()
        val parsed = marks.mapNotNull { m ->
            val v = m.value.toIntOrNull() ?: return@mapNotNull null
            val w = m.weight.coerceAtLeast(1)
            v to w
        }
        if (parsed.isNotEmpty()) parsed else {
            val avg = activeSubject?.currentPeriod?.value?.toDoubleOrNull()
            if (avg != null) listOf(avg.toInt().coerceIn(2, 5) to 1) else emptyList()
        }
    }
    val result = remember(existingPairs, addedMarks.toList()) {
        simulateWeightedAverage(existingPairs, addedMarks.toList())
    }

    WatchFullScreenModal(
        title = "Балл",
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .watchRotaryScroll(scrollState)
                .verticalScroll(scrollState)
                .padding(
                    PaddingValues(
                        top = metrics.roundTopPadding + 4.dp,
                        bottom = metrics.roundBottomPadding,
                        start = 14.dp,
                        end = 14.dp
                    )
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (subjects.isEmpty()) {
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "Нет оценок для расчета",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            } else {
                // Subject switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF141414))
                            .border(0.75.dp, Color(0xFF2E2E2E), CircleShape)
                            .clickable {
                                subjectIdx = if (subjectIdx == 0) subjects.lastIndex else subjectIdx - 1
                                addedMarks.clear()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Предыдущий",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    Text(
                        text = activeSubject?.subjectName.orEmpty(),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 6.dp)
                    )

                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF141414))
                            .border(0.75.dp, Color(0xFF2E2E2E), CircleShape)
                            .clickable {
                                subjectIdx = (subjectIdx + 1) % subjects.size
                                addedMarks.clear()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Следующий",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                // Live simulated average box
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0E0E0E))
                        .border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                        .padding(vertical = 8.dp, horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val deltaSign = if (result.delta >= 0) "+" else ""
                    Text(
                        text = String.format(Locale.US, "%.2f", result.projectedAvg),
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    if (addedMarks.isNotEmpty()) {
                        Text(
                            text = String.format(
                                Locale.US,
                                "было %.2f (%s%.2f) · +%s",
                                result.currentAvg,
                                deltaSign,
                                result.delta,
                                addedMarks.joinToString(",")
                            ),
                            color = if (result.delta < 0) Color(0xFFE55353) else Color.White.copy(alpha = 0.72f),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val targetHint = if (result.neededFivesForTarget > 0) {
                        String.format(
                            Locale.US,
                            "До %.2f: нужно %d пят.",
                            result.nextTarget,
                            result.neededFivesForTarget
                        )
                    } else {
                        "Цель 4.50+ достигнута"
                    }
                    Text(
                        text = targetHint,
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 9.sp,
                        textAlign = TextAlign.Center
                    )
                }

                // +5 / +4 / +3 / +2 tactile pills
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(5, 4, 3, 2).forEach { mark ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (mark == 5) Color.White else Color(0xFF141414))
                                .border(0.75.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                .clickable {
                                    if (addedMarks.size < 12) addedMarks.add(mark)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+$mark",
                                color = if (mark == 5) Color.Black else Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                if (addedMarks.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF141414))
                            .border(0.75.dp, Color(0xFF323232), RoundedCornerShape(50))
                            .clickable { addedMarks.clear() }
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Сброс",
                            color = Color.White.copy(alpha = 0.80f),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
