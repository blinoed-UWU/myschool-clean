package org.bxkr.octodiary.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.wrapContentHeight
import androidx.glance.text.FontStyle
import androidx.glance.text.TextAlign
import androidx.glance.unit.ColorProvider
import org.bxkr.octodiary.CachePrefs
import org.bxkr.octodiary.MainActivity
import org.bxkr.octodiary.R
import org.bxkr.octodiary.cachePrefs
import org.bxkr.octodiary.formatToDay
import org.bxkr.octodiary.formatToTime
import org.bxkr.octodiary.formatToWeekday
import org.bxkr.octodiary.get
import org.bxkr.octodiary.getFromJson
import org.bxkr.octodiary.getRussianWeekdayOnFormat
import org.bxkr.octodiary.mainPrefs
import org.bxkr.octodiary.models.events.Event
import org.bxkr.octodiary.parseLongDate
import org.bxkr.octodiary.parseLongDateOrNull
import org.bxkr.octodiary.ui.theme.Typography
import org.bxkr.octodiary.widget.StatusWidget.Companion.setUpdateFor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val WIDGET_BG = ColorProvider(Color(0xFF000000))

class StatusWidget : GlanceAppWidget() {
	override suspend fun provideGlance(context: Context, id: GlanceId) {
		val cache = context.cachePrefs
		provideContent {
			when {
				cache.get<String>("eventCalendar") == null -> NoAccountFound()
				else -> Content(cache)
			}
		}
	}

	companion object {
		const val ACTION_REFRESH_WIDGET = "org.bxkr.octodiary.widget.ACTION_REFRESH"

		fun Context.setUpdateFor(date: Date) {
			if (date.time <= System.currentTimeMillis() + 5_000L) return
			val alarmManager = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
			val intent = Intent(this, StatusWidgetReceiver::class.java).apply {
				action = ACTION_REFRESH_WIDGET
			}
			alarmManager.setAndAllowWhileIdle(
				AlarmManager.RTC, date.time, PendingIntent.getBroadcast(
					this,
					0,
					intent,
					PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
				)
			)
		}
	}
}

@Composable
private fun Content(cache: CachePrefs) {
	val context = LocalContext.current
	val date = Date(context.mainPrefs.get<Long>("widget_date") ?: System.currentTimeMillis())

	val events = cache.getFromJson<List<Event>>("eventCalendar") ?: emptyList()
	val currentEvent = events.firstOrNull {
		val start = it.startAt.parseLongDateOrNull()?.time ?: return@firstOrNull false
		val finish = it.finishAt.parseLongDateOrNull()?.time ?: return@firstOrNull false
		start <= date.time && finish > date.time
	}
	val nearestStartingEvent = events
		.mapNotNull { ev -> ev.startAt.parseLongDateOrNull()?.time?.let { ev to it } }
		.filter { (_, startMs) -> startMs > date.time }
		.minByOrNull { (_, startMs) -> startMs - date.time }
		?.first
	val nearestStartTime = nearestStartingEvent?.startAt?.parseLongDateOrNull()
	val timeTillNextEvent = nearestStartTime?.let { it.time - date.time }

	val updateWidgetAt = when {
		currentEvent != null -> currentEvent.finishAt.parseLongDateOrNull()
		nearestStartTime != null -> nearestStartTime
		else -> null
	}
	if (updateWidgetAt != null) {
		context.setUpdateFor(updateWidgetAt)
	}

	Column(
		GlanceModifier.fillMaxSize().background(WIDGET_BG)
			.cornerRadius(16.dp).clickable {
				context.setUpdateFor(Date())
			}
	) {
		Column(GlanceModifier.padding(16.dp).fillMaxSize()) {
			when {
				currentEvent != null -> CurrentEvent(currentEvent, nearestStartingEvent)
				timeTillNextEvent != null && nearestStartingEvent != null -> NextEvent(
					timeTillNextEvent,
					nearestStartingEvent,
					events
				)

				else -> Holidays()
			}
		}
	}
}

