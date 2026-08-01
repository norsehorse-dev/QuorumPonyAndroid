// SPDX-License-Identifier: Apache-2.0
//
//  Share.kt
//  QuorumPonyCore (Kotlin port)
//
//  A single QuorumPony share ("QPS1"). This is the unit that becomes a QR
//  code, a printed card, or an armored string.
//
//  Layout:
//
//      magic       "QPS1"                               4 bytes
//      version     0x01                                 1 byte
//      setID       random, identical across one split   16 bytes
//      threshold   K                                    1 byte
//      total       N                                    1 byte
//      index       x-coordinate, 1...N                  1 byte
//      payloadLen  uint16 big-endian                    2 bytes
//      payload     y-values, one per wrapped byte       payloadLen bytes
//      checksum    SHA-256(everything above)[0..<4]     4 bytes
//
//  The `setID` lets the app group shares from one split and refuse to mix
//  shares from two different backups. The 4-byte checksum is a corruption /
//  typo guard (Concern A); it is intentionally a checksum, not an
//  authenticated MAC — see the threat model in the core README.
//

package app.quorumpony.core

import java.util.Base64

class Share : java.io.Serializable {

    companion object {
        val MAGIC: ByteArray = "QPS1".toByteArray(Charsets.UTF_8)
        const val VERSION: Int = 1
        const val HEADER_FIXED_SIZE: Int = 4 + 1 + 16 + 1 + 1 + 1 + 2   // before payload
        const val CHECKSUM_SIZE: Int = 4

        /** Parse a share from its armored (Crockford base32) form. */
        @JvmStatic
        fun parseArmored(armored: String): Share = Share(Base32.decode(armored))

        /** Parse a share from its base64 (QR) form. */
        @JvmStatic
        fun parseQrPayload(qrPayload: String): Share {
            val data = try {
                Base64.getDecoder().decode(qrPayload)
            } catch (e: IllegalArgumentException) {
                throw QuorumException(QuorumError.INVALID_SHARE_DATA)
            }
            return Share(data)
        }
    }

    /** 16-byte identifier shared by every share produced in one split. */
    val setID: ByteArray

    /** Number of shares required to reconstruct (K). */
    val threshold: Int

    /** Total number of shares produced (N). */
    val total: Int

    /** This share's x-coordinate, 1...N. */
    val index: Int

    /** The full QPS1 blob (used for the QR form). */
    val rawData: ByteArray

    /** y-values, one per wrapped-plaintext byte. Internal to the module. */
    internal val payload: ByteArray

    /** Parse and verify a raw QPS1 blob. */
    constructor(rawData: ByteArray) {
        val bytes = rawData
        if (bytes.size < HEADER_FIXED_SIZE + CHECKSUM_SIZE) {
            throw QuorumException(QuorumError.INVALID_SHARE_DATA)
        }
        if (!bytes.copyOfRange(0, 4).contentEquals(MAGIC)) {
            throw QuorumException(QuorumError.INVALID_SHARE_DATA)
        }
        if ((bytes[4].toInt() and 0xFF) != VERSION) {
            throw QuorumException(QuorumError.INVALID_SHARE_DATA)
        }

        val setIDBytes = bytes.copyOfRange(5, 21)
        val k = bytes[21].toInt() and 0xFF
        val n = bytes[22].toInt() and 0xFF
        val idx = bytes[23].toInt() and 0xFF
        val payloadLen = readBigEndianUInt16(bytes, 24)

        val headerEnd = 26 + payloadLen
        if (headerEnd + CHECKSUM_SIZE != bytes.size) {
            throw QuorumException(QuorumError.INVALID_SHARE_DATA)
        }

        val head = bytes.copyOfRange(0, headerEnd)
        val providedChecksum = bytes.copyOfRange(headerEnd, bytes.size)
        val computed = SHA256Hash.digest(head).copyOfRange(0, 4)
        if (!constantTimeEqual(computed, providedChecksum)) {
            throw QuorumException(QuorumError.SHARE_CHECKSUM_FAILED)
        }

        this.setID = setIDBytes
        this.threshold = k
        this.total = n
        this.index = idx
        this.payload = bytes.copyOfRange(26, headerEnd)
        this.rawData = rawData.copyOf()
    }

    /**
     * Internal constructor used by Quorum.split. Builds the framed blob
     * and its checksum from already-validated components.
     */
    internal constructor(setID: ByteArray, threshold: Int, total: Int, index: Int, payload: ByteArray) {
        val head = MAGIC +
            byteArrayOf(VERSION.toByte()) +
            setID +
            byteArrayOf(threshold.toByte(), total.toByte(), index.toByte()) +
            bigEndianBytes16(payload.size) +
            payload

        val checksum = SHA256Hash.digest(head).copyOfRange(0, 4)

        this.setID = setID.copyOf()
        this.threshold = threshold
        this.total = total
        this.index = index
        this.payload = payload
        this.rawData = head + checksum
    }

    // --- Encodings --------------------------------------------------------

    /** Crockford base32, grouped — for printed cards and hand entry. */
    fun armored(): String = Base32.encode(rawData)

    /** Dense form for QR codes. */
    fun qrPayload(): String = Base64.getEncoder().encodeToString(rawData)

    // --- Equality (mirrors Swift's synthesized Equatable) -----------------

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Share) return false
        return rawData.contentEquals(other.rawData)
    }

    override fun hashCode(): Int = rawData.contentHashCode()
}
