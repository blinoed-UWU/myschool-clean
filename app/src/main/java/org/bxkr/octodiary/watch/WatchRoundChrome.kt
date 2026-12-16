package org.bxkr.octodiary.watch

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.bxkr.octodiary.NavSection
import org.bxkr.octodiary.ui.cosmic.DraggableLiquidGlassBar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

const val WATCH_TOP_CAPSULE_MAX_WIDTH_DP = 100f
const val WATCH_TOP_CAPSULE_HEIGHT_DP = 24f
const val WATCH_TOP_CAPSULE_MARGIN_DP = 9f

const val WATCH_BOTTOM_DOCK_WIDTH_DP = 116f
const val WATCH_BOTTOM_DOCK_HEIGHT_DP = 30f
const val WATCH_BOTTOM_DOCK_MARGIN_DP = 11f

/**
 * 60 monochrome dial ticks around the round Xiaomi Watch 2 perimeter.
 * Pure visual bezel accent; never intercepts touch events.
 */
@Composable
fun WatchBezelTicksOverlay(
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = min(cx, cy) - 2.dp.toPx()
        val minorLen = 2.dp.toPx()
        val majorLen = 4.2.dp.toPx()
        val minorStroke = 0.8.dp.toPx()
        val majorStroke = 1.25.dp.toPx()

        for (i in 0 until 60) {
            val isMajor = i % 5 == 0
            val angleRad = ((i * 6.0) - 90.0) * (PI / 180.0)
            val cosA = cos(angleRad).toFloat()
            val sinA = sin(angleRad).toFloat()
            val innerR = outerR - if (isMajor) majorLen else minorLen
            drawLine(
                color = if (isMajor) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.10f),
                start = Offset(cx + cosA * innerR, cy + sinA * innerR),
                end = Offset(cx + cosA * outerR, cy + sinA * outerR),
                strokeWidth = if (isMajor) majorStroke else minorStroke,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Compact top header capsule designed to stay completely inside the upper circular chord
 * of a 466x466px (~225dp) round AMOLED watch screen.
 */
@Composable
fun WatchTopArcHeader(
    title: String,
    focusTimeText: String?,
    onFocusClick: () -> Unit,
    actionIcon: ImageVector?,
    actionContentDescription: String?,
    onActionClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .padding(top = WATCH_TOP_CAPSULE_MARGIN_DP.dp)
            .widthIn(max = WATCH_TOP_CAPSULE_MAX_WIDTH_DP.dp)
            .height(WATCH_TOP_CAPSULE_HEIGHT_DP.dp)
            .clip(RoundedCornerShape(50))
            .background(Color(0xE6080808))
            .border(0.75.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (!focusTimeText.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White)
                    .clickable(onClick = onFocusClick)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = focusTimeText,
                    color = Color.Black,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1
                )
            }
        } else {
            Text(
                text = title,
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (actionIcon != null && onActionClick != null) {
            Spacer(Modifier.width(5.dp))
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .clickable(onClick = onActionClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = actionIcon,
                    contentDescription = actionContentDescription,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

/**
 * Compact bottom stadium dock sized strictly inside the 225dp round watch chord
 * (`116dp x 30dp`, corner radius `15dp`, `11dp` from bottom edge).
 */
@Composable
fun WatchBottomArcDock(
    sections: List<NavSection>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (sections.isEmpty()) return
    Box(
        modifier = modifier
            .padding(bottom = WATCH_BOTTOM_DOCK_MARGIN_DP.dp),
        contentAlignment = Alignment.Center
    ) {
        DraggableLiquidGlassBar(
            itemCount = sections.size,
            selectedIndex = selectedIndex.coerceIn(0, (sections.size - 1).coerceAtLeast(0)),
            onSelect = onSelect,
            modifier = Modifier.width(WATCH_BOTTOM_DOCK_WIDTH_DP.dp),
            barHeight = WATCH_BOTTOM_DOCK_HEIGHT_DP.dp,
            cornerRadius = (WATCH_BOTTOM_DOCK_HEIGHT_DP / 2f).dp
        ) { idx, _, lensProximity ->
            val section = sections[idx]
            val itemScale = 0.90f + 0.14f * lensProximity
            Box(
                modifier = Modifier.graphicsLayer {
                    scaleX = itemScale
                    scaleY = itemScale
                },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = section.icon,
                    contentDescription = stringResource(id = section.title),
                    tint = Color.White.copy(alpha = 0.50f + 0.50f * lensProximity),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Round-safe full-screen modal container for watch dialogs and bottom sheets,
 * replacing awkward rectangular Android Dialogs and ModalBottomSheets on a circular screen.
 */
@Composable
fun WatchFullScreenModal(
    title: String? = null,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        content()

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = WATCH_TOP_CAPSULE_MARGIN_DP.dp)
                .widthIn(max = WATCH_TOP_CAPSULE_MAX_WIDTH_DP.dp)
                .height(WATCH_TOP_CAPSULE_HEIGHT_DP.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xF0121212))
                .border(0.75.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(50))
                .clickable(onClick = onDismiss)
                .padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Закрыть",
                tint = Color.White,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = title ?: "Закрыть",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Convenience object for applying rotary scroll from files that prefer qualified calls.
 */
object WatchScrollExt {
    fun Modifier.rotaryVertical(scrollState: ScrollState): Modifier = this.watchRotaryScroll(scrollState)
}

/**
 * Connects Wear OS rotary crown / bezel scroll events to a standard Compose [ScrollState].
 */
fun Modifier.watchRotaryScroll(scrollState: ScrollState): Modifier = composed {
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }
    this
        .onRotaryScrollEvent { event ->
            scope.launch {
                scrollState.scrollBy(event.verticalScrollPixels)
            }
            true
        }
        .focusRequester(focusRequester)
        .focusable()
}

/**
 * Connects Wear OS rotary crown / bezel scroll events to a Compose [LazyListState].
 */
fun Modifier.watchRotaryLazyScroll(listState: LazyListState): Modifier = composed {
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }
    this
        .onRotaryScrollEvent { event ->
            scope.launch {
                listState.scrollBy(event.verticalScrollPixels)
            }
            true
        }
        .focusRequester(focusRequester)
        .focusable()
}
