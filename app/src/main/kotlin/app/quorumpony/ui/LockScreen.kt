// SPDX-License-Identifier: Apache-2.0
package app.quorumpony.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.quorumpony.R

@Composable
fun LockScreen(failed: Boolean, onUnlock: () -> Unit) {
    // Prompt as soon as the lock screen appears (mirrors iOS onAppear).
    LaunchedEffect(Unit) { onUnlock() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Palette.Ink)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Filled.Lock,
            contentDescription = null,
            tint = Palette.Brass,
            modifier = Modifier.size(54.dp),
        )
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.app_name), style = QFont.display(30))
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.lock_locked),
            style = QFont.ui(15),
            color = Palette.TextMuted,
        )
        Spacer(Modifier.height(40.dp))
        if (failed) {
            Text(
                stringResource(R.string.lock_failed),
                style = QFont.ui(14),
                color = Palette.Danger,
            )
            Spacer(Modifier.height(16.dp))
        }
        PrimaryButton(title = stringResource(R.string.lock_unlock)) { onUnlock() }
    }
}
