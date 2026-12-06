package org.bxkr.octodiary.screens.navsections.homeworks

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FilterAlt
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.MutableLiveData
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.bxkr.octodiary.DataService
import org.bxkr.octodiary.R
import org.bxkr.octodiary.audio.CosmicSound
import org.bxkr.octodiary.audio.rememberSoundPlayer
import org.bxkr.octodiary.components.WebViewDialog
import org.bxkr.octodiary.contentDependentActionIconLive
import org.bxkr.octodiary.contentDependentActionLive
import org.bxkr.octodiary.formatToDay
import org.bxkr.octodiary.formatToLongHumanDay
import org.bxkr.octodiary.formatToWeekday
import org.bxkr.octodiary.fullName
import org.bxkr.octodiary.getDemoProperty
import org.bxkr.octodiary.isDemo
import org.bxkr.octodiary.models.homeworks2.Homework
import org.bxkr.octodiary.models.lesson2.LessonResponse
import org.bxkr.octodiary.openUri
import org.bxkr.octodiary.parseFromDay
import org.bxkr.octodiary.parseFromDayOrNull
import org.bxkr.octodiary.parseLongDateOrNull
import org.bxkr.octodiary.ui.cosmic.KineticLetterText
import org.bxkr.octodiary.ui.cosmic.LiquidGlassCard
import org.bxkr.octodiary.ui.cosmic.LiquidGlassDivider
import org.bxkr.octodiary.ui.cosmic.LiquidGlassIconButton
import org.bxkr.octodiary.ui.cosmic.LiquidGlassPill
import org.bxkr.octodiary.ui.cosmic.OrganicAppear
import org.bxkr.octodiary.ui.theme.amoled.LocalAmoledGlow
import org.bxkr.octodiary.webViewDialogLive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

val enabledSubjectsLive = MutableLiveData<List<Long>>(emptyList())

private enum class HwStatusFilter {
    ALL, ACTIVE, DONE
}

