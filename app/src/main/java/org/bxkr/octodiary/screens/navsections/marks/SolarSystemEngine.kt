package org.bxkr.octodiary.screens.navsections.marks

import org.bxkr.octodiary.models.marklistdate.Mark
import kotlin.random.Random

enum class SolarPlanet(
    val nameRu: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val rimHex: Long,
    val hasRings: Boolean = false,
    val hasBands: Boolean = false,
    val hasCraters: Boolean = false,
    val hasStormSpot: Boolean = false,
    val sizeMultiplier: Float = 1.0f,
) {
    Mercury(
        nameRu = "Меркурий",
        primaryHex = 0xFFB8C0CC,
        secondaryHex = 0xFF6B7482,
        rimHex = 0xFFE4EAF2,
        hasCraters = true,
        sizeMultiplier = 0.84f
    ),
    Venus(
        nameRu = "Венера",
        primaryHex = 0xFFF2CF88,
        secondaryHex = 0xFFC58A48,
        rimHex = 0xFFFFEBC2,
        hasBands = true,
        sizeMultiplier = 0.94f
    ),
    Earth(
        nameRu = "Земля",
        primaryHex = 0xFF4CA8FF,
        secondaryHex = 0xFF1A4F8B,
        rimHex = 0xFFAEE2FF,
        hasCraters = false,
        sizeMultiplier = 0.98f
    ),
    Mars(
        nameRu = "Марс",
        primaryHex = 0xFFEC7452,
        secondaryHex = 0xFF8C3121,
        rimHex = 0xFFFFB296,
        hasCraters = true,
        sizeMultiplier = 0.88f
    ),
    Jupiter(
        nameRu = "Юпитер",
        primaryHex = 0xFFE6BA8A,
        secondaryHex = 0xFFA46B48,
        rimHex = 0xFFFFE0BE,
        hasBands = true,
        hasStormSpot = true,
        sizeMultiplier = 1.18f
    ),
    Saturn(
        nameRu = "Сатурн",
        primaryHex = 0xFFF3DDA2,
        secondaryHex = 0xFFB3965B,
        rimHex = 0xFFFFF2CE,
        hasRings = true,
        hasBands = true,
        sizeMultiplier = 1.08f
    ),
    Uranus(
        nameRu = "Уран",
        primaryHex = 0xFF88EDFA,
        secondaryHex = 0xFF3E98AD,
        rimHex = 0xFFD2FAFF,
        hasRings = true,
        sizeMultiplier = 1.02f
    ),
    Neptune(
        nameRu = "Нептун",
        primaryHex = 0xFF567CFF,
        secondaryHex = 0xFF1E328A,
        rimHex = 0xFFA6BCFF,
        hasBands = true,
        sizeMultiplier = 1.00f
    ),
    Pluto(
        nameRu = "Плутон",
        primaryHex = 0xFFD1B7A1,
        secondaryHex = 0xFF725A4E,
        rimHex = 0xFFF0DFD1,
        hasCraters = true,
        sizeMultiplier = 0.82f
    ),
}

data class SubjectPlanetCluster(
    val subjectId: Long,
    val subjectName: String,
    val planet: SolarPlanet,
    val marks: List<Mark>,
    val orbitIndex: Int,
    val normalizedOrbitX: Float,
)

fun buildSolarSystemClusters(
    marks: List<Mark>,
    seed: Long,
): List<SubjectPlanetCluster> {
    if (marks.isEmpty()) return emptyList()
    val grouped = marks.groupBy { it.subjectId }
    val orderedGroups = grouped.entries
        .sortedByDescending { entry -> entry.value.maxOfOrNull { it.updatedAt } ?: "" }

    val rng = Random(seed)
    val corePlanets = listOf(
        SolarPlanet.Mercury,
        SolarPlanet.Venus,
        SolarPlanet.Earth,
        SolarPlanet.Mars,
        SolarPlanet.Jupiter,
        SolarPlanet.Saturn,
        SolarPlanet.Uranus,
        SolarPlanet.Neptune,
        SolarPlanet.Pluto,
    ).shuffled(rng)

    val xPattern = floatArrayOf(0.28f, 0.72f, 0.45f, 0.75f, 0.26f, 0.62f)
    return orderedGroups.mapIndexed { idx, (subjectId, subjectMarks) ->
        val planet = corePlanets[idx % corePlanets.size]
        val anchor = xPattern[idx % xPattern.size]
        val normX = (anchor + (rng.nextFloat() - 0.5f) * 0.12f).coerceIn(0.22f, 0.78f)
        SubjectPlanetCluster(
            subjectId = subjectId,
            subjectName = subjectMarks.first().subjectName,
            planet = planet,
            marks = subjectMarks.sortedByDescending { it.updatedAt },
            orbitIndex = idx + 1,
            normalizedOrbitX = normX,
        )
    }
}
