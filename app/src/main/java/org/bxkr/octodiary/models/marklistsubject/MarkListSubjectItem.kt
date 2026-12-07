package org.bxkr.octodiary.models.marklistsubject


import com.google.gson.annotations.SerializedName
import org.bxkr.octodiary.parseFromDayOrNull
import java.util.Date

data class MarkListSubjectItem(
    @SerializedName("average")
    val average: String,
    @SerializedName("average_by_all")
    val averageByAll: String,
    @SerializedName("dynamic")
    val `dynamic`: String,
    @SerializedName("periods")
    val periods: List<Period>?,
    @SerializedName("subject_id")
    val subjectId: Long,
    @SerializedName("subject_name")
    val subjectName: String,
    @SerializedName("year_mark")
    val yearMark: String?,
) {
    val currentPeriod: Period?
        get() =
            periods?.firstOrNull {
                val start = it.startIso.parseFromDayOrNull() ?: return@firstOrNull false
                val end = it.endIso.parseFromDayOrNull() ?: return@firstOrNull false
                val currentDate = Date()
                (start < currentDate) && (end > currentDate)
            }
}