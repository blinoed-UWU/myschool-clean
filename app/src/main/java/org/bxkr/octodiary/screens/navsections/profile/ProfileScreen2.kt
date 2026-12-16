package org.bxkr.octodiary.screens.navsections.profile

import android.annotation.SuppressLint
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Wallet
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.MutableLiveData
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import org.bxkr.octodiary.DataService
import org.bxkr.octodiary.Diary
import org.bxkr.octodiary.NavSection
import org.bxkr.octodiary.R
import org.bxkr.octodiary.audio.CosmicSound
import org.bxkr.octodiary.baseEnqueueOrNull
import org.bxkr.octodiary.fullName
import org.bxkr.octodiary.launchPickerLive
import org.bxkr.octodiary.launchUrlLive
import org.bxkr.octodiary.modalBottomSheetContentLive
import org.bxkr.octodiary.modalBottomSheetStateLive
import org.bxkr.octodiary.modalDialogContentLive
import org.bxkr.octodiary.modalDialogStateLive
import org.bxkr.octodiary.models.profile.Children
import org.bxkr.octodiary.navControllerLive
import org.bxkr.octodiary.network.NetworkService
import org.bxkr.octodiary.screens.navsections.dashboard.RankingList
import org.bxkr.octodiary.screens.navsections.profile.meal.MealDialog
import org.bxkr.octodiary.ui.adaptive.LocalAdaptiveMetrics
import org.bxkr.octodiary.ui.cosmic.KineticLetterText
import org.bxkr.octodiary.ui.cosmic.LiquidGlassCard
import org.bxkr.octodiary.ui.cosmic.LiquidGlassPill
import org.bxkr.octodiary.ui.cosmic.OrganicAppear
import org.bxkr.octodiary.ui.theme.amoled.LocalAmoledGlow
import org.bxkr.octodiary.watch.watchRotaryScroll
import java.util.Locale

val avatarTriggerLive = MutableLiveData(false)
val avatarLoadingLive = MutableLiveData(false)

@Composable
fun ProfileScreen2() {
    if (!DataService.hasProfile) return
    val child = DataService.profile.children.getOrNull(DataService.currentProfile)
        ?: DataService.profile.children.firstOrNull()
        ?: return
    val watchMetrics = LocalAdaptiveMetrics.current
    val scrollState = rememberScrollState()
    Column(
        Modifier
            .fillMaxSize()
            .then(if (watchMetrics.isWatch) Modifier.watchRotaryScroll(scrollState) else Modifier)
            .verticalScroll(scrollState)
            .padding(
                top = if (watchMetrics.isWatch) watchMetrics.roundTopPadding + 4.dp else 0.dp,
                bottom = if (watchMetrics.isWatch) watchMetrics.roundBottomPadding + 10.dp else 110.dp
            )
    ) {
        ShortProfileInfo(child)
        QuickCosmicStatsRow(child)
        Cards()
    }
}

