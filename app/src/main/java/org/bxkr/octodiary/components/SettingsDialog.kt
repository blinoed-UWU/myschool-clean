package org.bxkr.octodiary.components

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding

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
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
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
import org.bxkr.octodiary.ui.adaptive.LocalAdaptiveMetrics
import org.bxkr.octodiary.ui.cosmic.CosmicWaterBackdrop
import org.bxkr.octodiary.ui.cosmic.KineticLetterText
import org.bxkr.octodiary.ui.cosmic.LiquidGlassCard
import org.bxkr.octodiary.ui.cosmic.LiquidGlassIconButton
import org.bxkr.octodiary.ui.cosmic.LiquidGlassPill
import org.bxkr.octodiary.ui.cosmic.OrganicAppear
import org.bxkr.octodiary.watch.watchRotaryScroll

private data class BridgeModule(
    val icon: ImageVector,
    val title: String,
    val desc: String,
    val keywords: String,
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
        var selectedIdx by remember { mutableStateOf(0) }
        var searchQuery by remember { mutableStateOf("") }
        val activity = LocalActivity.current
        val metrics = LocalAdaptiveMetrics.current

        val modules = listOf(
            BridgeModule(Icons.Rounded.Brush, "Экраны и вид", "Режимы разделов, шрифт, загрузка, маскот", "уроки оценки задания главная шрифт загрузка маскот люм", { ScreenViewsSettings() }),
            BridgeModule(Icons.Rounded.Tune, "Редактор экрана", "Перемещение, размер и скрытие блоков", "редактор форма форма урока кнопки панель", { ElementEditorSettings() }),
            BridgeModule(Icons.Rounded.AutoAwesome, "Эффекты и физика", "Анимации, стекло, гироскоп и производительность", "жидкое стекло анимации гироскоп тряска производительность эко", { EffectsTogglesSettings() }),
            BridgeModule(Icons.Rounded.GraphicEq, "Звук и отклик", "Органические звуки и тактильная отдача", "звук отклик вибрация хаптик", { AudioAndMotion() }),
            BridgeModule(Icons.Rounded.Cloud, "Погода", "Снег, дождь, листья, сакура, бабочки", "погода снег дождь сакура бабочки ветер", { WeatherSettings() }),
            BridgeModule(Icons.Rounded.Settings, "Конфиги", "Пресеты, сохранение и JSON-экспорт", "конфиг пресет json экспорт импорт", { ConfigsSettings() }),
            BridgeModule(Icons.Rounded.GraphicEq, "Сеть и фон", "Синхронизация, офлайн-кэш, VPN/прокси", "сеть прокси vpn фон синхронизация кэш", { NetworkAndSyncSettings() }),
            BridgeModule(Icons.Rounded.Notifications, stringResource(R.string.notifications), stringResource(R.string.notifications_desc), "уведомления фон оценки", { Notifications() }),
            BridgeModule(Icons.Rounded.Lock, stringResource(R.string.security), stringResource(R.string.security_desc), "пин код пароль отпечаток биометрия", { Security() }),
            BridgeModule(Icons.Rounded.Settings, stringResource(R.string.common), stringResource(R.string.common_desc), "общие звонки неделя гид", { Common() }),
            BridgeModule(Icons.Rounded.Info, stringResource(R.string.about), stringResource(R.string.about_desc), "версия о приложении часы", { About() }),
        )

        val filteredModules = remember(searchQuery, modules.size) {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) modules else modules.filter {
                it.title.lowercase().contains(q) || it.desc.lowercase().contains(q) || it.keywords.contains(q)
            }
        }
        val activeModule = modules.getOrElse(selectedIdx) { modules.first() }
        val currentTitle = if (selectScreen && !metrics.twoPane) defaultTitle else activeModule.title

        CosmicWaterBackdrop {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (metrics.isWatch) 24.dp else metrics.horizontalPadding,
                            vertical = if (metrics.isWatch) 8.dp else 12.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (metrics.isWatch) Arrangement.Center else Arrangement.Start
                ) {
                    LiquidGlassIconButton(
                        size = if (metrics.isWatch) 28.dp else 40.dp,
                        sound = CosmicSound.SoftTap,
                        onClick = {
                            if (selectScreen || metrics.twoPane) onDismissRequest() else selectScreen = true
                        }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            stringResource(R.string.back),
                            modifier = Modifier.size(if (metrics.isWatch) 16.dp else 20.dp)
                        )
                    }
                    Spacer(Modifier.width(if (metrics.isWatch) 8.dp else 14.dp))
                    KineticLetterText(
                        text = currentTitle,
                        style = if (metrics.isWatch) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        triggerKey = currentTitle
                    )
                }

                if (metrics.twoPane) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Column(
                            modifier = Modifier
                                .width(280.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Поиск по настройкам") },
                                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color(0xFF888888)) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.White,
                                    unfocusedBorderColor = Color(0xFF262626),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            filteredModules.forEach { mod ->
                                val realIdx = modules.indexOf(mod)
                                val isSel = realIdx == selectedIdx
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSel) Color(0xFF1A1A1A) else Color(0xFF0A0A0A))
                                        .clickable { selectedIdx = realIdx }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(mod.icon, null, tint = if (isSel) Color.White else Color(0xFF888888), modifier = Modifier.size(18.dp))
                                    Text(
                                        text = mod.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isSel) Color.White else Color(0xFFA3A3A3)
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            LiquidGlassPill(
                                selected = false,
                                sound = CosmicSound.SoftTap,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    onDismissRequest()
                                    activity.logOut("User initiated log out from bridge settings")
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(text = stringResource(R.string.log_out), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(bottom = 28.dp)
                        ) {
                            activeModule.content()
                        }
                    }
                } else {
                    Box(Modifier.fillMaxSize()) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = !selectScreen,
                            enter = slideInHorizontally(tween(260)) { it },
                            exit = slideOutHorizontally(tween(220)) { it }
                        ) {
                            val detailScroll = rememberScrollState()
                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .then(if (metrics.isWatch) Modifier.watchRotaryScroll(detailScroll) else Modifier)
                                    .verticalScroll(detailScroll)
                                    .padding(bottom = if (metrics.isWatch) metrics.roundBottomPadding else 28.dp)
                            ) {
                                activeModule.content()
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = selectScreen,
                            enter = slideInHorizontally(tween(260)) { -it },
                            exit = slideOutHorizontally(tween(220)) { -it }
                        ) {
                            val listScroll = rememberScrollState()
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(if (metrics.isWatch) Modifier.watchRotaryScroll(listScroll) else Modifier)
                                    .verticalScroll(listScroll)
                                    .padding(horizontal = metrics.horizontalPadding, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("Поиск по настройкам") },
                                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color(0xFF888888)) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color.White,
                                        unfocusedBorderColor = Color(0xFF262626),
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                filteredModules.chunked(2).forEachIndexed { rowIdx, pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        pair.forEachIndexed { colIdx, mod ->
                                            val realIdx = modules.indexOf(mod)
                                            OrganicAppear(
                                                visible = true,
                                                index = rowIdx * 2 + colIdx,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                LiquidGlassCard(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(126.dp),
                                                    shape = RoundedCornerShape(18.dp),
                                                    sound = CosmicSound.WaterDrop,
                                                    contentPadding = PaddingValues(14.dp),
                                                    onClick = {
                                                        selectedIdx = realIdx
                                                        selectScreen = false
                                                    }
                                                ) {
                                                    Column(
                                                        modifier = Modifier.fillMaxSize(),
                                                        verticalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(34.dp)
                                                                .clip(CircleShape)
                                                                .background(Color.White.copy(alpha = 0.08f)),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Icon(
                                                                mod.icon,
                                                                contentDescription = mod.title,
                                                                tint = Color.White,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                        Column {
                                                            Text(
                                                                text = mod.title,
                                                                style = MaterialTheme.typography.titleSmall,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = Color.White,
                                                                maxLines = 1
                                                            )
                                                            Text(
                                                                text = mod.desc,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = Color(0xFF888888),
                                                                maxLines = 2
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        if (pair.size == 1) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }

                                Spacer(Modifier.height(6.dp))
                                OrganicAppear(visible = true, index = 7) {
                                    LiquidGlassPill(
                                        selected = false,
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
}
