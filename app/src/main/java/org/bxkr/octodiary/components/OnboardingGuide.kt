package org.bxkr.octodiary.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.MutableLiveData
import kotlinx.coroutines.launch
import org.bxkr.octodiary.ui.cosmic.DraggableLiquidGlassBar
import org.bxkr.octodiary.ui.cosmic.LiquidGlassButton
import org.bxkr.octodiary.ui.cosmic.LiquidGlassCard
import org.bxkr.octodiary.ui.cosmic.LiquidGlassPill
import org.bxkr.octodiary.ui.cosmic.LiquidGlassPrimaryButton

const val PREF_ONBOARDING_DONE = "onboarding_guide_v4_done"
val showOnboardingGuideLive = MutableLiveData(false)

fun shouldShowOnboardingGuide(
    isLoggedIn: Boolean,
    isLoaded: Boolean,
    alreadyCompleted: Boolean,
): Boolean = isLoggedIn && isLoaded && !alreadyCompleted

private data class GuideSlide(
    val title: String,
    val subtitle: String,
    val bullets: List<String>,
)

private val guideSlides = listOf(
    GuideSlide(
        title = "Стеклянная навигация",
        subtitle = "Зажми и води палец по нижней панели или полосе дней недели — линза плавно переключает экраны и дни на лету.",
        bullets = listOf(
            "Попробуй потянуть панель ниже влево и вправо",
            "Быстрый тап тоже работает мгновенно"
        )
    ),
    GuideSlide(
        title = "Уроки — пузыри и волна",
        subtitle = "Связанные пузыри Nothing, классический список, кабель или свой конструктор формы.",
        bullets = listOf(
            "Тап по экрану пускает волну Liquid Glass, которая отталкивает соседние пузыри",
            "Пузыри тянутся как резина и открывают ДЗ по нажатию",
            "Свайпай дни за границы недели для следующей недели"
        )
    ),
    GuideSlide(
        title = "Оценки — 3D Солнечная система",
        subtitle = "Оценки за сегодня на орбитах 8 планет с обзором со всех сторон.",
        bullets = listOf(
            "Веди пальцем — вращай 3D-камеру и звёзды; щипок — зум до 10x",
            "Выбери планету и нажми «3D Обзор 10x», чтобы рассмотреть её вблизи",
            "Удерживай пустой фон — звёзды затянет в чёрную дыру"
        )
    ),
    GuideSlide(
        title = "Задания — звёздное небо",
        subtitle = "Белые звёзды ДЗ лёгкие — их можно оттягивать пальцем или переключить на список.",
        bullets = listOf(
            "При ведении по фону появляются нити созвездий",
            "Тап по звезде открывает текст задания и вложения"
        )
    ),
    GuideSlide(
        title = "Конструктор, погода и хаос",
        subtitle = "Настраивай буквально всё: формы, рисование пальцем, шрифты, кнопки, погоду и тряску.",
        bullets = listOf(
            "Настройки → Конструктор: свой макет уроков, формы и экран загрузки",
            "Настройки → Погода и хаос: снег, дождь, сакура, бабочки и тряска 5 сек"
        )
    )
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingGuideOverlay(
    onFinish: () -> Unit,
) {
    val pageCount = guideSlides.size
    val pagerState = rememberPagerState { pageCount }
    val coroutineScope = rememberCoroutineScope()

    BackHandler(enabled = true) {
        if (pagerState.currentPage > 0) {
            coroutineScope.launch {
                pagerState.animateScrollToPage(pagerState.currentPage - 1)
            }
        } else {
            onFinish()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF6000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {}
            .systemBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${pagerState.currentPage + 1} / $pageCount",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.65f),
                    fontWeight = FontWeight.Medium
                )
                LiquidGlassPill(
                    onClick = onFinish,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Пропустить",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                val slide = guideSlides[page]
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(22.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            when (page) {
                                0 -> GuideGlassVisual()
                                1 -> GuideLessonsCableVisual()
                                2 -> GuideSolarSystemVisual()
                                3 -> GuideConstellationVisual()
                                else -> GuideSettingsVisual()
                            }

                            Spacer(Modifier.height(20.dp))

                            Text(
                                text = slide.title,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(10.dp))

                            Text(
                                text = slide.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.82f),
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(16.dp))

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                slide.bullets.forEach { bullet ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 7.dp)
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = bullet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.72f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(pageCount) { index ->
                        val active = pagerState.currentPage == index
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 22.dp else 6.dp,
                            animationSpec = tween(220),
                            label = "guide_dot_w"
                        )
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(
                                    if (active) Color.White else Color.White.copy(alpha = 0.28f)
                                )
                        )
                    }
                }

                val isFirst = pagerState.currentPage == 0
                val isLast = pagerState.currentPage == pageCount - 1

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isFirst) {
                        LiquidGlassButton(
                            text = "Назад",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                }
                            }
                        )
                    }
                    LiquidGlassPrimaryButton(
                        text = if (isLast) "Начать" else "Далее",
                        modifier = Modifier.weight(if (isFirst) 1f else 1.4f),
                        onClick = {
                            if (isLast) {
                                onFinish()
                            } else {
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideGlassVisual() {
    var demoIndex by remember { mutableIntStateOf(0) }
    val demoLabels = listOf("Уроки", "Оценки", "ДЗ")

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        DraggableLiquidGlassBar(
            itemCount = demoLabels.size,
            selectedIndex = demoIndex,
            onSelect = { demoIndex = it },
            modifier = Modifier.fillMaxWidth(),
            barHeight = 48.dp,
            cornerRadius = 24.dp
        ) { idx, isSelected, lensProximity ->
            Text(
                text = demoLabels[idx],
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = Color.White.copy(alpha = 0.52f + 0.48f * lensProximity)
            )
        }
        Text(
            text = "Потяни линзу прямо здесь",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.50f)
        )
    }
}

@Composable
private fun GuideLessonsCableVisual() {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp)
    ) {
        val cx = size.width * 0.5f
        val topY = 14f
        val midY = size.height * 0.52f
        val botY = size.height - 14f
        val pullX = cx + 26f

        val cable = Path().apply {
            moveTo(cx, topY)
            cubicTo(cx, topY + 24f, pullX, midY - 24f, pullX, midY)
            cubicTo(pullX, midY + 24f, cx, botY - 24f, cx, botY)
        }
        drawPath(
            path = cable,
            color = Color.White.copy(alpha = 0.8f),
            style = Stroke(width = 6f, cap = StrokeCap.Round)
        )

        drawCircle(color = Color.Black, radius = 10f, center = Offset(cx, topY))
        drawCircle(color = Color.White, radius = 10f, center = Offset(cx, topY), style = Stroke(2.5f))

        drawCircle(color = Color.White, radius = 14f, center = Offset(pullX, midY))
        drawCircle(color = Color.Black, radius = 5f, center = Offset(pullX, midY))

        drawCircle(color = Color.Black, radius = 10f, center = Offset(cx, botY))
        drawCircle(color = Color.White, radius = 10f, center = Offset(cx, botY), style = Stroke(2.5f))
    }
}

