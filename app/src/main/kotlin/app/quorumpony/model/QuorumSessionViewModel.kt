// SPDX-License-Identifier: Apache-2.0
//
//  QuorumSessionViewModel.kt — the app-facing layer over QuorumPonyCore,
//  ported from the iOS QuorumSession. Compose talks to this; this talks to
//  Quorum.split / Quorum.combine and turns QuorumExceptions into displayable
//  messages. Two independent flows: split and recover.
//
package app.quorumpony.model

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import app.quorumpony.R
import app.quorumpony.core.Quorum
import app.quorumpony.core.QuorumException
import app.quorumpony.core.Share

class QuorumSessionViewModel : ViewModel() {

    // --- Split inputs -----------------------------------------------------

    var secretText by mutableStateOf("")
    var importedData by mutableStateOf<ByteArray?>(null)
    var importedName by mutableStateOf<String?>(null)
    var label by mutableStateOf("")
    var threshold by mutableStateOf(3)
    var total by mutableStateOf(5)

    // --- Split outputs ----------------------------------------------------

    var generatedShares by mutableStateOf<List<Share>>(emptyList())
        private set
    var splitError by mutableStateOf<UiMessage?>(null)

    val secretData: ByteArray?
        get() = importedData ?: secretText.ifEmpty { null }?.toByteArray(Charsets.UTF_8)

    val hasSecret: Boolean get() = secretData != null

    /**
     * The name shown on cards and the PDF. Falls back to the imported file
     * name, then null (callers show generic copy).
     */
    val displayLabel: String?
        get() {
            val trimmed = label.trim()
            if (trimmed.isNotEmpty()) return trimmed
            return importedName
        }

    val secretTooLarge: Boolean get() = (secretData?.size ?: 0) > MAX_SECRET_BYTES

    val canSplit: Boolean
        get() = hasSecret && !secretTooLarge && threshold in 2..total && total <= 16

    fun clampThresholds() {
        total = total.coerceIn(2, 16)
        threshold = threshold.coerceIn(2, total)
    }

    fun split() {
        splitError = null
        generatedShares = emptyList()
        val data = secretData
        if (data == null) {
            splitError = UiMessage(R.string.session_add_secret)
            return
        }
        if (data.size > MAX_SECRET_BYTES) {
            splitError = UiMessage(R.string.splitinput_too_large)
            return
        }
        try {
            generatedShares = Quorum.split(data, threshold, total)
        } catch (e: QuorumException) {
            splitError = e.error.uiMessage()
        } catch (e: Exception) {
            splitError = UiMessage(R.string.session_couldnt_shares)
        }
    }

    fun clearImportedSecret() {
        importedData = null
        importedName = null
    }

    fun resetSplit() {
        secretText = ""
        clearImportedSecret()
        label = ""
        generatedShares = emptyList()
        splitError = null
        threshold = 3
        total = 5
    }

    // --- Recover state ----------------------------------------------------

    var collected by mutableStateOf<List<Share>>(emptyList())
        private set
    var recoverError by mutableStateOf<UiMessage?>(null)
    var recoveredData by mutableStateOf<ByteArray?>(null)
        private set

    /** K, learned from the first collected share (every share carries it). */
    val neededThreshold: Int? get() = collected.firstOrNull()?.threshold

    /** N, for display. */
    val totalInSet: Int? get() = collected.firstOrNull()?.total

    val isRecovered: Boolean get() = recoveredData != null

    fun addArmored(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        try {
            add(Share.parseArmored(trimmed))
        } catch (e: QuorumException) {
            recoverError = e.error.uiMessage()
        } catch (e: Exception) {
            recoverError = UiMessage(R.string.recover_not_share)
        }
    }

    /**
     * Scanned codes carry the dense base64 form, but accept armored too in
     * case someone points the camera at a printed card's text instead of its QR.
     */
    fun addScanned(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        runCatching { Share.parseQrPayload(trimmed) }.getOrNull()?.let { add(it); return }
        runCatching { Share.parseArmored(trimmed) }.getOrNull()?.let { add(it); return }
        recoverError = UiMessage(R.string.recover_not_qr)
    }

    private fun add(share: Share) {
        recoverError = null
        val first = collected.firstOrNull()
        if (first != null && !share.setID.contentEquals(first.setID)) {
            recoverError = UiMessage(R.string.err_mismatched_set)
            return
        }
        if (collected.any { it.index == share.index }) {
            recoverError = UiMessage(R.string.recover_already, listOf("${share.index}"))
            return
        }
        collected = (collected + share).sortedBy { it.index }
        attemptCombine()
    }

    fun removeShare(index: Int) {
        collected = collected.filterNot { it.index == index }
        recoveredData = null
        recoverError = null
        attemptCombine()
    }

    private fun attemptCombine() {
        val k = neededThreshold ?: return
        if (collected.size < k) return
        try {
            recoveredData = Quorum.combine(collected)
        } catch (e: QuorumException) {
            recoverError = e.error.uiMessage()
        } catch (e: Exception) {
            recoverError = UiMessage(R.string.recover_couldnt)
        }
    }

    fun resetRecover() {
        collected = emptyList()
        recoverError = null
        recoveredData = null
    }

    // --- Recovered secret presentation ------------------------------------

    /** UTF-8 text if the secret is valid text, otherwise null (caller shows hex). */
    val recoveredText: String?
        get() {
            val data = recoveredData ?: return null
            return try {
                val decoder = Charsets.UTF_8.newDecoder()
                decoder.decode(java.nio.ByteBuffer.wrap(data)).toString()
            } catch (e: Exception) {
                null
            }
        }

    val recoveredHex: String?
        get() = recoveredData?.joinToString("") { "%02x".format(it.toInt() and 0xFF) }

    companion object {
        /**
         * The QPS1 share format stores payload length in a UInt16, capping the
         * wrapped payload at 65535 bytes. Leaving headroom for the envelope
         * (8-byte header + up to 15 pad + 32-byte hash), the secret itself is
         * capped well below that. Keys and seeds are tiny; this only bites
         * large pasted blobs or imported files.
         */
        const val MAX_SECRET_BYTES = 60_000
    }
}
