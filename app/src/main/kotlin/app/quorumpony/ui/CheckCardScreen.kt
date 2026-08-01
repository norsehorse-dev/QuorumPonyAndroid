// SPDX-License-Identifier: Apache-2.0
package app.quorumpony.ui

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
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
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
import app.quorumpony.model.CardCheckViewModel
import app.quorumpony.model.ShareArtifacts
import app.quorumpony.ui.recover.EnterShareDialog

@Composable
fun CheckCardScreen(
    check: CardCheckViewModel,
    onScan: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var showEnter by remember { mutableStateOf(false) }

    QScreen(
        title = stringResource(R.string.nav_check),
        onBack = onBack,
        actions = {
            if (check.cards.isNotEmpty()) {
                TextButton(onClick = { check.reset() }) {
                    Text(stringResource(R.string.clear), color = Palette.Brass)
                }
            }
        },
    ) {
        Text(stringResource(R.string.check_title), style = QFont.display(24))
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.check_intro), style = QFont.ui(15), color = Palette.TextMuted)
        Spacer(Modifier.height(20.dp))

        Panel {
            val k = check.threshold
            if (k != null) {
                QuorumPips(
                    filled = minOf(check.cards.size, k),
                    total = k,
                    size = 20,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Spacer(Modifier.height(14.dp))
                if (check.enough) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = Palette.Verdigris)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.check_enough),
                            style = QFont.ui(16, FontWeight.SemiBold),
                            color = Palette.Verdigris,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.check_enough_detail, "${check.cards.size}", "$k"),
                        style = QFont.ui(13),
                        color = Palette.TextMuted,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                } else {
                    Text(
                        stringResource(R.string.check_present, "${check.cards.size}", "$k"),
                        style = QFont.ui(16, FontWeight.SemiBold),
                        color = Palette.TextPrimary,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.check_present_detail, "${k - check.cards.size}"),
                        style = QFont.ui(13),
                        color = Palette.TextMuted,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }
                val id = check.setID
                if (id != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        stringResource(R.string.g_backup_id, ShareArtifacts.setIDFingerprint(id)),
                        style = QFont.mono(12),
                        color = Palette.TextMuted,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }
            } else {
                Icon(
                    Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = Palette.Brass,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(34.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.check_add_first),
                    style = QFont.ui(15),
                    color = Palette.TextMuted,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
        Spacer(Modifier.height(16.dp))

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

        val error = check.lastError
        if (error != null) {
            Spacer(Modifier.height(14.dp))
            Text(error.resolve(context), style = QFont.ui(14), color = Palette.Danger)
        }

        if (check.cards.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text(
                stringResource(R.string.check_checked),
                style = QFont.ui(13, FontWeight.Medium),
                color = Palette.TextMuted,
            )
            Spacer(Modifier.height(10.dp))
            check.cards.forEach { card ->
                Panel {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = Palette.Verdigris)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.g_card_of, "${card.index}", "${card.total}"),
                                style = QFont.ui(15, FontWeight.Medium),
                                color = Palette.TextPrimary,
                            )
                            Text(
                                stringResource(R.string.check_intact),
                                style = QFont.ui(12),
                                color = Palette.Verdigris,
                            )
                        }
                        IconButton(onClick = { check.remove(card.index) }) {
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
                check.addArmored(text)
            },
            onDismiss = { showEnter = false },
        )
    }
}
