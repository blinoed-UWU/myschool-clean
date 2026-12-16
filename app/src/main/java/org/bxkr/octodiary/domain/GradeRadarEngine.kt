package org.bxkr.octodiary.domain

import org.bxkr.octodiary.models.marklistsubject.MarkListSubjectItem
import java.util.Locale
import kotlin.math.ceil

enum class GradeRadarStatus {
    STEP_TO_UPGRADE,
    AT_RISK,
    STABLE,
}

data class GradeRadarItem(
    val subjectId: Long,
    val subjectName: String,
    val average: Double,
    val targetGrade: Int,
    val neededFives: Int,
    val status: GradeRadarStatus,
    val hintRu: String,
)

/**
 * Computes actionable quarter-grade insights from subject marks:
 * - STEP_TO_UPGRADE: 1-3 fives away from stepping up to a 5 (or 4)
 * - AT_RISK: below 3.60 or precariously close to a boundary drop
 * - STABLE: safely above threshold
 */
object GradeRadarEngine {
    const val FIVE_THRESHOLD = 4.65
    const val FOUR_THRESHOLD = 3.65

    fun compute(
        subjects: List<MarkListSubjectItem>,
        limit: Int = 6,
    ): List<GradeRadarItem> {
        val items = subjects.mapNotNull { subj ->
            val period = subj.currentPeriod ?: return@mapNotNull null
            val marks = period.marks.orEmpty()
            var weightedSum = 0.0
            var totalWeight = 0.0
            marks.forEach { m ->
                val num = m.value.trim().toDoubleOrNull() ?: return@forEach
                val w = m.weight.coerceAtLeast(1).toDouble()
                weightedSum += num * w
                totalWeight += w
            }
            val avg = if (totalWeight > 0.0) {
                weightedSum / totalWeight
            } else {
                period.value.trim().replace(',', '.').toDoubleOrNull() ?: return@mapNotNull null
            }
            val effectiveWeight = if (totalWeight > 0.0) totalWeight else 1.0
            val effectiveSum = if (totalWeight > 0.0) weightedSum else avg

            val (targetGrade, threshold) = if (avg < FOUR_THRESHOLD) {
                4 to FOUR_THRESHOLD
            } else {
                5 to FIVE_THRESHOLD
            }

            val neededFives = if (avg >= threshold) {
                0
            } else {
                val denom = (5.0 - threshold).coerceAtLeast(0.05)
                val raw = ceil((threshold * effectiveWeight - effectiveSum) / denom).toInt()
                raw.coerceAtLeast(1)
            }

            val status = when {
                avg < 3.60 -> GradeRadarStatus.AT_RISK
                avg < FIVE_THRESHOLD && neededFives in 1..3 && avg >= 4.25 -> GradeRadarStatus.STEP_TO_UPGRADE
                avg < FOUR_THRESHOLD && neededFives in 1..2 -> GradeRadarStatus.STEP_TO_UPGRADE
                avg in 3.60..3.72 -> GradeRadarStatus.AT_RISK
                else -> GradeRadarStatus.STABLE
            }

            val hintRu = when (status) {
                GradeRadarStatus.STEP_TO_UPGRADE ->
                    "До $targetGrade: +$neededFives ${pluralFives(neededFives)}"
                GradeRadarStatus.AT_RISK ->
                    if (avg < 3.60) {
                        "Риск снижения · +$neededFives ${pluralFives(neededFives)} до $targetGrade"
                    } else {
                        "Пограничный балл · +$neededFives ${pluralFives(neededFives)} до 5"
                    }
                GradeRadarStatus.STABLE ->
                    if (avg >= FIVE_THRESHOLD) {
                        "Уверенная 5"
                    } else {
                        "Стабильно · +$neededFives ${pluralFives(neededFives)} до $targetGrade"
                    }
            }

            GradeRadarItem(
                subjectId = subj.subjectId,
                subjectName = subj.subjectName.trim().ifBlank { "Предмет" },
                average = avg,
                targetGrade = targetGrade,
                neededFives = neededFives,
                status = status,
                hintRu = hintRu
            )
        }

        return items
            .sortedWith(
                compareBy<GradeRadarItem>(
                    {
                        when (it.status) {
                            GradeRadarStatus.STEP_TO_UPGRADE -> 0
                            GradeRadarStatus.AT_RISK -> 1
                            GradeRadarStatus.STABLE -> 2
                        }
                    },
                    { if (it.status == GradeRadarStatus.AT_RISK) it.average else it.neededFives.toDouble() },
                    { -it.average }
                )
            )
            .take(limit.coerceAtLeast(1))
    }

    fun formatAverage(value: Double): String = String.format(Locale.US, "%.2f", value)

    private fun pluralFives(count: Int): String {
        val mod100 = count % 100
        val mod10 = count % 10
        return when {
            mod100 in 11..14 -> "пятерок"
            mod10 == 1 -> "пятерка"
            mod10 in 2..4 -> "пятерки"
            else -> "пятерок"
        }
    }
}
