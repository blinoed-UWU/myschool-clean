package org.bxkr.octodiary.screens.navsections.dashboard

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.bxkr.octodiary.DataService
import org.bxkr.octodiary.R
import org.bxkr.octodiary.formatToHumanDate
import org.bxkr.octodiary.formatToLongHumanDateNoTime
import org.bxkr.octodiary.models.notifications.NotificationItem
import org.bxkr.octodiary.parseFromDayOrNull
import org.bxkr.octodiary.parseLongDateOrNull

private enum class NotificationFilter {
    ALL, MARKS, HOMEWORKS, OTHER
}

private fun NotificationItem.classify(): NotificationFilter = when {
    !newMarkValue.isNullOrBlank() || !oldMarkValue.isNullOrBlank() ||
        eventType?.contains("mark", ignoreCase = true) == true -> NotificationFilter.MARKS

    !newHwDescription.isNullOrBlank() ||
        eventType?.contains("homework", ignoreCase = true) == true -> NotificationFilter.HOMEWORKS

    else -> NotificationFilter.OTHER
}

@Composable
fun NotificationsFeed() {
    var selectedFilter by remember { mutableStateOf(NotificationFilter.ALL) }
    val allItems = DataService.notifications
    val filtered = remember(allItems, selectedFilter) {
        if (selectedFilter == NotificationFilter.ALL) {
            allItems
        } else {
            allItems.filter { it.classify() == selectedFilter }
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Text(
            stringResource(R.string.notifications),
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedFilter == NotificationFilter.ALL,
                onClick = { selectedFilter = NotificationFilter.ALL },
                label = { Text(stringResource(R.string.filter_all)) }
            )
            FilterChip(
                selected = selectedFilter == NotificationFilter.MARKS,
                onClick = { selectedFilter = NotificationFilter.MARKS },
                label = { Text(stringResource(R.string.marks)) }
            )
            FilterChip(
                selected = selectedFilter == NotificationFilter.HOMEWORKS,
                onClick = { selectedFilter = NotificationFilter.HOMEWORKS },
                label = { Text(stringResource(R.string.homeworks)) }
            )
            FilterChip(
                selected = selectedFilter == NotificationFilter.OTHER,
                onClick = { selectedFilter = NotificationFilter.OTHER },
                label = { Text(stringResource(R.string.other)) }
            )
        }
        Spacer(Modifier.height(12.dp))
        if (filtered.isEmpty()) {
            Text(
                stringResource(R.string.no_notifications),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .padding(vertical = 24.dp)
                    .alpha(0.7f)
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered) { item ->
                    NotificationCard(item)
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(item: NotificationItem) {
    val category = item.classify()
    val icon = when (category) {
        NotificationFilter.MARKS -> Icons.Rounded.Grade
        NotificationFilter.HOMEWORKS -> Icons.Rounded.Assignment
        else -> Icons.Rounded.Notifications
    }
    val rawDate = item.datetime ?: item.createdAt ?: item.lessonDate ?: item.newDatePreparedFor
    val parsedLong = remember(rawDate) { rawDate?.parseLongDateOrNull() }
    val parsedDay = remember(rawDate) { rawDate?.take(10)?.parseFromDayOrNull() }
    val dateLabel = parsedLong?.formatToHumanDate()
        ?: parsedDay?.formatToLongHumanDateNoTime()
        ?: rawDate

    OutlinedCard(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(end = 12.dp, top = 2.dp)
                    .size(20.dp)
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        item.subjectName ?: item.eventType ?: stringResource(R.string.notifications),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (!item.newMarkValue.isNullOrBlank()) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            val markText = if (!item.oldMarkValue.isNullOrBlank()) {
                                "${item.oldMarkValue} -> ${item.newMarkValue}"
                            } else {
                                item.newMarkValue
                            }
                            Text(
                                markText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (!item.newHwDescription.isNullOrBlank()) {
                    Text(
                        item.newHwDescription,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (!item.controlFormName.isNullOrBlank()) {
                    Text(
                        item.controlFormName,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.alpha(0.8f)
                    )
                }
                if (!item.teacherName.isNullOrBlank()) {
                    Text(
                        item.teacherName,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.alpha(0.7f)
                    )
                }
                if (!dateLabel.isNullOrBlank()) {
                    Text(
                        dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.alpha(0.6f)
                    )
                }
            }
        }
    }
}
