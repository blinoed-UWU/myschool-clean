package org.bxkr.octodiary.screens

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.biometric.BiometricPrompt.AuthenticationCallback
import androidx.biometric.BiometricPrompt.AuthenticationResult
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshContainer
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.google.gson.Gson
import kotlinx.coroutines.launch
import org.bxkr.octodiary.DataService
import org.bxkr.octodiary.Diary
import org.bxkr.octodiary.LocalActivity
import org.bxkr.octodiary.NavSection
import org.bxkr.octodiary.R
import org.bxkr.octodiary.Screen
import org.bxkr.octodiary.UpdateReceiver
import org.bxkr.octodiary.audio.CosmicSound
import org.bxkr.octodiary.audio.rememberSoundPlayer
import org.bxkr.octodiary.authPrefs
import org.bxkr.octodiary.cachePrefs
import org.bxkr.octodiary.components.ErrorMessage
import org.bxkr.octodiary.get
import org.bxkr.octodiary.isDemo
import org.bxkr.octodiary.logOut
import org.bxkr.octodiary.mainPrefs
import org.bxkr.octodiary.navControllerLive
import org.bxkr.octodiary.network.NetworkService
import org.bxkr.octodiary.network.interfaces.DSchoolAPI
import org.bxkr.octodiary.network.interfaces.MainSchoolAPI
import org.bxkr.octodiary.network.interfaces.SchoolSessionAPI
import org.bxkr.octodiary.network.interfaces.SecondaryAPI
import org.bxkr.octodiary.notificationPrefs
import org.bxkr.octodiary.sanitizeHttpHeaderToken
import org.bxkr.octodiary.save
import org.bxkr.octodiary.screenLive
import org.bxkr.octodiary.sumLists
import org.bxkr.octodiary.ui.cosmic.CosmicWaterBackdrop
import org.bxkr.octodiary.ui.cosmic.KineticLetterText
import org.bxkr.octodiary.ui.cosmic.LiquidGlassButton
import org.bxkr.octodiary.ui.cosmic.LiquidGlassPill
import org.bxkr.octodiary.ui.cosmic.NothingLoadingScreen
import org.bxkr.octodiary.ui.theme.OctoDiaryTheme
import org.bxkr.octodiary.ui.theme.amoled.LocalAmoledGlow
import java.util.Calendar
import java.util.Collections
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavScreen(modifier: Modifier, pinFinished: MutableState<Boolean>) {
    with(LocalContext.current) {
        val initialPin = remember { mutableStateOf(emptyList<Int>()) }
        val secondPin = remember { mutableStateOf(emptyList<Int>()) }
        val navController by navControllerLive.observeAsState()

        LaunchedEffect(initialPin.value, secondPin.value) {
            if (initialPin.value.size == 4 && secondPin.value.size == 4) {
                if (initialPin.value == secondPin.value) {
                    pinFinished.value = true
                    mainPrefs.save(
                        "has_pin" to true,
                        "pin" to secondPin.value.joinToString(""),
                        "first_launch" to false
                    )
                } else {
                    initialPin.value = emptyList()
                    secondPin.value = emptyList()
                    pinFinished.value = false
                }
            }
        }

        Surface(modifier.fillMaxSize(), color = Color.Transparent) {
            if (mainPrefs.get<Boolean>("has_pin") != true || pinFinished.value) {
                val rawToken = authPrefs.get<String>("access_token")
                val savedToken = sanitizeHttpHeaderToken(rawToken)
                val savedSubsystem = authPrefs.get<Int>("subsystem")
                if (savedToken.isBlank() || savedSubsystem == null || savedSubsystem !in Diary.values().indices) {
                    LaunchedEffect(Unit) {
                        screenLive.postValue(Screen.Login)
                    }
                } else {
                    val diary = Diary.values()[savedSubsystem]
                remember(diary, savedToken) {
                    DataService.token = savedToken
                    DataService.subsystem = diary
                    DataService.mainSchoolApi = NetworkService.mainSchoolApi(MainSchoolAPI.getBaseUrl(diary))
                    DataService.dSchoolApi = NetworkService.dSchoolApi(DSchoolAPI.getBaseUrl(diary))
                    DataService.schoolSessionApi = NetworkService.schoolSessionApi(SchoolSessionAPI.getBaseUrl(diary))
                    DataService.secondaryApi = NetworkService.secondaryApi(SecondaryAPI.getBaseUrl(diary))
                    true
                }

                val activity = LocalActivity.current
                val isLoaded = DataService.loadedEverything.value
                val loadError = DataService.loadError.value
                var duringRefresh by rememberSaveable { mutableStateOf(false) }

                LaunchedEffect(isLoaded) {
                    if (isLoaded) {
                        activity.registerNotifier()
                        duringRefresh = false
                    }
                }

                if (isLoaded || duringRefresh) {
                    val refreshState = rememberPullToRefreshState()
                    LaunchedEffect(refreshState.isRefreshing) {
                        if (refreshState.isRefreshing && !duringRefresh) {
                            if (!isDemo) {
                                duringRefresh = true
                                DataService.loadingStarted = false
                                DataService.updateAll(activity)
                            } else {
                                refreshState.endRefresh()
                            }
                        }
                    }
                    LaunchedEffect(isLoaded, loadError) {
                        if (isLoaded || loadError != null) {
                            refreshState.endRefresh()
                            duringRefresh = false
                        }
                    }

                    navController?.let { controller ->
                        NavHost(
                            navController = controller,
                            startDestination = NavSection.Daybook.route,
                            enterTransition = {
                                fadeIn(animationSpec = tween(220)) +
                                    scaleIn(initialScale = 0.96f, animationSpec = tween(220))
                            },
                            exitTransition = {
                                fadeOut(animationSpec = tween(160)) +
                                    scaleOut(targetScale = 0.98f, animationSpec = tween(160))
                            },
                            popEnterTransition = {
                                fadeIn(animationSpec = tween(220)) +
                                    scaleIn(initialScale = 0.96f, animationSpec = tween(220))
                            },
                            popExitTransition = {
                                fadeOut(animationSpec = tween(160)) +
                                    scaleOut(targetScale = 0.98f, animationSpec = tween(160))
                            }
                        ) {
                            NavSection.values().forEach { section ->
                                composable(section.route) {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .nestedScroll(refreshState.nestedScrollConnection)
                                    ) {
                                        section.composable()
                                        PullToRefreshContainer(
                                            state = refreshState,
                                            modifier = Modifier.align(Alignment.TopCenter)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    var progress by remember { mutableFloatStateOf(0f) }
                    val progressAnimated by animateFloatAsState(
                        progress, tween(200), label = "progress_anim"
                    )
                    val coroutineScope = rememberCoroutineScope()
                    val gson = remember { Gson() }

                    LaunchedEffect(Unit) {
                        DataService.onSingleItemInUpdateAllLoadedHandler = { name, progressParam ->
                            coroutineScope.launch {
                                progress = progressParam
                            }
                            runCatching {
                                val field = DataService::class.java.getDeclaredField(name).apply {
                                    isAccessible = true
                                }
                                val value = field.get(DataService)
                                if (value != null) {
                                    cachePrefs.save(
                                        name to gson.toJson(value),
                                        "age" to System.currentTimeMillis()
                                    )
                                }
                            }
                        }
                        DataService.tokenExpirationHandler = {
                            DataService.loadingStarted = false
                            DataService.loadError.value = "Сессия отклонена сервером (HTTP 401). Попробуйте повторить загрузку или войдите заново."
                        }

                        if (!DataService.loadingStarted) {
                            val cacheAge = cachePrefs.get<Long>("age")
                            val cacheValid = cacheAge != null && (System.currentTimeMillis() - cacheAge) < 86400000L
                            if (isDemo) {
                                DataService.subsystem = Diary.MES
                                DataService.run { loadDemoCache() }
                                DataService.loadedEverything.value = true
                            } else if (cacheValid && DataService.loadFromCache { cachePrefs.get<String>(it) ?: "" }) {
                                DataService.loadingStarted = true
                                DataService.loadedEverything.value = true
                            } else {
                                DataService.updateAll(activity)
                            }
                        }
                    }

                    // Offline-first fallback: if network failed but ANY cache exists, open offline automatically
                    LaunchedEffect(loadError) {
                        if (loadError != null && !DataService.loadedEverything.value && !isDemo) {
                            if (DataService.loadFromCache { cachePrefs.get<String>(it) ?: "" }) {
                                DataService.loadError.value = null
                                DataService.loadedEverything.value = true
                            }
                        }
                    }

                    Column(
                        Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (loadError != null) {
                            ErrorMessage(errorText = loadError)
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                LiquidGlassButton(
                                    text = stringResource(R.string.try_again),
                                    onClick = {
                                        DataService.loadError.value = null
                                        DataService.loadingStarted = false
                                        DataService.updateAll(activity)
                                    }
                                )
                                LiquidGlassPill(
                                    onClick = {
                                        activity.logOut("User cancelled after load error")
                                    }
                                ) {
                                    Text(stringResource(R.string.log_out))
                                }
                            }
                        } else {
                            NothingLoadingScreen(progress = progressAnimated)
                        }
                    }
                }
                }
            } else if (mainPrefs.get<Boolean>("has_pin") == true && !pinFinished.value) {
                EnterPinDialog(pinFinished = pinFinished)
            }
            if ((mainPrefs.get<Boolean>("first_launch") == true) && !pinFinished.value) {
                SetPinDialog(
                    pinFinished = pinFinished, initialPin = initialPin, secondPin = secondPin
                )
            }
        }
    }
}

fun FragmentActivity.registerNotifier() {
    runCatching {
        val context = this
        val netCfg = org.bxkr.octodiary.CustomizationPrefs.state(context).value.network
        val enabled = (notificationPrefs.get<Boolean>("enabled") ?: true) && netCfg.bgSyncEnabled
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, UpdateReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        if (!enabled || context.isDemo) {
            alarmManager.cancel(pendingIntent)
            return
        }
        val child = if (DataService.hasProfile) {
            DataService.profile.children.getOrNull(DataService.currentProfile)
        } else null
        if (notificationPrefs.get<Long>("student_id") == null && child != null && DataService.hasMarksSubject) {
            notificationPrefs.save(
                "student_id" to child.studentId,
                "mark_ids" to Gson().toJson(sumLists(
                    DataService.marksSubject.map { it.currentPeriod?.marks?.map { m -> m.id }.orEmpty() }
                )),
                "total_count" to 0
            )
        }
        val intervalMinutes = netCfg.bgSyncIntervalMinutes.coerceIn(2, 60)
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            Calendar.getInstance().timeInMillis + intervalMinutes * 60_000L,
            intervalMinutes * 60_000L,
            pendingIntent
        )
    }
}

@Composable
fun EnterPinDialog(
    pinFinished: MutableState<Boolean>,
) {
    val currentPin = remember { mutableStateOf(emptyList<Int>()) }
    var wrongPin by remember { mutableStateOf(false) }
    val fpShown = remember { mutableStateOf(false) }
    val context = LocalContext.current
    if (currentPin.value.size == 4) {
        if (currentPin.value.joinToString("") == context.mainPrefs.get<String>("pin")) {
            pinFinished.value = true
        } else {
            currentPin.value = emptyList()
            wrongPin = !wrongPin
        }
    }

    Dialog(
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        ),
        onDismissRequest = { }
    ) {
        CosmicWaterBackdrop {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                val activity = LocalActivity.current
                LiquidGlassPill(
                    modifier = Modifier.padding(8.dp),
                    onClick = {
                        activity.logOut("Passcode is forgotten")
                    }
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Logout,
                        stringResource(id = R.string.log_out),
                        Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(id = R.string.log_out))
                }

                AnimatedVisibility(
                    visible = !wrongPin,
                    label = "pin_screen_animation",
                    exit = fadeOut(tween(300)),
                    enter = fadeIn(tween(300))
                ) {
                    PinScreen(Modifier.fillMaxHeight(), into = currentPin, fp = true, fpShown)
                }
                AnimatedVisibility(
                    visible = wrongPin,
                    label = "pin_screen_animation",
                    exit = fadeOut(tween(300)),
                    enter = fadeIn(tween(300))
                ) {
                    PinScreen(Modifier.fillMaxHeight(), into = currentPin, fp = true, fpShown)
                }
            }
        }
    }
}

