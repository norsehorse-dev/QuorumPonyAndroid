// SPDX-License-Identifier: Apache-2.0
//
//  CardCheckViewModel.kt — backs the "Check a card" flow, ported from the iOS
//  CardCheckSession. It parses shares — which runs each card's checksum — and
//  groups them by set, but it NEVER calls Quorum.combine, so no secret is ever
//  reconstructed or shown. The honest limit: it can confirm cards are intact
//  and from the same backup, and count them against K, but it cannot prove
//  they'd reconstruct the secret. That proof is the reconstruction itself
//  (the envelope hash only appears once K are combined).
//
package app.quorumpony.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import app.quorumpony.R
import app.quorumpony.core.QuorumError
import app.quorumpony.core.QuorumException
import app.quorumpony.core.Share

class CardCheckViewModel : ViewModel() {

    data class CheckedCard(
        val index: Int,
        val total: Int,
        val threshold: Int,
        val setID: ByteArray,
    )

    var cards by mutableStateOf<List<CheckedCard>>(emptyList())
        private set
    var lastError by mutableStateOf<UiMessage?>(null)

    val threshold: Int? get() = cards.firstOrNull()?.threshold
    val total: Int? get() = cards.firstOrNull()?.total
    val setID: ByteArray? get() = cards.firstOrNull()?.setID

    val enough: Boolean
        get() {
            val k = threshold ?: return false
            return cards.size >= k
        }

    fun addScanned(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        // QR carries the base64 form; surface a damaged-card error if it parses
        // structurally but fails its checksum.
        try {
            add(Share.parseQrPayload(trimmed))
            return
        } catch (e: QuorumException) {
            if (e.error == QuorumError.SHARE_CHECKSUM_FAILED) {
                lastError = e.error.uiMessage()
                return
            }
            // Not a valid base64 share — fall through to the armored form.
        }
        try {
            add(Share.parseArmored(trimmed))
        } catch (e: QuorumException) {
            lastError = if (e.error == QuorumError.SHARE_CHECKSUM_FAILED) {
                e.error.uiMessage()
            } else {
                UiMessage(R.string.check_not_card)
            }
        }
    }

    fun addArmored(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        try {
            add(Share.parseArmored(trimmed))
        } catch (e: QuorumException) {
            lastError = e.error.uiMessage()
        } catch (e: Exception) {
            lastError = UiMessage(R.string.check_not_look)
        }
    }

    private fun add(share: Share) {
        lastError = null
        val first = cards.firstOrNull()
        if (first != null && !share.setID.contentEquals(first.setID)) {
            lastError = UiMessage(R.string.check_diff_backup)
            return
        }
        if (cards.any { it.index == share.index }) {
            lastError = UiMessage(R.string.check_already, listOf("${share.index}"))
            return
        }
        cards = (cards + CheckedCard(share.index, share.total, share.threshold, share.setID))
            .sortedBy { it.index }
    }

    fun remove(index: Int) {
        cards = cards.filterNot { it.index == index }
        lastError = null
    }

    fun reset() {
        cards = emptyList()
        lastError = null
    }
}