@SuppressLint("UnusedContentLambdaTargetStateParameter")
@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun ShortProfileInfo(child: Children) {
    val trigger = avatarTriggerLive.observeAsState()
    val glow = LocalAmoledGlow.current

    val onAvatarClick = {
        avatarLoadingLive.value = false
        modalDialogContentLive.value = {
            val loading by avatarLoadingLive.observeAsState(false)
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                KineticLetterText(
                    text = stringResource(R.string.avatar),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(Modifier.height(16.dp))
                AnimatedVisibility(loading) {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = glow.waterSurface)
                    }
                }
                AnimatedVisibility(!loading) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LiquidGlassPill(
                            selected = true,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                avatarLoadingLive.value = true
                                launchPickerLive.value?.invoke()
                            }
                        ) {
                            Text(stringResource(R.string.choose_from_gallery))
                        }
                        if (DataService.hasAvatars && DataService.avatars.isNotEmpty()) {
                            LiquidGlassPill(
                                accentGlow = MaterialTheme.colorScheme.error,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    avatarLoadingLive.value = true
                                    DataService.run {
                                        val guid = if (hasProfile) {
                                            profile.children.getOrNull(currentProfile)?.contingentGuid
                                        } else null
                                        if (guid == null) {
                                            avatarLoadingLive.postValue(false)
                                            return@run
                                        }
                                        secondaryApi.deleteAvatar(
                                            "Bearer $token",
                                            guid,
                                            avatars.first().id.toString()
                                        ).baseEnqueueOrNull(
                                            errorFunction = { _, _, _ ->
                                                avatarLoadingLive.postValue(false)
                                            },
                                            noConnectionFunction = { _, _ ->
                                                avatarLoadingLive.postValue(false)
                                            }
                                        ) {
                                            updateAvatars {
                                                avatarLoadingLive.postValue(false)
                                                modalDialogStateLive.postValue(false)
                                                avatarTriggerLive.value =
                                                    avatarTriggerLive.value?.not() ?: true
                                            }
                                        }
                                    }
                                }
                            ) {
                                Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = { modalDialogStateLive.postValue(false) },
                        enabled = !loading
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            }
        }
        modalDialogStateLive.postValue(true)
    }

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        accentGlow = glow.waterSurface,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .padding(end = 16.dp)
                    .size(76.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    if (size.minDimension <= 1f) return@Canvas
                    drawCircle(
                        brush = Brush.sweepGradient(
                            listOf(glow.waterSurface.copy(alpha = 0.45f), Color.White.copy(alpha = 0.65f), glow.tertiaryGlow.copy(alpha = 0.35f), glow.waterSurface.copy(alpha = 0.45f))
                        ),
                        radius = size.minDimension * 0.48f,
                        style = Stroke(width = 2.0f)
                    )
                }
                AnimatedContent(trigger.value, label = "avatar_anim") {
                    val avatars = if (DataService.hasAvatars) DataService.avatars else emptyList()
                    if (avatars.isNotEmpty()) {
                        GlideImage(
                            avatars.first().url.let { string -> Uri.parse(string) },
                            stringResource(R.string.avatar),
                            Modifier
                                .clip(CircleShape)
                                .clickable { onAvatarClick() }
                                .size(64.dp),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.ic_app_crest_round),
                            contentDescription = stringResource(R.string.app_name),
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .clickable { onAvatarClick() },
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                KineticLetterText(
                    text = fullName(child.lastName, child.firstName, child.middleName),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    triggerKey = child.contingentGuid
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = child.school.shortName,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                LiquidGlassPill(
                    selected = true,
                    accentGlow = glow.primaryGlow,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp),
                    onClick = { openBottomSheet { ClassInfo() } }
                ) {
                    Text(
                        stringResource(R.string.class_t, child.className),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickCosmicStatsRow(child: Children) {
    val glow = LocalAmoledGlow.current
    val gpa = remember(DataService.hasMarksSubject, DataService.marksSubject) {
        if (!DataService.hasMarksSubject) null
        else {
            val avgs = DataService.marksSubject.mapNotNull {
                (it.currentPeriod?.value ?: it.average).toFloatOrNull()?.takeIf { v -> v > 0f }
            }
            if (avgs.isEmpty()) null else String.format(Locale.US, "%.2f", avgs.average().toFloat())
        }
    }
    val rank = remember(DataService.hasRanking, DataService.ranking, child.contingentGuid) {
        if (DataService.hasRanking) {
            DataService.ranking.firstOrNull { it.personId == child.contingentGuid }?.rank?.rankPlace
        } else null
    }
    val activeHw = remember(DataService.hasHomeworks, DataService.homeworks) {
        if (DataService.hasHomeworks) DataService.homeworks.count { !it.isDone } else 0
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LiquidGlassCard(
            modifier = Modifier.weight(1f),
            accentGlow = glow.waterSurface,
            sound = CosmicSound.CosmicChime,
            contentPadding = PaddingValues(10.dp),
            onClick = { openBottomSheet { PortfolioAnalyticsSheet() } }
        ) {
            Text(gpa ?: "—", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = glow.waterSurface)
            Text(stringResource(R.string.overall_gpa), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
        }
        LiquidGlassCard(
            modifier = Modifier.weight(1f),
            accentGlow = Color.White,
            sound = CosmicSound.StarChime,
            contentPadding = PaddingValues(10.dp),
            onClick = { openBottomSheet { RankingList() } }
        ) {
            Text("#${rank ?: "?"}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = Color.White)
            Text(stringResource(R.string.rating), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
        }
        LiquidGlassCard(
            modifier = Modifier.weight(1f),
            accentGlow = glow.tertiaryGlow,
            sound = CosmicSound.StarChime,
            contentPadding = PaddingValues(10.dp),
            onClick = { navControllerLive.value?.navigate(NavSection.Homeworks.route) }
        ) {
            Text(activeHw.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = glow.tertiaryGlow)
            Text(stringResource(R.string.hw_status_active), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
        }
    }
}

private data class BentoProfileItem(
    val titleRes: Int,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit,
)

@Composable
private fun Cards() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val featureConfig by org.bxkr.octodiary.FeaturePrefs.state(context).collectAsState()
    val is77 = remember { DataService.subsystem == Diary.MES }

    val items = buildList {
        add(BentoProfileItem(R.string.personal_data, Icons.Rounded.Person, Color.White) { openBottomSheet { PersonalData() } })
        add(BentoProfileItem(R.string.class_label, Icons.Rounded.Group, Color.White) { openBottomSheet { ClassInfo() } })
        add(BentoProfileItem(R.string.school_and_teachers, Icons.Rounded.School, Color.White) { openBottomSheet { School() } })
        add(BentoProfileItem(R.string.portfolio_and_analytics, Icons.Rounded.BarChart, Color.White) { openBottomSheet { PortfolioAnalyticsSheet() } })
        add(BentoProfileItem(R.string.curriculum_title, Icons.Rounded.MenuBook, Color.White) { openBottomSheet { CurriculumSheet() } })
        if (featureConfig.showModuleHolidays) {
            add(BentoProfileItem(R.string.periods_and_holidays, Icons.Rounded.CalendarMonth, Color.White) { openBottomSheet { PeriodsAndHolidaysSheet() } })
        }
        if (featureConfig.showModuleExams && isExamsNotEmpty()) {
            add(BentoProfileItem(R.string.exam_results, Icons.Rounded.Grade, Color.White) { openBottomSheet { ExamResults() } })
        }
        if (featureConfig.showModuleMeals && is77) {
            add(BentoProfileItem(R.string.wallet, Icons.Rounded.Wallet, Color.White) { openBottomSheet { Wallet() } })
        }
        if (featureConfig.showModuleMeals) {
            add(BentoProfileItem(R.string.meal, Icons.Rounded.Restaurant, Color.White, ::mealOnClick))
        }
        add(BentoProfileItem(R.string.documents, Icons.Rounded.Description, Color.White) { openBottomSheet { Documents() } })
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items.chunked(2).forEachIndexed { rowIdx, pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEachIndexed { colIdx, item ->
                    OrganicAppear(
                        visible = true,
                        index = rowIdx * 2 + colIdx,
                        modifier = Modifier.weight(1f)
                    ) {
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(98.dp),
                            shape = RoundedCornerShape(22.dp),
                            accentGlow = item.accent,
                            sound = CosmicSound.WaterDrop,
                            contentPadding = PaddingValues(14.dp),
                            onClick = item.onClick
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = stringResource(item.titleRes),
                                    tint = item.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = stringResource(item.titleRes),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

private fun mealOnClick() {
    if (DataService.subsystem == Diary.MES) {
        modalDialogContentLive.value = { MealDialog() }
        modalDialogStateLive.postValue(true)
    } else {
        launchUrlLive.postValue(Uri.parse(NetworkService.MySchoolAPIConfig.FOOD_URI))
    }
}

private fun isExamsNotEmpty(): Boolean = DataService.hasGovExams && DataService.govExams.data.isNotEmpty()

private fun openBottomSheet(content: @Composable () -> Unit) {
    modalBottomSheetStateLive.postValue(true)
    modalBottomSheetContentLive.postValue(content)
}