package org.bxkr.octodiary.screens.navsections.daybook

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import org.bxkr.octodiary.components.settings.CommonPrefs
import org.bxkr.octodiary.demoScheduleDate
import org.bxkr.octodiary.get
import org.bxkr.octodiary.isDemo
import org.bxkr.octodiary.mainPrefs
import org.bxkr.octodiary.ui.cosmic.LiquidGlassSurface
import java.util.Calendar
import java.util.Date

@Composable
fun CalendarBar() {
    val context = LocalContext.current
    val isDemo = context.isDemo
    val daySelected = daySelectedLive.observeAsState(if (!isDemo) Date() else demoScheduleDate)
    val weekStartsAlwaysMonday =
        context.mainPrefs.get(CommonPrefs.weekStartsAlwaysMonday.prefKey) ?: false

    var calendar by remember {
        mutableStateOf(
            Calendar.getInstance().apply {
                time = daySelected.value
                if (weekStartsAlwaysMonday) firstDayOfWeek = Calendar.MONDAY
            }
        )
    }
    LaunchedEffect(daySelected.value, weekStartsAlwaysMonday) {
        val day = daySelected.value
        calendar = Calendar.getInstance().apply {
            time = day
            if (weekStartsAlwaysMonday) firstDayOfWeek = Calendar.MONDAY
        }
    }
    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            CalendarRow(
                date = calendar,
                daySelected = daySelected,
                onDaySelect = { daySelectedLive.postValue(it) },
                modifier = Modifier.padding(vertical = 6.dp)
            )
        }
    }
}
