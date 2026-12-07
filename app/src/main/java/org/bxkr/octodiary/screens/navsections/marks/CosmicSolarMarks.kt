package org.bxkr.octodiary.screens.navsections.marks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay
import org.bxkr.octodiary.DataService
import org.bxkr.octodiary.LocalActivity
import org.bxkr.octodiary.R
import org.bxkr.octodiary.audio.CosmicSound
import org.bxkr.octodiary.audio.rememberSoundPlayer
import org.bxkr.octodiary.components.MarkComp
import org.bxkr.octodiary.contentDependentActionLive
import org.bxkr.octodiary.formatToHumanDay
import org.bxkr.octodiary.getMarkConfig
import org.bxkr.octodiary.models.events.Mark.MarkCompanion.fromMarkListDate
import org.bxkr.octodiary.parseFromDayOrNull
import org.bxkr.octodiary.parseSimpleLongDateOrNull
import org.bxkr.octodiary.ui.cosmic.KineticLetterText
import org.bxkr.octodiary.ui.cosmic.LiquidGlassButton
import org.bxkr.octodiary.ui.cosmic.LiquidGlassCard
import org.bxkr.octodiary.ui.cosmic.LiquidGlassDivider
import org.bxkr.octodiary.ui.cosmic.LiquidGlassIconButton
import org.bxkr.octodiary.ui.cosmic.LiquidGlassPill
import org.bxkr.octodiary.ui.cosmic.OrganicAppear
import org.bxkr.octodiary.ui.theme.amoled.LocalAmoledGlow
import java.util.Locale
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import org.bxkr.octodiary.FeaturePrefs
import org.bxkr.octodiary.ui.cosmic.BlackHoleStarfieldCanvas
import org.bxkr.octodiary.ui.cosmic.LocalGyroTilt
import org.bxkr.octodiary.ui.cosmic.RubberMass
import org.bxkr.octodiary.ui.cosmic.computeRubberPull
import kotlin.math.hypot
import org.bxkr.octodiary.demoScheduleDate
import org.bxkr.octodiary.isDemo
import org.bxkr.octodiary.parseFromDay
import java.util.Date
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val REALTIME_TICK_MS = 60_000L

