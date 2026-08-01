// SPDX-License-Identifier: Apache-2.0
package app.quorumpony.ui.split

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.quorumpony.R
import app.quorumpony.core.Share
import app.quorumpony.model.CardPdf
import app.quorumpony.model.QuorumSessionViewModel
import app.quorumpony.model.ShareArtifacts
import app.quorumpony.model.Sharing
import app.quorumpony.ui.Palette
import app.quorumpony.ui.Panel
import app.quorumpony.ui.PrimaryButton
import app.quorumpony.ui.QFont
import app.quorumpony.ui.QScreen
import app.quorumpony.ui.QuorumPips

@Composable
fun SplitResultScreen(
    session: QuorumSessionViewModel,
    onShareDetail: (Int) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current

    QScreen(title = stringResource(R.string.result_nav), onBack = onBack) {
        val error = session.splitError
        if (error != null) {
            Panel {
                Text(error.resolve(context), style = QFont.ui(15), color = Palette.Danger)
            }
            return@QScreen
        }

        val label = session.displayLabel
        if (label != null) {
            Text(label, style = QFont.display(22))
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.g_cards_recover, "${session.total}", "${session.threshold}"),
                style = QFont.ui(15),
                color = Palette.TextMuted,
            )
        } else {
            Text(
                stringResource(R.string.g_cards_recover, "${session.total}", "${session.threshold}"),
                style = QFont.display(22),
            )
        }
        Spacer(Modifier.height(10.dp))
        QuorumPips(filled = session.threshold, total = session.total, size = 16)
        val first = session.generatedShares.firstOrNull()
        if (first != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.g_backup_id, ShareArtifacts.setIDFingerprint(first.setID)),
                style = QFont.mono(12),
                color = Palette.TextMuted,
            )
        }
        Spacer(Modifier.height(18.dp))

        PrimaryButton(title = stringResource(R.string.g_export_pdf)) {
            val name = label ?: "Secret backup"
            val data = CardPdf.render(session.generatedShares, name)
            val file = Sharing.writeTempFile(context, data, "QuorumPony-$name", "pdf")
            Sharing.shareFile(context, file, "application/pdf")
        }
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.result_export_hint),
            style = QFont.ui(13),
            color = Palette.TextMuted,
        )
        Spacer(Modifier.height(18.dp))

        session.generatedShares.forEach { share ->
            CardRow(share) { onShareDetail(share.index) }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CardRow(share: Share, onClick: () -> Unit) {
    Panel(modifier = Modifier.clickable(onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(Palette.Parchment, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "${share.index}",
                    style = QFont.display(20, FontWeight.Bold),
                    color = Palette.ParchmentInk,
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.g_card_of, "${share.index}", "${share.total}"),
                    style = QFont.ui(16, FontWeight.SemiBold),
                    color = Palette.TextPrimary,
                )
                Text(
                    stringResource(
                        if (ShareArtifacts.qrFits(share)) R.string.result_qr_text
                        else R.string.result_text_only,
                    ),
                    style = QFont.ui(13),
                    color = Palette.TextMuted,
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Palette.TextMuted,
            )
        }
    }
}
