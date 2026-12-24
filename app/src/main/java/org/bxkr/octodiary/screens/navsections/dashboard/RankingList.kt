package org.bxkr.octodiary.screens.navsections.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.bxkr.octodiary.DataService
import org.bxkr.octodiary.LocalNotesStore
import org.bxkr.octodiary.R
import org.bxkr.octodiary.components.RankingAssignDialog
import org.bxkr.octodiary.components.RankingAvatar
import org.bxkr.octodiary.components.RankingMemberCard
import org.bxkr.octodiary.fullName
import org.bxkr.octodiary.models.classranking.RankingMember
import org.bxkr.octodiary.ui.adaptive.LocalAdaptiveMetrics
import org.bxkr.octodiary.ui.cosmic.KineticLetterText
import org.bxkr.octodiary.ui.cosmic.LiquidGlassCard
import org.bxkr.octodiary.ui.cosmic.OrganicAppear
import org.bxkr.octodiary.ui.theme.amoled.LocalAmoledGlow
import org.bxkr.octodiary.watch.watchRotaryLazyScroll
import java.util.Locale

@Composable
fun RankingList() {
    val glow = LocalAmoledGlow.current
    val context = LocalContext.current
    val dataVer = DataService.dataVersion.intValue
    val rankVer by LocalNotesStore.rankingVersion.collectAsState()
    if (!DataService.hasProfile) return
    val child = DataService.profile.children.getOrNull(DataService.currentProfile)
        ?: DataService.profile.children.firstOrNull()
        ?: return

    val sorted = remember(DataService.ranking, dataVer) {
        DataService.ranking.sortedBy { it.rank.rankPlace }
    }

    val selfIdx = remember(sorted, child.contingentGuid) {
        sorted.indexOfFirst { it.personId.equals(child.contingentGuid, ignoreCase = true) }
    }
    val selfEntry = sorted.getOrNull(selfIdx)
    val aboveEntry = if (selfIdx > 0) sorted.getOrNull(selfIdx - 1) else null

    val membersSnapshot = remember(dataVer, DataService.classMembers.size) {
        DataService.classMembers
    }
    val aliasMap = remember(rankVer) {
        LocalNotesStore.loadRankingAliases(context)
    }

    val resolveName: (RankingMember) -> String? = remember(child, membersSnapshot, aliasMap) {
        { rm ->
            when {
                rm.personId.equals(child.contingentGuid, ignoreCase = true) -> {
                    fullName(child.lastName, child.firstName, child.middleName)
                }
                else -> {
                    membersSnapshot.firstOrNull { cm ->
                        cm.personId?.equals(rm.personId, ignoreCase = true) == true
                    }?.fio ?: aliasMap[rm.personId.trim().lowercase()]?.takeIf { it.isNotBlank() }
                }
            }
        }
    }

    val hasAnonymized = remember(sorted, resolveName) {
        sorted.any { resolveName(it) == null }
    }
    var assigningMember by remember { mutableStateOf<RankingMember?>(null) }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            KineticLetterText(
                text = stringResource(R.string.rating_galaxy_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Icon(Icons.Rounded.EmojiEvents, null, tint = Color.White)
        }

        if (selfEntry != null) {
            LiquidGlassCard(
                accentGlow = glow.waterSurface,
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.rating_place, selfEntry.rank.rankPlace),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        val gapText = if (aboveEntry != null) {
                            val diff = (aboveEntry.rank.averageMarkFive - selfEntry.rank.averageMarkFive)
                                .coerceAtLeast(0.0)
                            stringResource(
                                R.string.rating_gap_to_next_t,
                                String.format(Locale.US, "%.2f", diff),
                                aboveEntry.rank.rankPlace
                            )
                        } else {
                            stringResource(R.string.rating_leader_badge)
                        }
                        Text(
                            text = gapText,
                            style = MaterialTheme.typography.labelSmall,
                            color = glow.waterSurface
                        )
                    }
                    Text(
                        text = String.format(Locale.US, "%.2f", selfEntry.rank.averageMarkFive),
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.ExtraBold,
                        color = glow.waterSurface
                    )
                }
            }
        }

        if (sorted.size >= 3) {
            val topThree = listOf(sorted[1], sorted[0], sorted[2])
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                topThree.forEach { member ->
                    val place = member.rank.rankPlace
                    val medalColor = when (place) {
                        1 -> Color.White
                        2 -> Color(0xFFD4D4D4)
                        else -> Color(0xFFA3A3A3)
                    }
                    val podiumHeight = if (place == 1) 136.dp else 116.dp
                    val display = resolveName(member)
                    val isSelf = member.personId.equals(child.contingentGuid, ignoreCase = true)
                    LiquidGlassCard(
                        modifier = Modifier
                            .weight(1f)
                            .height(podiumHeight),
                        accentGlow = medalColor,
                        contentPadding = PaddingValues(10.dp),
                        onClick = if (!isSelf) ({ assigningMember = member }) else null
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RankingAvatar(
                                personId = member.personId,
                                displayName = display,
                                rankPlace = place,
                                isSelf = isSelf,
                                size = if (place == 1) 46.dp else 38.dp,
                                tierColor = medalColor
                            )
                            Text(
                                text = display ?: "#$place",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = String.format(Locale.US, "%.2f", member.rank.averageMarkFive),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                color = medalColor
                            )
                        }
                    }
                }
            }
        }

        if (hasAnonymized) {
            Text(
                text = "Портал скрывает имена других учеников — нажмите на строку, чтобы привязать одноклассника или имя локально.",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.56f),
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }

        val rankingListState = rememberLazyListState()
        val rankingMetrics = LocalAdaptiveMetrics.current
        LazyColumn(
            state = rankingListState,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (rankingMetrics.isWatch) Modifier.watchRotaryLazyScroll(rankingListState) else Modifier)
        ) {
            itemsIndexed(sorted, key = { _, rm -> rm.personId }) { idx, rankingMember ->
                val isSelf = rankingMember.personId.equals(child.contingentGuid, ignoreCase = true)
                val memberName = remember(rankingMember.personId, dataVer, rankVer) {
                    resolveName(rankingMember)
                }
                OrganicAppear(visible = true, index = idx.coerceAtMost(8)) {
                    RankingMemberCard(
                        rankPlace = rankingMember.rank.rankPlace,
                        average = rankingMember.rank.averageMarkFive,
                        memberName = memberName ?: rankingMember.personId,
                        highlighted = isSelf,
                        isAnonymized = memberName == null,
                        personId = rankingMember.personId,
                        isSelf = isSelf,
                        previousRankPlace = rankingMember.previousRank.rankPlace,
                        onAssignClick = if (!isSelf) ({ assigningMember = rankingMember }) else null
                    )
                }
            }
        }
    }

    assigningMember?.let { target ->
        RankingAssignDialog(
            personId = target.personId,
            rankPlace = target.rank.rankPlace,
            currentAlias = LocalNotesStore.getRankingAlias(context, target.personId),
            onDismiss = { assigningMember = null }
        )
    }
}
