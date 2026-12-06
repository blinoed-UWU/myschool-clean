package org.bxkr.octodiary.screens.navsections.marks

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import kotlinx.coroutines.delay
import org.bxkr.octodiary.DataService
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CosmicSolarMarks(
    onOpenSubjectTab: (Long) -> Unit,
) {
    val glow = LocalAmoledGlow.current
    val soundPlayer = rememberSoundPlayer()
    val filterState = remember { mutableStateOf(DateMarkFilterType.ByUpdated) }
    var solarSeed by remember { mutableIntStateOf(DataService.marksDate.payload.size + 7) }
    var selectedCluster by remember { mutableStateOf<SubjectPlanetCluster?>(null) }

    LaunchedEffect(Unit) {
        contentDependentActionLive.postValue { DateMarkFilter(state = filterState) }
    }

    val sortedMarks = remember(DataService.marksDate, filterState.value) {
        DataService.marksDate.payload.sortedByDescending {
            when (filterState.value) {
                DateMarkFilterType.ByUpdated -> it.updatedAt.parseSimpleLongDateOrNull()?.time ?: 0L
                DateMarkFilterType.ByLessonDate -> it.lessonDate.parseFromDayOrNull()?.time ?: 0L
            }
        }
    }

    val clusters = remember(sortedMarks, solarSeed) {
        buildSolarSystemClusters(sortedMarks, solarSeed.toLong() * 48611L)
    }

    // Static orbital phase eliminates idle GPU redraws; interactive solar re-orbit uses spring transitions
    val orbitPhase = 0.8f

    if (clusters.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            LiquidGlassCard {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = Color(0xFFFFD070),
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    KineticLetterText(
                        text = stringResource(R.string.last_week_marks_are_shown),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            }
        }
        return
    }

    val overallAverage = remember(sortedMarks) {
        val nums = sortedMarks.mapNotNull { it.value.toDoubleOrNull() }
        if (nums.isEmpty()) "—" else String.format(Locale.US, "%.2f", nums.average())
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .padding(bottom = 86.dp)
    ) {
        val density = LocalDensity.current
        val maxWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val maxHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val cx = maxWidthPx * 0.5f
        val cy = maxHeightPx * 0.5f
        val maxOrbitR = (minOf(maxWidthPx, maxHeightPx) * 0.43f).coerceAtLeast(with(density) { 90.dp.toPx() })

        val twoRings = clusters.size > 7
        val innerCount = if (twoRings) (clusters.size + 1) / 2 else clusters.size
        val innerR = if (twoRings) maxOrbitR * 0.56f else maxOrbitR * 0.78f
        val outerR = maxOrbitR * 0.93f

        // Concentric circular orbit hairlines strictly centered on screen
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.13f),
                radius = innerR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.1f)
            )
            if (twoRings) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.10f),
                    radius = outerR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.0f)
                )
            }
        }

        // Quiet re-orbit button in top-right corner
        LiquidGlassIconButton(
            size = 34.dp,
            sound = CosmicSound.PlanetWhoosh,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp),
            onClick = { solarSeed++ }
        ) {
            Icon(
                Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.shuffle_planets),
                modifier = Modifier.size(16.dp)
            )
        }

        // Center Solar Core (overall average mark + count)
        val coreSizeDp = 82.dp
        val coreSizePx = with(density) { coreSizeDp.toPx() }
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (cx - coreSizePx * 0.5f).roundToInt(),
                        (cy - coreSizePx * 0.5f).roundToInt()
                    )
                }
                .size(coreSizeDp),
            contentAlignment = Alignment.Center
        ) {
            SolarCoronaSunEmblem(phase = orbitPhase, size = coreSizeDp)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = overallAverage,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color(0xFF0A0D12)
                )
                Text(
                    text = "${sortedMarks.size}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color(0xCC0A0D12)
                )
            }
        }

        // Orbital subject planets around the center circle
        val nodeW = if (twoRings) 78.dp else 92.dp
        val nodeH = if (twoRings) 78.dp else 90.dp
        val nodeWPx = with(density) { nodeW.toPx() }
        val nodeHPx = with(density) { nodeH.toPx() }

        clusters.forEachIndexed { idx, cluster ->
            val onInner = !twoRings || idx < innerCount
            val ringIdx = if (onInner) idx else idx - innerCount
            val ringTotal = if (onInner) innerCount.coerceAtLeast(1) else (clusters.size - innerCount).coerceAtLeast(1)
            val orbitR = if (onInner) innerR else outerR
            val angleOffset = if (onInner) -PI / 2.0 else (-PI / 2.0 + PI / ringTotal)
            val angle = angleOffset + (2.0 * PI * ringIdx / ringTotal)

            val px = cx + (cos(angle) * orbitR).toFloat()
            val py = cy + (sin(angle) * orbitR).toFloat()
            val leftPx = (px - nodeWPx * 0.5f).coerceIn(0f, (maxWidthPx - nodeWPx).coerceAtLeast(0f))
            val topPx = (py - nodeHPx * 0.5f).coerceIn(0f, (maxHeightPx - nodeHPx).coerceAtLeast(0f))

            CompactOrbitPlanetNode(
                cluster = cluster,
                orbitPhase = orbitPhase,
                planetDp = if (twoRings) 42.dp else 50.dp,
                modifier = Modifier
                    .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                    .size(nodeW, nodeH),
                onClick = {
                    soundPlayer.play(CosmicSound.PlanetWhoosh)
                    selectedCluster = cluster
                }
            )
        }
    }

    val activeCluster = selectedCluster
    if (activeCluster != null) {
        PlanetMarksDetailDialog(
            cluster = activeCluster,
            orbitPhase = orbitPhase,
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
}

@Composable
private fun CompactOrbitPlanetNode(
    cluster: SubjectPlanetCluster,
    orbitPhase: Float,
    planetDp: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy),
        label = "planet_press"
    )
    val marksPreview = remember(cluster.marks) {
        cluster.marks.take(3).joinToString("·") { it.value } +
            if (cluster.marks.size > 3) "+" else ""
    }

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
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            ProceduralPlanetCanvas(
                planet = cluster.planet,
                phase = orbitPhase,
                size = planetDp
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xE60B0F17))
                    .border(0.75.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = marksPreview,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color.White,
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = cluster.subjectName,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = Color.White.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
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
                                    color = Color(planet.rimHex)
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
                                        color = planetColor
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
                                            tint = Color(planet.rimHex),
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