@Composable
fun CosmicSolarMarks(
    onOpenSubjectTab: (Long) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val isDemo = context.isDemo
    val soundPlayer = rememberSoundPlayer()
    val filterState = remember { mutableStateOf(DateMarkFilterType.ByUpdated) }
    var selectedCluster by remember { mutableStateOf<SubjectPlanetCluster?>(null) }
    var inspectedEmptyPlanet by remember { mutableStateOf<Pair<SolarPlanet, Double>?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val activity = LocalActivity.current
    var isResumed by remember(activity) {
        mutableStateOf(activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, _ ->
            isResumed = activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        activity.lifecycle.addObserver(observer)
        onDispose { activity.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        contentDependentActionLive.postValue { DateMarkFilter(state = filterState) }
    }
    LaunchedEffect(isResumed) {
        if (isResumed) {
            nowMillis = System.currentTimeMillis()
            while (true) {
                delay(REALTIME_TICK_MS)
                nowMillis = System.currentTimeMillis()
            }
        }
    }

    // Strictly TODAY'S marks (in demo mode fallback to latest demo mark date if today has none)
    val todayMarks = remember(DataService.marksDate, filterState.value, isDemo) {
        val all = DataService.marksDate.payload
        val strictToday = filterTodayMarks(all, if (isDemo) demoScheduleDate else Date())
        val resolved = if (strictToday.isEmpty() && isDemo && all.isNotEmpty()) {
            val latestDay = all.maxOfOrNull { it.lessonDate.take(10) } ?: ""
            all.filter { it.lessonDate.startsWith(latestDay) }
        } else strictToday
        resolved.sortedByDescending {
            when (filterState.value) {
                DateMarkFilterType.ByUpdated -> it.updatedAt.parseSimpleLongDateOrNull()?.time ?: 0L
                DateMarkFilterType.ByLessonDate -> it.lessonDate.parseFromDayOrNull()?.time ?: 0L
            }
        }
    }

    val clusters = remember(todayMarks) {
        buildSolarSystemClusters(todayMarks, seed = 202607L)
    }
    val clusterByPlanet = remember(clusters) {
        clusters.associateBy { it.planet }
    }
    val realTimeAngles = remember(nowMillis) {
        computeRealTimePlanetAngles(nowMillis)
    }

    // Interactive satellite camera (pinch-to-zoom & pan + double-tap reset) + Black Hole + Gyro + Rubber Physics
    val featureConfig by FeaturePrefs.state(context).collectAsState()
    val gyroTilt = LocalGyroTilt.current
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var blackHolePos by remember { mutableStateOf<Offset?>(null) }
    var blackHoleActive by remember { mutableStateOf(false) }

    // Heavy rubber-band Sun pull state
    var sunRawDrag by remember { mutableStateOf(Offset.Zero) }
    var isSunDragging by remember { mutableStateOf(false) }
    val planetDrags = remember { mutableStateMapOf<SolarPlanet, Offset>() }

    val eightPlanets = remember {
        listOf(
            SolarPlanet.Mercury,
            SolarPlanet.Venus,
            SolarPlanet.Earth,
            SolarPlanet.Mars,
            SolarPlanet.Jupiter,
            SolarPlanet.Saturn,
            SolarPlanet.Uranus,
            SolarPlanet.Neptune,
        )
    }
    val asteroidParticles = remember {
        val rng = Random(4209)
        List(72) {
            Triple(
                rng.nextFloat() * 2f * kotlin.math.PI.toFloat(),
                0.44f + rng.nextFloat() * 0.055f,
                0.8f + rng.nextFloat() * 1.1f
            )
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 86.dp)
            .pointerInput(featureConfig.interactiveEffectsEnabled) {
                if (!featureConfig.interactiveEffectsEnabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    blackHolePos = down.position
                    blackHoleActive = true
                    while (true) {
                        val ev = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                        if (ch == null || !ch.pressed) break
                        blackHolePos = ch.position
                    }
                    blackHoleActive = false
                }
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    zoomScale = (zoomScale * zoom).coerceIn(0.85f, 2.6f)
                    panOffset = Offset(
                        x = (panOffset.x + pan.x).coerceIn(-400f, 400f),
                        y = (panOffset.y + pan.y).coerceIn(-400f, 400f)
                    )
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        zoomScale = 1f
                        panOffset = Offset.Zero
                    }
                )
            }
    ) {
        val density = LocalDensity.current
        val maxWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val maxHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val sunGyroX = gyroTilt.x * with(density) { 5.dp.toPx() }
        val sunGyroY = gyroTilt.y * with(density) { 5.dp.toPx() }

        val sunMaxStretchPx = with(density) { RubberMass.Sun.maxStretchDp.dp.toPx() }
        val targetSunPull = if (featureConfig.rubberPhysicsEnabled && isSunDragging) {
            Offset(
                computeRubberPull(sunRawDrag.x, sunMaxStretchPx, RubberMass.Sun.resistance),
                computeRubberPull(sunRawDrag.y, sunMaxStretchPx, RubberMass.Sun.resistance)
            )
        } else Offset.Zero
        val animSunPullX by animateFloatAsState(
            targetValue = targetSunPull.x,
            animationSpec = spring(dampingRatio = RubberMass.Sun.damping, stiffness = RubberMass.Sun.stiffness),
            label = "sun_rubber_x"
        )
        val animSunPullY by animateFloatAsState(
            targetValue = targetSunPull.y,
            animationSpec = spring(dampingRatio = RubberMass.Sun.damping, stiffness = RubberMass.Sun.stiffness),
            label = "sun_rubber_y"
        )

        val cx = maxWidthPx * 0.5f + panOffset.x + sunGyroX
        val cy = maxHeightPx * 0.5f + panOffset.y + sunGyroY
        val sunCenterX = cx + animSunPullX
        val sunCenterY = cy + animSunPullY
        val systemRadius = (minOf(maxWidthPx, maxHeightPx) * 0.45f * zoomScale)
            .coerceAtLeast(with(density) { 100.dp.toPx() })

        // Normalized orbital radii for Mercury..Neptune (with Asteroid Belt gap between Mars & Jupiter)
        val orbitFractions = floatArrayOf(0.19f, 0.27f, 0.35f, 0.43f, 0.57f, 0.71f, 0.84f, 0.96f)

        // Black Hole interactive starfield behind orbits
        BlackHoleStarfieldCanvas(
            wellPosition = blackHolePos,
            wellActive = blackHoleActive,
            gyroTilt = gyroTilt,
            enabled = featureConfig.interactiveEffectsEnabled
        )

        // Satellite deep-space canvas: azimuth grid, 8 orbits, Asteroid Belt, Sun
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@Canvas

            // 1. Satellite azimuth degree ring ticks at outer perimeter
            val outerRingR = systemRadius * 1.02f
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = outerRingR,
                center = Offset(cx, cy),
                style = Stroke(width = 0.8f)
            )
            for (deg in 0 until 360 step 15) {
                val rad = Math.toRadians(deg.toDouble())
                val tickLen = if (deg % 90 == 0) 9f else if (deg % 45 == 0) 6f else 3f
                val alpha = if (deg % 90 == 0) 0.35f else 0.14f
                drawLine(
                    color = Color.White.copy(alpha = alpha),
                    start = Offset(cx + (kotlin.math.cos(rad) * outerRingR).toFloat(), cy + (kotlin.math.sin(rad) * outerRingR).toFloat()),
                    end = Offset(
                        cx + (kotlin.math.cos(rad) * (outerRingR + tickLen)).toFloat(),
                        cy + (kotlin.math.sin(rad) * (outerRingR + tickLen)).toFloat()
                    ),
                    strokeWidth = 1.0f
                )
            }

            // 2. 8 elliptical/circular hairline planetary orbits
            orbitFractions.forEachIndexed { idx, frac ->
                val orbitR = systemRadius * frac
                val hasMarks = clusterByPlanet.containsKey(eightPlanets[idx])
                drawCircle(
                    color = Color.White.copy(alpha = if (hasMarks) 0.28f else 0.11f),
                    radius = orbitR,
                    center = Offset(cx, cy),
                    style = Stroke(width = if (hasMarks) 1.2f else 0.7f)
                )
            }

            // 3. Asteroid belt between Mars (0.43) and Jupiter (0.57)
            asteroidParticles.forEach { (angle, frac, rPx) ->
                val ar = systemRadius * (frac + 0.045f)
                drawCircle(
                    color = Color.White.copy(alpha = 0.22f),
                    radius = rPx,
                    center = Offset(cx + kotlin.math.cos(angle) * ar, cy + kotlin.math.sin(angle) * ar)
                )
            }

            // 4. Photorealistic Sun at center (with heavy rubber-band pull offset)
            val sunR = (systemRadius * 0.085f).coerceIn(14f, 34f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFF8DF),
                        Color(0xFFFFD578).copy(alpha = 0.75f),
                        Color(0xFFFF9B3A).copy(alpha = 0.20f),
                        Color.Transparent
                    ),
                    center = Offset(sunCenterX, sunCenterY),
                    radius = sunR * 2.4f
                ),
                radius = sunR * 2.4f,
                center = Offset(sunCenterX, sunCenterY)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFFFF), Color(0xFFFFE599), Color(0xFFFFB24A)),
                    center = Offset(sunCenterX, sunCenterY),
                    radius = sunR
                ),
                radius = sunR,
                center = Offset(sunCenterX, sunCenterY)
            )

            // Dashed orbital tethers for any planets currently being rubber-pulled
            eightPlanets.forEachIndexed { idx, planet ->
                val drag = planetDrags[planet]
                if (drag != null && (drag.x != 0f || drag.y != 0f)) {
                    val deg = realTimeAngles[planet] ?: (idx * 45.0)
                    val rad = Math.toRadians(deg - 90.0)
                    val orbitR = systemRadius * orbitFractions[idx]
                    val depthDp = (8f + idx * 1.5f).dp
                    val depthPx = with(density) { depthDp.toPx() }
                    val homeX = cx + (kotlin.math.cos(rad) * orbitR).toFloat() + gyroTilt.x * depthPx
                    val homeY = cy + (kotlin.math.sin(rad) * orbitR).toFloat() + gyroTilt.y * depthPx
                    drawLine(
                        color = Color.White.copy(alpha = 0.35f),
                        start = Offset(homeX, homeY),
                        end = Offset(homeX + drag.x, homeY + drag.y),
                        strokeWidth = 1.2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                }
            }
        }

        // Heavy-mass interactive Sun touch target
        val sunTouchSize = 54.dp
        val sunTouchPx = with(density) { sunTouchSize.toPx() }
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (sunCenterX - sunTouchPx * 0.5f).roundToInt(),
                        (sunCenterY - sunTouchPx * 0.5f).roundToInt()
                    )
                }
                .size(sunTouchSize)
                .clip(CircleShape)
                .pointerInput(featureConfig.rubberPhysicsEnabled) {
                    if (!featureConfig.rubberPhysicsEnabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var total = Offset.Zero
                        isSunDragging = true
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                            if (ch == null || !ch.pressed) break
                            total += ch.position - ch.previousPosition
                            sunRawDrag = total
                            ch.consume()
                        }
                        isSunDragging = false
                        sunRawDrag = Offset.Zero
                    }
                }
        )

        // 8 Real Planets positioned at exact real-time J2000 angles + 3D gyro + medium rubber pull
        eightPlanets.forEachIndexed { idx, planet ->
            key(planet) {
                val deg = realTimeAngles[planet] ?: (idx * 45.0)
                val rad = Math.toRadians(deg - 90.0)
                val orbitR = systemRadius * orbitFractions[idx]
                val depthPx = with(density) { (8f + idx * 1.5f).dp.toPx() }
                val homeX = cx + (kotlin.math.cos(rad) * orbitR).toFloat() + gyroTilt.x * depthPx
                val homeY = cy + (kotlin.math.sin(rad) * orbitR).toFloat() + gyroTilt.y * depthPx

                var rawPlanetDrag by remember(planet) { mutableStateOf(Offset.Zero) }
                var isDraggingPlanet by remember(planet) { mutableStateOf(false) }
                val planetMaxStretchPx = with(density) { RubberMass.Planet.maxStretchDp.dp.toPx() }
                val targetPlanetPull = if (featureConfig.rubberPhysicsEnabled && isDraggingPlanet) {
                    Offset(
                        computeRubberPull(rawPlanetDrag.x, planetMaxStretchPx, RubberMass.Planet.resistance),
                        computeRubberPull(rawPlanetDrag.y, planetMaxStretchPx, RubberMass.Planet.resistance)
                    )
                } else Offset.Zero
                val animPullX by animateFloatAsState(
                    targetValue = targetPlanetPull.x,
                    animationSpec = spring(dampingRatio = RubberMass.Planet.damping, stiffness = RubberMass.Planet.stiffness),
                    label = "planet_rubber_x"
                )
                val animPullY by animateFloatAsState(
                    targetValue = targetPlanetPull.y,
                    animationSpec = spring(dampingRatio = RubberMass.Planet.damping, stiffness = RubberMass.Planet.stiffness),
                    label = "planet_rubber_y"
                )
                LaunchedEffect(animPullX, animPullY) {
                    val cur = Offset(animPullX, animPullY)
                    if (cur == Offset.Zero) planetDrags.remove(planet) else planetDrags[planet] = cur
                }

                val px = homeX + animPullX
                val py = homeY + animPullY
                val lightAngleRad = atan2((sunCenterY - py).toDouble(), (sunCenterX - px).toDouble()).toFloat()

                val cluster = clusterByPlanet[planet]
                val planetDp = when (planet) {
                    SolarPlanet.Jupiter -> 28.dp
                    SolarPlanet.Saturn -> 26.dp
                    SolarPlanet.Earth, SolarPlanet.Venus -> 20.dp
                    SolarPlanet.Uranus, SolarPlanet.Neptune -> 22.dp
                    else -> 16.dp
                } * zoomScale.coerceIn(0.9f, 1.4f)

                val hitSizeDp = 52.dp
                val hitPx = with(density) { hitSizeDp.toPx() }
                val leftPx = (px - hitPx * 0.5f).roundToInt()
                val topPx = (py - hitPx * 0.5f).roundToInt()
                val touchSlopPx = with(density) { 8.dp.toPx() }

                Box(
                    modifier = Modifier
                        .offset { IntOffset(leftPx, topPx) }
                        .size(hitSizeDp)
                        .clip(CircleShape)
                        .pointerInput(planet, cluster, deg, featureConfig.rubberPhysicsEnabled) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                var totalDrag = Offset.Zero
                                var moved = false
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                                    if (ch == null || !ch.pressed) break
                                    val delta = ch.position - ch.previousPosition
                                    totalDrag += delta
                                    if (!moved && hypot(totalDrag.x, totalDrag.y) > touchSlopPx) {
                                        moved = true
                                        if (featureConfig.rubberPhysicsEnabled) {
                                            isDraggingPlanet = true
                                        }
                                    }
                                    if (moved && featureConfig.rubberPhysicsEnabled) {
                                        rawPlanetDrag = totalDrag
                                        ch.consume()
                                    }
                                }
                                isDraggingPlanet = false
                                rawPlanetDrag = Offset.Zero
                                if (!moved) {
                                    soundPlayer.play(CosmicSound.PlanetWhoosh)
                                    if (cluster != null) {
                                        selectedCluster = cluster
                                    } else {
                                        inspectedEmptyPlanet = planet to deg
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    SatellitePlanetSphere(
                        planet = planet,
                        lightAngleRad = lightAngleRad,
                        hasTodayMarks = cluster != null,
                        size = planetDp
                    )
                }

                // Satellite callout label for planets with TODAY'S marks
                if (cluster != null) {
                    val marksStr = cluster.marks.joinToString(", ") { it.value }
                    val labelLeft = (px + with(density) { 18.dp.toPx() }).coerceIn(
                        4f,
                        (maxWidthPx - with(density) { 126.dp.toPx() }).coerceAtLeast(4f)
                    )
                    val labelTop = (py - with(density) { 26.dp.toPx() }).coerceIn(4f, maxHeightPx - 40f)
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(labelLeft.roundToInt(), labelTop.roundToInt()) }
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xEB050505))
                            .border(0.85.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                            .clickable {
                                soundPlayer.play(CosmicSound.PlanetWhoosh)
                                selectedCluster = cluster
                            }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${cluster.subjectName.take(10)} · $marksStr",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Floating camera reset pill when zoomed or panned
        AnimatedVisibility(
            visible = zoomScale != 1f || panOffset != Offset.Zero,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 10.dp, end = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xEB050505))
                    .border(0.75.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                    .clickable {
                        soundPlayer.play(CosmicSound.SoftTap)
                        zoomScale = 1f
                        panOffset = Offset.Zero
                    }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "1.0×",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color.White
                )
            }
        }

        // Quiet telemetry pill at bottom (today's marks summary or satellite live status)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
                .clip(CircleShape)
                .background(Color(0xEB050505))
                .border(0.75.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            val statusText = if (todayMarks.isEmpty()) {
                "Сегодня оценок нет · Солнечная система онлайн"
            } else {
                "Оценки за сегодня: ${todayMarks.size} · пинч-зум активен"
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = Color.White.copy(alpha = 0.78f)
            )
        }
    }

    val activeCluster = selectedCluster
    if (activeCluster != null) {
        PlanetMarksDetailDialog(
            cluster = activeCluster,
            orbitPhase = 0.8f,
            onOpenSubject = {
                selectedCluster = null
                onOpenSubjectTab(activeCluster.subjectId)
            },
            onDismiss = {
                soundPlayer.play(CosmicSound.SoftTap)
                selectedCluster = null
            }
        )
    }

    val emptyPlanetInfo = inspectedEmptyPlanet
    if (emptyPlanetInfo != null) {
        val (planet, lonDeg) = emptyPlanetInfo
        Dialog(onDismissRequest = { inspectedEmptyPlanet = null }) {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    SatellitePlanetSphere(
                        planet = planet,
                        lightAngleRad = -0.7f,
                        hasTodayMarks = false,
                        size = 46.dp
                    )
                    Column {
                        Text(
                            text = planet.nameRu,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = String.format(Locale.US, "Гелиоцентр. долгота: %.1f°", lonDeg),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = Color.White.copy(alpha = 0.65f)
                        )
                        Text(
                            text = "Оценок за сегодня нет",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.50f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SatellitePlanetSphere(
    planet: SolarPlanet,
    lightAngleRad: Float,
    hasTodayMarks: Boolean,
    size: Dp,
) {
    val primary = Color(planet.primaryHex)
    val secondary = Color(planet.secondaryHex)
    val rim = Color(planet.rimHex)
    val sphereClip = remember { Path() }

    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = (minOf(w, h) * 0.36f).coerceAtLeast(2f)

        // Selection ring if graded today
        if (hasTodayMarks) {
            drawCircle(
                color = Color.White.copy(alpha = 0.85f),
                radius = r * 1.48f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.4f)
            )
        }

        // Back half of Saturn / Uranus rings
        if (planet.hasRings) {
            rotate(degrees = -18f, pivot = Offset(cx, cy)) {
                drawArc(
                    color = rim.copy(alpha = 0.42f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 1.70f, cy - r * 0.34f),
                    size = Size(r * 3.40f, r * 0.68f),
                    style = Stroke(width = (r * 0.24f).coerceAtLeast(1.2f))
                )
            }
        }

        // Lit side facing the Sun (lightAngleRad points from planet toward center Sun)
        val litOffsetX = kotlin.math.cos(lightAngleRad) * r * 0.42f
        val litOffsetY = kotlin.math.sin(lightAngleRad) * r * 0.42f
        sphereClip.reset()
        sphereClip.addOval(Rect(cx - r, cy - r, cx + r, cy + r))
        clipPath(sphereClip) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(rim, primary, secondary, Color(0xFF030406)),
                    center = Offset(cx + litOffsetX, cy + litOffsetY),
                    radius = (r * 1.45f).coerceAtLeast(1f)
                ),
                radius = r,
                center = Offset(cx, cy)
            )
            if (planet.hasBands) {
                for (b in -1..1) {
                    drawLine(
                        color = secondary.copy(alpha = 0.38f),
                        start = Offset(cx - r, cy + b * r * 0.30f),
                        end = Offset(cx + r, cy + b * r * 0.30f + r * 0.08f),
                        strokeWidth = (r * 0.14f).coerceAtLeast(0.8f)
                    )
                }
            }
            if (planet.hasStormSpot) {
                drawOval(
                    color = Color(0xFFD95B38).copy(alpha = 0.78f),
                    topLeft = Offset(cx - r * 0.18f, cy + r * 0.10f),
                    size = Size(r * 0.36f, r * 0.22f)
                )
            }
            if (planet == SolarPlanet.Earth) {
                drawOval(
                    color = Color(0xFF4AD991).copy(alpha = 0.48f),
                    topLeft = Offset(cx - r * 0.25f, cy - r * 0.20f),
                    size = Size(r * 0.55f, r * 0.45f)
                )
                drawOval(
                    color = Color.White.copy(alpha = 0.38f),
                    topLeft = Offset(cx - r * 0.50f, cy - r * 0.35f),
                    size = Size(r * 0.70f, r * 0.16f)
                )
            }
        }

        // Earth's tiny Moon
        if (planet == SolarPlanet.Earth) {
            drawCircle(
                color = Color(0xFFD6DCE5),
                radius = (r * 0.22f).coerceAtLeast(1.5f),
                center = Offset(cx + r * 1.45f, cy - r * 0.95f)
            )
        }

        // Front half of Saturn / Uranus rings
        if (planet.hasRings) {
            rotate(degrees = -18f, pivot = Offset(cx, cy)) {
                drawArc(
                    color = rim.copy(alpha = 0.85f),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 1.70f, cy - r * 0.34f),
                    size = Size(r * 3.40f, r * 0.68f),
                    style = Stroke(width = (r * 0.22f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubjectPlanetClusterNode(
    cluster: SubjectPlanetCluster,
    orbitPhase: Float,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "planet_press"
    )

    val planet = cluster.planet
    val planetSize = (92f * planet.sizeMultiplier).dp

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.Center) {
            ProceduralPlanetCanvas(
                planet = planet,
                phase = orbitPhase + cluster.orbitIndex,
                size = planetSize
            )

            // Orbiting mark pearls right across/around the planet rim
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                cluster.marks.take(6).forEach { m ->
                    PlanetMarkPearl(
                        value = m.value,
                        weight = m.weight,
                        accent = Color(planet.rimHex)
                    )
                }
                if (cluster.marks.size > 6) {
                    PlanetMarkPearl(
                        value = "+${cluster.marks.size - 6}",
                        weight = 1,
                        accent = Color.White
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        LiquidGlassPill(
            selected = false,
            accentGlow = Color(planet.primaryHex),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
            onClick = null
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = cluster.subjectName,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${planet.nameRu} • ${cluster.marks.size}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color(planet.rimHex).copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun PlanetMarkPearl(
    value: String,
    weight: Int,
    accent: Color,
) {
    val gradeColor = when (value.trim()) {
        "5" -> Color(0xFF69F0AE)
        "4" -> Color(0xFF7AD7FF)
        "3" -> Color(0xFFFFCB6B)
        "2", "1" -> Color(0xFFFF6B81)
        else -> accent
    }
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color(0xE805080E))
            .border(1.2.dp, gradeColor.copy(alpha = 0.85f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                ),
                color = gradeColor
            )
            if (weight > 1) {
                Text(
                    text = weight.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = Color.White.copy(alpha = 0.82f),
                    modifier = Modifier.padding(start = 1.dp)
                )
            }
        }
    }
}

@Composable
fun ProceduralPlanetCanvas(
    planet: SolarPlanet,
    phase: Float,
    size: Dp,
) {
    val primary = Color(planet.primaryHex)
    val secondary = Color(planet.secondaryHex)
    val rim = Color(planet.rimHex)
    val sphereClip = remember { Path() }

    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        if (w <= 1f || h <= 1f) return@Canvas
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = (minOf(w, h) * 0.38f).coerceAtLeast(1f)

        // Atmospheric corona glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    rim.copy(alpha = 0.30f),
                    primary.copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = r * 1.48f
            ),
            radius = r * 1.48f,
            center = Offset(cx, cy)
        )

        // Back half of planetary rings (behind sphere)
        if (planet.hasRings) {
            rotate(degrees = -18f, pivot = Offset(cx, cy)) {
                drawArc(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            rim.copy(alpha = 0.45f),
                            primary.copy(alpha = 0.32f),
                            Color.Transparent
                        )
                    ),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 1.55f, cy - r * 0.34f),
                    size = Size(r * 3.10f, r * 0.68f),
                    style = Stroke(width = r * 0.22f)
                )
            }
        }

        // Planetary body with clipped surface features
        sphereClip.reset()
        sphereClip.addOval(Rect(cx - r, cy - r, cx + r, cy + r))
        clipPath(sphereClip) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(rim, primary, secondary, Color(0xFF04060A)),
                    center = Offset(cx - r * 0.34f, cy - r * 0.34f),
                    radius = r * 1.45f
                ),
                radius = r,
                center = Offset(cx, cy)
            )

            if (planet.hasBands) {
                for (band in -2..2) {
                    val by = cy + band * (r * 0.26f) + sin(phase + band) * 2.5f
                    drawLine(
                        color = secondary.copy(alpha = 0.32f),
                        start = Offset(cx - r, by),
                        end = Offset(cx + r, by + r * 0.08f),
                        strokeWidth = r * 0.14f
                    )
                }
            }

            if (planet.hasCraters) {
                drawCircle(
                    color = secondary.copy(alpha = 0.42f),
                    radius = r * 0.17f,
                    center = Offset(cx - r * 0.22f, cy + r * 0.12f)
                )
                drawCircle(
                    color = secondary.copy(alpha = 0.34f),
                    radius = r * 0.11f,
                    center = Offset(cx + r * 0.28f, cy - r * 0.24f)
                )
                drawCircle(
                    color = rim.copy(alpha = 0.22f),
                    radius = r * 0.09f,
                    center = Offset(cx + r * 0.12f, cy + r * 0.34f)
                )
            }

            if (planet.hasStormSpot) {
                drawOval(
                    color = Color(0xFFD95B38).copy(alpha = 0.72f),
                    topLeft = Offset(cx - r * 0.15f, cy + r * 0.12f),
                    size = Size(r * 0.36f, r * 0.20f)
                )
            }

            // Earth cloud swirl wisps
            if (planet == SolarPlanet.Earth) {
                drawOval(
                    color = Color.White.copy(alpha = 0.36f),
                    topLeft = Offset(cx - r * 0.55f, cy - r * 0.28f),
                    size = Size(r * 0.78f, r * 0.18f)
                )
                drawOval(
                    color = Color(0xFF56E39F).copy(alpha = 0.35f),
                    topLeft = Offset(cx - r * 0.10f, cy - r * 0.06f),
                    size = Size(r * 0.55f, r * 0.44f)
                )
            }
        }

        // Specular atmosphere rim highlight
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.55f),
                    rim.copy(alpha = 0.22f),
                    Color.Transparent
                ),
                start = Offset(cx - r, cy - r),
                end = Offset(cx + r, cy + r)
            ),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 1.6f)
        )

        // Front half of planetary rings (passing across the planet equator!)
        if (planet.hasRings) {
            rotate(degrees = -18f, pivot = Offset(cx, cy)) {
                drawArc(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            rim.copy(alpha = 0.85f),
                            Color.White.copy(alpha = 0.65f),
                            rim.copy(alpha = 0.85f),
                            Color.Transparent
                        )
                    ),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 1.55f, cy - r * 0.34f),
                    size = Size(r * 3.10f, r * 0.68f),
                    style = Stroke(width = r * 0.18f, cap = StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
private fun SolarCoronaSunEmblem(phase: Float, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        if (this.size.width <= 1f || this.size.height <= 1f) return@Canvas
        val r = (minOf(this.size.width, this.size.height) * 0.45f).coerceAtLeast(1f)
        val c = Offset(this.size.width * 0.5f, this.size.height * 0.5f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF5CC),
                    Color(0xFFFFC14D),
                    Color(0xFFFF7D29).copy(alpha = 0.25f),
                    Color.Transparent
                ),
                center = c,
                radius = (r * (1.05f + 0.10f * sin(phase * 2f))).coerceAtLeast(1f)
            ),
            radius = r * 1.15f,
            center = c
        )
        drawCircle(
            color = Color(0xFFFFF4D1),
            radius = r * 0.48f,
            center = c
        )
    }
}

