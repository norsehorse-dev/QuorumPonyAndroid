// SPDX-License-Identifier: Apache-2.0
package app.quorumpony.ui.split

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.quorumpony.R
import app.quorumpony.model.QuorumSessionViewModel
import app.quorumpony.ui.Palette
import app.quorumpony.ui.Panel
import app.quorumpony.ui.PrimaryButton
import app.quorumpony.ui.QFont
import app.quorumpony.ui.QScreen
import app.quorumpony.ui.QuorumPips

@Composable
fun ThresholdPickerScreen(
    session: QuorumSessionViewModel,
    onSplitDone: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current

    QScreen(title = stringResource(R.string.nav_split), onBack = onBack) {
        Text(stringResource(R.string.threshold_title), style = QFont.display(24))
        Spacer(Modifier.height(24.dp))

        Panel {
            QuorumPips(
                filled = session.threshold,
                total = session.total,
                size = 22,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(22.dp))
            Text(
                stringResource(
                    R.string.threshold_summary,
                    "${session.threshold}", "${session.total}", "${session.threshold}",
                ),
                style = QFont.ui(15),
                color = Palette.TextMuted,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
        Spacer(Modifier.height(24.dp))

        StepperRow(
            title = stringResource(R.string.threshold_total),
            subtitle = stringResource(R.string.threshold_total_sub),
            value = session.total,
            range = 2..16,
            onChange = {
                session.total = it
                session.clampThresholds()
            },
        )
        Spacer(Modifier.height(16.dp))
        StepperRow(
            title = stringResource(R.string.threshold_needed),
            subtitle = stringResource(R.string.threshold_needed_sub),
            value = session.threshold,
            range = 2..session.total,
            onChange = {
                session.threshold = it
                session.clampThresholds()
            },
        )
        Spacer(Modifier.height(24.dp))

        Panel {
            Row {
                Icon(Icons.Filled.Info, contentDescription = null, tint = Palette.Brass)
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.threshold_tip),
                    style = QFont.ui(13),
                    color = Palette.TextMuted,
                )
            }
        }
        Spacer(Modifier.height(24.dp))

        PrimaryButton(
            title = stringResource(R.string.threshold_create, "${session.total}"),
            enabled = session.canSplit,
        ) {
            session.split()
            if (session.splitError == null && session.generatedShares.isNotEmpty()) {
                onSplitDone()
            }
        }

        val error = session.splitError
        if (error != null) {
            Spacer(Modifier.height(12.dp))
            Text(error.resolve(context), style = QFont.ui(14), color = Palette.Danger)
        }
    }
}

@Composable
private fun StepperRow(
    title: String,
    subtitle: String,
    value: Int,
    range: IntRange,
    onChange: (Int) -> Unit,
) {
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text(title, style = QFont.ui(16, FontWeight.SemiBold), color = Palette.TextPrimary)
                Text(subtitle, style = QFont.ui(13), color = Palette.TextMuted)
            }
            IconButton(
                onClick = { if (value > range.first) onChange(value - 1) },
                enabled = value > range.first,
            ) {
                Icon(
                    Icons.Filled.Remove,
                    contentDescription = null,
                    tint = if (value > range.first) Palette.Brass else Palette.TextMuted,
                )
            }
            Text(
                "$value",
                style = QFont.mono(20, FontWeight.SemiBold),
                color = Palette.Brass,
            )
            IconButton(
                onClick = { if (value < range.last) onChange(value + 1) },
                enabled = value < range.last,
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = null,
                    tint = if (value < range.last) Palette.Brass else Palette.TextMuted,
                )
            }
        }
    }
}
