package org.bxkr.octodiary.screens.navsections.profile

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import org.bxkr.octodiary.DataService
import org.bxkr.octodiary.R
import org.bxkr.octodiary.formatToHumanDate
import org.bxkr.octodiary.fullName
import org.bxkr.octodiary.parseFromDayOrNull

@Composable
fun PersonalData() {
    if (!DataService.hasProfile) return
    val child = DataService.profile.children.getOrNull(DataService.currentProfile)
        ?: DataService.profile.children.firstOrNull()
        ?: return
    Column(
        Modifier
            .padding(16.dp)
            .fillMaxWidth()
    ) {
        val clipboardManager = LocalClipboardManager.current
        with(child) {
            Text(fullName(lastName, firstName, middleName), style = MaterialTheme.typography.titleMedium)
            val birthFormatted = birthDate.parseFromDayOrNull()?.formatToHumanDate() ?: birthDate
            Text(
                stringResource(R.string.birth_date_t, birthFormatted)
            )
            val safeSnils = snils?.takeIf { it.isNotBlank() }
            if (safeSnils != null) {
                Row {
                    Text(stringResource(R.string.snils_t))
                    var snilsShown by remember { mutableStateOf(false) }
                    var snilsCopied by remember { mutableStateOf(false) }
                    AnimatedVisibility(!snilsShown) {
                        Text(stringResource(R.string.show), Modifier.clickable {
                            if (!snilsCopied) {
                                clipboardManager.setText(AnnotatedString(safeSnils))
                                snilsCopied = true
                            }
                            snilsShown = true
                        }, color = MaterialTheme.colorScheme.secondary)
                    }
                    AnimatedVisibility(snilsShown) {
                        Text(safeSnils, Modifier.clickable {
                            snilsShown = false
                        })
                    }
                }
            }


            var representativesExpanded by remember { mutableStateOf(false) }
            var rotation by remember { mutableFloatStateOf(0f) }
            val enterTransition = remember {
                expandVertically(
                    expandFrom = Alignment.Top, animationSpec = tween(200)
                )
            }
            val exitTransition = remember {
                shrinkVertically(
                    shrinkTowards = Alignment.Top, animationSpec = tween(200)
                )
            }
            ElevatedCard(Modifier.padding(top = 16.dp)) {
                Column(Modifier.clickable {
                    representativesExpanded = !representativesExpanded
                    rotation += 180f
                }) {
                    Row(
                        Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            stringResource(R.string.representatives),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Icon(
                            Icons.Rounded.ArrowDropDown,
                            stringResource(R.string.expand),
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.large)
                                .rotate(
                                    animateFloatAsState(
                                        targetValue = rotation,
                                        animationSpec = tween(600),
                                        label = "rotate_anim"
                                    ).value
                                )
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    AnimatedVisibility(
                        representativesExpanded, enter = enterTransition, exit = exitTransition
                    ) {
                        LazyColumn(Modifier.padding(horizontal = 16.dp)) {
                            items(representatives) {
                                Card(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(
                                            1.dp
                                        )
                                    )
                                ) {
                                    val context = LocalContext.current
                                    Column(Modifier.padding(16.dp)) {
                                        Text(
                                            fullName(it.lastName, it.firstName, it.middleName),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        val safePhone = it.phone?.takeIf { p -> p.isNotBlank() }
                                        if (safePhone != null) {
                                            Text(
                                                stringResource(R.string.phone_t, safePhone),
                                                Modifier.clickable {
                                                    clipboardManager.setText(
                                                        AnnotatedString(
                                                            context.getString(
                                                                R.string.phone_minimized_t, safePhone
                                                            )
                                                        )
                                                    )
                                                })
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}