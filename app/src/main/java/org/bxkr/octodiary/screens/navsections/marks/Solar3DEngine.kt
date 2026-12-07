package org.bxkr.octodiary.screens.navsections.marks

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

data class Camera3D(
    val yawDeg: Float = 24f,
    val pitchDeg: Float = 36f,
    val zoom: Float = 1.0f,
)

data class ProjectedPoint(
    val x: Float,
    val y: Float,
    val z: Float,
    val scale: Float,
)

data class Star3D(
    val x: Float,
    val y: Float,
    val z: Float,
    val radiusPx: Float,
    val alpha: Float,
)

fun generateStarSphere3D(
    count: Int = 260,
    seed: Long = 20265001L,
): List<Star3D> {
    val rng = Random(seed)
    return List(count) {
        val theta = rng.nextFloat() * 2f * PI.toFloat()
        val u = rng.nextFloat() * 2f - 1f
        val sinPhi = kotlin.math.sqrt((1f - u * u).coerceAtLeast(0f))
        Star3D(
            x = sinPhi * cos(theta),
            y = u,
            z = sinPhi * sin(theta),
            radiusPx = 0.7f + rng.nextFloat() * 1.6f,
            alpha = 0.22f + rng.nextFloat() * 0.65f
        )
    }
}

/**
 * Projects a 3D world point (x, y, z) through orbital camera [yawDeg] (Y-axis) and [pitchDeg] (X-axis)
 * with mild perspective foreshortening.
 */
fun projectPoint3D(
    x: Float,
    y: Float,
    z: Float,
    yawDeg: Float,
    pitchDeg: Float,
    cx: Float,
    cy: Float,
    baseScale: Float = 1f,
): ProjectedPoint {
    val yaw = Math.toRadians(yawDeg.toDouble())
    val pitch = Math.toRadians(pitchDeg.toDouble())
    val cosY = cos(yaw).toFloat()
    val sinY = sin(yaw).toFloat()
    val cosP = cos(pitch).toFloat()
    val sinP = sin(pitch).toFloat()

    // Rotate around Y (yaw)
    val rx = x * cosY - z * sinY
    val rz0 = x * sinY + z * cosY
    // Rotate around X (pitch)
    val ry = y * cosP - rz0 * sinP
    val rz = y * sinP + rz0 * cosP

    val camDist = (baseScale * 3.4f).coerceAtLeast(220f)
    val persp = (camDist / (camDist - rz).coerceAtLeast(camDist * 0.25f)).coerceIn(0.45f, 2.2f)
    return ProjectedPoint(
        x = cx + rx * persp,
        y = cy + ry * persp,
        z = rz,
        scale = persp
    )
}

/**
 * Projects a unit-sphere star (starX, starY, starZ) into screen space using the exact same
 * camera yaw/pitch so the starfield rotates coherently when orbiting any planet from any side.
 * Returns null if the star is behind the camera hemisphere.
 */
fun projectStarSphere3D(
    starX: Float,
    starY: Float,
    starZ: Float,
    yawDeg: Float,
    pitchDeg: Float,
    width: Float,
    height: Float,
): ProjectedPoint? {
    val yaw = Math.toRadians(yawDeg.toDouble())
    val pitch = Math.toRadians(pitchDeg.toDouble())
    val cosY = cos(yaw).toFloat()
    val sinY = sin(yaw).toFloat()
    val cosP = cos(pitch).toFloat()
    val sinP = sin(pitch).toFloat()

    val rx = starX * cosY - starZ * sinY
    val rz0 = starX * sinY + starZ * cosY
    val ry = starY * cosP - rz0 * sinP
    val rz = starY * sinP + rz0 * cosP

    if (rz < -0.15f) return null
    val fov = maxOf(width, height) * 0.62f
    val denom = (1.15f + rz).coerceAtLeast(0.35f)
    val sx = width * 0.5f + (rx / denom) * fov
    val sy = height * 0.5f + (ry / denom) * fov
    if (sx < -24f || sx > width + 24f || sy < -24f || sy > height + 24f) return null
    return ProjectedPoint(x = sx, y = sy, z = rz, scale = (1f / denom).coerceIn(0.45f, 1.5f))
}

