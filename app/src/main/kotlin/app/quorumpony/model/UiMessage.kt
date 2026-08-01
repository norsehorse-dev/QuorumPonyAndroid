// SPDX-License-Identifier: Apache-2.0
package app.quorumpony.model

import android.content.Context
import androidx.annotation.StringRes
import app.quorumpony.R
import app.quorumpony.core.QuorumError

/**
 * A user-facing message held as a resource id + args so it re-resolves when
 * the in-app language changes (the iOS app does the same with its Loc table).
 */
data class UiMessage(@StringRes val resId: Int, val args: List<String> = emptyList()) {
    fun resolve(context: Context): String =
        if (args.isEmpty()) context.getString(resId)
        else context.getString(resId, *args.toTypedArray())
}

/** The core's QuorumError mapped to localized copy (iOS QuorumErrorLocalized). */
fun QuorumError.uiMessage(): UiMessage = when (this) {
    QuorumError.INVALID_THRESHOLD -> UiMessage(R.string.err_invalid_threshold)
    QuorumError.INVALID_SHARE_DATA -> UiMessage(R.string.err_invalid_share)
    QuorumError.SHARE_CHECKSUM_FAILED -> UiMessage(R.string.err_share_checksum)
    QuorumError.MISMATCHED_SET -> UiMessage(R.string.err_mismatched_set)
    QuorumError.INSUFFICIENT_SHARES -> UiMessage(R.string.err_insufficient)
    QuorumError.DUPLICATE_SHARE_INDEX -> UiMessage(R.string.err_duplicate)
    QuorumError.RECONSTRUCTION_FAILED -> UiMessage(R.string.err_reconstruction)
}
