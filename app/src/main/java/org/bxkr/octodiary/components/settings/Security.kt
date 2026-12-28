package org.bxkr.octodiary.components.settings

import androidx.compose.runtime.LaunchedEffect
import org.bxkr.octodiary.PinSecurity
import org.bxkr.octodiary.saveSync

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import org.bxkr.octodiary.LocalActivity
import org.bxkr.octodiary.R
import org.bxkr.octodiary.components.SwitchPreference
import org.bxkr.octodiary.get
import org.bxkr.octodiary.mainPrefs
import org.bxkr.octodiary.save
import org.bxkr.octodiary.screens.SetPinDialog

object SecurityPrefs {
    val biometric =
        SwitchPreferenceSpec(R.string.fingerprint, prefKey = "biometric", defaultValue = true)
}

@Composable
fun Security() {
    val activity = LocalActivity.current
    var setPin by remember { mutableStateOf(false) }
    var confirmDisablePin by remember { mutableStateOf(false) }
    var disablePinInput by remember { mutableStateOf("") }
    var disablePinError by remember { mutableStateOf<String?>(null) }
    val pinEnabled =
        remember { mutableStateOf(activity.mainPrefs.get<Boolean>("has_pin") ?: false) }
    SwitchPreference(
        title = stringResource(id = R.string.use_pin),
        listenState = pinEnabled
    ) {
        if (it) {
            setPin = true
        } else {
            disablePinInput = ""
            disablePinError = null
            confirmDisablePin = true
        }
    }
    SecurityPrefs.biometric.BasicSwitchPreference(pinEnabled.value)

    if (confirmDisablePin) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmDisablePin = false },
            title = { androidx.compose.material3.Text("Отключить PIN-код") },
            text = {
                androidx.compose.foundation.layout.Column {
                    androidx.compose.material3.Text("Введите текущий PIN-код для подтверждения.")
                    androidx.compose.material3.OutlinedTextField(
                        value = disablePinInput,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) disablePinInput = it },
                        singleLine = true,
                        label = { androidx.compose.material3.Text("Текущий PIN") },
                        isError = disablePinError != null
                    )
                    if (disablePinError != null) {
                        androidx.compose.material3.Text(
                            disablePinError.orEmpty(),
                            color = androidx.compose.material3.MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    if (PinSecurity.verifyPin(activity.mainPrefs, disablePinInput)) {
                        activity.mainPrefs.saveSync(
                            "has_pin" to false,
                            "pin" to null,
                            "pin_salt" to null
                        )
                        pinEnabled.value = false
                        confirmDisablePin = false
                    } else {
                        disablePinError = "Неверный PIN-код"
                    }
                }) {
                    androidx.compose.material3.Text("Отключить")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { confirmDisablePin = false }) {
                    androidx.compose.material3.Text(stringResource(id = R.string.cancel))
                }
            }
        )
    }

    AnimatedVisibility(setPin) {
        val ctx = LocalContext.current
        val pinFinished = remember { mutableStateOf(false) }
        val initialPin = remember { mutableStateOf(emptyList<Int>()) }
        val secondPin = remember { mutableStateOf(emptyList<Int>()) }

        SetPinDialog(
            pinFinished = pinFinished,
            initialPin = initialPin,
            secondPin = secondPin,
            closeButtonTitle = stringResource(id = R.string.cancel)
        )

        LaunchedEffect(pinFinished.value) {
            if (pinFinished.value) {
                setPin = false
                pinEnabled.value = ctx.mainPrefs.get<Boolean>("has_pin") ?: false
            }
        }

        LaunchedEffect(initialPin.value, secondPin.value) {
            if (initialPin.value.size == 4 && secondPin.value.size == 4) {
                if (initialPin.value == secondPin.value) {
                    ctx.mainPrefs.saveSync("has_pin" to true)
                    PinSecurity.savePin(ctx.mainPrefs, secondPin.value.joinToString(""))
                    pinFinished.value = true
                    setPin = false
                    pinEnabled.value = true
                } else {
                    initialPin.value = emptyList()
                    secondPin.value = emptyList()
                    pinFinished.value = false
                }
            }
        }
    }
}