@Composable
private fun Holidays() {
	Header(stringRes(R.string.holidays))
	// No more events found (holidays)
	// Widget is updated by android:updatePeriodMillis
	Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
		Image(
			ImageProvider(R.drawable.rounded_weekend_24),
			contentDescription = stringRes(R.string.no_event),
			colorFilter = ColorFilter.tint(ColorProvider(Color(0xFFFFFFFF)))
		)
	}
}

@Composable
private fun ColumnScope.CurrentEvent(
	currentEvent: Event,
	nearestStartingEvent: Event?,
) {
	val context = LocalContext.current
	val date = Date(context.mainPrefs.get<Long>("widget_date") ?: System.currentTimeMillis())
	// Event is currently running (lesson)
	Header(stringRes(R.string.at_lesson_now))
	Column(GlanceModifier.fillMaxWidth().defaultWeight()) {
		ThemedText(
			text = currentEvent.subjectName ?: currentEvent.title ?: stringRes(
				R.string.event
			), style = Typography.titleMedium.toGlanceStyle()
		)
		ThemedText(
			text = stringRes(
				R.string.time_from_to,
				currentEvent.startAt.parseLongDateOrNull()?.formatToTime() ?: "--:--",
				currentEvent.finishAt.parseLongDateOrNull()?.formatToTime() ?: "--:--"
			)
		)
		val finishMs = currentEvent.finishAt.parseLongDateOrNull()?.time ?: date.time
		val remoteViews =
			RemoteViews(context.packageName, R.layout.widget_chronometer)
		remoteViews.setChronometer(
			R.id.chronometer,
			SystemClock.elapsedRealtime() - (date.time - finishMs),
			stringRes(R.string.s_till_the_end),
			true
		)
		remoteViews.setChronometerCountDown(R.id.chronometer, true)
		ThemedText(
			text = (currentEvent.roomName
				?: "") + " " + (currentEvent.roomNumber ?: "")
		)
		AndroidRemoteViews(remoteViews)
	}
	Column(
		GlanceModifier.fillMaxWidth(),
		verticalAlignment = Alignment.Vertical.Bottom
	) {
		val nextStart = nearestStartingEvent?.startAt?.parseLongDateOrNull()
		if (nearestStartingEvent != null && nextStart != null && nextStart.formatToDay() == date.formatToDay()) {
			ThemedText(
				text = stringRes(
					resId = R.string.next_event,
					nextStart.formatToTime()
				)
			)
			ThemedText(
				text = nearestStartingEvent.subjectName
					?: nearestStartingEvent.title ?: stringRes(
						R.string.event
					),
				style = Typography.titleSmall.toGlanceStyle()
			)
		}
	}
}