@Composable
private fun CosmicWaterLoadingOrb(progress: Float) {
    val glow = LocalAmoledGlow.current
    val inf = rememberInfiniteTransition(label = "orb_wave")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "orb_phase"
    )
    val orbClip = remember { Path() }
    val fillPath = remember { Path() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.size(144.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                if (size.width <= 1f || size.height <= 1f) return@Canvas
                val r = (minOf(size.width, size.height) * 0.44f).coerceAtLeast(1f)
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                orbClip.reset()
                orbClip.addOval(Rect(cx - r, cy - r, cx + r, cy + r))

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glow.waterSurface.copy(alpha = 0.25f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = r * 1.32f
                    ),
                    radius = r * 1.32f,
                    center = Offset(cx, cy)
                )

                clipPath(orbClip) {
                    drawRect(Color(0xE8070B12))
                    val p = progress.coerceIn(0.06f, 1f)
                    val topY = cy + r - (2f * r * p)
                    fillPath.reset()
                    fillPath.moveTo(0f, size.height)
                    fillPath.lineTo(0f, topY)
                    for (s in 1..14) {
                        val tNorm = s / 14f
                        val x = size.width * tNorm
                        val y = topY + sin(phase + tNorm * 2.4f * PI.toFloat()) * 6f
                        fillPath.lineTo(x, y)
                    }
                    fillPath.lineTo(size.width, size.height)
                    fillPath.close()
                    drawPath(
                        fillPath,
                        Brush.verticalGradient(listOf(glow.waterSurface.copy(alpha = 0.65f), glow.waterDeep))
                    )
                }

                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.72f), glow.waterSurface.copy(alpha = 0.4f))
                    ),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.2f)
                )
            }
            Text(
                text = "${(progress * 100).roundToInt()}%",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        KineticLetterText(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleMedium,
            color = glow.primaryGlow
        )
    }
}

