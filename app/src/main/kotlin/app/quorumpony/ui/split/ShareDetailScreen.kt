// SPDX-License-Identifier: Apache-2.0
package app.quorumpony.ui.split

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PersistableBundle
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.quorumpony.R
import app.quorumpony.core.Share
import app.quorumpony.model.ShareArtifacts
import app.quorumpony.model.Sharing
import app.quorumpony.ui.GhostButton
import app.quorumpony.ui.Palette
import app.quorumpony.ui.Panel
import app.quorumpony.ui.QFont
import app.quorumpony.ui.QScreen
import app.quorumpony.ui.QuorumPips
import kotlinx.coroutines.delay

@Composable
fun ShareDetailScreen(
    share: Share,
    label: String?,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1500)
            copied = false
        }
    }

    QScreen(
        title = stringResource(R.string.g_card_of, "${share.index}", "${share.total}"),
        onBack = onBack,
    ) {
        if (!label.isNullOrEmpty()) {
            Text(label, style = QFont.display(24))
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.g_card_of, "${share.index}", "${share.total}"),
                style = QFont.ui(15),
                color = Palette.TextMuted,
            )
        } else {
            Text(
                stringResource(R.string.g_card_of, "${share.index}", "${share.total}"),
                style = QFont.display(24),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.detail_any_recover, "${share.threshold}"),
            style = QFont.ui(15),
            color = Palette.TextMuted,
        )
        Spacer(Modifier.height(10.dp))
        QuorumPips(filled = share.threshold, total = share.total, size = 14)
        Spacer(Modifier.height(20.dp))

        val qr = remember(share) { ShareArtifacts.qrBitmap(share) }
        if (qr != null) {
            Panel {
                Image(
                    bitmap = qr.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    filterQuality = FilterQuality.None,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .widthIn(max = 260.dp)
                        .fillMaxWidth()
                        .background(androidx.compose.ui.graphics.Color.White, RoundedCornerShape(8.dp))
                        .padding(8.dp),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.detail_scan_recover),
                    style = QFont.ui(12),
                    color = Palette.TextMuted,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        } else {
            Panel {
                Text(
                    stringResource(R.string.detail_too_large),
                    style = QFont.ui(14),
                    color = Palette.TextMuted,
                )
            }
        }
        Spacer(Modifier.height(20.dp))

        Panel {
            Text(
                stringResource(R.string.detail_share_code),
                style = QFont.ui(13, FontWeight.Medium),
                color = Palette.TextMuted,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                share.armored(),
                style = QFont.mono(13),
                color = Palette.TextPrimary,
            )
        }
        Spacer(Modifier.height(20.dp))

        Row {
            GhostButton(
                title = stringResource(if (copied) R.string.copied else R.string.detail_copy_code),
                icon = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                modifier = Modifier.weight(1f),
            ) {
                copySensitive(context, share.armored())
                copied = true
            }
            Spacer(Modifier.width(12.dp))
            GhostButton(
                title = stringResource(R.string.share),
                icon = Icons.Filled.Share,
                modifier = Modifier.weight(1f),
            ) {
                Sharing.shareText(context, share.armored())
            }
        }
    }
}

/**
 * Copies text flagged sensitive so launchers don't preview it, and clears it
 * from the clipboard after 90 seconds (matching the iOS expiring pasteboard
 * and the promise made by the recovered_clipboard_note copy).
 */
fun copySensitive(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("QuorumPony", text)
    clip.description.extras = PersistableBundle().apply {
        putBoolean("android.content.extra.IS_SENSITIVE", true)
    }
    clipboard.setPrimaryClip(clip)

    val appContext = context.applicationContext
    Handler(Looper.getMainLooper()).postDelayed({
        try {
            val manager = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            // Only clear if the clipboard still holds what we put there.
            val current = manager.primaryClip?.getItemAt(0)?.text?.toString()
            if (current == text) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    manager.clearPrimaryClip()
                } else {
                    manager.setPrimaryClip(ClipData.newPlainText("", ""))
                }
            }
        } catch (e: Exception) {
            // Clipboard access can fail in the background on newer Android;
            // the IS_SENSITIVE flag and system auto-clear still apply.
        }
    }, 90_000L)
}
