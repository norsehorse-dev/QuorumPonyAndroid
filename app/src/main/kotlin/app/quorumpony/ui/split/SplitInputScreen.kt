// SPDX-License-Identifier: Apache-2.0
package app.quorumpony.ui.split

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.quorumpony.R
import app.quorumpony.model.QuorumSessionViewModel
import app.quorumpony.model.UiMessage
import app.quorumpony.ui.GhostButton
import app.quorumpony.ui.Palette
import app.quorumpony.ui.Panel
import app.quorumpony.ui.PrimaryButton
import app.quorumpony.ui.QFont
import app.quorumpony.ui.QScreen

@Composable
fun SplitInputScreen(
    session: QuorumSessionViewModel,
    onNext: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            try {
                val data = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                if (data != null) {
                    session.importedData = data
                    val name = uri.lastPathSegment?.substringAfterLast('/') ?: "file"
                    session.importedName = name
                    session.secretText = ""
                } else {
                    session.splitError = UiMessage(R.string.splitinput_cant_read)
                }
            } catch (e: Exception) {
                session.splitError = UiMessage(R.string.splitinput_cant_read)
            }
        }
    }

    QScreen(title = stringResource(R.string.nav_split), onBack = onBack) {
        Text(stringResource(R.string.splitinput_title), style = QFont.display(24))
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.splitinput_intro), style = QFont.ui(15), color = Palette.TextMuted)
        Spacer(Modifier.height(20.dp))

        Panel {
            Text(
                stringResource(R.string.splitinput_name_optional),
                style = QFont.ui(13, FontWeight.Medium),
                color = Palette.TextMuted,
            )
            Spacer(Modifier.height(8.dp))
            QTextField(
                value = session.label,
                onValueChange = { session.label = it },
                placeholder = stringResource(R.string.splitinput_name_placeholder),
                singleLine = true,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.splitinput_name_hint),
                style = QFont.ui(12),
                color = Palette.TextMuted,
            )
        }
        Spacer(Modifier.height(20.dp))

        val importedName = session.importedName
        if (importedName != null) {
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Description, contentDescription = null, tint = Palette.Brass)
                    Spacer(Modifier.width(12.dp))
                    androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                        Text(importedName, style = QFont.ui(15, FontWeight.Medium), color = Palette.TextPrimary)
                        Text(
                            stringResource(R.string.splitinput_bytes, "${session.importedData?.size ?: 0}"),
                            style = QFont.mono(12),
                            color = Palette.TextMuted,
                        )
                    }
                    IconButton(onClick = { session.clearImportedSecret() }) {
                        Icon(Icons.Filled.Close, contentDescription = null, tint = Palette.TextMuted)
                    }
                }
            }
        } else {
            Panel {
                Text(
                    stringResource(R.string.splitinput_secret_text),
                    style = QFont.ui(13, FontWeight.Medium),
                    color = Palette.TextMuted,
                )
                Spacer(Modifier.height(8.dp))
                QTextField(
                    value = session.secretText,
                    onValueChange = { session.secretText = it },
                    placeholder = "",
                    singleLine = false,
                    mono = true,
                    modifier = Modifier.heightIn(min = 160.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            GhostButton(
                title = stringResource(R.string.splitinput_import),
                icon = Icons.Filled.FileDownload,
            ) {
                try {
                    importLauncher.launch(arrayOf("*/*"))
                } catch (e: Exception) {
                    session.splitError = UiMessage(R.string.splitinput_cant_open)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (session.secretTooLarge) {
            Text(
                stringResource(R.string.splitinput_too_large),
                style = QFont.ui(14),
                color = Palette.Danger,
            )
            Spacer(Modifier.height(12.dp))
        } else {
            val error = session.splitError
            if (error != null) {
                Text(error.resolve(context), style = QFont.ui(14), color = Palette.Danger)
                Spacer(Modifier.height(12.dp))
            }
        }

        PrimaryButton(
            title = stringResource(R.string.splitinput_choose),
            enabled = session.hasSecret && !session.secretTooLarge,
        ) { onNext() }
    }
}

/** Shared dark text field used across screens. */
@Composable
fun QTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean,
    mono: Boolean = false,
    modifier: Modifier = Modifier,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        placeholder = {
            if (placeholder.isNotEmpty()) {
                Text(placeholder, style = QFont.ui(15), color = Palette.TextMuted)
            }
        },
        textStyle = (if (mono) QFont.mono(14) else QFont.ui(16)).copy(color = Palette.TextPrimary),
        modifier = modifier
            .fillMaxWidth()
            .background(Palette.Slate, RoundedCornerShape(10.dp)),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Palette.Slate,
            unfocusedContainerColor = Palette.Slate,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
            cursorColor = Palette.Brass,
            focusedTextColor = Palette.TextPrimary,
            unfocusedTextColor = Palette.TextPrimary,
        ),
    )
}
