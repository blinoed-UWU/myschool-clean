package org.bxkr.octodiary.screens.navsections.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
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
import org.bxkr.octodiary.formatToLongHumanDateNoTime
import org.bxkr.octodiary.models.periods.PeriodScheduleItem
import org.bxkr.octodiary.parseFromDayOrNull
import org.bxkr.octodiary.parseLongDateOrNull
import java.util.Date

fun PeriodScheduleItem.isHolidayEvent(): Boolean {
    val combined = "${type.orEmpty()} ${title.orEmpty()} ${description.orEmpty()}".lowercase()
    return "holiday" in combined || "vacation" in combined || "каникул" in combined || "выходн" in combined
}

fun PeriodScheduleItem.parsedDate(): Date? {
    val raw = date?.takeIf { it.isNotBlank() } ?: return null
    return raw.parseLongDateOrNull() ?: raw.take(10).parseFromDayOrNull()
}

fun findUpcomingHoliday(
    items: List<PeriodScheduleItem>,
    now: Date = Date()
): PeriodScheduleItem? {
    val nowTime = now.time - 24L * 3600L * 1000L
    return items
        .filter { it.isHolidayEvent() }
        .mapNotNull { item -> item.parsedDate()?.let { item to it } }
        .filter { (_, d) -> d.time >= nowTime }
        .minByOrNull { (_, d) -> d.time }
        ?.first
}

@Composable
fun PeriodsAndHolidaysSheet() {
    val schedules = remember {
        DataService.periodsSchedules.sortedBy { it.parsedDate()?.time ?: Long.MAX_VALUE }
    }
    val markPeriods = remember {
        if (!DataService.hasMarksSubject) emptyList()
        else DataService.marksSubject
            .flatMap { it.periods.orEmpty() }
            .distinctBy { "${it.title}_${it.startIso}_${it.endIso}" }
            .sortedBy { it.startIso.parseFromDayOrNull()?.time ?: Long.MAX_VALUE }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Text(
            stringResource(R.string.periods_and_holidays),
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(Modifier.height(12.dp))

        when {
            schedules.isNotEmpty() -> {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(schedules) { item ->
                        val isHoliday = item.isHolidayEvent()
                        OutlinedCard(
                            Modifier.fillMaxWidth(),
                            colors = CardDefaults.outlinedCardColors(
                                containerColor = if (isHoliday) {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                }
                            )
                        ) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isHoliday) Icons.Rounded.Weekend else Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(end = 12.dp)
                                        .size(22.dp)
                                )
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        item.title ?: item.type ?: "—",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    val dateText = item.parsedDate()?.formatToLongHumanDateNoTime() ?: item.date
                                    if (!dateText.isNullOrBlank()) {
                                        Text(
                                            dateText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (!item.description.isNullOrBlank()) {
                                        Text(
                                            item.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.alpha(0.75f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            markPeriods.isNotEmpty() -> {
                val now = Date()
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(markPeriods) { period ->
                        val start = period.startIso.parseFromDayOrNull()
                        val end = period.endIso.parseFromDayOrNull()
                        val isCurrent = start != null && end != null && now.after(start) && now.before(end)
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        period.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    val startStr = start?.formatToLongHumanDateNoTime() ?: period.start
                                    val endStr = end?.formatToLongHumanDateNoTime() ?: period.end
                                    Text(
                                        "$startStr — $endStr",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.alpha(0.75f)
                                    )
                                }
                                if (isCurrent) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            stringResource(R.string.current_period_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                Text(
                    stringResource(R.string.periods_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .padding(vertical = 24.dp)
                        .alpha(0.7f)
                )
            }
        }
    }
}
