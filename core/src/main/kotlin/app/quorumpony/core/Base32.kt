// SPDX-License-Identifier: Apache-2.0
//
//  Base32.kt
//  QuorumPonyCore (Kotlin port)
//
//  Crockford base32 for the printable / typeable share form. The alphabet
//  excludes I, L, O, and U, and decoding maps the look-alikes I/L -> 1 and
//  O -> 0, so a share re-keyed by hand off a paper card a year later does not
//  fight 0-vs-O or 1-vs-I. The dense QR form uses base64 instead; both encode
//  the same raw share bytes.
//

package app.quorumpony.core

internal object Base32 {
    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"

    private val decodeTable: Map<Char, Int> = buildMap {
        ALPHABET.forEachIndexed { i, c -> put(c, i) }
        // Crockford normalization
        put('I', 1)
        put('L', 1)
        put('O', 0)
    }

    /**
     * Encode bytes, grouping every [group] characters with a hyphen for
     * readability. Pass group = 0 for an ungrouped string.
     */
    fun encode(data: ByteArray, group: Int = 5): String {
        var bits = 0
        var nbits = 0
        val chars = StringBuilder()
        for (byte in data) {
            bits = (bits shl 8) or (byte.toInt() and 0xFF)
            nbits += 8
            while (nbits >= 5) {
                nbits -= 5
                chars.append(ALPHABET[(bits ushr nbits) and 0x1F])
            }
        }
        if (nbits > 0) {
            chars.append(ALPHABET[(bits shl (5 - nbits)) and 0x1F])
        }
        val raw = chars.toString()
        if (group <= 0) return raw
        return raw.chunked(group).joinToString("-")
    }

    /** Decode a (possibly grouped, possibly lowercase) Crockford string. */
    fun decode(string: String): ByteArray {
        val normalized = string.uppercase()
            .replace("-", "")
            .replace(" ", "")
            .replace("\n", "")
        var bits = 0
        var nbits = 0
        val out = ArrayList<Byte>()
        for (c in normalized) {
            val v = decodeTable[c] ?: throw QuorumException(QuorumError.INVALID_SHARE_DATA)
            bits = (bits shl 5) or v
            nbits += 5
            if (nbits >= 8) {
                nbits -= 8
                out.add(((bits ushr nbits) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }
}