/**
 * High-detail procedural 3D planet renderer with dynamic solar terminator lighting,
 * rotating surface bands/continents/craters, atmospheric rim glow, and split 3D rings.
 */
fun DrawScope.drawDetailedPlanet3D(
    planet: SolarPlanet,
    center: Offset,
    radiusPx: Float,
    sunScreenPos: Offset,
    yawDeg: Float,
    pitchDeg: Float,
    spinDeg: Float,
) {
    if (radiusPx <= 1.2f) return
    val r = radiusPx
    val primary = Color(planet.primaryHex)
    val secondary = Color(planet.secondaryHex)
    val rim = Color(planet.rimHex)

    // Light direction from planet toward Sun in screen plane
    val ldx = sunScreenPos.x - center.x
    val ldy = sunScreenPos.y - center.y
    val lLen = hypot(ldx, ldy).coerceAtLeast(1f)
    val ux = ldx / lLen
    val uy = ldy / lLen
    val lightSpot = Offset(center.x + ux * r * 0.42f, center.y + uy * r * 0.42f)

    // Back half of 3D Saturn / Uranus rings (drawn behind sphere)
    if (planet.hasRings) {
        drawRingArc3D(center, r, pitchDeg, frontHalf = false, rim = rim)
    }

    // Subtle atmospheric outer corona
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(rim.copy(alpha = 0.28f), Color.Transparent),
            center = center,
            radius = r * 1.38f
        ),
        radius = r * 1.38f,
        center = center
    )

    val spherePath = Path().apply {
        addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
    }

    clipPath(spherePath) {
        // Base 3D shaded sphere
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(rim, primary, secondary, Color(0xFF040507)),
                center = lightSpot,
                radius = r * 1.65f
            ),
            radius = r,
            center = center
        )

        val phase = ((yawDeg + spinDeg) % 360f) / 360f
        val pitchShift = (pitchDeg / 90f) * r * 0.25f

        // Procedural atmospheric bands (Jupiter, Saturn, Venus, Neptune)
        if (planet.hasBands) {
            val bandCount = if (planet == SolarPlanet.Jupiter) 7 else 5
            for (b in 0 until bandCount) {
                val frac = -0.68f + (b.toFloat() / (bandCount - 1).coerceAtLeast(1)) * 1.36f
                val by = center.y + frac * r * 0.72f + pitchShift * 0.35f
                val bandAlpha = if (b % 2 == 0) 0.22f else 0.14f
                drawLine(
                    color = if (b % 2 == 0) secondary.copy(alpha = bandAlpha) else rim.copy(alpha = bandAlpha),
                    start = Offset(center.x - r * 1.1f, by),
                    end = Offset(center.x + r * 1.1f, by),
                    strokeWidth = (r * 0.14f).coerceAtLeast(1.2f)
                )
            }
        }

        // Great Red Spot for Jupiter (rotates with camera yaw + planet spin)
        if (planet.hasStormSpot) {
            val spotX = center.x + sin((phase * 2f * PI).toFloat()) * r * 0.56f
            val spotY = center.y + r * 0.28f + pitchShift * 0.3f
            if (cos((phase * 2f * PI).toFloat()) > -0.2f) {
                drawOval(
                    color = Color(0xFFD66A4A).copy(alpha = 0.78f),
                    topLeft = Offset(spotX - r * 0.22f, spotY - r * 0.12f),
                    size = Size(r * 0.44f, r * 0.24f)
                )
            }
        }

        // Earth continents, specular ocean glint, clouds & polar caps
        if (planet == SolarPlanet.Earth) {
            val shift = sin((phase * 2f * PI).toFloat()) * r * 0.55f
            drawCircle(
                color = Color.White.copy(alpha = 0.24f),
                radius = r * 0.26f,
                center = Offset(center.x + ux * r * 0.34f, center.y + uy * r * 0.34f)
            )
            drawOval(
                color = Color(0xFF3DA668).copy(alpha = 0.72f),
                topLeft = Offset(center.x - r * 0.45f + shift, center.y - r * 0.32f),
                size = Size(r * 0.55f, r * 0.42f)
            )
            drawOval(
                color = Color(0xFF4FB874).copy(alpha = 0.62f),
                topLeft = Offset(center.x + r * 0.05f - shift * 0.7f, center.y + r * 0.04f),
                size = Size(r * 0.42f, r * 0.36f)
            )
            // Polar ice cap
            drawOval(
                color = Color.White.copy(alpha = 0.88f),
                topLeft = Offset(center.x - r * 0.42f, center.y - r * 0.96f),
                size = Size(r * 0.84f, r * 0.24f)
            )
        }

        // Craters for Mercury / Mars / Pluto
        if (planet.hasCraters && r >= 8f) {
            val craters = listOf(
                Triple(-0.32f, -0.22f, 0.16f),
                Triple(0.24f, 0.18f, 0.20f),
                Triple(-0.14f, 0.36f, 0.12f),
                Triple(0.36f, -0.28f, 0.11f),
            )
            craters.forEach { (cxF, cyF, crF) ->
                val cr = r * crF
                val cPos = Offset(center.x + cxF * r + sin((phase * 2f * PI).toFloat()) * r * 0.25f, center.y + cyF * r)
                drawCircle(color = Color.Black.copy(alpha = 0.34f), radius = cr, center = cPos)
                drawCircle(
                    color = rim.copy(alpha = 0.38f),
                    radius = cr,
                    center = cPos,
                    style = Stroke(width = (r * 0.035f).coerceAtLeast(0.8f))
                )
            }
        }

        // Deep 3D terminator shadow on the unlit hemisphere
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.28f),
                    Color.Black.copy(alpha = 0.88f)
                ),
                center = lightSpot,
                radius = r * 1.38f
            ),
            radius = r,
            center = center
        )
    }

    // Crisp Fresnel rim crescent
    drawCircle(
        color = rim.copy(alpha = 0.58f),
        radius = r,
        center = center,
        style = Stroke(width = (r * 0.045f).coerceIn(0.8f, 2.0f))
    )

    // Front half of 3D rings (drawn in front of planet sphere)
    if (planet.hasRings) {
        drawRingArc3D(center, r, pitchDeg, frontHalf = true, rim = rim)
    }
}

