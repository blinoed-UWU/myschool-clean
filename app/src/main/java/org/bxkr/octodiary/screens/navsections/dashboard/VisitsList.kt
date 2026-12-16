package org.bxkr.octodiary.screens.navsections.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.bxkr.octodiary.DataService
import org.bxkr.octodiary.R
import org.bxkr.octodiary.formatToHumanDay
import org.bxkr.octodiary.parseFromDayOrNull
import org.bxkr.octodiary.ui.cosmic.KineticLetterText
import org.bxkr.octodiary.ui.cosmic.LiquidGlassCard
import org.bxkr.octodiary.ui.cosmic.OrganicAppear
import org.bxkr.octodiary.ui.theme.amoled.LocalAmoledGlow

@Composable
fun VisitsList() {
    val glow = LocalAmoledGlow.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        KineticLetterText(
            text = stringResource(R.string.visits_history_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Spacer(Modifier.height(10.dp))
        val visitDays = if (DataService.hasVisits) DataService.visits.payload else emptyList()
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(visitDays) { idx, day ->
                if (day.visits.isNotEmpty() && day.visits.any { v -> v.inX != "-" }) {
                    OrganicAppear(visible = true, index = idx.coerceAtMost(8)) {
                        LiquidGlassCard(
                            shape = RoundedCornerShape(18.dp),
                            accentGlow = glow.secondaryGlow,
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            day.visits.forEachIndexed { index, visit ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (index == 0) {
                                            day.date.parseFromDayOrNull()?.formatToHumanDay() ?: day.date
                                        } else "",
                                        fontWeight = FontWeight.Bold,
                                        color = glow.secondaryGlow,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(visit.inX, color = Color.White, fontWeight = FontWeight.SemiBold)
                                        Icon(
                                            Icons.AutoMirrored.Rounded.ArrowForward,
                                            stringResource(id = R.string.to),
                                            tint = glow.waterSurface,
                                            modifier = Modifier
                                                .padding(horizontal = 8.dp)
                                                .size(16.dp)
                                        )
                                        Text(visit.out, color = Color.White, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
