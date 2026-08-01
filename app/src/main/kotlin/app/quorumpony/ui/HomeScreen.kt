// SPDX-License-Identifier: Apache-2.0
package app.quorumpony.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.quorumpony.R

@Composable
fun HomeScreen(
    onSplit: () -> Unit,
    onRecover: () -> Unit,
    onCheck: () -> Unit,
    onSettings: () -> Unit,
) {
    QScreen(
        title = "",
        actions = {
            IconButton(onClick = onSettings) {
                Icon(
                    Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.set_title),
                    tint = Palette.Brass,
                )
            }
        },
    ) {
        Text(stringResource(R.string.app_name), style = QFont.display(34, androidx.compose.ui.text.font.FontWeight.Bold))
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.home_subtitle),
            style = QFont.ui(15),
            color = Palette.Brass,
        )
        Spacer(Modifier.height(24.dp))

        HomePanel(
            title = stringResource(R.string.home_split_title),
            body = stringResource(R.string.home_split_body),
            cta = stringResource(R.string.home_split_cta),
            icon = Icons.AutoMirrored.Filled.CallSplit,
            showPips = true,
            onClick = onSplit,
        )
        Spacer(Modifier.height(24.dp))
        HomePanel(
            title = stringResource(R.string.home_recover_title),
            body = stringResource(R.string.home_recover_body),
            cta = stringResource(R.string.home_recover_cta),
            icon = Icons.Filled.Layers,
            onClick = onRecover,
        )
        Spacer(Modifier.height(24.dp))
        HomePanel(
            title = stringResource(R.string.home_check_title),
            body = stringResource(R.string.home_check_body),
            cta = stringResource(R.string.home_check_cta),
            icon = Icons.Filled.VerifiedUser,
            onClick = onCheck,
        )
    }
}

@Composable
private fun HomePanel(
    title: String,
    body: String,
    cta: String,
    icon: ImageVector,
    showPips: Boolean = false,
    onClick: () -> Unit,
) {
    Panel {
        Text(title, style = QFont.display(21))
        Spacer(Modifier.height(10.dp))
        Text(body, style = QFont.ui(15), color = Palette.TextMuted)
        if (showPips) {
            Spacer(Modifier.height(12.dp))
            QuorumPips(filled = 3, total = 5, size = 16)
        }
        Spacer(Modifier.height(16.dp))
        BrassNavRow(title = cta, icon = icon, modifier = Modifier.padding(top = 2.dp), onClick = onClick)
    }
}
