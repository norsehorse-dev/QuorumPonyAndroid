// SPDX-License-Identifier: Apache-2.0
//
//  Envelope.kt
//  QuorumPonyCore (Kotlin port)
//
//  The "QPW1" envelope is the blob that actually gets Shamir-split. It adds
//  two things on top of the raw secret:
//
//    * an explicit length, so padding can be stripped cleanly on recovery; and
//    * a SHA-256 of (magic || length || secret), placed INSIDE the wrapped
//      blob so it is protected by the secret sharing itself and only revealed
//      once K shares are combined.
//
//  Layout (the bytes that are split, one Shamir polynomial per byte):
//
//      magic      "QPW1"                                   4 bytes
//      secretLen  uint32 big-endian                        4 bytes
//      secret     secretLen bytes
//      pad        random, to the next 16-byte boundary
//      hash       SHA-256(magic || secretLen || secret)   32 bytes
//
//  Padding to a 16-byte boundary means the split leaks the secret length only
//  to 16-byte granularity rather than exactly. The hash is the "envelope"
//  integrity check (Concern B): after combining, it confirms the assembled
//  set of shares reconstructed the original secret.
//

package app.quorumpony.core

import java.security.MessageDigest

internal object SHA256Hash {
    fun digest(data: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(data)
}

internal object Envelope {
    val magic: ByteArray = "QPW1".toByteArray(Charsets.UTF_8)

    /** Wrap a secret into the QPW1 blob, drawing pad bytes from [rng]. */
    fun wrap(secret: ByteArray, rng: RandomSource): ByteArray {
        val secretLen = secret.size
        val header = magic + bigEndianBytes32(secretLen) + secret   // 8 + secretLen bytes

        val padLen = (16 - (header.size % 16)) % 16
        val pad = if (padLen > 0) rng.nextBytes(padLen) else ByteArray(0)

        val hash = SHA256Hash.digest(magic + bigEndianBytes32(secretLen) + secret)

        return header + pad + hash                                  // multiple of 16
    }

    /**
     * Verify and strip the QPW1 envelope, returning the original secret.
     * Throws RECONSTRUCTION_FAILED if the blob is malformed or the hash
     * does not match (Concern B).
     */
    fun unwrap(blob: ByteArray): ByteArray {
        if (blob.size < 8 + 32) throw QuorumException(QuorumError.RECONSTRUCTION_FAILED)
        if (!blob.copyOfRange(0, 4).contentEquals(magic)) {
            throw QuorumException(QuorumError.RECONSTRUCTION_FAILED)
        }

        val secretLen = readBigEndianUInt32(blob, 4)
        if (secretLen < 0 || 8L + secretLen > blob.size - 32L) {
            throw QuorumException(QuorumError.RECONSTRUCTION_FAILED)
        }

        val secret = blob.copyOfRange(8, 8 + secretLen)
        val expected = SHA256Hash.digest(blob.copyOfRange(0, 8 + secretLen))
        val actual = blob.copyOfRange(blob.size - 32, blob.size)
        if (!constantTimeEqual(expected, actual)) {
            throw QuorumException(QuorumError.RECONSTRUCTION_FAILED)
        }
        return secret
    }
}

// --- Byte helpers ---------------------------------------------------------

internal fun bigEndianBytes32(value: Int): ByteArray = byteArrayOf(
    ((value ushr 24) and 0xFF).toByte(),
    ((value ushr 16) and 0xFF).toByte(),
    ((value ushr 8) and 0xFF).toByte(),
    (value and 0xFF).toByte(),
)

internal fun readBigEndianUInt32(bytes: ByteArray, offset: Int): Int =
    ((bytes[offset].toInt() and 0xFF) shl 24) or
        ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
        ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
        (bytes[offset + 3].toInt() and 0xFF)

internal fun bigEndianBytes16(value: Int): ByteArray = byteArrayOf(
    ((value ushr 8) and 0xFF).toByte(),
    (value and 0xFF).toByte(),
)

internal fun readBigEndianUInt16(bytes: ByteArray, offset: Int): Int =
    ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)

/** Length-independent constant-time comparison for fixed-size digests. */
internal fun constantTimeEqual(a: ByteArray, b: ByteArray): Boolean {
    if (a.size != b.size) return false
    var diff = 0
    for (i in a.indices) diff = diff or ((a[i].toInt() xor b[i].toInt()) and 0xFF)
    return diff == 0
}
