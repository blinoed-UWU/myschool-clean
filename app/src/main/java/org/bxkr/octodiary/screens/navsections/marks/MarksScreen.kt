package org.bxkr.octodiary.screens.navsections.marks

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.MutableLiveData
import org.bxkr.octodiary.DataService
import org.bxkr.octodiary.audio.CosmicSound
import org.bxkr.octodiary.contentDependentActionIconLive
import org.bxkr.octodiary.showFilterLive
import org.bxkr.octodiary.ui.cosmic.LiquidGlassPill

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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MarksScreenTab.values().forEach { tab ->
                    LiquidGlassPill(
                        selected = currentTab == tab,
                        sound = if (tab == MarksScreenTab.ByDate) CosmicSound.PlanetWhoosh else CosmicSound.SoftTap,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        onClick = { currentTab = tab }
                    ) {
                        Icon(tab.icon, stringResource(tab.title), Modifier.size(17.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = stringResource(id = tab.title),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
        Crossfade(targetState = currentTab, label = "marks_tab_anim") { tab ->
            when (tab) {
                MarksScreenTab.ByDate -> CosmicSolarMarks(
                    onOpenSubjectTab = { subjectId ->
                        scrollToSubjectIdLive.value = subjectId
                        currentTab = MarksScreenTab.BySubject
                    }
                )
                MarksScreenTab.BySubject -> MarksBySubject(scrollToSubjectId)
            }
        }
    }
}
