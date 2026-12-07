package org.bxkr.octodiary.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.bxkr.octodiary.LocalActivity
import org.bxkr.octodiary.R
import org.bxkr.octodiary.audio.CosmicSound
import org.bxkr.octodiary.components.settings.About
import org.bxkr.octodiary.components.settings.Appearance
import org.bxkr.octodiary.components.settings.AudioAndMotion
import org.bxkr.octodiary.components.settings.Common
import org.bxkr.octodiary.components.settings.ConfigsSettings
import org.bxkr.octodiary.components.settings.EffectsTogglesSettings
import org.bxkr.octodiary.components.settings.ElementEditorSettings
import org.bxkr.octodiary.components.settings.NetworkAndSyncSettings
import org.bxkr.octodiary.components.settings.Notifications
import org.bxkr.octodiary.components.settings.ScreenViewsSettings
import org.bxkr.octodiary.components.settings.Security
import org.bxkr.octodiary.components.settings.WeatherSettings
import org.bxkr.octodiary.logOut
import org.bxkr.octodiary.ui.cosmic.CosmicWaterBackdrop
import org.bxkr.octodiary.ui.cosmic.KineticLetterText
import org.bxkr.octodiary.ui.cosmic.LiquidGlassCard
import org.bxkr.octodiary.ui.cosmic.LiquidGlassIconButton
import org.bxkr.octodiary.ui.cosmic.LiquidGlassPill
import org.bxkr.octodiary.ui.cosmic.OrganicAppear
import org.bxkr.octodiary.ui.theme.amoled.LocalAmoledGlow

private data class BridgeModule(
    val icon: ImageVector,
    val title: String,
    val desc: String,
    val accentColor: @Composable () -> Color,
    val content: @Composable () -> Unit,
)

@Composable
fun SettingsDialog(onDismissRequest: () -> Unit) {
    Dialog(
        properties = DialogProperties(usePlatformDefaultWidth = false),
        onDismissRequest = onDismissRequest
    ) {
        val defaultTitle = stringResource(R.string.settings)
        var selectScreen by remember { mutableStateOf(true) }
        var currentTitle by remember { mutableStateOf(defaultTitle) }
        var currentScreen by remember { mutableStateOf<@Composable () -> Unit>({}) }
        val activity = LocalActivity.current
        val glow = LocalAmoledGlow.current

        val modules = listOf(
            BridgeModule(Icons.Rounded.Brush, "Экраны и вид", "Режимы разделов, шрифт, загрузка", { Color.White }) { ScreenViewsSettings() },
            BridgeModule(Icons.Rounded.Tune, "Редактор экрана", "Перемещение, размер и скрытие блоков", { Color.White }) { ElementEditorSettings() },
            BridgeModule(Icons.Rounded.AutoAwesome, "Эффекты и физика", "Отдельные переключатели анимаций", { Color.White }) { EffectsTogglesSettings() },
            BridgeModule(Icons.Rounded.Cloud, "Погода", "Снег, дождь, листья, сакура, бабочки", { Color.White }) { WeatherSettings() },
            BridgeModule(Icons.Rounded.Settings, "Конфиги", "Пресеты, сохранение и JSON-экспорт", { Color.White }) { ConfigsSettings() },
            BridgeModule(Icons.Rounded.GraphicEq, "Сеть и фон", "Синхронизация, офлайн-кэш, VPN/прокси", { Color.White }) { NetworkAndSyncSettings() },
            BridgeModule(Icons.Rounded.Notifications, stringResource(R.string.notifications), stringResource(R.string.notifications_desc), { glow.secondaryGlow }) { Notifications() },
            BridgeModule(Icons.Rounded.Lock, stringResource(R.string.security), stringResource(R.string.security_desc), { Color.White }) { Security() },
            BridgeModule(Icons.Rounded.Settings, stringResource(R.string.common), stringResource(R.string.common_desc), { glow.primaryGlow }) { Common() },
            BridgeModule(Icons.Rounded.Info, stringResource(R.string.about), stringResource(R.string.about_desc), { Color.White }) { About() },
        )

        CosmicWaterBackdrop {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiquidGlassIconButton(
                        sound = CosmicSound.SoftTap,
                        onClick = {
                            if (selectScreen) onDismissRequest() else selectScreen = true
                        }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            stringResource(R.string.back)
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    KineticLetterText(
                        text = if (selectScreen) defaultTitle else currentTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        triggerKey = if (selectScreen) defaultTitle else currentTitle
                    )
                }

                Box(Modifier.fillMaxSize()) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !selectScreen,
                        enter = slideInHorizontally(tween(260)) { it },
                        exit = slideOutHorizontally(tween(220)) { it }
                    ) {
                        Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 28.dp)
                        ) {
                            currentScreen()
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = selectScreen,
                        enter = slideInHorizontally(tween(260)) { -it },
                        exit = slideOutHorizontally(tween(220)) { -it }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            modules.chunked(2).forEachIndexed { rowIdx, pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    pair.forEachIndexed { colIdx, mod ->
                                        val titleStr = mod.title
                                        val accent = mod.accentColor()
                                        OrganicAppear(
                                            visible = true,
                                            index = rowIdx * 2 + colIdx,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            LiquidGlassCard(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(132.dp),
                                                shape = RoundedCornerShape(24.dp),
                                                accentGlow = accent,
                                                sound = CosmicSound.WaterDrop,
                                                contentPadding = PaddingValues(16.dp),
                                                onClick = {
                                                    selectScreen = false
                                                    currentScreen = mod.content
                                                    currentTitle = titleStr
                                                }
                                            ) {
                                                Column(
                                                    modifier = Modifier.fillMaxSize(),
                                                    verticalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(38.dp)
                                                            .clip(CircleShape)
                                                            .background(accent.copy(alpha = 0.16f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            mod.icon,
                                                            contentDescription = titleStr,
                                                            tint = accent,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                    Column {
                                                        Text(
                                                            text = titleStr,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White,
                                                            maxLines = 1
                                                        )
                                                        Text(
                                                            text = mod.desc,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = Color.White.copy(alpha = 0.65f),
                                                            maxLines = 2
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(6.dp))
                            OrganicAppear(visible = true, index = 7) {
                                LiquidGlassPill(
                                    selected = false,
                                    accentGlow = MaterialTheme.colorScheme.error,
                                    sound = CosmicSound.SoftTap,
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        onDismissRequest()
                                        activity.logOut("User initiated log out from bridge settings")
                                    }
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.log_out),
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                            Spacer(Modifier.height(24.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ThemeCard(
    selected: Boolean,
    top: Color,
    middle: Color,
    bottom: Color,
    modifier: Modifier = Modifier,
    showIcon: Boolean = false,
    onClick: () -> Unit,
) {
    OutlinedCard(modifier.padding(8.dp), shape = MaterialTheme.shapes.extraLarge) {
        Box(Modifier.clickable(onClick = onClick)) {
            Icon(Icons.Rounded.AutoAwesome, null, Modifier.padding(16.dp), tint = top)
        }
    }
}