@Composable
fun HomeworksScreen() {
    val soundPlayer = rememberSoundPlayer()
    val glow = LocalAmoledGlow.current

    LaunchedEffect(DataService.homeworks) {
        val enable = { enabled: Boolean, id: Long ->
            val current = enabledSubjectsLive.value.orEmpty()
            if (enabled && id !in current) {
                enabledSubjectsLive.postValue(current + id)
            } else if (!enabled && id in current) {
                enabledSubjectsLive.postValue(current.filter { it != id })
            }
        }
        enabledSubjectsLive.postValue(DataService.homeworks.map { it.subjectId }.distinct())
        contentDependentActionIconLive.postValue(Icons.Rounded.FilterAlt)
        contentDependentActionLive.postValue {
            val activeSubjects by enabledSubjectsLive.observeAsState(emptyList())
            DataService.homeworks.map { it.subjectId to it.subjectName.orEmpty() }.toSet().forEach { (id, name) ->
                val checked = id in activeSubjects
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked, { isChecked ->
                                enable(isChecked, id)
                            })
                            Text(
                                name.ifBlank { "Предмет" },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    },
                    onClick = { enable(!checked, id) }
                )
            }
        }
    }

    val enabledSubjects by enabledSubjectsLive.observeAsState(emptyList())
    var statusFilter by remember { mutableStateOf(HwStatusFilter.ALL) }
    var constellationSeed by remember { mutableIntStateOf(1) }
    var selectedHomework by remember { mutableStateOf<Homework?>(null) }

    val visibleHomeworks = remember(DataService.homeworks, enabledSubjects, statusFilter) {
        DataService.homeworks
            .filter { enabledSubjects.isEmpty() || it.subjectId in enabledSubjects }
            .filter {
                when (statusFilter) {
                    HwStatusFilter.ALL -> true
                    HwStatusFilter.ACTIVE -> !it.isDone
                    HwStatusFilter.DONE -> it.isDone
                }
            }
            .sortedBy { it.date.orEmpty().parseFromDayOrNull()?.time ?: Long.MAX_VALUE }
    }

    val dayGroups = remember(visibleHomeworks) {
        visibleHomeworks.groupBy { it.date.orEmpty() }.toList()
    }
    var selectedDayIndex by remember(dayGroups.size, statusFilter) { mutableIntStateOf(0) }
    val safeDayIndex = selectedDayIndex.coerceIn(0, (dayGroups.size - 1).coerceAtLeast(0))

    val horizonProgress by animateFloatAsState(
        targetValue = if (selectedHomework != null) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "horizon_push"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact status + date-sector controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LiquidGlassPill(
                selected = statusFilter == HwStatusFilter.ALL,
                sound = CosmicSound.SoftTap,
                onClick = { statusFilter = HwStatusFilter.ALL }
            ) {
                Text("${stringResource(R.string.filter_all)} (${DataService.homeworks.size})", style = MaterialTheme.typography.labelMedium)
            }
            LiquidGlassPill(
                selected = statusFilter == HwStatusFilter.ACTIVE,
                accentGlow = glow.waterSurface,
                sound = CosmicSound.SoftTap,
                onClick = { statusFilter = HwStatusFilter.ACTIVE }
            ) {
                val activeCount = DataService.homeworks.count { !it.isDone }
                Text("${stringResource(R.string.hw_status_active)} ($activeCount)", style = MaterialTheme.typography.labelMedium)
            }
            LiquidGlassPill(
                selected = statusFilter == HwStatusFilter.DONE,
                accentGlow = Color(0xFF69F0AE),
                sound = CosmicSound.SoftTap,
                onClick = { statusFilter = HwStatusFilter.DONE }
            ) {
                val doneCount = DataService.homeworks.count { it.isDone }
                Text("${stringResource(R.string.hw_status_done)} ($doneCount)", style = MaterialTheme.typography.labelMedium)
            }
            LiquidGlassIconButton(
                size = 34.dp,
                sound = CosmicSound.CosmicChime,
                onClick = { constellationSeed++ }
            ) {
                Icon(
                    Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.shuffle_constellation),
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        if (dayGroups.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                LiquidGlassCard {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        KineticLetterText(
                            text = stringResource(R.string.hw_constellation_empty),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            triggerKey = statusFilter
                        )
                    }
                }
            }
        } else {
            if (dayGroups.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dayGroups.forEachIndexed { idx, (dateStr, list) ->
                        val date = remember(dateStr) { dateStr.parseFromDayOrNull() ?: java.util.Date() }
                        LiquidGlassPill(
                            selected = idx == safeDayIndex,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            onClick = { selectedDayIndex = idx }
                        ) {
                            Text(
                                text = "${date.formatToLongHumanDay(includeYear = false)} (${list.size})",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            val (dateStr, dayHomeworks) = dayGroups[safeDayIndex]
            val date = remember(dateStr) { dateStr.parseFromDayOrNull() ?: java.util.Date() }
            val dayNodes = remember(dateStr, dayHomeworks.size, constellationSeed) {
                val seed = dateStr.hashCode().toLong() * 131L + constellationSeed.toLong() * 997L + dayHomeworks.size
                computeStarConstellation(dayHomeworks.size, seed)
            }

            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .graphicsLayer {
                        alpha = (1f - horizonProgress).coerceIn(0f, 1f)
                        translationY = -horizonProgress * 32f
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = date.formatToLongHumanDay(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.90f)
                )
                Text(
                    text = date.formatToWeekday(),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.50f)
                )
            }

            // Compact single-screen star sky (no nested verticalScroll crash)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 92.dp)
            ) {
                val density = LocalDensity.current
                val maxWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                val maxHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
                val count = dayHomeworks.size.coerceAtLeast(1)
                val slotPx = (maxHeightPx / count).coerceIn(64f, with(density) { 148.dp.toPx() })
                val slotDp = with(density) { slotPx.toDp() }

                if (dayHomeworks.size > 1) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = (1f - horizonProgress).coerceIn(0f, 1f) }
                    ) {
                        val safeMargin = (slotPx * 0.40f).coerceAtMost(maxWidthPx * 0.45f)
                        val maxX = (maxWidthPx - safeMargin).coerceAtLeast(safeMargin)
                        for (i in 0 until dayNodes.lastIndex) {
                            val a = dayNodes[i]
                            val b = dayNodes[i + 1]
                            val ax = (a.normalizedX * maxWidthPx).coerceIn(safeMargin, maxX)
                            val ay = slotPx * i + slotPx * 0.5f
                            val bx = (b.normalizedX * maxWidthPx).coerceIn(safeMargin, maxX)
                            val by = slotPx * (i + 1) + slotPx * 0.5f
                            drawLine(
                                color = Color.White.copy(alpha = 0.14f),
                                start = Offset(ax, ay),
                                end = Offset(bx, by),
                                strokeWidth = 1.1f
                            )
                        }
                    }
                }

                dayHomeworks.forEachIndexed { idx, hw ->
                    val node = dayNodes.getOrNull(idx) ?: StarNode(idx, 0.5f, 0f, 0f, 0f, 0f, 0f)
                    val hwText = hw.homework.orEmpty()
                    val hwDesc = hw.description.orEmpty()
                    val matsCount = hw.materials.size
                    val analysis = remember(hw.homeworkEntryStudentId, hwText, hwDesc, matsCount) {
                        analyzeHomeworkComplexity(
                            text = hwText,
                            description = hwDesc,
                            materialsCount = matsCount
                        )
                    }

                    val starDiameterDp = (slotDp * analysis.tier.sizeFactor.coerceIn(0.72f, 0.96f))
                        .coerceAtMost(126.dp)
                    val starDiameterPx = with(density) { starDiameterDp.toPx() }
                    val halfStar = (starDiameterPx * 0.5f).coerceAtMost(maxWidthPx * 0.45f)
                    val maxCenterX = (maxWidthPx - halfStar).coerceAtLeast(halfStar)
                    val centerX = (node.normalizedX * maxWidthPx).coerceIn(halfStar, maxCenterX)
                    val leftPx = (centerX - halfStar).coerceAtLeast(0f)
                    val topPx = (slotPx * idx + (slotPx - starDiameterPx) * 0.5f).coerceAtLeast(0f)

                    val isSelected = selectedHomework?.homeworkEntryStudentId == hw.homeworkEntryStudentId
                    val dirX = if (node.normalizedX < 0.5f) -1f else 1f
                    val dirY = if (idx % 2 == 0) -1f else 1f
                    val horizonRetreatX = if (isSelected) 0f else dirX * horizonProgress * (maxWidthPx * 0.85f)
                    val horizonRetreatY = if (isSelected) 0f else dirY * horizonProgress * 420f

                    HomeworkStarNode(
                        homework = hw,
                        analysis = analysis,
                        twinklePhase = 0.7f + node.twinklePhase,
                        baseTiltDeg = node.tiltDeg,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (leftPx + horizonRetreatX).roundToInt(),
                                    (topPx + horizonRetreatY).roundToInt()
                                )
                            }
                            .size(starDiameterDp)
                            .graphicsLayer {
                                alpha = if (isSelected) {
                                    (1f - horizonProgress * 0.45f).coerceIn(0f, 1f)
                                } else {
                                    (1f - horizonProgress).coerceIn(0f, 1f)
                                }
                                val s = if (isSelected) (1f + horizonProgress * 0.45f) else (1f - horizonProgress * 0.65f)
                                scaleX = s.coerceAtLeast(0.1f)
                                scaleY = s.coerceAtLeast(0.1f)
                            },
                        onClick = {
                            soundPlayer.play(CosmicSound.StarChime)
                            selectedHomework = hw
                        }
                    )
                }
            }
        }
    }

    val activeHw = selectedHomework
    if (activeHw != null) {
        val analysis = remember(activeHw.homeworkEntryStudentId, activeHw.homework, activeHw.description, activeHw.materials.size) {
            analyzeHomeworkComplexity(
                text = activeHw.homework.orEmpty(),
                description = activeHw.description.orEmpty(),
                materialsCount = activeHw.materials.size
            )
        }
        HomeworkStarDetailPortal(
            homework = activeHw,
            analysis = analysis,
            onDismiss = {
                soundPlayer.play(CosmicSound.SoftTap)
                selectedHomework = null
            }
        )
    }
}