@Composable
private fun GuideSolarSystemVisual() {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp)
    ) {
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        val radii = listOf(22f, 36f, 50f)
        radii.forEachIndexed { idx, r ->
            drawCircle(
                color = Color.White.copy(alpha = 0.24f + idx * 0.08f),
                radius = r,
                center = center,
                style = Stroke(width = 1.5f)
            )
        }
        drawCircle(color = Color.White, radius = 9f, center = center)
        drawCircle(color = Color.White, radius = 4f, center = Offset(center.x + 22f, center.y - 2f))
        drawCircle(color = Color.White, radius = 5.5f, center = Offset(center.x - 26f, center.y + 24f))
        drawCircle(color = Color.White, radius = 4.5f, center = Offset(center.x + 42f, center.y + 26f))
    }
}

@Composable
private fun GuideConstellationVisual() {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(104.dp)
    ) {
        val pts = listOf(
            Offset(size.width * 0.24f, size.height * 0.65f),
            Offset(size.width * 0.42f, size.height * 0.28f),
            Offset(size.width * 0.58f, size.height * 0.62f),
            Offset(size.width * 0.76f, size.height * 0.34f),
        )
        for (i in 0 until pts.size - 1) {
            drawLine(
                color = Color.White.copy(alpha = 0.38f),
                start = pts[i],
                end = pts[i + 1],
                strokeWidth = 2f
            )
        }
        pts.forEachIndexed { idx, p ->
            val r = if (idx % 2 == 0) 6.5f else 5f
            drawCircle(color = Color.White, radius = r, center = p)
        }
    }
}

@Composable
private fun GuideSettingsVisual() {
    Box(
        modifier = Modifier
            .size(84.dp)
            .clip(CircleShape)
            .background(Color.Black)
            .border(1.2.dp, Color.White.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Tune,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(36.dp)
        )
    }
}
