package org.bxkr.octodiary.components

import android.widget.Toast
import org.bxkr.octodiary.cachePrefs
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.bumptech.glide.load.model.GlideUrl
import com.bumptech.glide.load.model.LazyHeaders
import com.google.gson.Gson
import org.bxkr.octodiary.CachePrefs
import org.bxkr.octodiary.DataService
import org.bxkr.octodiary.LocalNotesStore
import org.bxkr.octodiary.R
import org.bxkr.octodiary.audio.CosmicSound
import org.bxkr.octodiary.isDemo
import org.bxkr.octodiary.models.classmembers.Assignment
import org.bxkr.octodiary.models.classmembers.ClassMember
import org.bxkr.octodiary.models.classmembers.OctoClassMembers
import org.bxkr.octodiary.network.interfaces.SecondaryAPI
import org.bxkr.octodiary.save
import org.bxkr.octodiary.ui.cosmic.AnimatedModalSurface
import org.bxkr.octodiary.ui.cosmic.LiquidGlassButton
import org.bxkr.octodiary.ui.cosmic.LiquidGlassCard
import org.bxkr.octodiary.ui.cosmic.LiquidGlassPrimaryButton
import org.bxkr.octodiary.ui.theme.amoled.LocalAmoledGlow
import java.util.Locale

private fun computeInitials(displayName: String?, rankPlace: Int): String {
    val clean = displayName?.trim().orEmpty()
    if (clean.isEmpty() || clean.length >= 28 && clean.contains("-")) {
        return "#$rankPlace"
    }
    val parts = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
        parts.size == 1 && parts[0].length >= 2 -> parts[0].take(2).uppercase(Locale.getDefault())
        parts.size == 1 -> parts[0].take(1).uppercase(Locale.getDefault())
        else -> "#$rankPlace"
    }
}

