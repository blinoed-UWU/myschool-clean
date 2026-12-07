package org.bxkr.octodiary.components.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.bxkr.octodiary.FeaturePrefs
import org.bxkr.octodiary.LocalActivity
import org.bxkr.octodiary.R
import org.bxkr.octodiary.audio.OrganicSoundEngine
import org.bxkr.octodiary.components.SwitchPreference
import org.bxkr.octodiary.components.showOnboardingGuideLive
import org.bxkr.octodiary.get
import org.bxkr.octodiary.mainPrefs
import org.bxkr.octodiary.save
import org.bxkr.octodiary.ui.cosmic.LiquidGlassButton
import org.bxkr.octodiary.ui.cosmic.LiquidGlassCard
import org.bxkr.octodiary.ui.cosmic.OrganicAppear
import org.bxkr.octodiary.ui.cosmic.PREF_COSMIC_INTENSITY
import org.bxkr.octodiary.ui.theme.amoled.LocalAmoledGlow
import kotlin.math.roundToInt

@Composable
fun AudioAndMotion() {
    val activity = LocalActivity.current
    val glow = LocalAmoledGlow.current
    val featureConfig by FeaturePrefs.state(activity).collectAsState()

    val hapticsEnabled = remember {
        mutableStateOf(
            activity.mainPrefs.get<Boolean>(OrganicSoundEngine.PREF_HAPTICS_ENABLED) ?: true
        )
    }
    var visualIntensity by remember {
        mutableFloatStateOf(
            (activity.mainPrefs.get<Float>(PREF_COSMIC_INTENSITY) ?: 1.0f).coerceIn(0.3f, 1.4f)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionHeader("Сенсоры и физика")

        SwitchPreference(
            title = stringResource(R.string.cosmic_haptics_title),
            description = stringResource(R.string.cosmic_haptics_desc),
            listenState = hapticsEnabled
        ) { enabled ->
            hapticsEnabled.value = enabled
            activity.mainPrefs.save(OrganicSoundEngine.PREF_HAPTICS_ENABLED to enabled)
        }

        FeatureToggleRow(
            title = "Гироскоп (3D-параллакс)",
            description = "Наклон телефона сдвигает глубину планет, звёзд и кабеля",
            checked = featureConfig.gyroscopeEnabled
        ) { enabled ->
            FeaturePrefs.update(activity) { it.copy(gyroscopeEnabled = enabled) }
        }

        FeatureToggleRow(
            title = "Резиновое перетягивание",
            description = "Разная тяжесть оттяжки для Солнца, планет, узлов уроков и звёзд",
            checked = featureConfig.rubberPhysicsEnabled
        ) { enabled ->
            FeaturePrefs.update(activity) { it.copy(rubberPhysicsEnabled = enabled) }
        }

        FeatureToggleRow(
            title = "Интерактивные эффекты фона",
            description = "Волны воды в уроках, чёрная дыра в оценках и нити созвездий в ДЗ",
            checked = featureConfig.interactiveEffectsEnabled
        ) { enabled ->
            FeaturePrefs.update(activity) { it.copy(interactiveEffectsEnabled = enabled) }
        }

        OrganicAppear(visible = true, index = 1) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                accentGlow = glow.tertiaryGlow
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.cosmic_intensity_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                    }
                    Text(
                        "${(visualIntensity * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
                Slider(
                    value = visualIntensity,
                    valueRange = 0.3f..1.4f,
                    onValueChange = { visualIntensity = it },
                    onValueChangeFinished = {
                        activity.mainPrefs.save(PREF_COSMIC_INTENSITY to visualIntensity)
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White
                    )
                )
            }
        }

        SectionHeader("Вкладки нижней панели")

        FeatureToggleRow(
            title = "Вкладка «Задания»",
            description = "Звёздное небо домашних заданий",
            checked = featureConfig.showTabHomeworks
        ) { enabled ->
            FeaturePrefs.update(activity) { it.copy(showTabHomeworks = enabled) }
        }

        FeatureToggleRow(
            title = "Вкладка «Дашборд»",
            description = "Сводка дня, сфера и быстрые виджеты",
            checked = featureConfig.showTabDashboard
        ) { enabled ->
            FeaturePrefs.update(activity) { it.copy(showTabDashboard = enabled) }
        }

        FeatureToggleRow(
            title = "Вкладка «Оценки»",
            description = "Солнечная система и предметы триместра",
            checked = featureConfig.showTabMarks
        ) { enabled ->
            FeaturePrefs.update(activity) { it.copy(showTabMarks = enabled) }
        }

        SectionHeader("Модули Дашборда и Профиля")

        FeatureToggleRow(
            title = "Интерактивная водная сфера",
            description = "Карточка с волной на Дашборде",
            checked = featureConfig.showModuleOrbCard
        ) { enabled ->
            FeaturePrefs.update(activity) { it.copy(showModuleOrbCard = enabled) }
        }

        FeatureToggleRow(
            title = "Рейтинг в классе",
            description = "Позиция в классе на Дашборде",
            checked = featureConfig.showModuleRating
        ) { enabled ->
            FeaturePrefs.update(activity) { it.copy(showModuleRating = enabled) }
        }

        FeatureToggleRow(
            title = "Посещения (турникеты)",
            description = "Время входа и выхода из школы",
            checked = featureConfig.showModuleVisits
        ) { enabled ->
            FeaturePrefs.update(activity) { it.copy(showModuleVisits = enabled) }
        }

        FeatureToggleRow(
            title = "Питание и баланс",
            description = "Кошелёк и меню столовой в Профиле",
            checked = featureConfig.showModuleMeals
        ) { enabled ->
            FeaturePrefs.update(activity) { it.copy(showModuleMeals = enabled) }
        }

        FeatureToggleRow(
            title = "Результаты экзаменов",
            description = "Блок ОГЭ / ЕГЭ в Профиле",
            checked = featureConfig.showModuleExams
        ) { enabled ->
            FeaturePrefs.update(activity) { it.copy(showModuleExams = enabled) }
        }

        FeatureToggleRow(
            title = "Каникулы и периоды",
            description = "Карточка ближайших каникул",
            checked = featureConfig.showModuleHolidays
        ) { enabled ->
            FeaturePrefs.update(activity) { it.copy(showModuleHolidays = enabled) }
        }

        SectionHeader("Обучение")

        LiquidGlassButton(
            text = "Показать гайд заново",
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            onClick = {
                showOnboardingGuideLive.value = true
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = Color.White.copy(alpha = 0.85f),
        modifier = Modifier.padding(start = 18.dp, top = 8.dp, bottom = 2.dp)
    )
}

@Composable
private fun FeatureToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val state = remember(checked) { mutableStateOf(checked) }
    SwitchPreference(
        title = title,
        description = description,
        listenState = state
    ) { next ->
        state.value = next
        onCheckedChange(next)
    }
}
