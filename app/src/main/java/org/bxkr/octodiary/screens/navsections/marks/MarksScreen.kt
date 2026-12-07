package org.bxkr.octodiary.screens.navsections.marks

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.MutableLiveData
import org.bxkr.octodiary.CustomizationPrefs
import org.bxkr.octodiary.DataService
import org.bxkr.octodiary.LocalAppCustomization
import org.bxkr.octodiary.MarksViewMode
import org.bxkr.octodiary.contentDependentActionIconLive
import org.bxkr.octodiary.showFilterLive
import org.bxkr.octodiary.ui.cosmic.DraggableLiquidGlassBar
import org.bxkr.octodiary.ui.cosmic.LiquidGlassPill
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp

val scrollToSubjectIdLive = MutableLiveData<Long?>(null)

@Composable
fun MarksScreen() {
    val scrollToSubjectId by scrollToSubjectIdLive.observeAsState()
    LaunchedEffect(Unit) {
        showFilterLive.postValue(true)
        contentDependentActionIconLive.postValue(Icons.AutoMirrored.Rounded.Sort)
    }
    var currentTab by remember {
        mutableStateOf(
            if (scrollToSubjectId != null) MarksScreenTab.BySubject else MarksScreenTab.ByDate
        )
    }
    LaunchedEffect(scrollToSubjectId) {
        if (scrollToSubjectId != null) {
            currentTab = MarksScreenTab.BySubject
        }
    }
    Column(Modifier.fillMaxSize()) {
        if (DataService.marksSubject.isNotEmpty()) {
            val tabs = MarksScreenTab.values()
            DraggableLiquidGlassBar(
                itemCount = tabs.size,
                selectedIndex = currentTab.ordinal,
                onSelect = { idx ->
                    tabs.getOrNull(idx)?.let { currentTab = it }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                barHeight = 44.dp,
                cornerRadius = 22.dp
            ) { idx, isSelected, _ ->
                val tab = tabs[idx]
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = stringResource(tab.title),
                        tint = if (isSelected) Color.White else Color.White.copy(alpha = 0.56f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(id = tab.title),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.58f)
                    )
                }
            }
        }
        val context = LocalContext.current
        val marksViewMode = LocalAppCustomization.current.marksViewMode
        AnimatedContent(
            targetState = currentTab,
            transitionSpec = {
                fadeIn(tween(220)) togetherWith fadeOut(tween(160))
            },
            label = "marks_tab_anim"
        ) { tab ->
            when (tab) {
                MarksScreenTab.ByDate -> {
                    Column(Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MarksViewMode.values().forEach { mode ->
                                LiquidGlassPill(
                                    selected = marksViewMode == mode,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    onClick = {
                                        CustomizationPrefs.update(context) { it.copy(marksViewMode = mode) }
                                    }
                                ) {
                                    Text(
                                        text = mode.labelRu,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                                    )
                                }
                            }
                        }
                        when (marksViewMode) {
                            MarksViewMode.SOLAR_3D, MarksViewMode.CUSTOM -> CosmicSolarMarks(
                                onOpenSubjectTab = { subjectId ->
                                    scrollToSubjectIdLive.value = subjectId
                                    currentTab = MarksScreenTab.BySubject
                                }
                            )
                            MarksViewMode.LIST -> MarksByDate()
                        }
                    }
                }
                MarksScreenTab.BySubject -> MarksBySubject(scrollToSubjectId)
            }
        }
    }
}
