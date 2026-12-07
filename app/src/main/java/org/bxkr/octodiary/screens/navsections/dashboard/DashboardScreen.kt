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
import org.bxkr.octodiary.parseFromDay
import org.bxkr.octodiary.parseFromDayOrNull
import org.bxkr.octodiary.parseLongDate
import org.bxkr.octodiary.parseLongDateOrNull
import org.bxkr.octodiary.screens.navsections.daybook.computeLessonProgress
import org.bxkr.octodiary.screens.navsections.profile.PeriodsAndHolidaysSheet
import org.bxkr.octodiary.screens.navsections.profile.findUpcomingHoliday
import org.bxkr.octodiary.screens.navsections.profile.parsedDate
import org.bxkr.octodiary.ui.cosmic.KineticLetterText
import org.bxkr.octodiary.ui.cosmic.LiquidGlassCard
import org.bxkr.octodiary.ui.cosmic.LiquidGlassPill
import org.bxkr.octodiary.ui.cosmic.NothingDotMatrixClock
import org.bxkr.octodiary.ui.cosmic.OrganicAppear
import org.bxkr.octodiary.ui.theme.amoled.LocalAmoledGlow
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
    val glow = LocalAmoledGlow.current
    val soundPlayer = rememberSoundPlayer()
    val date = if (context.isDemo) demoScheduleDate else Date()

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

    val dashViewMode = LocalAppCustomization.current.dashboardViewMode
    val nowTimeText = remember(date.time) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 6.dp, bottom = 110.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DashboardViewMode.values().forEach { mode ->
                    LiquidGlassPill(
                        selected = dashViewMode == mode,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        onClick = {
                            CustomizationPrefs.update(context) { it.copy(dashboardViewMode = mode) }
                        }
                    ) {
                        Text(mode.labelRu, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        if (dashViewMode == DashboardViewMode.NOTHING) {
            item {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NothingDotMatrixClock(
                            timeText = nowTimeText,
                            dotSize = 4.2.dp,
                            gap = 2.2.dp
                        )
                        Text(
                            text = if (currentOrNextEvent != null) {
                                "СЕЙЧАС · ${currentOrNextEvent.subjectName ?: currentOrNextEvent.title.orEmpty()}"
                            } else {
                                "Уроки окончены"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }
            }
        }

        // 1. Interactive Cosmic Water Ripple Orb (signature tactile trinket)
        if (featureConfig.showModuleOrbCard && dashViewMode != DashboardViewMode.COMPACT) {
            item {
                OrganicAppear(visible = true, index = 0) {
                    AstroWaterRippleOrbCard()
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
                        accentGlow = glow.waterSurface,
                        sound = CosmicSound.WaterSpread,
                        onClick = { navControllerLive.value?.navigate(NavSection.Daybook.route) }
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
                                Icon(Icons.Rounded.WaterDrop, null, tint = glow.waterSurface, modifier = Modifier.size(18.dp))
                                Text(
                                    text = stringResource(if (isLive) R.string.at_lesson_now else R.string.next_lesson_pulse),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = glow.waterSurface
                                )
                            }
                            Text(
                                text = "${currentOrNextEvent.startAt.parseLongDate().formatToTime()}–${currentOrNextEvent.finishAt.parseLongDate().formatToTime()}",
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
                                color = glow.waterSurface,
                                trackColor = Color.White.copy(alpha = 0.1f)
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
                            accentGlow = Color(0xFFFFD86B),
                            sound = CosmicSound.StarChime,
                            onClick = {
                                modalBottomSheetContentLive.value = { RankingList() }
                                modalBottomSheetStateLive.postValue(true)
                            }
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = Color(0xFFFFD86B), modifier = Modifier.size(20.dp))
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
                                accentGlow = glow.secondaryGlow,
                                sound = CosmicSound.WaterDrop,
                                onClick = {
                                    modalBottomSheetContentLive.value = { VisitsList() }
                                    modalBottomSheetStateLive.postValue(true)
                                }
                            ) {
                                Icon(Icons.Rounded.DirectionsWalk, null, tint = glow.secondaryGlow, modifier = Modifier.size(20.dp))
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
                                        tint = glow.secondaryGlow,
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
                                    text = (lastVisit.date.parseFromDayOrNull() ?: lastVisit.date.parseFromDay()).formatToHumanDay(),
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
                        accentGlow = glow.tertiaryGlow,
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
                                tint = glow.tertiaryGlow,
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
                        accentGlow = glow.primaryGlow,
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
                                tint = glow.primaryGlow,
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

        // 6. Changelog Card
        item {
            ChangelogCard(context)
        }
    }
}

@Composable
private fun AstroWaterRippleOrbCard() {
    val glow = LocalAmoledGlow.current
    val soundPlayer = rememberSoundPlayer()
    var tapCount by remember { mutableIntStateOf(0) }
    val rippleAnim = remember { Animatable(1f) }

    LaunchedEffect(tapCount) {
        if (tapCount > 0) {
            rippleAnim.snapTo(0f)
            rippleAnim.animateTo(1f, tween(950))
        }
    }

    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentGlow = glow.waterSurface,
        contentPadding = PaddingValues(14.dp),
        onClick = {
            tapCount++
            val pitches = floatArrayOf(0.88f, 1.0f, 1.12f, 1.25f, 1.32f)
            soundPlayer.play(CosmicSound.WaterDrop, pitchOverride = pitches[tapCount % pitches.size])
        }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier.size(60.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    if (size.width <= 1f || size.height <= 1f) return@Canvas
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val r = (size.minDimension * 0.38f).coerceAtLeast(1f)

                    if (rippleAnim.value < 0.99f) {
                        val rr = r + rippleAnim.value * r * 0.85f
                        drawCircle(
                            color = glow.waterSurface.copy(alpha = (1f - rippleAnim.value) * 0.8f),
                            radius = rr,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.4f)
                        )
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                glow.starCore,
                                glow.waterSurface,
                                glow.waterDeep,
                                Color.Black
                            ),
                            center = Offset(cx - r * 0.25f, cy - r * 0.25f),
                            radius = r * 1.25f
                        ),
                        radius = r * (0.94f + 0.08f * sin(rippleAnim.value * PI.toFloat())),
                        center = Offset(cx, cy)
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                KineticLetterText(
                    text = stringResource(R.string.cosmic_orb_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    triggerKey = tapCount / 4
                )
                Text(
                    text = if (tapCount == 0) stringResource(R.string.cosmic_orb_hint)
                    else stringResource(R.string.cosmic_orb_ripples_t, tapCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = glow.waterSurface.copy(alpha = 0.88f)
                )
            }
            Icon(Icons.Rounded.AutoAwesome, null, tint = glow.primaryGlow, modifier = Modifier.size(20.dp))
        }
    }
}
