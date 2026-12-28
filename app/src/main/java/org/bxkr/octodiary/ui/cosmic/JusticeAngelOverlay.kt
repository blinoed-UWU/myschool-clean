package org.bxkr.octodiary.ui.cosmic

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.bxkr.octodiary.BuildConfig
import org.bxkr.octodiary.DataService
import org.bxkr.octodiary.LocalAppCustomization
import org.bxkr.octodiary.NavSection
import org.bxkr.octodiary.PerformanceProfile
import org.bxkr.octodiary.R
import org.bxkr.octodiary.audio.CosmicSound
import org.bxkr.octodiary.audio.rememberSoundPlayer
import org.bxkr.octodiary.formatToDay
import org.bxkr.octodiary.ui.adaptive.LocalAdaptiveMetrics
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class AngelMood(@DrawableRes val drawableRes: Int) {
    IDLE(R.drawable.mascot_angel_idle),
    WALK(R.drawable.mascot_angel_walk),
    HAPPY(R.drawable.mascot_angel_happy),
    DRAGGED(R.drawable.mascot_angel_dragged),
    DIZZY(R.drawable.mascot_angel_dizzy),
    STUDY(R.drawable.mascot_angel_study),
}

private val PHRASES_BY_ROUTE: Map<String, List<String>> = mapOf(
    NavSection.Dashboard.route to listOf(
        "Весы настроены. Смотрим, как прошёл день!",
        "Порядок в делах — спокойствие на душе.",
        "Проверь радар четверти, вдруг пора дотянуть балл!"
    ),
    NavSection.Daybook.route to listOf(
        "Следующий урок уже на горизонте.",
        "Справедливые перемены — залог сил до вечера!",
        "Не забудь посмотреть кабинет перед выходом."
    ),
    NavSection.Homeworks.route to listOf(
        "Разберёмся с заданиями по справедливости!",
        "Открываю сразу нужный день, чтобы не листать.",
        "Выполненное ДЗ делает меня счастливее!"
    ),
    NavSection.Marks.route to listOf(
        "Каждая пятёрка перевешивает чашу весов!",
        "Средний балл честен, но всегда можно выше.",
        "В рейтинге можно подписать одноклассников."
    ),
    NavSection.Profile.route to listOf(
        "Настройки под рукой — меняй всё под себя.",
        "Справедливый интерфейс слушается своего владельца.",
        "Помни: резервный конфиг бережёт нервы!"
    ),
    "login" to listOf(
        "Привет! Я Ангел справедливости. Входи безопасно!",
        "Твои данные остаются только на устройстве.",
        "Можешь проверить демо-режим перед входом."
    )
)

private val PHRASES_DRAGGED = listOf(
    "Эй! Осторожно за воротник!",
    "Я же не воздушный шарик!",
    "Куда мы летим? Только не в двойки!",
    "Держи крепче, крылья не железные!"
)

private val PHRASES_DIZZY = listOf(
    "Ой-ой... мир крутится, как глобус...",
    "Нимб съехал! Дай секунду...",
    "Вот это бросок! Справедливость в нокауте!",
    "Потолок оказался твёрже, чем казалось..."
)

private val PHRASES_TAP = listOf(
    "Слушаю! Чем помочь?",
    "Весы справедливости на твоей стороне!",
    "Попробуй подкинуть меня вверх!",
    "Всё будет честно и по плану!"
)

private val PHRASES_CHAOS = listOf(
    "Гравитация сломалась! Спасайся!",
    "Кто трясёт телефон?! Всё падает!"
)

private fun pickRoutePhrase(route: String?, overdueCount: Int = 0): String {
    if (route == NavSection.Homeworks.route && overdueCount > 0 && Random.nextBoolean()) {
        return "Внимание: просрочено заданий — $overdueCount. Закроем их?"
    }
    val list = PHRASES_BY_ROUTE[route] ?: PHRASES_BY_ROUTE[NavSection.Dashboard.route]!!
    return list[Random.nextInt(list.size)]
}

/**
 * Renders the real drawn monochrome chibi illustration of **Ангел справедливости**
 * with subtle crossfade between moods and horizontal mirroring when walking left.
 */
