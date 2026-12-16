package org.bxkr.octodiary.screens.navsections.dashboard

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.bxkr.octodiary.CustomizationPrefs
import org.bxkr.octodiary.DashboardViewMode
import org.bxkr.octodiary.DataService
import org.bxkr.octodiary.LocalAppCustomization
import org.bxkr.octodiary.NavSection
import org.bxkr.octodiary.R
import org.bxkr.octodiary.audio.CosmicSound
import org.bxkr.octodiary.audio.rememberSoundPlayer
import org.bxkr.octodiary.components.settings.CommonPrefs
import org.bxkr.octodiary.demoScheduleDate
import org.bxkr.octodiary.formatToDay
import org.bxkr.octodiary.formatToHumanDay
import org.bxkr.octodiary.formatToLongHumanDateNoTime
import org.bxkr.octodiary.formatToTime
import org.bxkr.octodiary.get
import org.bxkr.octodiary.isDemo
import org.bxkr.octodiary.mainPrefs
import org.bxkr.octodiary.modalBottomSheetContentLive
import org.bxkr.octodiary.modalBottomSheetStateLive
import org.bxkr.octodiary.navControllerLive
import org.bxkr.octodiary.navigateToNavSection
import org.bxkr.octodiary.parseFromDay
import org.bxkr.octodiary.parseFromDayOrNull
import org.bxkr.octodiary.parseLongDate
import org.bxkr.octodiary.parseLongDateOrNull
import org.bxkr.octodiary.screens.navsections.daybook.computeLessonProgress
import org.bxkr.octodiary.screens.navsections.profile.PeriodsAndHolidaysSheet
import org.bxkr.octodiary.screens.navsections.profile.findUpcomingHoliday
import org.bxkr.octodiary.screens.navsections.profile.parsedDate
import org.bxkr.octodiary.toFontFamily
import org.bxkr.octodiary.ui.adaptive.LocalAdaptiveMetrics
import org.bxkr.octodiary.ui.cosmic.KineticLetterText
import org.bxkr.octodiary.ui.cosmic.LiquidGlassCard
import org.bxkr.octodiary.ui.cosmic.LocalGravityChaos
import org.bxkr.octodiary.ui.cosmic.LumMood
import org.bxkr.octodiary.ui.cosmic.MascotLum
import org.bxkr.octodiary.ui.cosmic.NothingDotMatrixClock
import org.bxkr.octodiary.ui.cosmic.OrganicAppear
import org.bxkr.octodiary.ui.cosmic.editableElement
import org.bxkr.octodiary.ui.cosmic.pickLumMoodForContext
import org.bxkr.octodiary.watch.WatchGradeSimulatorModal
import org.bxkr.octodiary.watch.WatchLessonChronographModal
import org.bxkr.octodiary.watch.watchRotaryLazyScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun DashboardScreen() {
    val context = LocalContext.current
    val featureConfig by org.bxkr.octodiary.FeaturePrefs.state(context).collectAsState()
    val metrics = LocalAdaptiveMetrics.current
    val isChaos = LocalGravityChaos.current.isChaosActive
    val soundPlayer = rememberSoundPlayer()
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }
    val date = remember(nowMillis, context.isDemo) {
        if (context.isDemo) demoScheduleDate else Date(nowMillis)
    }

    val events = if (DataService.hasEventCalendar) DataService.eventCalendar else emptyList()
    val currentOrNextEvent = remember(events, date.time) {
        val live = events.firstOrNull {
            val s = it.startAt.parseLongDateOrNull()?.time ?: return@firstOrNull false
            val f = it.finishAt.parseLongDateOrNull()?.time ?: return@firstOrNull false
            date.time in s until f
        }
        live ?: events
            .mapNotNull { ev -> ev.startAt.parseLongDateOrNull()?.let { ev to it } }
            .filter { (_, startDate) -> startDate.time > date.time }
            .minByOrNull { (_, startDate) -> startDate.time - date.time }
            ?.first
    }

    val upcomingHoliday = remember(DataService.periodsSchedules) {
        findUpcomingHoliday(DataService.periodsSchedules)
    }

    val custom = LocalAppCustomization.current
    val dashViewMode = custom.dashboardViewMode
    val fontFamily = custom.fontPreset.toFontFamily()
    val dataVersion = DataService.dataVersion.intValue
    val nowTimeText = remember(nowMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val todayKey = remember(date) { date.formatToDay() }
    val todayEvents = remember(events, todayKey, dataVersion) {
        events.filter { it.startAt.parseLongDateOrNull()?.formatToDay() == todayKey }
    }
    val todayLessonsCount = todayEvents.size
    val activeHomeworks = remember(DataService.homeworks, dataVersion) {
        DataService.homeworks.filter { !it.isDone }
    }
    val recentMarks = remember(DataService.marksDate, dataVersion) {
        if (DataService.hasMarksDate) DataService.marksDate.payload.take(6) else emptyList()
    }
    val avgMarkText = remember(DataService.marksSubject, dataVersion) {
        if (!DataService.hasMarksSubject) "—" else {
            val avgs = DataService.marksSubject.mapNotNull { it.currentPeriod?.value?.toDoubleOrNull() }
            if (avgs.isEmpty()) "—" else String.format(Locale.US, "%.2f", avgs.average())
        }
    }
    val gradeRadarItems = remember(DataService.marksSubject, dataVersion) {
        if (DataService.hasMarksSubject) {
            org.bxkr.octodiary.domain.GradeRadarEngine.compute(DataService.marksSubject, limit = 4)
        } else emptyList()
    }

    var lumQuip by remember { mutableStateOf<String?>(null) }
    var showWristChronograph by remember { mutableStateOf(false) }
    var showGradeSimulator by remember { mutableStateOf(false) }
    val dashListState = androidx.compose.foundation.lazy.rememberLazyListState()

    Box(modifier = Modifier.fillMaxSize()) {
    LazyColumn(
        state = dashListState,
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (metrics.isWatch) Modifier.watchRotaryLazyScroll(dashListState) else Modifier
            )
            .padding(horizontal = metrics.horizontalPadding),
        verticalArrangement = Arrangement.spacedBy(if (metrics.isWatch) 8.dp else 12.dp),
        contentPadding = PaddingValues(
            top = if (metrics.isWatch) metrics.roundTopPadding + 4.dp else 6.dp,
            bottom = if (metrics.isWatch) metrics.roundBottomPadding + 8.dp else 110.dp
        )
    ) {
        if (dashViewMode != DashboardViewMode.COMPACT) {
            item {
                val avgNum = remember(DataService.marksSubject) {
                    if (!DataService.hasMarksSubject) null else {
                        val avgs = DataService.marksSubject.mapNotNull { it.currentPeriod?.value?.toDoubleOrNull() }
                        if (avgs.isEmpty()) null else avgs.average()
                    }
                }
                val dayStatus = remember(date, DataService.periodsSchedules) {
                    org.bxkr.octodiary.screens.navsections.daybook.classifyDay(date, DataService.periodsSchedules)
                }
                val lumMood = pickLumMoodForContext(
                    avgMark = avgNum,
                    isWeekendOrHoliday = dayStatus.kind != org.bxkr.octodiary.screens.navsections.daybook.DayKind.SCHOOL_DAY && currentOrNextEvent == null,
                    isChaos = isChaos
                )
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .editableElement("dash_clock", "Часы и статус дня"),
                    contentPadding = PaddingValues(horizontal = metrics.cardPadding, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            NothingDotMatrixClock(
                                timeText = nowTimeText,
                                dotSize = metrics.clockDotSize,
                                gap = 2.0.dp
                            )
                            val statusStr = lumQuip ?: when {
                                currentOrNextEvent != null -> "Далее: ${currentOrNextEvent.subjectName ?: currentOrNextEvent.title.orEmpty()}"
                                dayStatus.kind == org.bxkr.octodiary.screens.navsections.daybook.DayKind.HOLIDAY -> dayStatus.title ?: "Каникулы"
                                dayStatus.kind == org.bxkr.octodiary.screens.navsections.daybook.DayKind.WEEKEND -> "Выходной день"
                                else -> "Уроки на сегодня завершены"
                            }
                            Text(
                                text = statusStr,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = fontFamily),
                                color = if (lumQuip == null && dayStatus.kind != org.bxkr.octodiary.screens.navsections.daybook.DayKind.SCHOOL_DAY && currentOrNextEvent == null) {
                                    Color(0xFFE55353)
                                } else {
                                    Color.White.copy(alpha = 0.78f)
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            val bellStatus = remember(date.time) {
                                val cal = java.util.Calendar.getInstance().apply { time = Date() }
                                val mins = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
                                org.bxkr.octodiary.computeBellCountdown(mins, org.bxkr.octodiary.LocalNotesStore.loadBells(context))
                            }
                            if (bellStatus.active) {
                                Text(
                                    text = bellStatus.labelRu,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFA3A3A3)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .horizontalScroll(rememberScrollState())
                                    .clip(RoundedCornerShape(8.dp)),
                                horizontalArrangement = Arrangement.spacedBy(if (metrics.isWatch) 5.dp else 8.dp)
                            ) {
                                org.bxkr.octodiary.ui.cosmic.LiquidGlassPill(
                                    selected = true,
                                    contentPadding = PaddingValues(horizontal = if (metrics.isWatch) 8.dp else 10.dp, vertical = 4.dp),
                                    onClick = { showWristChronograph = true }
                                ) {
                                    Text(if (metrics.isWatch) "Циферблат" else "Циферблат урока", style = MaterialTheme.typography.labelSmall)
                                }
                                org.bxkr.octodiary.ui.cosmic.LiquidGlassPill(
                                    selected = false,
                                    contentPadding = PaddingValues(horizontal = if (metrics.isWatch) 8.dp else 10.dp, vertical = 4.dp),
                                    onClick = {
                                        modalBottomSheetContentLive.value = { org.bxkr.octodiary.components.FocusTimerSheet() }
                                        modalBottomSheetStateLive.postValue(true)
                                    }
                                ) {
                                    Text(if (metrics.isWatch) "Фокус" else "Фокус-таймер", style = MaterialTheme.typography.labelSmall)
                                }
                                org.bxkr.octodiary.ui.cosmic.LiquidGlassPill(
                                    selected = false,
                                    contentPadding = PaddingValues(horizontal = if (metrics.isWatch) 8.dp else 10.dp, vertical = 4.dp),
                                    onClick = { showGradeSimulator = true }
                                ) {
                                    Text("Балл", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        if (custom.showMascot) {
                            Spacer(Modifier.width(if (metrics.isWatch) 6.dp else 10.dp))
                            MascotLum(
                                mood = lumMood,
                                size = if (metrics.isWatch) 36.dp else 54.dp,
                                onEasterEgg = { msg -> lumQuip = msg }
                            )
                        }
                    }
                }
            }
        }

        // Key metrics row: Уроков сегодня / Активных ДЗ / Средний балл
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .editableElement("dash_kpi_row", "Сводка показателей"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(12.dp),
                    onClick = { navControllerLive.value?.let { navigateToNavSection(it, NavSection.Daybook) } }
                ) {
                    Text("$todayLessonsCount", style = MaterialTheme.typography.titleLarge.copy(fontFamily = fontFamily), fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Уроков", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.62f))
                }
                LiquidGlassCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(12.dp),
                    onClick = { navControllerLive.value?.let { navigateToNavSection(it, NavSection.Homeworks) } }
                ) {
                    Text("${activeHomeworks.size}", style = MaterialTheme.typography.titleLarge.copy(fontFamily = fontFamily), fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Активных ДЗ", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.62f))
                }
                LiquidGlassCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(12.dp),
                    onClick = { navControllerLive.value?.let { navigateToNavSection(it, NavSection.Marks) } }
                ) {
                    Text(avgMarkText, style = MaterialTheme.typography.titleLarge.copy(fontFamily = fontFamily), fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Средний балл", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.62f))
                }
            }
        }

        // Quarter GPA Radar card
        if (custom.showGradeRadar && gradeRadarItems.isNotEmpty()) {
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .editableElement("dash_grade_radar", "Радар четверти"),
                    onClick = { navControllerLive.value?.let { navigateToNavSection(it, NavSection.Marks) } }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Радар четверти",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = fontFamily),
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = "Топ-${gradeRadarItems.size}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = Color.White.copy(alpha = 0.55f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    gradeRadarItems.forEach { radar ->
                        val isRisk = radar.status == org.bxkr.octodiary.domain.GradeRadarStatus.AT_RISK
                        val isStep = radar.status == org.bxkr.octodiary.domain.GradeRadarStatus.STEP_TO_UPGRADE
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = radar.subjectName,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFamily),
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = radar.hintRu,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isRisk) Color(0xFFE55353) else if (isStep) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.52f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = org.bxkr.octodiary.domain.GradeRadarEngine.formatAverage(radar.average),
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.Bold,
                                color = if (isRisk) Color(0xFFE55353) else Color.White
                            )
                        }
                    }
                }
            }
        }

        // Upcoming Homeworks card
        if (activeHomeworks.isNotEmpty() && dashViewMode != DashboardViewMode.COMPACT) {
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .editableElement("dash_homeworks", "Ближайшие задания"),
                    onClick = { navControllerLive.value?.let { navigateToNavSection(it, NavSection.Homeworks) } }
                ) {
                    Text("Ближайшие задания", style = MaterialTheme.typography.titleSmall.copy(fontFamily = fontFamily), fontWeight = FontWeight.SemiBold, color = Color.White)
                    Spacer(Modifier.height(6.dp))
                    activeHomeworks.take(3).forEach { hw ->
                        Text(
                            text = "${hw.subjectName.orEmpty()} — ${hw.homework.orEmpty()}",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = fontFamily),
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Recent marks strip
        if (recentMarks.isNotEmpty()) {
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .editableElement("dash_marks", "Последние оценки"),
                    onClick = { navControllerLive.value?.let { navigateToNavSection(it, NavSection.Marks) } }
                ) {
                    Text("Последние оценки", style = MaterialTheme.typography.titleSmall.copy(fontFamily = fontFamily), fontWeight = FontWeight.SemiBold, color = Color.White)
                    Spacer(Modifier.height(6.dp))
                    recentMarks.take(4).forEach { m ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(m.subjectName, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            Text(m.value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }

        // 2. Orbital Lesson Pulse card
        if (currentOrNextEvent != null) {
            item {
                val startMs = currentOrNextEvent.startAt.parseLongDateOrNull()?.time ?: 0L
                val finishMs = currentOrNextEvent.finishAt.parseLongDateOrNull()?.time ?: 0L
                val progress = computeLessonProgress(startMs, finishMs, date.time)
                val isLive = progress > 0f && progress < 1f
                OrganicAppear(visible = true, index = 1) {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        sound = CosmicSound.WaterSpread,
                        onClick = { navControllerLive.value?.let { navigateToNavSection(it, NavSection.Daybook) } }
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.WaterDrop, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Text(
                                    text = stringResource(if (isLive) R.string.at_lesson_now else R.string.next_lesson_pulse),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                            Text(
                                text = "${currentOrNextEvent.startAt.parseLongDateOrNull()?.formatToTime() ?: "--:--"}–${currentOrNextEvent.finishAt.parseLongDateOrNull()?.formatToTime() ?: "--:--"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        KineticLetterText(
                            text = currentOrNextEvent.subjectName ?: currentOrNextEvent.title ?: stringResource(R.string.event),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            triggerKey = currentOrNextEvent.id
                        )
                        val cab = currentOrNextEvent.roomNumber ?: currentOrNextEvent.place ?: currentOrNextEvent.roomName
                        if (!cab.isNullOrBlank()) {
                            Text(
                                text = "${stringResource(R.string.cabinet_label)} $cab",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.7f),
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        if (isLive) {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = Color.White,
                                trackColor = Color.White.copy(alpha = 0.14f)
                            )
                        }
                    }
                }
            }
        }

        // 3. Rating Galaxy + Hydro-Pass Visits side-by-side Bento row
        item {
            OrganicAppear(visible = true, index = 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (featureConfig.showModuleRating && context.mainPrefs.get<Boolean>(CommonPrefs.mainRating.prefKey) != false) {
                        val place = if (DataService.hasRanking && DataService.hasProfile) {
                            DataService.ranking.firstOrNull {
                                it.personId == DataService.profile.children.getOrNull(DataService.currentProfile)?.contingentGuid
                            }?.rank?.rankPlace
                        } else null
                        LiquidGlassCard(
                            modifier = Modifier.weight(1f),
                            sound = CosmicSound.StarChime,
                            onClick = {
                                modalBottomSheetContentLive.value = { RankingList() }
                                modalBottomSheetStateLive.postValue(true)
                            }
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = Color(0xFFA3A3A3), modifier = Modifier.size(20.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "#${place ?: "?"}",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = stringResource(R.string.rating),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        }
                    }

                    if (featureConfig.showModuleVisits && DataService.hasVisits && DataService.visits.payload.isNotEmpty()) {
                        val lastVisit = DataService.visits.payload
                            .filter { day -> day.visits.isNotEmpty() && day.visits.any { it.inX != "-" } }
                            .maxByOrNull { it.date.parseFromDayOrNull()?.time ?: 0L }
                        val firstEntry = lastVisit?.visits?.firstOrNull()
                        if (lastVisit != null && firstEntry != null) {
                            LiquidGlassCard(
                                modifier = Modifier.weight(1f),
                                sound = CosmicSound.WaterDrop,
                                onClick = {
                                    modalBottomSheetContentLive.value = { VisitsList() }
                                    modalBottomSheetStateLive.postValue(true)
                                }
                            ) {
                                Icon(Icons.Rounded.DirectionsWalk, null, tint = Color(0xFFA3A3A3), modifier = Modifier.size(20.dp))
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        firstEntry.inX,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Icon(
                                        Icons.AutoMirrored.Rounded.ArrowForward,
                                        null,
                                        tint = Color(0xFFA3A3A3),
                                        modifier = Modifier
                                            .padding(horizontal = 4.dp)
                                            .size(14.dp)
                                    )
                                    Text(
                                        firstEntry.out,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = lastVisit.date.parseFromDayOrNull()?.formatToHumanDay() ?: lastVisit.date,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Notifications Beacon Card
        if (DataService.hasNotifications) {
            item {
                val notifications = DataService.notifications
                OrganicAppear(visible = true, index = 3) {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        sound = CosmicSound.CosmicChime,
                        onClick = {
                            modalBottomSheetContentLive.value = { NotificationsFeed() }
                            modalBottomSheetStateLive.postValue(true)
                        }
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Notifications,
                                contentDescription = null,
                                tint = Color(0xFFA3A3A3),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                val latest = notifications.firstOrNull()
                                Text(
                                    if (notifications.isEmpty()) stringResource(R.string.no_notifications)
                                    else stringResource(R.string.notifications_count_t, notifications.size),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                if (latest != null) {
                                    val preview = listOfNotNull(
                                        latest.subjectName,
                                        latest.newMarkValue?.let { "($it)" },
                                        latest.newHwDescription
                                    ).joinToString(" • ")
                                    if (preview.isNotBlank()) {
                                        Text(
                                            preview,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.7f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Upcoming Holidays Card
        if (featureConfig.showModuleHolidays && upcomingHoliday != null) {
            item {
                OrganicAppear(visible = true, index = 4) {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        sound = CosmicSound.PlanetWhoosh,
                        onClick = {
                            modalBottomSheetContentLive.value = { PeriodsAndHolidaysSheet() }
                            modalBottomSheetStateLive.postValue(true)
                        }
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Weekend,
                                contentDescription = null,
                                tint = Color(0xFFA3A3A3),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    upcomingHoliday.title ?: stringResource(R.string.holidays),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                val holidayDate = upcomingHoliday.parsedDate()?.formatToLongHumanDateNoTime()
                                if (!holidayDate.isNullOrBlank()) {
                                    Text(
                                        holidayDate,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.72f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!org.bxkr.octodiary.BuildConfig.IS_WATCH_BUILD && !metrics.isWatch) {
            item {
                ChangelogCard(context)
            }
        }
    }

    if (showWristChronograph) {
        WatchLessonChronographModal(
            dayEvents = todayEvents,
            onDismiss = { showWristChronograph = false }
        )
    }

    if (showGradeSimulator) {
        WatchGradeSimulatorModal(
            onDismiss = { showGradeSimulator = false }
        )
    }
    }
}
