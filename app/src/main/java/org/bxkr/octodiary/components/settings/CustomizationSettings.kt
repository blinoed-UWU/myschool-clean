package org.bxkr.octodiary.components.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.bxkr.octodiary.ButtonVisualStyle
import org.bxkr.octodiary.CustomShapePreset
import org.bxkr.octodiary.CustomizationPrefs
import org.bxkr.octodiary.DashboardViewMode
import org.bxkr.octodiary.FieldSlotConfig
import org.bxkr.octodiary.FontPreset
import org.bxkr.octodiary.HomeworksViewMode
import org.bxkr.octodiary.LessonsViewMode
import org.bxkr.octodiary.LoadingStyle
import org.bxkr.octodiary.LocalActivity
import org.bxkr.octodiary.MarksViewMode
import org.bxkr.octodiary.NormalizedPoint
import org.bxkr.octodiary.WeatherType
import org.bxkr.octodiary.normalizeDrawnPolygon
import org.bxkr.octodiary.resolveCustomShape
import org.bxkr.octodiary.toFontFamily
import org.bxkr.octodiary.ui.cosmic.LiquidGlassButton
import org.bxkr.octodiary.ui.cosmic.LiquidGlassCard
import org.bxkr.octodiary.ui.cosmic.LiquidGlassPill
import org.bxkr.octodiary.ui.cosmic.LocalGravityChaos
import kotlin.math.roundToInt

@Composable
fun WeatherAndChaosSettings() {
    val activity = LocalActivity.current
    val custom by CustomizationPrefs.state(activity).collectAsState()
    val weather = custom.weather
    val chaos = LocalGravityChaos.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        StudioHeader("Погода поверх интерфейса")

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WeatherType.values().forEach { type ->
                LiquidGlassPill(
                    selected = weather.type == type,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                    onClick = {
                        CustomizationPrefs.update(activity) {
                            it.copy(weather = it.weather.copy(type = type))
                        }
                    }
                ) {
                    Text(
                        text = type.labelRu,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            SliderRow(
                label = "Количество частиц",
                valueText = "${weather.particleCount}",
                value = weather.particleCount.toFloat(),
                range = 12f..140f,
                onChange = { v ->
                    CustomizationPrefs.update(activity) {
                        it.copy(weather = it.weather.copy(particleCount = v.roundToInt()))
                    }
                }
            )
            SliderRow(
                label = "Скорость",
                valueText = String.format("%.1f×", weather.speed),
                value = weather.speed,
                range = 0.3f..2.5f,
                onChange = { v ->
                    CustomizationPrefs.update(activity) {
                        it.copy(weather = it.weather.copy(speed = v))
                    }
                }
            )
            SliderRow(
                label = "Размер",
                valueText = String.format("%.1f×", weather.sizeScale),
                value = weather.sizeScale,
                range = 0.5f..2.2f,
                onChange = { v ->
                    CustomizationPrefs.update(activity) {
                        it.copy(weather = it.weather.copy(sizeScale = v))
                    }
                }
            )
            SliderRow(
                label = "Яркость",
                valueText = "${(weather.brightness * 100).roundToInt()}%",
                value = weather.brightness,
                range = 0.15f..1.0f,
                onChange = { v ->
                    CustomizationPrefs.update(activity) {
                        it.copy(weather = it.weather.copy(brightness = v))
                    }
                }
            )
            SliderRow(
                label = "Ветер",
                valueText = String.format("%.2f", weather.wind),
                value = weather.wind,
                range = -1.0f..1.0f,
                onChange = { v ->
                    CustomizationPrefs.update(activity) {
                        it.copy(weather = it.weather.copy(wind = v))
                    }
                }
            )
            ToggleRow(
                title = "Реакция на гироскоп",
                checked = weather.reactToGyro
            ) { checked ->
                CustomizationPrefs.update(activity) {
                    it.copy(weather = it.weather.copy(reactToGyro = checked))
                }
            }
        }

        StudioHeader("Гравитационный хаос (5 сек тряски)")

        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            ToggleRow(
                title = "Отцеплять кнопки при тряске 5 сек",
                checked = custom.shakeChaosEnabled
            ) { checked ->
                CustomizationPrefs.update(activity) { it.copy(shakeChaosEnabled = checked) }
            }
            Spacer(Modifier.height(8.dp))
            LiquidGlassButton(
                text = if (chaos.isChaosActive) "Собрать кнопки обратно" else "Запустить отцепление (тест)",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (chaos.isChaosActive) chaos.restoreAll() else chaos.triggerChaos()
                }
            )
        }
    }
}