@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun RankingAvatar(
    personId: String,
    displayName: String?,
    rankPlace: Int,
    isSelf: Boolean,
    size: Dp = 36.dp,
    tierColor: Color = Color.White,
) {
    val context = LocalContext.current
    val initials = remember(displayName, rankPlace) { computeInitials(displayName, rankPlace) }
    val avatarModel: Any? = remember(personId, isSelf, DataService.avatars.size, DataService.token, DataService.subsystem) {
        when {
            context.isDemo -> null
            isSelf -> {
                val directUrl = DataService.avatars.firstOrNull()?.url?.takeIf { it.isNotBlank() }
                when {
                    directUrl != null -> directUrl
                    personId.isNotBlank() && DataService.token.isNotBlank() -> {
                        val url = SecondaryAPI.getAvatarUrl(DataService.subsystem, personId).toString()
                        GlideUrl(
                            url,
                            LazyHeaders.Builder()
                                .addHeader("Authorization", "Bearer ${DataService.token}")
                                .addHeader("auth-token", DataService.token)
                                .build()
                        )
                    }
                    else -> null
                }
            }
            personId.isNotBlank() && DataService.token.isNotBlank() -> {
                val url = SecondaryAPI.getAvatarUrl(DataService.subsystem, personId).toString()
                GlideUrl(
                    url,
                    LazyHeaders.Builder()
                        .addHeader("Authorization", "Bearer ${DataService.token}")
                        .addHeader("auth-token", DataService.token)
                        .build()
                )
            }
            else -> null
        }
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(tierColor.copy(alpha = if (isSelf || rankPlace <= 3) 0.20f else 0.10f))
            .border(1.dp, tierColor.copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (size >= 40.dp) 12.sp else 10.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = tierColor,
            maxLines = 1
        )
        if (avatarModel != null) {
            GlideImage(
                model = avatarModel,
                contentDescription = displayName ?: "Ученик #$rankPlace",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
fun RankingMemberCard(
    rankPlace: Int,
    average: Double,
    memberName: String,
    highlighted: Boolean,
    isAnonymized: Boolean,
    personId: String = "",
    isSelf: Boolean = false,
    previousRankPlace: Int? = null,
    onAssignClick: (() -> Unit)? = null,
) {
    val glow = LocalAmoledGlow.current
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val tierColor = when (rankPlace) {
        1 -> Color.White
        2 -> Color(0xFFD4D4D4)
        3 -> Color(0xFFA3A3A3)
        else -> if (highlighted) glow.waterSurface else glow.primaryGlow
    }

    val delta = remember(rankPlace, previousRankPlace) {
        if (previousRankPlace != null && previousRankPlace > 0 && previousRankPlace != rankPlace) {
            previousRankPlace - rankPlace
        } else 0
    }

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        shape = RoundedCornerShape(18.dp),
        accentGlow = tierColor,
        sound = if (isAnonymized) CosmicSound.StarChime else CosmicSound.SoftTap,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        onClick = {
            if (onAssignClick != null) {
                onAssignClick()
            } else if (isAnonymized) {
                clipboardManager.setText(AnnotatedString(memberName))
                Toast.makeText(context, context.getString(R.string.copied_to_clipboard), Toast.LENGTH_SHORT).show()
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "$rankPlace",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = tierColor.copy(alpha = 0.85f),
                        modifier = Modifier.width(22.dp)
                    )
                    RankingAvatar(
                        personId = personId,
                        displayName = if (isAnonymized) null else memberName,
                        rankPlace = rankPlace,
                        isSelf = isSelf,
                        size = 34.dp,
                        tierColor = tierColor
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isAnonymized) {
                                    "Ученик #$rankPlace"
                                } else {
                                    memberName
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
                                color = if (highlighted) Color.White else Color.White.copy(alpha = 0.90f),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (delta != 0) {
                                val deltaText = if (delta > 0) "+$delta" else "$delta"
                                val deltaColor = if (delta > 0) Color(0xFF8EF0B2) else Color(0xFFE56B6F)
                                Text(
                                    text = deltaText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = deltaColor
                                )
                            }
                        }
                        if (isAnonymized && onAssignClick != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.45f),
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Нажмите, чтобы подписать",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.48f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else if (highlighted) {
                            Text(
                                text = "Это вы",
                                style = MaterialTheme.typography.labelSmall,
                                color = tierColor.copy(alpha = 0.72f)
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = String.format(Locale.US, "%.2f", average),
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = tierColor
                )
            }
            LinearProgressIndicator(
                progress = { (average.toFloat() / 5.0f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
                color = tierColor,
                trackColor = Color.White.copy(alpha = 0.08f)
            )
        }
    }
}

@Composable
fun RankingAssignDialog(
    personId: String,
    rankPlace: Int,
    currentAlias: String?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val glow = LocalAmoledGlow.current
    var manualName by remember(personId, currentAlias) { mutableStateOf(currentAlias.orEmpty()) }

    val availableMembers = remember(DataService.dataVersion.intValue, personId) {
        DataService.classMembers
            .filter { cm ->
                cm.personId.isNullOrBlank() || cm.personId.equals(personId, ignoreCase = true)
            }
            .sortedBy { it.fio }
    }

    val linkMember: (ClassMember) -> Unit = { member ->
        LocalNotesStore.setRankingAlias(context, personId, member.fio)
        val studentId = member.studentId
        if (studentId != null && !context.isDemo) {
            val updatedMember = member.copy(personId = personId)
            val newList = DataService.classMembers.filter { it.studentId != studentId } + updatedMember
            val assignments = newList
                .filter { !it.personId.isNullOrBlank() && it.studentId != null }
                .map { Assignment(it.studentId!!, it.personId!!) }
            DataService.classMembers = newList
            CachePrefs(context).save("classMembers" to Gson().toJson(newList))
            DataService.pushUserSettings("od_class_members_assignments", OctoClassMembers(assignments)) {
                DataService.dataVersion.intValue += 1
            }
        }
        DataService.dataVersion.intValue += 1
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AnimatedModalSurface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                accentGlow = glow.waterSurface,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Подписать участника #$rankPlace",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Сохраняется локально и синхронизируется с профилем",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.62f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Закрыть",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = manualName,
                        onValueChange = { manualName = it.take(64) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Имя или фамилия") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = Color.White.copy(alpha = 0.85f),
                            unfocusedLabelColor = Color.White.copy(alpha = 0.55f),
                            cursorColor = Color.White
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!currentAlias.isNullOrBlank()) {
                            LiquidGlassButton(
                                text = "Сбросить",
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    LocalNotesStore.setRankingAlias(context, personId, null)
                                    val clearedMembers = DataService.classMembers.map { cm ->
                                        if (cm.personId.equals(personId, ignoreCase = true)) cm.copy(personId = null) else cm
                                    }
                                    if (clearedMembers != DataService.classMembers) {
                                        DataService.classMembers = clearedMembers
                                        runCatching {
                                            context.cachePrefs.save("classMembers" to Gson().toJson(clearedMembers))
                                        }
                                    }
                                    DataService.dataVersion.intValue += 1
                                    onDismiss()
                                }
                            )
                        }
                        LiquidGlassPrimaryButton(
                            text = "Сохранить",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                LocalNotesStore.setRankingAlias(context, personId, manualName)
                                DataService.dataVersion.intValue += 1
                                onDismiss()
                            }
                        )
                    }

                    if (availableMembers.isNotEmpty()) {
                        Text(
                            text = "Или выберите из списка класса:",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.70f)
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 220.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(availableMembers, key = { it.studentId ?: it.fio.hashCode().toLong() }) { member ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                                        .clickable { linkMember(member) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PersonOutline,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.75f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = member.fio,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
