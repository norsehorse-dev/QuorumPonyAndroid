// SPDX-License-Identifier: Apache-2.0
package app.quorumpony.ui.recover

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import app.quorumpony.R
import app.quorumpony.model.QuorumSessionViewModel
import app.quorumpony.ui.GhostButton
import app.quorumpony.ui.Palette
import app.quorumpony.ui.Panel
import app.quorumpony.ui.PrimaryButton
import app.quorumpony.ui.QFont
import app.quorumpony.ui.QScreen
import app.quorumpony.ui.QuorumPips

@Composable
fun RecoverScreen(
    session: QuorumSessionViewModel,
    onScan: () -> Unit,
    onRecovered: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var showEnter by remember { mutableStateOf(false) }

    QScreen(
        title = stringResource(R.string.nav_recover),
        onBack = onBack,
        actions = {
            if (session.collected.isNotEmpty()) {
                TextButton(onClick = { session.resetRecover() }) {
                    Text(stringResource(R.string.clear), color = Palette.Brass)
                }
            }
        },
    ) {
        Text(stringResource(R.string.recover_title), style = QFont.display(24))
        Spacer(Modifier.height(20.dp))

        Panel {
            val need = session.neededThreshold
            if (need != null) {
                QuorumPips(
                    filled = session.collected.size,
                    total = need,
                    size = 20,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    stringResource(R.string.recover_collected_n, "${session.collected.size}", "$need"),
                    style = QFont.ui(15, FontWeight.Medium),
                    color = Palette.TextPrimary,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                if (session.collected.size < need) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        stringResource(R.string.recover_add_more, "${need - session.collected.size}"),
                        style = QFont.ui(13),
                        color = Palette.TextMuted,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }
            } else {
                Icon(
                    Icons.Filled.Layers,
                    contentDescription = null,
                    tint = Palette.Brass,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(34.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.recover_first_card),
                    style = QFont.ui(15),
                    color = Palette.TextMuted,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        // The quorum is met and the secret is already reconstructed — always
        // offer the way in, regardless of how the user got (back) here.
        if (session.isRecovered) {
            PrimaryButton(title = stringResource(R.string.recover_view_result)) {
                onRecovered()
            }
            Spacer(Modifier.height(16.dp))
        }

        Row {
            GhostButton(
                title = stringResource(R.string.g_scan_qr),
                icon = Icons.Filled.QrCodeScanner,
                modifier = Modifier.weight(1f),
            ) { onScan() }
            Spacer(Modifier.width(12.dp))
            GhostButton(
                title = stringResource(R.string.g_type_code),
                icon = Icons.Filled.Keyboard,
                modifier = Modifier.weight(1f),
            ) { showEnter = true }
        }

        val error = session.recoverError
        if (error != null) {
            Spacer(Modifier.height(14.dp))
            Text(error.resolve(context), style = QFont.ui(14), color = Palette.Danger)
        }

        if (session.collected.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text(
                stringResource(R.string.recover_collected),
                style = QFont.ui(13, FontWeight.Medium),
                color = Palette.TextMuted,
            )
            Spacer(Modifier.height(10.dp))
            session.collected.forEach { share ->
                Panel {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = Palette.Verdigris)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            stringResource(R.string.g_card_of, "${share.index}", "${share.total}"),
                            style = QFont.ui(15, FontWeight.Medium),
                            color = Palette.TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { session.removeShare(share.index) }) {
                            Icon(Icons.Filled.Delete, contentDescription = null, tint = Palette.TextMuted)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    if (showEnter) {
        EnterShareDialog(
            onSubmit = { text ->
                showEnter = false
                session.addArmored(text)
                // Event-based navigation, same as the scanner path: if this
                // was the Kth card, go straight to the result.
                if (session.isRecovered) onRecovered()
            },
            onDismiss = { showEnter = false },
        )
    }
}

@Composable
fun EnterShareDialog(onSubmit: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Panel {
            Text(
                stringResource(R.string.enter_nav),
                style = QFont.display(20),
                color = Palette.TextPrimary,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.enter_intro),
                style = QFont.ui(14),
                color = Palette.TextMuted,
            )
            Spacer(Modifier.height(14.dp))
            app.quorumpony.ui.split.QTextField(
                value = text,
                onValueChange = { text = it.uppercase() },
                placeholder = "",
                singleLine = false,
                mono = true,
                modifier = Modifier.height(150.dp),
            )
            Spacer(Modifier.height(16.dp))
            app.quorumpony.ui.PrimaryButton(
                title = stringResource(R.string.enter_add),
                enabled = text.trim().isNotEmpty(),
            ) { onSubmit(text) }
            Spacer(Modifier.height(8.dp))
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel), color = Palette.Brass)
                }
            }
        }
    }
}
