package org.bxkr.octodiary.screens.navsections.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.bxkr.octodiary.DataService
import org.bxkr.octodiary.R
import java.util.Locale

private data class PortfolioSummary(
    val overallGpa: Float,
    val totalMarks: Int,
    val gradeCounts: Map<Int, Int>,
    val bestSubjects: List<Pair<String, Float>>,
    val focusSubjects: List<Pair<String, Float>>,
    val rankPlace: Int?,
    val visitDays: Int,
    val examCount: Int
)

@Composable
fun PortfolioAnalyticsSheet() {
    val summary = remember {
        val markSubjects = if (DataService.hasMarksSubject) DataService.marksSubject else emptyList()
        val seenMarkIds = mutableSetOf<Long>()
        val counts = mutableMapOf(5 to 0, 4 to 0, 3 to 0, 2 to 0)

        markSubjects.forEach { subject ->
            val marks = subject.currentPeriod?.marks ?: subject.periods?.lastOrNull()?.marks.orEmpty()
            marks.forEach { mark ->
                if (seenMarkIds.add(mark.id)) {
                    val value = mark.value.toIntOrNull()
                    if (value != null && value in 2..5) {
                        counts[value] = (counts[value] ?: 0) + 1
                    }
                }
            }
        }

        if (seenMarkIds.isEmpty() && DataService.hasMarksDate) {
            DataService.marksDate.payload.forEach { mark ->
                if (seenMarkIds.add(mark.id)) {
                    val value = mark.value.toIntOrNull()
                    if (value != null && value in 2..5) {
                        counts[value] = (counts[value] ?: 0) + 1
                    }
                }
            }
        }

        val total = counts.values.sum()
        val weightedSum = counts.entries.sumOf { it.key * it.value }
        val subjectAverages = markSubjects.mapNotNull { item ->
            val avg = (item.currentPeriod?.value ?: item.average).toFloatOrNull()
            if (avg != null && avg > 0f) item.subjectName to avg else null
        }

        val gpa = when {
            total > 0 -> weightedSum.toFloat() / total.toFloat()
            subjectAverages.isNotEmpty() -> subjectAverages.map { it.second }.average().toFloat()
            else -> 0f
        }

        val childGuid = if (DataService.hasProfile) {
            DataService.profile.children.getOrNull(DataService.currentProfile)?.contingentGuid
        } else null
        val rank = if (DataService.hasRanking && childGuid != null) {
            DataService.ranking.firstOrNull { it.personId == childGuid }?.rank?.rankPlace
        } else null

        val visits = if (DataService.hasVisits) {
            DataService.visits.payload.count { day -> day.visits.any { it.inX != "-" } }
        } else 0

        val exams = if (DataService.hasGovExams) DataService.govExams.data.size else 0

        PortfolioSummary(
            overallGpa = gpa,
            totalMarks = total,
            gradeCounts = counts,
            bestSubjects = subjectAverages.sortedByDescending { it.second }.take(3),
            focusSubjects = subjectAverages.filter { it.second < 4.5f }.sortedBy { it.second }.take(3),
            rankPlace = rank,
            visitDays = visits,
            examCount = exams
        )
    }

    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            stringResource(R.string.portfolio_and_analytics),
            style = MaterialTheme.typography.titleLarge
        )

        OutlinedCard(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.outlinedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AnalyticsKpi(
                    value = if (summary.overallGpa > 0f) String.format(Locale.US, "%.2f", summary.overallGpa) else "—",
                    label = stringResource(R.string.overall_gpa)
                )
                AnalyticsKpi(
                    value = summary.totalMarks.toString(),
                    label = stringResource(R.string.total_marks_label)
                )
                AnalyticsKpi(
                    value = summary.rankPlace?.toString() ?: "—",
                    label = stringResource(R.string.rating)
                )
                AnalyticsKpi(
                    value = summary.visitDays.toString(),
                    label = stringResource(R.string.visits_count_label)
                )
            }
        }

        if (summary.totalMarks > 0) {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        stringResource(R.string.grade_distribution),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    listOf(5, 4, 3, 2).forEach { grade ->
                        val count = summary.gradeCounts[grade] ?: 0
                        val fraction = (count.toFloat() / summary.totalMarks.toFloat()).coerceIn(0f, 1f)
                        val percent = (fraction * 100f).toInt()
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                grade.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "$count ($percent%)",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.alpha(0.8f)
                            )
                        }
                    }
                }
            }
        }

        if (summary.bestSubjects.isNotEmpty()) {
            SubjectHighlightsCard(
                title = stringResource(R.string.strongest_subjects),
                items = summary.bestSubjects
            )
        }

        if (summary.focusSubjects.isNotEmpty()) {
            SubjectHighlightsCard(
                title = stringResource(R.string.focus_subjects),
                items = summary.focusSubjects
            )
        }

        if (summary.examCount > 0) {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.exam_results), style = MaterialTheme.typography.titleSmall)
                    Text(
                        summary.examCount.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun AnalyticsKpi(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.alpha(0.75f)
        )
    }
}

@Composable
private fun SubjectHighlightsCard(
    title: String,
    items: List<Pair<String, Float>>
) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            items.forEach { (name, avg) ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        name,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        String.format(Locale.US, "%.2f", avg),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
