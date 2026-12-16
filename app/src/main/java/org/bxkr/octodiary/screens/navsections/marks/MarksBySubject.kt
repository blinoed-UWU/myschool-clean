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
import org.bxkr.octodiary.parseFromDayOrNull
import org.bxkr.octodiary.ui.adaptive.LocalAdaptiveMetrics
import org.bxkr.octodiary.ui.cosmic.LiquidGlassPill
import org.bxkr.octodiary.ui.theme.amoled.LocalAmoledGlow
import org.bxkr.octodiary.watch.watchRotaryLazyScroll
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
    val currentPeriod = remember(periods) {
        val nowMs = Date().time
        periods.firstOrNull {
            val start = it.second.first.parseFromDayOrNull()?.time ?: return@firstOrNull false
            val end = it.second.second.parseFromDayOrNull()?.time ?: return@firstOrNull false
            nowMs in start..end
        }?.first ?: periods.lastOrNull()?.first
    }
    val markConfig = getMarkConfig()
    if (periods.isNotEmpty() && currentPeriod != null) {
        Column(Modifier.fillMaxSize()) {
            // Current trimester header only (no cluttering multi-period selector)
            val currentSubjects = remember(DataService.marksSubject, currentPeriod, filterState.value) {
                DataService.marksSubject
                    .filter { subject ->
                        subject.periods?.any { it.title == currentPeriod } == true
                    }
                    .run {
                        when (filterState.value) {
                            SubjectMarkFilterType.Alphabetical -> sortedBy { it.subjectName }
                            SubjectMarkFilterType.ByAverage -> sortedByDescending { subject ->
                                subject.periods?.firstOrNull { it.title == currentPeriod }?.value?.toDoubleOrNull()
                                    ?: -1.0
                            }
                            SubjectMarkFilterType.ByRanking -> sortedBy { subject ->
                                DataService.subjectRanking.firstOrNull { it.subjectId == subject.subjectId }?.rank?.rankPlace
                                    ?: Int.MAX_VALUE
                            }
                            SubjectMarkFilterType.ByUpdated -> sortedByDescending { subject ->
                                subject.periods
                                    ?.firstOrNull { it.title == currentPeriod }
                                    ?.marks
                                    ?.maxOfOrNull { it1 ->
                                        it1.date.parseFromDayOrNull()?.toInstant()?.toEpochMilli() ?: 0L
                                    } ?: 0L
                            }
                        }
                    }
            }
            val periodGpa = remember(currentSubjects, currentPeriod) {
                val avgs = currentSubjects.mapNotNull {
                    it.periods?.firstOrNull { p -> p.title == currentPeriod }?.value?.toDoubleOrNull()
                }
                if (avgs.isEmpty()) "—" else String.format(java.util.Locale.US, "%.2f", avgs.average())
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = currentPeriod,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Text(
                    text = "Средний: $periodGpa",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                    color = Color.White
                )
            }

            AnimatedContent(
                targetState = filterState.value,
                modifier = Modifier.weight(1f),
                label = "filter_anim"
            ) { filter ->
                val subjects = remember(DataService.marksSubject, currentPeriod, filter) {
                    DataService.marksSubject
                        .filter { subject ->
                            subject.periods?.any { it.title == currentPeriod } == true
                        }
                        .run {
                            when (filter) {
                                SubjectMarkFilterType.Alphabetical -> sortedBy { it.subjectName }
                                SubjectMarkFilterType.ByAverage -> sortedByDescending { subject ->
                                    subject.periods?.firstOrNull { it.title == currentPeriod }?.value?.toDoubleOrNull()
                                        ?: -1.0
                                }
                                SubjectMarkFilterType.ByRanking -> sortedBy { subject ->
                                    DataService.subjectRanking.firstOrNull { it.subjectId == subject.subjectId }?.rank?.rankPlace
                                        ?: Int.MAX_VALUE
                                }
                                SubjectMarkFilterType.ByUpdated -> sortedByDescending { subject ->
                                    subject.periods
                                        ?.firstOrNull { it.title == currentPeriod }
                                        ?.marks
                                        ?.maxOfOrNull { it1 ->
                                            it1.date.parseFromDayOrNull()?.toInstant()?.toEpochMilli() ?: 0L
                                        } ?: 0L
                                }
                            }
                        }
                }
                val lazyColumnState = rememberLazyListState()
                val context = LocalContext.current
                val helpingIndex = remember { (0..3).random() }
                val showHints = remember {
                    context.mainPrefs.get<Boolean>("show_calc_hint") ?: true
                }
                val watchMetrics = LocalAdaptiveMetrics.current
                Column(Modifier.fillMaxSize()) {
                    LazyColumn(
                        Modifier
                            .fillMaxHeight()
                            .then(if (watchMetrics.isWatch) Modifier.watchRotaryLazyScroll(lazyColumnState) else Modifier)
                            .padding(horizontal = if (watchMetrics.isWatch) 10.dp else 12.dp)
                            .weight(1f),
                        lazyColumnState,
                        contentPadding = PaddingValues(
                            bottom = if (watchMetrics.isWatch) watchMetrics.roundBottomPadding + 8.dp else 100.dp
                        )
                    ) {
                        itemsIndexed(subjects) { index, subject ->
                            val sentPeriod = subject.periods?.firstOrNull { it.title == currentPeriod }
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