@Composable
private fun PlanetMarksDetailDialog(
    cluster: SubjectPlanetCluster,
    orbitPhase: Float,
    onOpenSubject: () -> Unit,
    onDismiss: () -> Unit,
) {
    val anim = remember(cluster.subjectId) { Animatable(0f) }
    LaunchedEffect(cluster.subjectId) {
        anim.snapTo(0f)
        anim.animateTo(
            1f,
            spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow)
        )
    }
    val planet = cluster.planet
    val planetColor = Color(planet.primaryHex)
    val markConfig = getMarkConfig()

    val numericAvg = remember(cluster.marks) {
        val pairs = cluster.marks.mapNotNull { m ->
            val v = m.value.toIntOrNull() ?: return@mapNotNull null
            v to m.weight.coerceAtLeast(1)
        }
        if (pairs.isEmpty()) null
        else {
            val wSum = pairs.sumOf { it.second }
            val total = pairs.sumOf { it.first * it.second }
            String.format(Locale.US, "%.2f", total.toDouble() / wSum.toDouble())
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.84f * anim.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 16.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 640.dp)
                    .graphicsLayer {
                        val s = 0.48f + 0.52f * anim.value
                        scaleX = s
                        scaleY = s
                        alpha = anim.value.coerceIn(0f, 1f)
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                accentGlow = planetColor,
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            ProceduralPlanetCanvas(planet = planet, phase = orbitPhase, size = 68.dp)
                            Column {
                                Text(
                                    text = planet.nameRu,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.62f)
                                )
                                KineticLetterText(
                                    text = cluster.subjectName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    triggerKey = cluster.subjectId
                                )
                                if (numericAvg != null) {
                                    Text(
                                        text = "${stringResource(R.string.overall_gpa)}: $numericAvg",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                        LiquidGlassIconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close))
                        }
                    }

                    LiquidGlassDivider(accentGlow = planetColor)

                    cluster.marks.forEachIndexed { idx, mark ->
                        OrganicAppear(visible = true, index = idx + 1) {
                            LiquidGlassCard(
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                accentGlow = planetColor
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        MarkComp(
                                            mark = fromMarkListDate(mark),
                                            subjectId = mark.subjectId,
                                            markConfig = markConfig
                                        )
                                        Column(Modifier.padding(start = 6.dp)) {
                                            Text(
                                                text = mark.controlFormName.ifBlank { stringResource(R.string.marks) },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = Color.White
                                            )
                                            val lessonDateStr = mark.lessonDate.parseFromDayOrNull()?.formatToHumanDay() ?: mark.lessonDate
                                            Text(
                                                text = lessonDateStr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.65f)
                                            )
                                        }
                                    }
                                    if (mark.comment.isNotBlank()) {
                                        Icon(
                                            Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.80f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    LiquidGlassButton(
                        text = stringResource(R.string.open_subject_marks),
                        modifier = Modifier.fillMaxWidth(),
                        accentGlow = planetColor,
                        onClick = onOpenSubject
                    )
                }
            }
        }
    }
}
