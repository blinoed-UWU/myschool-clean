package org.bxkr.octodiary.screens.navsections.daybook

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import org.bxkr.octodiary.ui.cosmic.KineticLetterText
import org.bxkr.octodiary.ui.cosmic.LiquidGlassCard
import org.bxkr.octodiary.ui.theme.amoled.LocalAmoledGlow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.MutableLiveData
import org.bxkr.octodiary.DataService
import org.bxkr.octodiary.R
import org.bxkr.octodiary.areBreaksShown
import org.bxkr.octodiary.components.ErrorMessage
import org.bxkr.octodiary.components.settings.CommonPrefs
import org.bxkr.octodiary.demoScheduleDate
import org.bxkr.octodiary.formatToDay
import org.bxkr.octodiary.get
import org.bxkr.octodiary.getWeekday
import org.bxkr.octodiary.isDateBetween
import org.bxkr.octodiary.isDemo
import org.bxkr.octodiary.mainPrefs
import org.bxkr.octodiary.models.events.Event
import org.bxkr.octodiary.models.localevents.LocalEventsStore
import org.bxkr.octodiary.parseLongDate
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

val updatedScheduleLive = MutableLiveData(true)
val daySelectedLive = MutableLiveData<Date>()

@Composable
fun ScheduleScreen() {
    val updateTick by updatedScheduleLive.observeAsState(true)
    val context = LocalContext.current
    val showOnlyPlan = context.mainPrefs.get(CommonPrefs.showOnlyPlan.prefKey) ?: false
    key(updateTick) {
        val personalEvents = remember(updateTick) {
            LocalEventsStore.load(context).map { it.toScheduleEvent() }
        }
        val eventCalendar = remember(DataService.eventCalendar, personalEvents, showOnlyPlan) {
            val combined = (DataService.eventCalendar + personalEvents).sortedBy {
                it.startAt.parseLongDate().time
            }
            if (showOnlyPlan) combined.filter { it.source == "PLAN" || it.authorId == "local" }
            else combined
        }
        Column {
            CalendarBar()
            WeekPager(eventCalendar, personalEvents, showOnlyPlan)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WeekPager(
    eventsLoaded: List<Event>,
    personalEvents: List<Event>,
    showOnlyPlan: Boolean,
) {
    val context = LocalContext.current
    val isDemo = context.isDemo
    var events by remember(eventsLoaded) { mutableStateOf(eventsLoaded) }
    var isLoadingNewEvents by remember { mutableStateOf(false) }
    var weekLoadError by remember { mutableStateOf<String?>(null) }
    var currentDateRange by remember { mutableStateOf(DataService.eventsRange) }
    val showNumbers = context.mainPrefs.get(CommonPrefs.showLessonNumbers.prefKey) ?: true
    val showBreaks = areBreaksShown()
    val currentDay = daySelectedLive.observeAsState(if (!isDemo) Date() else demoScheduleDate)
    val weekStartsAlwaysMonday =
        context.mainPrefs.get(CommonPrefs.weekStartsAlwaysMonday.prefKey) ?: false

    val weekdays = remember(currentDay.value, weekStartsAlwaysMonday) {
        val cal = Calendar.getInstance().apply { time = currentDay.value }
        val first = if (weekStartsAlwaysMonday) Calendar.MONDAY else cal.firstDayOfWeek
        (0..6).map { offset -> ((first + offset - 1) % 7) + 1 }
    }

    val initialPage = remember(weekdays, currentDay.value) {
        weekdays.indexOf(getWeekday(currentDay.value)).coerceIn(0, 6)
    }

    val dayPosition = rememberPagerState(
        initialPage = initialPage,
        pageCount = { 7 }
    )

    LaunchedEffect(dayPosition) {
        snapshotFlow { dayPosition.currentPage }.collect { page ->
            val currentIdx = weekdays.indexOf(getWeekday(currentDay.value))
            if (currentIdx != page && page in weekdays.indices) {
                daySelectedLive.postValue(currentDay.value.let {
                    Calendar.getInstance().apply {
                        time = it
                        if (weekStartsAlwaysMonday) firstDayOfWeek = Calendar.MONDAY
                        set(Calendar.DAY_OF_WEEK, weekdays[page])
                    }.time
                })
            }
        }
    }

    val loadWeekForDate: (Date) -> Unit = { date ->
        weekLoadError = null
        isLoadingNewEvents = true
        DataService.getEventWeek(
            date = date,
            weekStartsAlwaysMonday = weekStartsAlwaysMonday,
            onError = { err ->
                weekLoadError = err
                isLoadingNewEvents = false
            }
        ) { eventsResponse, range ->
            currentDateRange = range
            val combined = (eventsResponse + personalEvents).sortedBy {
                it.startAt.parseLongDate().time
            }
            events = if (showOnlyPlan) {
                combined.filter { it.source == "PLAN" || it.authorId == "local" }
            } else combined
            isLoadingNewEvents = false
            weekLoadError = null
        }
    }

    LaunchedEffect(currentDay) {
        snapshotFlow { currentDay.value }.collect { date ->
            val targetIdx = weekdays.indexOf(getWeekday(date))
            if (targetIdx in 0..6 && targetIdx != dayPosition.currentPage) {
                dayPosition.animateScrollToPage(targetIdx)
            }
            if (date.isDateBetween(DataService.eventsRange) && currentDateRange != DataService.eventsRange) {
                events = eventsLoaded
                currentDateRange = DataService.eventsRange
                weekLoadError = null
            }
            if (!date.isDateBetween(currentDateRange) && !isDemo) {
                loadWeekForDate(date)
            }
        }
    }

    HorizontalPager(state = dayPosition, beyondBoundsPageCount = 1) { weekdayIndex ->
        val date = currentDay.value.let {
            Calendar.getInstance().apply {
                time = it
                if (weekStartsAlwaysMonday) firstDayOfWeek = Calendar.MONDAY
                set(Calendar.DAY_OF_WEEK, weekdays[weekdayIndex])
            }.time
        }
        val dayKey = date.formatToDay()
        val dayEvents = events.filter {
            it.startAt.parseLongDate().formatToDay() == dayKey
        }
        val dateHeader = SimpleDateFormat("d MMMM, EEEE", LocalConfiguration.current.locales[0]).format(date)
        Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp)) {
            KineticLetterText(
                text = dateHeader,
                modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                triggerKey = dayKey
            )
            AnimatedVisibility(visible = isLoadingNewEvents) {
                Box(Modifier.fillMaxSize()) {
                    CircularProgressIndicator(
                        Modifier.align(Alignment.Center),
                        color = LocalAmoledGlow.current.waterSurface
                    )
                }
            }
            AnimatedVisibility(visible = !isLoadingNewEvents && weekLoadError != null) {
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ErrorMessage(errorText = weekLoadError ?: "")
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { loadWeekForDate(date) }) {
                        Text(stringResource(R.string.try_again))
                    }
                }
            }
            AnimatedVisibility(visible = !isLoadingNewEvents && weekLoadError == null) {
                if (dayEvents.isNotEmpty()) {
                    CosmicDropletDayCanvas(
                        dayEvents = dayEvents,
                        dayKey = dayKey,
                        showLessonNumbers = showNumbers,
                        showBreaks = showBreaks
                    )
                } else {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 96.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LiquidGlassCard {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    Icons.Rounded.WaterDrop,
                                    contentDescription = null,
                                    tint = LocalAmoledGlow.current.waterSurface,
                                    modifier = Modifier.size(34.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                KineticLetterText(
                                    text = stringResource(id = R.string.free_day),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    triggerKey = dayKey
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
