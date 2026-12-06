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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import org.bxkr.octodiary.isDateBetween
import org.bxkr.octodiary.isDemo
import org.bxkr.octodiary.mainPrefs
import org.bxkr.octodiary.models.events.Event
import org.bxkr.octodiary.models.localevents.LocalEventsStore
import org.bxkr.octodiary.parseLongDate
import org.bxkr.octodiary.ui.cosmic.KineticLetterText
import org.bxkr.octodiary.ui.cosmic.LiquidGlassButton
import org.bxkr.octodiary.ui.cosmic.LiquidGlassCard
import org.bxkr.octodiary.ui.theme.amoled.LocalAmoledGlow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date

val updatedScheduleLive = MutableLiveData(true)
val daySelectedLive = MutableLiveData<Date>()

/**
 * Computes the 7 consecutive [Date]s of the week containing [anchorDate], avoiding
 * Calendar.DAY_OF_WEEK wrap-around bugs across locale boundaries.
 */
fun computeWeekDays(anchorDate: Date, weekStartsAlwaysMonday: Boolean): List<Date> {
    val cal = Calendar.getInstance().apply {
        time = anchorDate
        if (weekStartsAlwaysMonday) firstDayOfWeek = Calendar.MONDAY
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val currentDow = cal.get(Calendar.DAY_OF_WEEK)
    val firstDow = if (weekStartsAlwaysMonday) Calendar.MONDAY else cal.firstDayOfWeek
    val diff = (currentDow - firstDow + 7) % 7
    cal.add(Calendar.DAY_OF_YEAR, -diff)
    return (0..6).map { offset ->
        (cal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, offset)
        }.time
    }
}

@Composable
fun ScheduleScreen() {
    val updateTick by updatedScheduleLive.observeAsState(true)
    val context = LocalContext.current
    val isDemo = context.isDemo
    val showOnlyPlan = context.mainPrefs.get(CommonPrefs.showOnlyPlan.prefKey) ?: false
    val weekStartsAlwaysMonday =
        context.mainPrefs.get(CommonPrefs.weekStartsAlwaysMonday.prefKey) ?: false
    val selectedDate by daySelectedLive.observeAsState(if (!isDemo) Date() else demoScheduleDate)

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
        Column(Modifier.fillMaxSize()) {
            CalendarBar(
                selectedDate = selectedDate,
                weekStartsAlwaysMonday = weekStartsAlwaysMonday,
                onDateSelected = { newDate ->
                    daySelectedLive.value = newDate
                }
            )
            WeekPager(
                eventsLoaded = eventCalendar,
                personalEvents = personalEvents,
                showOnlyPlan = showOnlyPlan,
                selectedDate = selectedDate,
                weekStartsAlwaysMonday = weekStartsAlwaysMonday,
                onDateSelected = { newDate ->
                    daySelectedLive.value = newDate
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WeekPager(
    eventsLoaded: List<Event>,
    personalEvents: List<Event>,
    showOnlyPlan: Boolean,
    selectedDate: Date,
    weekStartsAlwaysMonday: Boolean,
    onDateSelected: (Date) -> Unit,
) {
    val context = LocalContext.current
    val isDemo = context.isDemo
    var events by remember(eventsLoaded) { mutableStateOf(eventsLoaded) }
    var isLoadingNewEvents by remember { mutableStateOf(false) }
    var weekLoadError by remember { mutableStateOf<String?>(null) }
    var currentDateRange by remember { mutableStateOf(DataService.eventsRange) }
    val showNumbers = context.mainPrefs.get(CommonPrefs.showLessonNumbers.prefKey) ?: true
    val showBreaks = areBreaksShown()

    val weekDays = remember(selectedDate.formatToDay(), weekStartsAlwaysMonday) {
        computeWeekDays(selectedDate, weekStartsAlwaysMonday)
    }
    val selectedIndex = remember(weekDays, selectedDate.formatToDay()) {
        weekDays.indexOfFirst { it.formatToDay() == selectedDate.formatToDay() }.coerceIn(0, 6)
    }

    val dayPosition = rememberPagerState(
        initialPage = selectedIndex,
        pageCount = { 7 }
    )

    val latestWeekDays by rememberUpdatedState(weekDays)
    val latestSelectedIndex by rememberUpdatedState(selectedIndex)

    // 1. Tap on CalendarBar or DayChooser -> scroll pager to selectedIndex
    LaunchedEffect(selectedIndex) {
        if (dayPosition.currentPage != selectedIndex) {
            dayPosition.animateScrollToPage(selectedIndex)
        }
    }

    // 2. User swipe settles on a different page -> update Single Source of Truth
    LaunchedEffect(dayPosition) {
        snapshotFlow { dayPosition.settledPage }.collect { settled ->
            if (settled in 0..6 && settled != latestSelectedIndex) {
                onDateSelected(latestWeekDays[settled])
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

    LaunchedEffect(selectedDate.formatToDay()) {
        if (selectedDate.isDateBetween(DataService.eventsRange) && currentDateRange != DataService.eventsRange) {
            events = eventsLoaded
            currentDateRange = DataService.eventsRange
            weekLoadError = null
        } else if (!selectedDate.isDateBetween(currentDateRange) && !isDemo) {
            loadWeekForDate(selectedDate)
        }
    }

    HorizontalPager(
        state = dayPosition,
        beyondBoundsPageCount = 1,
        modifier = Modifier.fillMaxSize()
    ) { weekdayIndex ->
        val date = weekDays[weekdayIndex]
        val dayKey = date.formatToDay()
        val dayEvents = remember(events, dayKey) {
            events.filter { it.startAt.parseLongDate().formatToDay() == dayKey }
        }
        val dateHeader = SimpleDateFormat("d MMMM, EEEE", LocalConfiguration.current.locales[0]).format(date)
        Column(
            Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 12.dp, top = 4.dp)
        ) {
            KineticLetterText(
                text = dateHeader,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.88f),
                triggerKey = dayKey
            )
            AnimatedVisibility(visible = isLoadingNewEvents) {
                Box(Modifier.fillMaxSize()) {
                    CircularProgressIndicator(
                        Modifier.align(Alignment.Center),
                        color = LocalAmoledGlow.current.primaryGlow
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
                    Spacer(Modifier.height(10.dp))
                    LiquidGlassButton(
                        text = stringResource(R.string.try_again),
                        onClick = { loadWeekForDate(date) }
                    )
                }
            }
            AnimatedVisibility(visible = !isLoadingNewEvents && weekLoadError == null) {
                if (dayEvents.isNotEmpty()) {
                    LiquidHoseSchedule(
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
                                    tint = Color.White.copy(alpha = 0.65f),
                                    modifier = Modifier.size(30.dp)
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
