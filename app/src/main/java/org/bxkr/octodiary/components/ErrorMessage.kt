package org.bxkr.octodiary.components

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.bxkr.octodiary.R

@Composable
fun ErrorMessage(modifier: Modifier = Modifier, errorText: String) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val copiedLabel = stringResource(R.string.copied_to_clipboard)
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Rounded.Warning,
            stringResource(R.string.error_occurred),
            Modifier.size(64.dp),
            MaterialTheme.colorScheme.secondary
        )
        Text(
            stringResource(R.string.error_occurred),
            style = MaterialTheme.typography.titleLarge
        )
        Text(
            errorText,
            Modifier
                .padding(horizontal = 16.dp)
                .clickable {
                    clipboardManager.setText(AnnotatedString(errorText))
                    Toast.makeText(context, copiedLabel, Toast.LENGTH_SHORT).show()
                },
            textAlign = TextAlign.Center
        )
        OutlinedButton(
            onClick = {
                clipboardManager.setText(AnnotatedString(errorText))
                Toast.makeText(context, copiedLabel, Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.padding(16.dp),
            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
        ) {
            Icon(
                Icons.Rounded.ContentCopy,
                stringResource(id = R.string.copy_error),
                Modifier.size(ButtonDefaults.IconSize)
            )
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.copy_error))
        }
    }
}
