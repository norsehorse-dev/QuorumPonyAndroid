// SPDX-License-Identifier: Apache-2.0
package app.quorumpony.ui.recover

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.quorumpony.R
import app.quorumpony.model.QuorumSessionViewModel
import app.quorumpony.ui.GhostButton
import app.quorumpony.ui.Palette
import app.quorumpony.ui.Panel
import app.quorumpony.ui.QFont
import app.quorumpony.ui.QScreen
import app.quorumpony.ui.split.copySensitive
import kotlinx.coroutines.delay

@Composable
fun RecoverResultScreen(
    session: QuorumSessionViewModel,
    onDone: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var revealed by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }

    val isText = session.recoveredText != null
    val displayValue = session.recoveredText ?: session.recoveredHex ?: ""

    // Hide the secret whenever the app leaves the foreground.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) revealed = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }

    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(if (isText) "text/plain" else "application/octet-stream"),
    ) { uri ->
        val data = session.recoveredData
        if (uri != null && data != null) {
            context.contentResolver.openOutputStream(uri)?.use { it.write(data) }
        }
    }

    QScreen(title = stringResource(R.string.recovered_nav), onBack = onBack) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Verified, contentDescription = null, tint = Palette.Verdigris)
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.recovered_title), style = QFont.display(24))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.recovered_rebuilt, "${session.collected.size}"),
            style = QFont.ui(15),
            color = Palette.TextMuted,
        )
        Spacer(Modifier.height(20.dp))

        Panel {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(if (isText) R.string.recovered_text_label else R.string.recovered_hex_label),
                    style = QFont.ui(13, FontWeight.Medium),
                    color = Palette.TextMuted,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { revealed = !revealed }) {
                    Text(
                        stringResource(if (revealed) R.string.recovered_hide else R.string.recovered_reveal),
                        style = QFont.ui(14, FontWeight.SemiBold),
                        color = Palette.Brass,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            if (revealed) {
                Text(displayValue, style = QFont.mono(14), color = Palette.TextPrimary)
            } else {
                Text("•".repeat(32), style = QFont.mono(14), color = Palette.TextMuted)
            }
        }
        Spacer(Modifier.height(20.dp))

        Row {
            GhostButton(
                title = stringResource(if (copied) R.string.copied else R.string.copy),
                icon = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                modifier = Modifier.weight(1f),
            ) {
                copySensitive(context, displayValue)
                copied = true
            }
            Spacer(Modifier.width(12.dp))
            GhostButton(
                title = stringResource(R.string.recovered_save),
                icon = Icons.Filled.Save,
                modifier = Modifier.weight(1f),
            ) {
                saveLauncher.launch(if (isText) "recovered-secret.txt" else "recovered-secret.bin")
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.recovered_clipboard_note),
            style = QFont.ui(12),
            color = Palette.TextMuted,
        )
        Spacer(Modifier.height(20.dp))

        GhostButton(title = stringResource(R.string.done), icon = Icons.Filled.Check) {
            onDone()
        }
    }
}