@Composable
fun StudioCustomizerSettings() {
    val activity = LocalActivity.current
    val custom by CustomizationPrefs.state(activity).collectAsState()
    var activeFieldTab by remember { mutableIntStateOf(0) } // 0=title, 1=room, 2=time, 3=number

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StudioHeader("Вид каждого меню")

        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            EnumPillGroup(
                title = "Уроки",
                items = LessonsViewMode.values().toList(),
                selected = custom.lessonsViewMode,
                labelOf = { it.labelRu },
                onSelect = { m -> CustomizationPrefs.update(activity) { it.copy(lessonsViewMode = m) } }
            )
            EnumPillGroup(
                title = "Оценки",
                items = MarksViewMode.values().toList(),
                selected = custom.marksViewMode,
                labelOf = { it.labelRu },
                onSelect = { m -> CustomizationPrefs.update(activity) { it.copy(marksViewMode = m) } }
            )
            EnumPillGroup(
                title = "Задания",
                items = HomeworksViewMode.values().toList(),
                selected = custom.homeworksViewMode,
                labelOf = { it.labelRu },
                onSelect = { m -> CustomizationPrefs.update(activity) { it.copy(homeworksViewMode = m) } }
            )
            EnumPillGroup(
                title = "Дашборд",
                items = DashboardViewMode.values().toList(),
                selected = custom.dashboardViewMode,
                labelOf = { it.labelRu },
                onSelect = { m -> CustomizationPrefs.update(activity) { it.copy(dashboardViewMode = m) } }
            )
            EnumPillGroup(
                title = "Стиль кнопок",
                items = ButtonVisualStyle.values().toList(),
                selected = custom.buttons.style,
                labelOf = { it.labelRu },
                onSelect = { s -> CustomizationPrefs.update(activity) { it.copy(buttons = it.buttons.copy(style = s)) } }
            )
            EnumPillGroup(
                title = "Шрифт",
                items = FontPreset.values().toList(),
                selected = custom.fontPreset,
                labelOf = { it.labelRu },
                onSelect = { f -> CustomizationPrefs.update(activity) { it.copy(fontPreset = f) } }
            )
        }

        StudioHeader("Конструктор формы и рисование («Свой»)")

        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            EnumPillGroup(
                title = "Форма узла урока",
                items = CustomShapePreset.values().toList(),
                selected = custom.lessonCustomLayout.shapePreset,
                labelOf = { it.labelRu },
                onSelect = { p ->
                    CustomizationPrefs.update(activity) {
                        it.copy(lessonCustomLayout = it.lessonCustomLayout.copy(shapePreset = p))
                    }
                }
            )

            if (custom.lessonCustomLayout.shapePreset == CustomShapePreset.ROUNDED_RECT) {
                SliderRow(
                    label = "Скругление формы",
                    valueText = "${custom.lessonCustomLayout.cornerRadiusDp.roundToInt()} dp",
                    value = custom.lessonCustomLayout.cornerRadiusDp,
                    range = 2f..36f,
                    onChange = { v ->
                        CustomizationPrefs.update(activity) {
                            it.copy(lessonCustomLayout = it.lessonCustomLayout.copy(cornerRadiusDp = v))
                        }
                    }
                )
            }

            if (custom.lessonCustomLayout.shapePreset == CustomShapePreset.DRAWN) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Нарисуй форму пальцем внутри рамки:",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.78f)
                )
                Spacer(Modifier.height(6.dp))
                DrawShapePad(
                    savedPolygon = custom.drawnPolygon,
                    onSavePolygon = { poly ->
                        CustomizationPrefs.update(activity) {
                            it.copy(
                                drawnPolygon = poly,
                                lessonCustomLayout = it.lessonCustomLayout.copy(shapePreset = CustomShapePreset.DRAWN)
                            )
                        }
                    }
                )
            }

            Spacer(Modifier.height(10.dp))

            // Live mini-preview of the custom lesson node
            val previewShape = resolveCustomShape(
                preset = custom.lessonCustomLayout.shapePreset,
                cornerDp = custom.lessonCustomLayout.cornerRadiusDp,
                drawnPolygon = custom.drawnPolygon
            )
            val l = custom.lessonCustomLayout
            val fontFamily = custom.fontPreset.toFontFamily()
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(136.dp)
                    .clip(previewShape)
                    .background(Color(0xFF0B0B0B))
                    .border(1.3.dp, Color.White, previewShape),
                contentAlignment = Alignment.Center
            ) {
                if (l.numberSlot.visible) {
                    Text(
                        text = "01",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = (10f * l.numberSlot.scale).sp),
                        color = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.graphicsLayer {
                            translationX = l.numberSlot.offsetX * 120f
                            translationY = l.numberSlot.offsetY * 120f
                        }
                    )
                }
                if (l.titleSlot.visible) {
                    Text(
                        text = "Алгебра",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = (12f * l.titleSlot.scale).sp),
                        color = Color.White,
                        modifier = Modifier.graphicsLayer {
                            translationX = l.titleSlot.offsetX * 120f
                            translationY = l.titleSlot.offsetY * 120f
                        }
                    )
                }
                if (l.roomSlot.visible) {
                    Text(
                        text = "каб. 304",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = fontFamily, fontSize = (10f * l.roomSlot.scale).sp),
                        color = Color.White.copy(alpha = 0.70f),
                        modifier = Modifier.graphicsLayer {
                            translationX = l.roomSlot.offsetX * 120f
                            translationY = l.roomSlot.offsetY * 120f
                        }
                    )
                }
                if (l.timeSlot.visible) {
                    Text(
                        text = "09:20",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace, fontSize = (9f * l.timeSlot.scale).sp),
                        color = Color.White.copy(alpha = 0.60f),
                        modifier = Modifier.graphicsLayer {
                            translationX = l.timeSlot.offsetX * 120f
                            translationY = l.timeSlot.offsetY * 120f
                        }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            ToggleRow("Линия перемены", l.showBreakLine) { v ->
                CustomizationPrefs.update(activity) { it.copy(lessonCustomLayout = it.lessonCustomLayout.copy(showBreakLine = v)) }
            }
            ToggleRow("Полоса прогресса дня", l.showDayProgress) { v ->
                CustomizationPrefs.update(activity) { it.copy(lessonCustomLayout = it.lessonCustomLayout.copy(showDayProgress = v)) }
            }
            ToggleRow("Соединительные линии", l.showConnectorLines) { v ->
                CustomizationPrefs.update(activity) { it.copy(lessonCustomLayout = it.lessonCustomLayout.copy(showConnectorLines = v)) }
            }
            ToggleRow("Бейдж оценки / ДЗ", l.showHomeworkBadge) { v ->
                CustomizationPrefs.update(activity) { it.copy(lessonCustomLayout = it.lessonCustomLayout.copy(showHomeworkBadge = v)) }
            }

            Spacer(Modifier.height(8.dp))
            val fieldNames = listOf("Название", "Кабинет", "Время", "Номер")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                fieldNames.forEachIndexed { idx, name ->
                    LiquidGlassPill(
                        selected = activeFieldTab == idx,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        onClick = { activeFieldTab = idx }
                    ) {
                        Text(name, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            val currentSlot: FieldSlotConfig = when (activeFieldTab) {
                0 -> l.titleSlot
                1 -> l.roomSlot
                2 -> l.timeSlot
                else -> l.numberSlot
            }
            fun updateSlot(transform: (FieldSlotConfig) -> FieldSlotConfig) {
                CustomizationPrefs.update(activity) { cur ->
                    val lay = cur.lessonCustomLayout
                    val updatedLay = when (activeFieldTab) {
                        0 -> lay.copy(titleSlot = transform(lay.titleSlot))
                        1 -> lay.copy(roomSlot = transform(lay.roomSlot))
                        2 -> lay.copy(timeSlot = transform(lay.timeSlot))
                        else -> lay.copy(numberSlot = transform(lay.numberSlot))
                    }
                    cur.copy(lessonCustomLayout = updatedLay)
                }
            }
            ToggleRow("Показывать поле «${fieldNames[activeFieldTab]}»", currentSlot.visible) { vis ->
                updateSlot { it.copy(visible = vis) }
            }
            SliderRow("Сдвиг X", String.format("%.2f", currentSlot.offsetX), currentSlot.offsetX, -0.45f..0.45f) { v ->
                updateSlot { it.copy(offsetX = v) }
            }
            SliderRow("Сдвиг Y", String.format("%.2f", currentSlot.offsetY), currentSlot.offsetY, -0.45f..0.45f) { v ->
                updateSlot { it.copy(offsetY = v) }
            }
            SliderRow("Размер шрифта", String.format("%.2f×", currentSlot.scale), currentSlot.scale, 0.7f..1.5f) { v ->
                updateSlot { it.copy(scale = v) }
            }
        }

        StudioHeader("Кнопки и Liquid Glass")

        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            val b = custom.buttons
            SliderRow("Размер кнопок", String.format("%.2f×", b.scale), b.scale, 0.75f..1.35f) { v ->
                CustomizationPrefs.update(activity) { it.copy(buttons = it.buttons.copy(scale = v)) }
            }
            SliderRow("Скругление кнопок", "${b.cornerRadiusDp.roundToInt()} dp", b.cornerRadiusDp, 4f..32f) { v ->
                CustomizationPrefs.update(activity) { it.copy(buttons = it.buttons.copy(cornerRadiusDp = v)) }
            }
            SliderRow("Выход Liquid Glass за рамку", String.format("%.2f×", b.liquidGlassOverflow), b.liquidGlassOverflow, 0f..1.5f) { v ->
                CustomizationPrefs.update(activity) { it.copy(buttons = it.buttons.copy(liquidGlassOverflow = v)) }
            }
            ToggleRow("Кнопка выбора профиля сверху", b.showTopProfileBtn) { v ->
                CustomizationPrefs.update(activity) { it.copy(buttons = it.buttons.copy(showTopProfileBtn = v)) }
            }
            ToggleRow("Кнопка календаря сверху", b.showTopCalendarBtn) { v ->
                CustomizationPrefs.update(activity) { it.copy(buttons = it.buttons.copy(showTopCalendarBtn = v)) }
            }
            ToggleRow("Кнопка добавления события", b.showTopAddEventBtn) { v ->
                CustomizationPrefs.update(activity) { it.copy(buttons = it.buttons.copy(showTopAddEventBtn = v)) }
            }
            ToggleRow("Кнопка фильтра / сортировки", b.showTopFilterBtn) { v ->
                CustomizationPrefs.update(activity) { it.copy(buttons = it.buttons.copy(showTopFilterBtn = v)) }
            }
            ToggleRow("Стрелки недель в уроках", b.showWeekArrows) { v ->
                CustomizationPrefs.update(activity) { it.copy(buttons = it.buttons.copy(showWeekArrows = v)) }
            }
            ToggleRow("Кнопка «Сегодня»", b.showTodayBtn) { v ->
                CustomizationPrefs.update(activity) { it.copy(buttons = it.buttons.copy(showTodayBtn = v)) }
            }
            ToggleRow("Подписи в нижней панели", b.showBottomNavLabels) { v ->
                CustomizationPrefs.update(activity) { it.copy(buttons = it.buttons.copy(showBottomNavLabels = v)) }
            }
        }

        StudioHeader("Экран загрузки")

        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            val ls = custom.loadingScreen
            EnumPillGroup(
                title = "Стиль загрузки",
                items = LoadingStyle.values().toList(),
                selected = ls.style,
                labelOf = { it.labelRu },
                onSelect = { st ->
                    CustomizationPrefs.update(activity) { it.copy(loadingScreen = it.loadingScreen.copy(style = st)) }
                }
            )
            ToggleRow("Точечные часы сверху", ls.showClock) { v ->
                CustomizationPrefs.update(activity) { it.copy(loadingScreen = it.loadingScreen.copy(showClock = v)) }
            }
            ToggleRow("Факты и фразы снизу", ls.showFacts) { v ->
                CustomizationPrefs.update(activity) { it.copy(loadingScreen = it.loadingScreen.copy(showFacts = v)) }
            }
            var titleDraft by remember(ls.customTitle) { mutableStateOf(ls.customTitle) }
            OutlinedTextField(
                value = titleDraft,
                onValueChange = { txt ->
                    titleDraft = txt
                    CustomizationPrefs.update(activity) { it.copy(loadingScreen = it.loadingScreen.copy(customTitle = txt)) }
                },
                label = { Text("Текст загрузки (по умолчанию Loading)") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                    focusedLabelColor = Color.White,
                    unfocusedLabelColor = Color.White.copy(alpha = 0.6f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            var factsDraft by remember(ls.customFactsRaw) { mutableStateOf(ls.customFactsRaw) }
            OutlinedTextField(
                value = factsDraft,
                onValueChange = { txt ->
                    factsDraft = txt
                    CustomizationPrefs.update(activity) { it.copy(loadingScreen = it.loadingScreen.copy(customFactsRaw = txt)) }
                },
                label = { Text("Свои фразы (каждая с новой строки)") },
                minLines = 2,
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                    focusedLabelColor = Color.White,
                    unfocusedLabelColor = Color.White.copy(alpha = 0.6f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        LiquidGlassButton(
            text = "Сбросить всю кастомизацию",
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            onClick = { CustomizationPrefs.reset(activity) }
        )
    }
}

@Composable
private fun DrawShapePad(
    savedPolygon: List<NormalizedPoint>,
    onSavePolygon: (List<NormalizedPoint>) -> Unit,
) {
    val activeStroke = remember { mutableStateListOf<NormalizedPoint>() }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black)
                .border(1.dp, Color.White.copy(alpha = 0.32f), RoundedCornerShape(16.dp))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        activeStroke.clear()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        activeStroke.add(NormalizedPoint((down.position.x / w).coerceIn(0f, 1f), (down.position.y / h).coerceIn(0f, 1f)))
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                            if (ch == null || !ch.pressed) break
                            activeStroke.add(NormalizedPoint((ch.position.x / w).coerceIn(0f, 1f), (ch.position.y / h).coerceIn(0f, 1f)))
                            ch.consume()
                        }
                        val normalized = normalizeDrawnPolygon(activeStroke.toList())
                        if (normalized.size >= 3) {
                            onSavePolygon(normalized)
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val poly = if (activeStroke.size >= 3) activeStroke.toList() else savedPolygon
                if (poly.size >= 3) {
                    val path = Path().apply {
                        poly.forEachIndexed { idx, p ->
                            val x = p.x * size.width
                            val y = p.y * size.height
                            if (idx == 0) moveTo(x, y) else lineTo(x, y)
                        }
                        close()
                    }
                    drawPath(path, color = Color.White.copy(alpha = 0.14f))
                    drawPath(path, color = Color.White, style = Stroke(width = 2.5f, cap = StrokeCap.Round))
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            LiquidGlassPill(
                onClick = {
                    activeStroke.clear()
                    onSavePolygon(emptyList())
                },
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text("Очистить форму", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun StudioHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = Color.White.copy(alpha = 0.88f),
        modifier = Modifier.padding(start = 18.dp, top = 6.dp)
    )
}

@Composable
private fun <T> EnumPillGroup(
    title: String,
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.72f)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEach { item ->
                LiquidGlassPill(
                    selected = item == selected,
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 5.dp),
                    onClick = { onSelect(item) }
                ) {
                    Text(labelOf(item), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.82f))
            Text(valueText, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = Color.White)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            valueRange = range,
            onValueChange = onChange,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.22f)
            )
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.88f),
            modifier = Modifier.weight(1f).padding(end = 8.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = Color.White,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color.Black,
                uncheckedBorderColor = Color.White.copy(alpha = 0.4f)
            )
        )
    }
}