private fun DrawScope.drawRingArc3D(
    center: Offset,
    planetRadius: Float,
    pitchDeg: Float,
    frontHalf: Boolean,
    rim: Color,
) {
    val tiltAspect = (sin(Math.toRadians(pitchDeg.toDouble())).toFloat()).let {
        if (kotlin.math.abs(it) < 0.18f) 0.18f else kotlin.math.abs(it)
    }.coerceIn(0.18f, 0.75f)

    val outerRx = planetRadius * 2.25f
    val outerRy = outerRx * tiltAspect
    val innerRx = planetRadius * 1.52f
    val innerRy = innerRx * tiltAspect

    val startAngle = if (frontHalf) 0f else 180f
    rotate(degrees = -14f, pivot = center) {
        drawArc(
            color = rim.copy(alpha = if (frontHalf) 0.68f else 0.30f),
            startAngle = startAngle,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(center.x - outerRx, center.y - outerRy),
            size = Size(outerRx * 2f, outerRy * 2f),
            style = Stroke(width = (planetRadius * 0.22f).coerceAtLeast(1.6f))
        )
        // Cassini division inner ring
        drawArc(
            color = Color.White.copy(alpha = if (frontHalf) 0.38f else 0.16f),
            startAngle = startAngle,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(center.x - innerRx, center.y - innerRy),
            size = Size(innerRx * 2f, innerRy * 2f),
            style = Stroke(width = (planetRadius * 0.11f).coerceAtLeast(1.0f))
        )
        // Planet shadow cast onto back ring arc
        if (!frontHalf) {
            drawArc(
                color = Color.Black.copy(alpha = 0.65f),
                startAngle = 248f,
                sweepAngle = 44f,
                useCenter = false,
                topLeft = Offset(center.x - outerRx, center.y - outerRy),
                size = Size(outerRx * 2f, outerRy * 2f),
                style = Stroke(width = (planetRadius * 0.30f).coerceAtLeast(2.0f))
            )
        }
    }
}
