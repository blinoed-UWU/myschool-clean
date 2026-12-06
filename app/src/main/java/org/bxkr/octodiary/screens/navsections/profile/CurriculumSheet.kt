package org.bxkr.octodiary.screens.navsections.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.bxkr.octodiary.DataService
import org.bxkr.octodiary.R
import org.bxkr.octodiary.models.curriculum.CurriculumSubject

@Composable
fun CurriculumSheet() {
    val curriculum = DataService.parallelCurriculum
    val subjectsFallback = DataService.subjectsList
    val markSubjectsFallback = if (DataService.hasMarksSubject) DataService.marksSubject else emptyList()

    Column(
        Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Text(
            stringResource(R.string.curriculum_title),
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(Modifier.height(12.dp))

        when {
            curriculum != null && !curriculum.sections.isNullOrEmpty() -> {
                val programTitle = curriculum.title ?: curriculum.shortName
                if (!programTitle.isNullOrBlank()) {
                    OutlinedCard(
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(programTitle, style = MaterialTheme.typography.titleMedium)
                            val metaParts = buildList {
                                curriculum.educationLevel?.takeIf { it.isNotBlank() }?.let { add(it) }
                                curriculum.hours?.takeIf { it > 0 }?.let {
                                    add(stringResource(R.string.curriculum_total_hours_t, it))
                                }
                                curriculum.daysInWeek?.takeIf { it > 0 }?.let {
                                    add(stringResource(R.string.curriculum_days_per_week_t, it))
                                }
                            }
                            if (metaParts.isNotEmpty()) {
                                Text(
                                    metaParts.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.alpha(0.75f)
                                )
                            }
                        }
                    }
                }

                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    curriculum.sections.forEach { section ->
                        if (!section.knowledgeFieldName.isNullOrBlank()) {
                            item {
                                Text(
                                    section.knowledgeFieldName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                        val subjects = section.subjects.orEmpty()
                        items(subjects) { subject ->
                            CurriculumSubjectCard(subject)
                        }
                    }
                }
            }

            subjectsFallback.isNotEmpty() -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(subjectsFallback) { item ->
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Text(
                                item.subjectName ?: "—",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
            }

            markSubjectsFallback.isNotEmpty() -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(markSubjectsFallback) { item ->
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(item.subjectName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    item.average,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                Text(
                    stringResource(R.string.curriculum_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .padding(vertical = 24.dp)
                        .alpha(0.7f)
                )
            }
        }
    }
}

@Composable
private fun CurriculumSubjectCard(subject: CurriculumSubject) {
    val total = subject.totalHours ?: 0
    val passed = (subject.passedHours ?: 0).coerceIn(0, total.coerceAtLeast(1))
    val progress = if (total > 0) (passed.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f

    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    subject.subjectName ?: "—",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (total > 0) {
                    Text(
                        stringResource(R.string.curriculum_hours_progress_t, passed, total),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (total > 0) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            val teachers = subject.teachers?.filter { it.isNotBlank() }.orEmpty()
            if (teachers.isNotEmpty()) {
                Text(
                    teachers.joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.alpha(0.75f)
                )
            }
            val weekly = subject.maxHoursPerWeek ?: subject.minHoursPerWeek
            if (weekly != null && weekly > 0) {
                Text(
                    stringResource(R.string.curriculum_hours_week_t, weekly),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.alpha(0.65f)
                )
            }
        }
    }
}