@Composable
fun JusticeAngelSprite(
    mood: AngelMood,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    facingLeft: Boolean = false,
) {
    val flipScale by animateFloatAsState(
        targetValue = if (facingLeft) -1f else 1f,
        animationSpec = tween(durationMillis = 120, easing = EaseOutStrong),
        label = "angel_flip"
    )
    val custom = LocalAppCustomization.current
    val animEnabled = custom.effects.animationsEnabled

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer { scaleX = flipScale },
        contentAlignment = Alignment.BottomCenter
    ) {
        if (animEnabled) {
            AnimatedContent(
                targetState = mood,
                transitionSpec = {
                    (fadeIn(tween(130, easing = EaseOutStrong)) + scaleIn(initialScale = 0.92f, animationSpec = tween(150, easing = EaseOutStrong)))
                        .togetherWith(fadeOut(tween(100)))
                },
                label = "angel_mood_crossfade"
            ) { target ->
                Image(
                    painter = painterResource(id = target.drawableRes),
                    contentDescription = "Ангел справедливости",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            Image(
                painter = painterResource(id = mood.drawableRes),
                contentDescription = "Ангел справедливости",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Interactive roaming overlay for **Ангел справедливости**.
 * - STRICT touch pass-through: the full-screen container has NO `pointerInput`; ONLY the chibi's
 *   exact positioned box intercepts taps, drags, and fling throws.
 * - Walks autonomously along the floor above the bottom navigation bar, reacts to taps, drags,
 *   throwing with gravity/wall bounces, squash-and-stretch impact, dizzy recovery, and shake chaos.
 * - Displays crisp contextual monochrome speech bubbles matching the active screen.
 */
@Composable
fun JusticeAngelRoamingOverlay(
    currentRoute: String?,
    isVisible: Boolean,
) {
    val metrics = LocalAdaptiveMetrics.current
    val custom = LocalAppCustomization.current
    if (metrics.isWatch || BuildConfig.IS_WATCH_BUILD || !isVisible || !custom.showMascot || !custom.mascotRoamingEnabled) {
        return
    }

    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val soundPlayer = rememberSoundPlayer()
    val isChaos = LocalGravityChaos.current.isChaosActive
    val latestRoute by rememberUpdatedState(currentRoute)
    val latestSpeechEnabled by rememberUpdatedState(custom.mascotSpeechEnabled)
    val isEco = metrics.effectiveTier == PerformanceProfile.ECO || !custom.effects.animationsEnabled

    val spriteScale = custom.mascotScale.coerceIn(0.75f, 1.35f)
    val spriteSizeDp = (74f * spriteScale).dp
    val bottomFloorPaddingDp = if (metrics.useNavRail) 18.dp else 78.dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(100f)
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(100f)
        val sizePx = with(density) { spriteSizeDp.toPx() }
        val floorOffsetPx = with(density) { bottomFloorPaddingDp.toPx() }
        val minX = with(density) { 8.dp.toPx() }
        val maxX = (widthPx - sizePx - with(density) { 8.dp.toPx() }).coerceAtLeast(minX)
        val minY = with(density) { 72.dp.toPx() }
        val floorY = (heightPx - sizePx - floorOffsetPx).coerceAtLeast(minY)

        var posX by remember { mutableFloatStateOf((maxX * 0.72f).coerceIn(minX, maxX)) }
        var posY by remember { mutableFloatStateOf(floorY) }
        var velX by remember { mutableFloatStateOf(0f) }
        var velY by remember { mutableFloatStateOf(0f) }
        var facingLeft by remember { mutableStateOf(true) }
        var isDragging by remember { mutableStateOf(false) }
        var isAirborne by remember { mutableStateOf(false) }
        var mood by remember { mutableStateOf(AngelMood.IDLE) }
        var speechText by remember { mutableStateOf<String?>(null) }
        var speechToken by remember { mutableIntStateOf(0) }
        var bobPhase by remember { mutableFloatStateOf(0f) }
        var lastImpactSquash by remember { mutableFloatStateOf(0f) }
        var dizzyUntilMs by remember { mutableStateOf(0L) }
        var happyUntilMs by remember { mutableStateOf(0L) }
        var walkTargetX by remember { mutableFloatStateOf(posX) }
        var nextDecisionMs by remember { mutableStateOf(System.currentTimeMillis() + 1800L) }
        var prevRoute by remember { mutableStateOf<String?>(null) }

        val say: (String) -> Unit = remember {
            { line ->
                if (latestSpeechEnabled) {
                    speechText = line
                    speechToken += 1
                }
            }
        }

        // Auto-hide speech bubble after 4.2s
        LaunchedEffect(speechToken) {
            if (speechText != null) {
                delay(4200L)
                speechText = null
            }
        }

        // Clamp inside screen on rotation / resize
        LaunchedEffect(maxX, floorY) {
            posX = posX.coerceIn(minX, maxX)
            if (!isAirborne && !isDragging) {
                posY = floorY
            } else {
                posY = posY.coerceIn(minY, floorY)
            }
        }

        // Contextual phrase when user switches tabs
        LaunchedEffect(currentRoute) {
            if (currentRoute != null && currentRoute != prevRoute) {
                val firstMount = prevRoute == null
                prevRoute = currentRoute
                delay(if (firstMount) 1200L else 500L)
                if (!isDragging && System.currentTimeMillis() > dizzyUntilMs) {
                    val overdue = runCatching {
                        val today = java.util.Date().formatToDay()
                        DataService.homeworks.count { !it.isDone && it.date.isNotBlank() && it.date < today }
                    }.getOrDefault(0)
                    say(pickRoutePhrase(currentRoute, overdue))
                    mood = when (currentRoute) {
                        NavSection.Homeworks.route -> AngelMood.STUDY
                        NavSection.Marks.route -> AngelMood.HAPPY
                        else -> AngelMood.IDLE
                    }
                    happyUntilMs = System.currentTimeMillis() + 2600L
                }
            }
        }

        // Periodic gentle ambient quip every ~48s
        LaunchedEffect(custom.mascotSpeechEnabled) {
            if (!custom.mascotSpeechEnabled) {
                speechText = null
                return@LaunchedEffect
            }
            while (true) {
                delay(48_000L)
                if (!isDragging && !isAirborne && speechText == null) {
                    say(pickRoutePhrase(latestRoute))
                }
            }
        }

        // React to shake gravity chaos
        LaunchedEffect(isChaos) {
            if (isChaos && !isDragging) {
                velX = (Random.nextFloat() - 0.5f) * 900f
                velY = -1150f
                isAirborne = true
                dizzyUntilMs = System.currentTimeMillis() + 3000L
                mood = AngelMood.DIZZY
                say(PHRASES_CHAOS[Random.nextInt(PHRASES_CHAOS.size)])
            }
        }

        // Physics & autonomous bottom-edge patrol loop (paused when dragging, ECO, or backgrounded)
        val angelLifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
        var angelResumed by remember { mutableStateOf(true) }
        DisposableEffect(angelLifecycleOwner) {
            angelResumed = angelLifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
            val obs = androidx.lifecycle.LifecycleEventObserver { _, _ ->
                angelResumed = angelLifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
            }
            angelLifecycleOwner.lifecycle.addObserver(obs)
            onDispose { angelLifecycleOwner.lifecycle.removeObserver(obs) }
        }
        LaunchedEffect(isEco, angelResumed, maxX, floorY, minY) {
            if (isEco || !angelResumed) {
                if (isEco) {
                    posY = floorY
                    mood = AngelMood.IDLE
                }
                return@LaunchedEffect
            }
            var lastNanos = 0L
            val gravity = 2300f
            while (true) {
                withFrameNanos { nanos ->
                    if (lastNanos == 0L) {
                        lastNanos = nanos
                        return@withFrameNanos
                    }
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
                    lastNanos = nanos
                    val now = System.currentTimeMillis()

                    if (lastImpactSquash > 0.001f) {
                        lastImpactSquash = (lastImpactSquash - dt * 4.2f).coerceAtLeast(0f)
                    }

                    if (isDragging) {
                        mood = AngelMood.DRAGGED
                        bobPhase += dt * 10f
                        return@withFrameNanos
                    }

                    if (isAirborne || posY < floorY - 1f || abs(velY) > 12f) {
                        velY += gravity * dt
                        posX += velX * dt
                        posY += velY * dt

                        if (posX <= minX) {
                            posX = minX
                            velX = abs(velX) * 0.62f
                            facingLeft = false
                            lastImpactSquash = 0.25f
                        } else if (posX >= maxX) {
                            posX = maxX
                            velX = -abs(velX) * 0.62f
                            facingLeft = true
                            lastImpactSquash = 0.25f
                        }

                        if (posY <= minY) {
                            posY = minY
                            val hitSpeed = abs(velY)
                            velY = hitSpeed * 0.55f
                            lastImpactSquash = 0.35f
                            if (hitSpeed > 700f) {
                                dizzyUntilMs = now + 2200L
                                mood = AngelMood.DIZZY
                                say(PHRASES_DIZZY[Random.nextInt(PHRASES_DIZZY.size)])
                            }
                        }

                        if (posY >= floorY) {
                            posY = floorY
                            val impact = abs(velY)
                            if (impact > 420f) {
                                velY = -impact * 0.44f
                                velX *= 0.72f
                                lastImpactSquash = (impact / 1600f).coerceIn(0.18f, 0.48f)
                                if (impact > 1050f) {
                                    dizzyUntilMs = now + 2400L
                                    mood = AngelMood.DIZZY
                                    say(PHRASES_DIZZY[Random.nextInt(PHRASES_DIZZY.size)])
                                }
                            } else {
                                velY = 0f
                                velX *= 0.6f
                                isAirborne = false
                                lastImpactSquash = (impact / 1200f).coerceIn(0f, 0.25f)
                                nextDecisionMs = now + 1800L
                            }
                        }
                        if (now < dizzyUntilMs) {
                            mood = AngelMood.DIZZY
                        } else if (velY < -160f) {
                            mood = AngelMood.DRAGGED
                        }
                        return@withFrameNanos
                    }

                    // Grounded autonomous patrol & idle poses
                    if (now < dizzyUntilMs) {
                        mood = AngelMood.DIZZY
                        bobPhase += dt * 4f
                        return@withFrameNanos
                    }
                    if (now < happyUntilMs) {
                        bobPhase += dt * 5f
                        return@withFrameNanos
                    }

                    val dx = walkTargetX - posX
                    if (abs(dx) > 6f) {
                        val speed = with(density) { 52.dp.toPx() }
                        val step = speed * dt * (if (dx > 0) 1f else -1f)
                        posX = (posX + step).coerceIn(minX, maxX)
                        facingLeft = dx < 0f
                        mood = AngelMood.WALK
                        bobPhase += dt * 11f
                    } else {
                        bobPhase += dt * 2.4f
                        if (now >= nextDecisionMs) {
                            val roll = Random.nextInt(100)
                            when {
                                roll < 58 -> {
                                    val span = (maxX - minX).coerceAtLeast(1f)
                                    walkTargetX = minX + Random.nextFloat() * span
                                    nextDecisionMs = now + 2600L + Random.nextLong(2200L)
                                }
                                roll < 80 -> {
                                    mood = AngelMood.STUDY
                                    nextDecisionMs = now + 3800L + Random.nextLong(2500L)
                                }
                                roll < 92 -> {
                                    mood = AngelMood.IDLE
                                    nextDecisionMs = now + 3000L + Random.nextLong(2000L)
                                }
                                else -> {
                                    // Little cheerful hop in place
                                    velY = -460f
                                    velX = 0f
                                    isAirborne = true
                                    mood = AngelMood.HAPPY
                                    happyUntilMs = now + 1100L
                                }
                            }
                        } else if (mood == AngelMood.WALK) {
                            mood = AngelMood.IDLE
                        }
                    }
                }
            }
        }

        val densityRef = density

        // ONLY the mascot sprite box consumes pointer input — everything else passes straight through!
        Box(
            modifier = Modifier
                .offset {
                    val bobOffsetY = when {
                        isDragging || isAirborne || isEco -> 0f
                        mood == AngelMood.WALK -> -abs(sin(bobPhase)) * with(densityRef) { 6.dp.toPx() }
                        else -> sin(bobPhase) * with(densityRef) { 1.8.dp.toPx() }
                    }
                    IntOffset(posX.roundToInt(), (posY + bobOffsetY).roundToInt())
                }
                .size(spriteSizeDp)
                .graphicsLayer {
                    rotationZ = when {
                        isDragging -> (velX * 0.018f).coerceIn(-18f, 18f)
                        isAirborne -> (velX * 0.012f).coerceIn(-14f, 14f)
                        mood == AngelMood.DIZZY -> sin(bobPhase * 1.4f) * 6f
                        else -> 0f
                    }
                    scaleX = 1f + lastImpactSquash * 0.24f
                    scaleY = 1f - lastImpactSquash * 0.20f
                }
                .pointerInput(maxX, minX, minY, floorY) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val tracker = VelocityTracker()
                        tracker.addPosition(down.uptimeMillis, Offset(posX, posY))
                        var totalMove = 0f
                        var saidDrag = false
                        val startPointer = down.position
                        isDragging = true
                        isAirborne = false
                        velX = 0f
                        velY = 0f

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull() ?: break
                                if (!change.pressed) {
                                    val velocity = tracker.calculateVelocity()
                                    change.consume()
                                    isDragging = false
                                    if (totalMove < 14f) {
                                        // Crisp tap interaction: cheerful hop + contextual phrase
                                        soundPlayer.play(CosmicSound.StarChime)
                                        velY = -520f
                                        velX = 0f
                                        isAirborne = true
                                        mood = AngelMood.HAPPY
                                        happyUntilMs = System.currentTimeMillis() + 1800L
                                        say(PHRASES_TAP[Random.nextInt(PHRASES_TAP.size)])
                                    } else {
                                        velX = velocity.x.coerceIn(-2200f, 2200f)
                                        velY = velocity.y.coerceIn(-2200f, 1600f)
                                        if (abs(velX) > 90f) facingLeft = velX < 0f
                                        isAirborne = true
                                        if (hypot(velX, velY) > 1300f) {
                                            dizzyUntilMs = System.currentTimeMillis() + 2400L
                                            mood = AngelMood.DIZZY
                                            say(PHRASES_DIZZY[Random.nextInt(PHRASES_DIZZY.size)])
                                        }
                                    }
                                    break
                                }
                                val dragDx = change.position.x - startPointer.x
                                val dragDy = change.position.y - startPointer.y
                                totalMove += hypot(dragDx, dragDy)
                                posX = (posX + dragDx).coerceIn(minX, maxX)
                                posY = (posY + dragDy).coerceIn(minY, floorY)
                                val frameVelX = dragDx * 45f
                                velX = frameVelX
                                if (abs(dragDx) > 1.5f) {
                                    facingLeft = dragDx < 0f
                                }
                                if (!saidDrag && totalMove > 26f) {
                                    saidDrag = true
                                    mood = AngelMood.DRAGGED
                                    say(PHRASES_DRAGGED[Random.nextInt(PHRASES_DRAGGED.size)])
                                }
                                tracker.addPosition(change.uptimeMillis, Offset(posX, posY))
                                change.consume()
                            }
                        } finally {
                            isDragging = false
                        }
                    }
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            JusticeAngelSprite(
                mood = mood,
                size = spriteSizeDp,
                facingLeft = facingLeft && mood == AngelMood.WALK
            )
        }

        // Floating monochrome speech bubble clamped horizontally so it never clips off-screen
        val bubbleWidthPx = with(density) { 210.dp.toPx() }
        val bubbleOffsetTopPx = with(density) { 54.dp.toPx() }
        val bubbleMinYPx = with(density) { 64.dp.toPx() }

        AnimatedVisibility(
            visible = speechText != null && custom.mascotSpeechEnabled,
            enter = fadeIn(tween(170, easing = EaseOutStrong)) + scaleIn(initialScale = 0.88f, animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)),
            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.90f, animationSpec = tween(140)),
            modifier = Modifier.offset {
                val bobOffsetY = when {
                    isDragging || isAirborne || isEco -> 0f
                    mood == AngelMood.WALK -> -abs(sin(bobPhase)) * with(densityRef) { 6.dp.toPx() }
                    else -> sin(bobPhase) * with(densityRef) { 1.8.dp.toPx() }
                }
                val bx = (posX + sizePx * 0.5f - bubbleWidthPx * 0.5f)
                    .coerceIn(minX, (widthPx - bubbleWidthPx - minX).coerceAtLeast(minX))
                val by = (posY + bobOffsetY - bubbleOffsetTopPx).coerceAtLeast(bubbleMinYPx)
                IntOffset(bx.roundToInt(), by.roundToInt())
            }
        ) {
            val shown = speechText.orEmpty()
            val bubbleShape = RoundedCornerShape(14.dp)
            Box(
                modifier = Modifier
                    .widthIn(min = 120.dp, max = 210.dp)
                    .clip(bubbleShape)
                    .background(Color(0xE80A0C10))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)
                        )
                    )
                    .border(
                        width = 0.9.dp,
                        color = Color.White.copy(alpha = 0.32f),
                        shape = bubbleShape
                    )
                    .padding(horizontal = 11.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = shown,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 3
                )
            }
        }
    }
}