@Composable
private fun NextEvent(
	timeTillNextEvent: Long,
	nearestStartingEvent: Event,
	events: List<Event>,
) {
	val context = LocalContext.current
	val date = Date(context.mainPrefs.get<Long>("widget_date") ?: System.currentTimeMillis())
	if (timeTillNextEvent <= 40 * 60 * 1000) {
		// No event is currently running, next event is soon (break)
		Header(stringRes(R.string.break_label))
		val nearestStartParsed = nearestStartingEvent.startAt.parseLongDateOrNull() ?: date
		ThemedText(
			text = stringRes(
				resId = R.string.next_event,
				nearestStartParsed.formatToTime()
			)
		)
		val remoteViews =
			RemoteViews(context.packageName, R.layout.widget_chronometer)
		remoteViews.setChronometer(
			R.id.chronometer,
			SystemClock.elapsedRealtime() - (date.time - nearestStartParsed.time),
			stringRes(R.string.s_till_the_start),
			true
		)
		remoteViews.setChronometerCountDown(R.id.chronometer, true)
		AndroidRemoteViews(remoteViews, GlanceModifier.wrapContentHeight())
		ThemedText(
			text = (nearestStartingEvent.roomName
				?: "") + " " + (nearestStartingEvent.roomNumber ?: "")
		)
		ThemedText(
			text = nearestStartingEvent.subjectName
				?: nearestStartingEvent.title ?: stringRes(
					R.string.event
				),
			style = Typography.titleSmall.toGlanceStyle(),
			modifier = GlanceModifier.padding(bottom = 16.dp)
		)
		if (nearestStartingEvent.homework?.entries != null) {
			ThemedText(
				stringRes(R.string.homework),
				style = Typography.titleSmall.toGlanceStyle()
			)
			LazyColumn {
				items(nearestStartingEvent.homework.entries) {
					ThemedText(it.description, fontStyle = FontStyle.Italic)
				}
			}
		}
	} else {
		// Next event starts more than 40 minutes later (rest)
		Header(stringRes(R.string.rest))
		val nearestStartParsed = nearestStartingEvent.startAt.parseLongDateOrNull() ?: date
		val locale = context.resources.configuration.locales[0]
		val onTime =
			if (nearestStartParsed.formatToDay() != date.formatToDay()) {
				if (locale.language == Locale.forLanguageTag("ru").language) Calendar.getInstance()
					.apply {
						time = nearestStartParsed
					}
					.getRussianWeekdayOnFormat() else nearestStartParsed
					.formatToWeekday(context)
			} else {
				stringRes(R.string.today_lowercase)
			}
		ThemedText(
			stringRes(
				R.string.when_to_go,
				onTime,
				nearestStartParsed.formatToTime()
			)
		)
		LazyColumn(GlanceModifier.padding(top = 16.dp)) {
			items(
				nearestStartParsed.formatToDay().let { targetDay ->
					events.filter { ev ->
						ev.startAt.parseLongDateOrNull()?.formatToDay() == targetDay
					}
				}) { event ->
				val time = event.startAt.parseLongDateOrNull()?.formatToTime() ?: "--:--"
				val name = event.subjectName
					?: event.title ?: stringRes(
						R.string.event
					)
				val place =
					event.roomNumber ?: event.place ?: event.buildingName ?: ""
				ThemedText(
					stringRes(
						R.string.widget_lesson_desc_template,
						time,
						name,
						place
					)
				)
			}
		}
	}
}

@Composable
fun Header(title: String) {
	val context = LocalContext.current
	val editedDate = context.mainPrefs.get<Long>("widget_date")?.let { Date(it) }
	val format = "dd.MM, H:mm"
	Row(
		GlanceModifier.fillMaxWidth(),
		verticalAlignment = Alignment.Vertical.CenterVertically
	) {
		Row(GlanceModifier.defaultWeight()) {
			Image(
				provider = ImageProvider(R.drawable.ic_app_crest_round),
				contentDescription = stringRes(resId = R.string.app_name),
				modifier = GlanceModifier.size(24.dp).padding(4.dp),
				contentScale = ContentScale.Fit
			)
			ThemedText(text = title, style = Typography.titleMedium.toGlanceStyle())
		}
		Row(
			GlanceModifier.defaultWeight(),
			horizontalAlignment = Alignment.Horizontal.End
		) {
			if (editedDate == null) {
				AndroidRemoteViews(
					RemoteViews(
						context.packageName,
						R.layout.widget_textclock
					), GlanceModifier.fillMaxWidth()
				)
			} else {
				ThemedText(SimpleDateFormat(format, Locale.ROOT).format(editedDate))
			}
		}
	}
}

@Composable
private fun stringRes(@StringRes resId: Int, vararg formatArgs: Any) =
	LocalContext.current.getString(resId, *formatArgs)

@Composable
private fun stringRes(@StringRes resId: Int) = LocalContext.current.getString(resId)

@Composable
private fun NoAccountFound() {
	val context = LocalContext.current
	Box(
		GlanceModifier.fillMaxSize().background(WIDGET_BG)
			.cornerRadius(16.dp).clickable {
				context.startActivity(
					Intent(context, MainActivity::class.java)
						.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
				)
			}, Alignment.Center
	) {
		Column(horizontalAlignment = Alignment.Horizontal.CenterHorizontally) {
			Image(
				ImageProvider(R.drawable.rounded_person_add_24),
				contentDescription = stringRes(R.string.log_in),
				colorFilter = ColorFilter.tint(ColorProvider(Color(0xFFFFFFFF)))
			)
			ThemedText(
				stringRes(R.string.no_account_found_please_log_in),
				style = Typography.titleSmall.toGlanceStyle()
					.copy(textAlign = TextAlign.Center),
			)
		}
	}
}