@Composable
private fun HomeworkStarNode(
    homework: Homework,
    analysis: ComplexityAnalysis,
    twinklePhase: Float,
    baseTiltDeg: Float,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "star_press"
    )

    val starGlow = Color(analysis.tier.glowHex)
    val doneGlow = Color(0xFF69F0AE)
    val activeAccent = if (homework.isDone) doneGlow else starGlow
    val starPath = remember { Path() }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas
            val cx = w * 0.5f
            val cy = h * 0.5f
            val pulse = 0.88f + 0.12f * sin(twinklePhase * 1.4f)
            val outerR = (minOf(w, h) * 0.47f * pulse).coerceAtLeast(1f)
            val innerR = (outerR * 0.52f).coerceAtLeast(0.5f)
            val points = analysis.tier.starPoints

            // Outer celestial star corona
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeAccent.copy(alpha = if (homework.isDone) 0.30f else 0.24f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = outerR * 1.12f
                ),
                radius = outerR * 1.12f,
                center = Offset(cx, cy)
            )

            // Build star polygon path with organic subtle tilt
            starPath.reset()
            val tiltRad = Math.toRadians(baseTiltDeg.toDouble())
            val totalVertices = points * 2
            for (i in 0 until totalVertices) {
                val angle = tiltRad - Math.PI / 2.0 + i * (Math.PI / points)
                val r = if (i % 2 == 0) outerR else innerR
                val px = cx + (cos(angle) * r).toFloat()
                val py = cy + (sin(angle) * r).toFloat()
                if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
            }
            starPath.close()

            // Dark AMOLED liquid-glass star interior
            drawPath(
                path = starPath,
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeAccent.copy(alpha = 0.28f),
                        Color(0xF0080D16)
                    ),
                    center = Offset(cx, cy),
                    radius = outerR
                )
            )
            // Specular star outline
            drawPath(
                path = starPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        activeAccent.copy(alpha = 0.72f),
                        Color.White.copy(alpha = 0.22f)
                    )
                ),
                style = Stroke(width = 2.0f, cap = StrokeCap.Round)
            )

            // Luminous inner circular hub so text inside star reads crystal-clear
            drawCircle(
                color = Color(0xD805080F),
                radius = innerR * 0.86f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = activeAccent.copy(alpha = 0.38f),
                radius = innerR * 0.86f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.1f)
            )
        }

        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = homework.subjectName,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    lineHeight = 14.sp
                ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = analysis.tier.labelRu,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = activeAccent
            )
            if (homework.isDone) {
                Spacer(Modifier.height(2.dp))
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = doneGlow,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeworkStarDetailPortal(
    homework: Homework,
    analysis: ComplexityAnalysis,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val glow = LocalAmoledGlow.current
    val soundPlayer = rememberSoundPlayer()
    val starAccent = Color(analysis.tier.glowHex)

    val zoomAnim = remember(homework.homeworkEntryStudentId) { Animatable(0f) }
    LaunchedEffect(homework.homeworkEntryStudentId) {
        zoomAnim.snapTo(0f)
        zoomAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.72f,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    var isDone by remember(homework.homeworkEntryStudentId) { mutableStateOf(homework.isDone) }
    var matchedLesson by remember(homework.homeworkEntryStudentId) { mutableStateOf<LessonResponse?>(null) }

    val matchedEvent = remember(homework.subjectId, homework.subjectName, DataService.eventCalendar) {
        if (DataService.hasEventCalendar) {
            DataService.eventCalendar.firstOrNull {
                it.subjectId == homework.subjectId ||
                    it.subjectName.equals(homework.subjectName, ignoreCase = true)
            }
        } else null
    }

    LaunchedEffect(matchedEvent?.id) {
        if (matchedEvent != null && matchedEvent.source == "PLAN") {
            if (context.isDemo) {
                matchedLesson = context.getDemoProperty(R.raw.demo_lesson_info)
            } else {
                DataService.getLessonInfo(matchedEvent.id, {}) {
                    matchedLesson = it
                }
            }
        }
    }

    val teacherName = matchedLesson?.teacher?.let { fullName(it.lastName, it.firstName, it.middleName) }
        ?: remember(homework.subjectName) {
            if (DataService.hasSchoolInfo) {
                DataService.schoolInfo.teachers.firstOrNull { t ->
                    t.subjectNames.any { it.equals(homework.subjectName, ignoreCase = true) }
                }?.let { fullName(it.lastName, it.firstName, it.middleName) }
            } else null
        }

    val cabinet = matchedLesson?.roomNumber
        ?: matchedEvent?.roomNumber
        ?: matchedEvent?.place
        ?: matchedEvent?.roomName
    val building = matchedLesson?.buildingName ?: matchedEvent?.buildingName

    val bodyText = remember(homework.homework, homework.description) {
        when {
            homework.homework.isNotBlank() -> homework.homework
            homework.description.isNotBlank() -> homework.description
            else -> ""
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f * zoomAnim.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 650.dp)
                    .graphicsLayer {
                        val p = zoomAnim.value
                        val s = 0.42f + 0.58f * p
                        scaleX = s
                        scaleY = s
                        alpha = p.coerceIn(0f, 1f)
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                accentGlow = starAccent,
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = starAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${analysis.tier.labelRu} • ${stringResource(R.string.hw_complexity_meta_t, analysis.numberCount, analysis.charCount)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = starAccent
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            KineticLetterText(
                                text = homework.subjectName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                triggerKey = homework.homeworkEntryStudentId
                            )
                        }
                        LiquidGlassIconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close))
                        }
                    }

                    LiquidGlassDivider(accentGlow = starAccent)

                    // Teacher, Cabinet & Dates
                    OrganicAppear(visible = true, index = 1) {
                        LiquidGlassCard(
                            contentPadding = PaddingValues(14.dp),
                            accentGlow = glow.secondaryGlow
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                if (!teacherName.isNullOrBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.Person,
                                            null,
                                            tint = glow.primaryGlow,
                                            modifier = Modifier
                                                .padding(end = 8.dp)
                                                .size(17.dp)
                                        )
                                        Text(
                                            text = teacherName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White
                                        )
                                    }
                                }
                                if (!cabinet.isNullOrBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.MeetingRoom,
                                            null,
                                            tint = glow.secondaryGlow,
                                            modifier = Modifier
                                                .padding(end = 8.dp)
                                                .size(17.dp)
                                        )
                                        Text(
                                            text = listOfNotNull(
                                                "${stringResource(R.string.cabinet_label)} $cabinet",
                                                building?.takeIf { it.isNotBlank() }
                                            ).joinToString(" • "),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.9f)
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Event,
                                        null,
                                        tint = starAccent,
                                        modifier = Modifier
                                            .padding(end = 8.dp)
                                            .size(17.dp)
                                    )
                                    val preparedDate = homework.date.parseFromDay().formatToLongHumanDay()
                                    val assignedDate = homework.dateAssignedOn.parseFromDayOrNull()?.formatToLongHumanDay()
                                    Text(
                                        text = if (assignedDate != null) {
                                            "${stringResource(R.string.hw_due_t, preparedDate)} • ${stringResource(R.string.hw_assigned_t, assignedDate)}"
                                        } else {
                                            stringResource(R.string.hw_due_t, preparedDate)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }

                    // Homework text body
                    if (bodyText.isNotBlank()) {
                        OrganicAppear(visible = true, index = 2) {
                            LiquidGlassCard(
                                accentGlow = starAccent,
                                onClick = {
                                    clipboard.setText(AnnotatedString(bodyText))
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.copied_to_clipboard),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = bodyText,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = Color.White,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.5f),
                                        modifier = Modifier
                                            .padding(start = 8.dp)
                                            .size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Highlighted extracted exercise/task numbers
                    if (analysis.extractedNumbers.isNotEmpty()) {
                        OrganicAppear(visible = true, index = 3) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stringResource(R.string.hw_detected_numbers),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = starAccent
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    analysis.extractedNumbers.forEach { num ->
                                        LiquidGlassPill(
                                            selected = false,
                                            accentGlow = starAccent,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            onClick = {
                                                clipboard.setText(AnnotatedString(num))
                                                Toast.makeText(context, "#$num", Toast.LENGTH_SHORT).show()
                                            }
                                        ) {
                                            Text("№ $num", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Toggle completion pill
                    OrganicAppear(visible = true, index = 4) {
                        LiquidGlassPill(
                            selected = isDone,
                            accentGlow = Color(0xFF69F0AE),
                            sound = CosmicSound.CosmicChime,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                val next = !isDone
                                val prev = isDone
                                isDone = next
                                if (context.isDemo) {
                                    DataService.homeworks = DataService.homeworks.map { item ->
                                        if (item.homeworkEntryStudentId == homework.homeworkEntryStudentId) {
                                            item.copy(isDone = next)
                                        } else item
                                    }
                                    return@LiquidGlassPill
                                }
                                DataService.setHomeworkDoneState(
                                    homeworkId = homework.homeworkEntryStudentId,
                                    state = next,
                                    onError = { err ->
                                        isDone = prev
                                        Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    DataService.homeworks = DataService.homeworks.map { item ->
                                        if (item.homeworkEntryStudentId == homework.homeworkEntryStudentId) {
                                            item.copy(isDone = next)
                                        } else item
                                    }
                                }
                            }
                        ) {
                            Icon(
                                if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (isDone) Color(0xFF69F0AE) else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(if (isDone) R.string.hw_status_done else R.string.hw_mark_done),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    // Attached digital / lesson materials
                    if (homework.materials.isNotEmpty()) {
                        OrganicAppear(visible = true, index = 5) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.lesson_materials),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = glow.secondaryGlow
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    homework.materials.forEach { mat ->
                                        LiquidGlassPill(
                                            selected = true,
                                            accentGlow = glow.secondaryGlow,
                                            onClick = {
                                                if (mat.type == "attachments" || context.isDemo) {
                                                    val urlStr = mat.urls.firstNotNullOfOrNull { raw ->
                                                        (raw as? Map<*, *>)?.get("url")?.toString()
                                                    }
                                                    if (!urlStr.isNullOrBlank()) {
                                                        context.openUri(urlStr)
                                                    } else {
                                                        Toast.makeText(
                                                            context,
                                                            context.getString(R.string.unsupported_url),
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                } else {
                                                    DataService.getLaunchUrl(
                                                        homeworkId = homework.homeworkEntryId,
                                                        materialId = mat.uuid,
                                                        onError = { err ->
                                                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                                        }
                                                    ) { url ->
                                                        webViewDialogLive.postValue {
                                                            WebViewDialog(url) {
                                                                webViewDialogLive.postValue(null)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.MenuBook,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = mat.title,
                                                style = MaterialTheme.typography.labelSmall,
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
        }
    }
}
