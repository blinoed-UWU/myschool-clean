package org.bxkr.octodiary.screens.navsections.daybook

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.bxkr.octodiary.ui.cosmic.LiquidGlassSurface
import java.util.Date

@Composable
fun CalendarBar(
    selectedDate: Date,
    weekStartsAlwaysMonday: Boolean,
    onDateSelected: (Date) -> Unit,
) {
    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            CalendarRow(
                selectedDate = selectedDate,
                weekStartsAlwaysMonday = weekStartsAlwaysMonday,
                onDaySelect = onDateSelected,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
    }
}