@Composable
fun SetPinDialog(
    pinFinished: MutableState<Boolean>,
    initialPin: MutableState<List<Int>>,
    secondPin: MutableState<List<Int>>,
    closeButtonTitle: String = stringResource(id = R.string.skip),
) {
    val context = LocalContext.current
    Dialog(
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        ),
        onDismissRequest = { pinFinished.value = true }
    ) {
        CosmicWaterBackdrop {
            Column(
                Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    LiquidGlassPill(
                        onClick = {
                            pinFinished.value = true
                            context.mainPrefs.save(
                                "has_pin" to false, "first_launch" to false
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            closeButtonTitle,
                            Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(closeButtonTitle)
                    }
                }
                val isSecondStep = initialPin.value.size >= 4
                AnimatedContent(
                    targetState = isSecondStep, label = "title_animation"
                ) { second ->
                    KineticLetterText(
                        text = stringResource(
                            if (second) R.string.repeat_pin else R.string.enter_new_pin
                        ),
                        modifier = Modifier.padding(vertical = 48.dp),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        triggerKey = second
                    )
                }
                AnimatedContent(
                    targetState = isSecondStep, label = "pin_screen_animation"
                ) { second ->
                    if (second) {
                        PinScreen(Modifier.fillMaxSize(), secondPin, fp = false)
                    } else {
                        PinScreen(Modifier.fillMaxSize(), initialPin, fp = false)
                    }
                }
            }
        }
    }
}

