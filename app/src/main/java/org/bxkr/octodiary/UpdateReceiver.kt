package org.bxkr.octodiary

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.bxkr.octodiary.network.NetworkService
import org.bxkr.octodiary.network.interfaces.MainSchoolAPI
import java.util.Calendar
import java.util.Date

private const val TAG = "Notifications"

class UpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (context.notificationPrefs.get<Boolean>("enabled") == false) return
        val subsystem = context.authPrefs.get<Int>("subsystem") ?: return
        val token = context.authPrefs.get<String>("access_token") ?: return
        val studentId = context.notificationPrefs.get<Long>("student_id") ?: return
        if (subsystem !in Diary.values().indices) return

        val diary = Diary.values()[subsystem]
        NetworkService.applyNetworkConfig(CustomizationPrefs.state(context).value.network)
        val pendingResult = goAsync()
        val finished = java.util.concurrent.atomic.AtomicBoolean(false)
        val handler = android.os.Handler(android.os.Looper.getMainLooper())
        val finishOnce: () -> Unit = {
            if (finished.compareAndSet(false, true)) {
                handler.removeCallbacksAndMessages(null)
                runCatching { pendingResult.finish() }
            }
        }
        handler.postDelayed({ finishOnce() }, 7_500L)

        val api = NetworkService.mainSchoolApi(MainSchoolAPI.getBaseUrl(diary))

        Log.d(TAG, "Checking for new marks and homeworks...")
        api.subjectMarksShort(
            accessToken = token,
            studentId = studentId,
        ).baseEnqueue(
            errorFunction = { errorBody, httpCode, _ ->
                Log.e(TAG, "Error $httpCode: ${runCatching { errorBody.string() }.getOrDefault("")}")
                if (httpCode == 401) {
                    finishOnce()
                } else {
                    syncHomeworksInBackground(context, api, token, studentId) {
                        finishOnce()
                    }
                }
            },
            noConnectionFunction = { t, _ ->
                Log.e(TAG, "Connection error: ${t.message}")
                finishOnce()
            }
        ) { response ->
            val currentMarks = response.payload
            val rawPastIds = context.notificationPrefs.get<String>("mark_ids")
            val pastMarkIds: MutableSet<Long> = if (!rawPastIds.isNullOrBlank()) {
                runCatching {
                    Gson().fromJson<List<Long>>(
                        rawPastIds,
                        object : TypeToken<List<Long>>() {}.type
                    )?.toMutableSet()
                }.getOrNull() ?: mutableSetOf()
            } else {
                mutableSetOf()
            }

            var hasNewMarks = false
            val activeIds = HashSet<Long>()
            currentMarks.forEach { subject ->
                subject.marks?.forEach { mark ->
                    activeIds.add(mark.id)
                    if (mark.id !in pastMarkIds) {
                        hasNewMarks = true
                        context.sendNotification(
                            value = mark.value,
                            weight = mark.weight,
                            subjectName = subject.subjectName,
                            controlFormName = mark.controlFormName
                        )
                        pastMarkIds.add(mark.id)
                    }
                }
            }
            if (pastMarkIds.size > 2000) {
                pastMarkIds.retainAll(activeIds)
            }

            context.notificationPrefs.save(
                "mark_ids" to Gson().toJson(pastMarkIds.toList())
            )

            if (hasNewMarks) {
                refreshCachedMarks(context, api, token, studentId) {
                    syncHomeworksInBackground(context, api, token, studentId) {
                        finishOnce()
                    }
                }
            } else {
                syncHomeworksInBackground(context, api, token, studentId) {
                    finishOnce()
                }
            }
        }
    }

    private fun syncHomeworksInBackground(
        context: Context,
        api: MainSchoolAPI,
        token: String,
        studentId: Long,
        onDone: () -> Unit,
    ) {
        val fromDate = Date().formatToDay()
        val toDate = Calendar.getInstance().apply { add(Calendar.WEEK_OF_YEAR, 2) }.time.formatToDay()
        api.homeworks(
            accessToken = token,
            studentId = studentId,
            fromDate = fromDate,
            toDate = toDate
        ).baseEnqueue(
            errorFunction = { _, _, _ -> onDone() },
            noConnectionFunction = { _, _ -> onDone() }
        ) { hwResp ->
            val list = hwResp.payload
            if (list.isNotEmpty()) {
                context.cachePrefs.save(
                    "homeworks" to Gson().toJson(list),
                    "age" to System.currentTimeMillis()
                )
                if (DataService.hasHomeworks) {
                    DataService.homeworks = list
                }
            }
            onDone()
        }
    }

    private fun refreshCachedMarks(
        context: Context,
        api: MainSchoolAPI,
        token: String,
        studentId: Long,
        onDone: () -> Unit,
    ) {
        val gson = Gson()
        var dateDone = false
        var subjectDone = false

        val fromDate = Calendar.getInstance().apply {
            add(Calendar.WEEK_OF_YEAR, -4)
        }.time.formatToDay()

        api.markList(
            accessToken = token,
            studentId = studentId,
            fromDate = fromDate,
            toDate = Date().formatToDay()
        ).baseEnqueue(
            errorFunction = { _, _, _ ->
                dateDone = true
                if (subjectDone) onDone()
            },
            noConnectionFunction = { _, _ ->
                dateDone = true
                if (subjectDone) onDone()
            }
        ) { markListDate ->
            context.cachePrefs.save("marksDate" to gson.toJson(markListDate))
            if (DataService.hasMarksDate) {
                DataService.marksDate = markListDate
            }
            dateDone = true
            if (subjectDone) onDone()
        }

        api.subjectMarks(
            accessToken = token,
            studentId = studentId
        ).baseEnqueue(
            errorFunction = { _, _, _ ->
                subjectDone = true
                if (dateDone) onDone()
            },
            noConnectionFunction = { _, _ ->
                subjectDone = true
                if (dateDone) onDone()
            }
        ) { subjectMarksResp ->
            context.cachePrefs.save("marksSubject" to gson.toJson(subjectMarksResp.payload))
            if (DataService.hasMarksSubject) {
                DataService.marksSubject = subjectMarksResp.payload
            }
            subjectDone = true
            if (dateDone) onDone()
        }
    }

    private fun Context.sendNotification(
        value: String,
        weight: Int,
        subjectName: String,
        controlFormName: String,
    ) {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val totalCount = notificationPrefs.get<Int>("total_count") ?: 0
        val suffix = if (weight != 1) "^$weight" else ""
        val notification: Notification = Notification.Builder(this, "data_update")
            .setContentTitle(getText(R.string.notification_new_mark_title))
            .setContentText(
                if (notificationPrefs.get<Boolean>("_hide_mark_value") == true) {
                    getString(
                        R.string.notification_new_mark_text_no_value,
                        subjectName,
                        controlFormName
                    )
                } else {
                    getString(
                        R.string.notification_new_mark_text,
                        value + suffix,
                        subjectName,
                        controlFormName
                    )
                }
            )
            .setAutoCancel(true)
            .setSmallIcon(R.drawable.ic_round_menu_book_24)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    1,
                    Intent(this, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_IMMUTABLE
                )
            )
            .setTicker(getText(R.string.school_out_of_date))
            .build()
        notificationPrefs.save("total_count" to totalCount + 1)
        NotificationManagerCompat.from(this).notify(totalCount + 1, notification)
    }
}
