package org.bxkr.octodiary.screens.navsections.marks

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.bxkr.octodiary.DataService
import org.bxkr.octodiary.R
import org.bxkr.octodiary.audio.CosmicSound
import org.bxkr.octodiary.contentDependentActionLive
import org.bxkr.octodiary.get
import org.bxkr.octodiary.getMarkConfig
import org.bxkr.octodiary.mainPrefs
import org.bxkr.octodiary.parseFromDay
import org.bxkr.octodiary.ui.cosmic.LiquidGlassPill
import org.bxkr.octodiary.ui.theme.amoled.LocalAmoledGlow
import java.util.Date

@Composable
fun MarksBySubject(scrollToSubjectId: Long? = null) {
    val filterState = remember { mutableStateOf(SubjectMarkFilterType.ByAverage) }
    val glow = LocalAmoledGlow.current
    LaunchedEffect(Unit) {
        contentDependentActionLive.postValue { SubjectMarkFilter(state = filterState) }
    }
    val periods = remember(DataService.marksSubject) {
        DataService.marksSubject
            .maxByOrNull { it.periods?.size ?: 0 }
            ?.periods
            ?.map { it.title to (it.startIso to it.endIso) }
            .orEmpty()
    }
    var currentPeriod by remember(periods) {
        mutableStateOf(
            periods.firstOrNull {
                val start = it.second.first.parseFromDay().time
                val end = it.second.second.parseFromDay().time
                Date().time in start..end
            }?.first ?: periods.firstOrNull()?.first
        )
    }
    var finalSelected by remember { mutableStateOf(false) }
    val markConfig = getMarkConfig()
    if (periods.isNotEmpty()) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            // Compact Liquid Glass period selector at top of subject cards
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                periods.forEach { period ->
                    val isSelected = currentPeriod == period.first && !finalSelected
                    LiquidGlassPill(
                        selected = isSelected,
                        sound = CosmicSound.SoftTap,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        onClick = {
                            currentPeriod = period.first
                            finalSelected = false
                        }
                    ) {
                        Text(period.first, style = MaterialTheme.typography.labelMedium)
                    }
                }
                LiquidGlassPill(
                    selected = finalSelected,
                    accentGlow = Color(0xFFFFD070),
                    sound = CosmicSound.StarChime,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    onClick = { finalSelected = true }
                ) {
                    Icon(
                        Icons.Rounded.Star,
                        stringResource(R.string.finals),
                        Modifier.size(14.dp),
                        if (finalSelected) Color(0xFFFFD070) else glow.primaryGlow
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(stringResource(R.string.finals), style = MaterialTheme.typography.labelMedium)
                }
            }

            Crossfade(
                targetState = finalSelected,
                modifier = Modifier.weight(1f),
                label = "finals_anim"
            ) { finals ->
                if (!finals) {
                    Crossfade(
                        targetState = currentPeriod,
                        label = "subject_anim"
                    ) { periodState ->
                        AnimatedContent(
                            targetState = filterState.value,
                            label = "filter_anim"
                        ) { filter ->
                            Column {
                                val subjects = DataService.marksSubject
                                    .filter { subject ->
                                        subject.periods?.any { it.title == periodState } == true
                                    }
                                    .run {
                                        when (filter) {
                                            SubjectMarkFilterType.Alphabetical -> sortedBy { it.subjectName }
                                            SubjectMarkFilterType.ByAverage -> sortedByDescending { subject ->
                                                subject.periods?.firstOrNull { it.title == periodState }?.value?.toDoubleOrNull()
                                                    ?: -1.0
                                            }
                                            SubjectMarkFilterType.ByRanking -> sortedBy { subject ->
                                                DataService.subjectRanking.firstOrNull { it.subjectId == subject.subjectId }?.rank?.rankPlace
                                                    ?: Int.MAX_VALUE
                                            }
                                            SubjectMarkFilterType.ByUpdated -> sortedByDescending { subject ->
                                                subject.periods
                                                    ?.firstOrNull { it.title == periodState }
                                                    ?.marks
                                                    ?.maxOfOrNull { it1 ->
                                                        it1.date.parseFromDay().toInstant().toEpochMilli()
                                                    } ?: 0L
                                            }
                                        }
                                    }
                                val lazyColumnState = rememberLazyListState()
                                val context = LocalContext.current
                                val helpingIndex = remember { (0..3).random() }
                                val showHints = remember {
                                    context.mainPrefs.get<Boolean>("show_calc_hint") ?: true
                                }
                                LazyColumn(
                                    Modifier
                                        .fillMaxHeight()
                                        .padding(horizontal = 12.dp)
                                        .weight(1f),
                                    lazyColumnState
                                ) {
                                    itemsIndexed(subjects) { index, subject ->
                                        val sentPeriod = subject.periods?.firstOrNull { it.title == periodState }
                                        if (sentPeriod != null) {
                                            SubjectCard(
                                                period = sentPeriod,
                                                subjectId = subject.subjectId,
                                                subjectName = subject.subjectName,
                                                showRating = sentPeriod == subject.currentPeriod,
                                                markConfig = markConfig,
                                                showHintOnce = (index == helpingIndex) && showHints
                                            )
                                        }
                                    }
                                    item {
                                        Spacer(Modifier.height(100.dp))
                                    }
                                }
                                LaunchedEffect(scrollToSubjectId, subjects) {
                                    if (scrollToSubjectId != null) {
                                        val targetIdx = subjects.indexOfFirst { it.subjectId == scrollToSubjectId }
                                        if (targetIdx >= 0) {
                                            lazyColumnState.animateScrollToItem(targetIdx)
                                        }
                                        scrollToSubjectIdLive.postValue(null)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    FinalsScreen()
                }
            }
        }
    } else {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                stringResource(R.string.no_periods_yet),
                Modifier.alpha(.8f),
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}