@Composable
fun PinScreen(
    modifier: Modifier = Modifier,
    into: MutableState<List<Int>>,
    fp: Boolean = false,
    fpShown: MutableState<Boolean> = remember { mutableStateOf(false) }
) {
    val enteredNumbers = remember { mutableStateOf(emptyList<Int>()) }
    val hapticFeedback = LocalHapticFeedback.current
    val soundPlayer = rememberSoundPlayer()
    val glow = LocalAmoledGlow.current
    val context = LocalActivity.current
    val biometricManager = BiometricManager.from(context)
    val isBiometricAvailable = (biometricManager.canAuthenticate(
        BIOMETRIC_STRONG or DEVICE_CREDENTIAL or BIOMETRIC_WEAK
    ) == BiometricManager.BIOMETRIC_SUCCESS) && (context.mainPrefs.get<Boolean>("biometric")
        ?: true)

    LaunchedEffect(enteredNumbers.value) {
        if (enteredNumbers.value.size >= 4) {
            into.value = enteredNumbers.value.take(4)
        }
    }

    LaunchedEffect(fp) {
        if (fp && !fpShown.value && context.mainPrefs.get<String>("pin") != null) {
            fpShown.value = true
            if (isBiometricAvailable) {
                biometricAuth(context, enteredNumbers)
            }
        }
    }

    Column(
        modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier
                .padding(32.dp)
                .zIndex(2f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            (0..3).forEach { dotIdx ->
                val filled = enteredNumbers.value.size > dotIdx
                val dotScale by animateFloatAsState(
                    targetValue = if (filled) 1.35f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "pin_dot"
                )
                Box(
                    Modifier
                        .padding(horizontal = 14.dp)
                        .size(12.dp)
                        .graphicsLayer {
                            scaleX = dotScale
                            scaleY = dotScale
                        }
                        .clip(CircleShape)
                        .background(
                            if (filled) glow.waterSurface else Color.White.copy(alpha = 0.14f)
                        )
                        .border(
                            1.dp,
                            if (filled) Color.White else Color.White.copy(alpha = 0.25f),
                            CircleShape
                        )
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            (0..9).toList().also { Collections.rotate(it, -1) }.chunked(3).forEach { triplet ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (triplet[0] == 0 && isBiometricAvailable && fp) {
                        Icon(
                            Icons.Rounded.Fingerprint,
                            stringResource(R.string.fingerprint),
                            Modifier
                                .padding(8.dp)
                                .size(68.dp)
                                .clip(CircleShape)
                                .clickable {
                                    soundPlayer.play(CosmicSound.CosmicChime)
                                    biometricAuth(context, enteredNumbers)
                                }
                                .padding(16.dp),
                            glow.waterSurface
                        )
                    } else if (triplet[0] == 0) {
                        Box(Modifier.padding(8.dp).size(68.dp))
                    }
                    triplet.forEach {
                        PinKeyboardButton(it, enteredNumbers)
                    }
                    if (triplet[0] == 0) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Backspace,
                            stringResource(R.string.cancel),
                            Modifier
                                .padding(8.dp)
                                .size(68.dp)
                                .clip(CircleShape)
                                .clickable {
                                    removeNumber(enteredNumbers)
                                    soundPlayer.play(CosmicSound.SoftTap)
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                .padding(20.dp),
                            glow.primaryGlow
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PinKeyboardButton(number: Int, enteredNumbers: MutableState<List<Int>>) {
    val soundPlayer = rememberSoundPlayer()
    val glow = LocalAmoledGlow.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "pin_key_press"
    )
    Box(
        Modifier
            .padding(8.dp)
            .size(72.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xCC162030),
                        Color(0xE8070B12)
                    )
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.45f),
                        glow.primaryGlow.copy(alpha = 0.25f)
                    )
                ),
                CircleShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enteredNumbers.value.size < 4
            ) {
                val nextPitch = 0.86f + enteredNumbers.value.size * 0.09f
                soundPlayer.play(CosmicSound.WaterDrop, pitchOverride = nextPitch)
                clickNumber(number, enteredNumbers)
            }
            .alpha(if (enteredNumbers.value.size >= 4) .3f else 1f),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = number.toString(),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

fun clickNumber(number: Int, enteredNumbers: MutableState<List<Int>>) {
    enteredNumbers.value += listOf(number)
}

fun removeNumber(enteredNumbers: MutableState<List<Int>>) {
    if (enteredNumbers.value.isNotEmpty()) {
        enteredNumbers.value = enteredNumbers.value.subList(0, enteredNumbers.value.lastIndex)
    }
}

fun biometricAuth(context: FragmentActivity, enteredNumbers: MutableState<List<Int>>) {
    with(context) {
        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt =
            BiometricPrompt(this, executor, object : AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    val pin = mainPrefs.get<String>("pin")
                    if (pin != null) {
                        enteredNumbers.value = pin.mapNotNull { it.digitToIntOrNull() }
                    }
                }
            })
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.fingerprint))
            .setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL or BIOMETRIC_WEAK)
            .build()
        biometricPrompt.authenticate(promptInfo)
    }
}

@Preview(uiMode = Configuration.UI_MODE_NIGHT_NO, locale = "ru")
@Composable
fun PinDialogPreview() {
    OctoDiaryTheme {
        Surface(Modifier.fillMaxSize()) {
            SetPinDialog(
                remember { mutableStateOf(false) },
                remember { mutableStateOf(emptyList()) },
                remember { mutableStateOf(emptyList()) }
            )
        }
    }
}
