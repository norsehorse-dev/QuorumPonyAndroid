// SPDX-License-Identifier: Apache-2.0
//
//  CoreChecks.kt
//  QuorumPonyCore (Kotlin port) — test logic
//
//  Plain assertion functions shared by the JUnit tests (and runnable from a
//  bare main() without any test framework, which is how the port was first
//  verified). Each function throws AssertionError on failure.
//

package app.quorumpony.core

object CoreChecks {

    private fun check(condition: Boolean, message: () -> String) {
        if (!condition) throw AssertionError(message())
    }

    private fun checkThrows(expected: QuorumError, message: String, block: () -> Unit) {
        try {
            block()
        } catch (e: QuorumException) {
            check(e.error == expected) { "$message: expected $expected, got ${e.error}" }
            return
        }
        throw AssertionError("$message: expected QuorumException($expected), nothing thrown")
    }

    // --- GF(256) ----------------------------------------------------------

    fun fieldInverse() {
        for (a in 1..255) {
            check(GF256.mul(a, GF256.inv(a)) == 1) { "inv failed for a=$a" }
        }
    }

    fun fieldMulIdentityAndZero() {
        for (a in 0..255) {
            check(GF256.mul(a, 1) == a) { "a*1 != a for a=$a" }
            check(GF256.mul(a, 0) == 0) { "a*0 != 0 for a=$a" }
        }
    }

    // --- Round trip -------------------------------------------------------

    fun roundTripAllSubsets() {
        val cases = listOf(
            Triple("hello world".toByteArray(), 2, 3),
            Triple(ByteArray(0), 2, 3),
            Triple("A".toByteArray(), 1, 1),
            Triple(ByteArray(32) { it.toByte() }, 3, 5),
            Triple(ByteArray(47) { 0x78 }, 4, 6),
            Triple(ByteArray(64) { 0x5A }, 5, 5),
        )
        for ((secret, k, n) in cases) {
            val shares = Quorum.split(secret, k, n)
            for (combo in combinations((0 until n).toList(), k)) {
                val subset = combo.map { shares[it] }
                check(Quorum.combine(subset).contentEquals(secret)) {
                    "round trip failed k=$k n=$n combo=$combo"
                }
            }
        }
    }

    fun reorderedSharesReconstruct() {
        val secret = "order independence".toByteArray()
        val shares = Quorum.split(secret, 3, 5)
        val picked = listOf(shares[4], shares[0], shares[2])
        check(Quorum.combine(picked).contentEquals(secret)) { "reordered combine failed" }
    }

    // --- Error paths ------------------------------------------------------

    fun invalidThreshold() {
        checkThrows(QuorumError.INVALID_THRESHOLD, "invalidThreshold") {
            Quorum.split(byteArrayOf(1), 4, 3)
        }
    }

    fun insufficientShares() {
        val shares = Quorum.split("x".toByteArray(), 3, 5)
        checkThrows(QuorumError.INSUFFICIENT_SHARES, "insufficientShares") {
            Quorum.combine(shares.subList(0, 2))
        }
    }

    fun corruptedShareFailsChecksum() {
        val shares = Quorum.split("damage me".toByteArray(), 2, 3)
        val bytes = shares[0].rawData.copyOf()
        bytes[30] = (bytes[30].toInt() xor 0xFF).toByte()
        checkThrows(QuorumError.SHARE_CHECKSUM_FAILED, "corruptedShare") {
            Share(bytes)
        }
    }

    fun mismatchedSet() {
        val a = Quorum.split("one".toByteArray(), 2, 3)
        val b = Quorum.split("two".toByteArray(), 2, 3)
        checkThrows(QuorumError.MISMATCHED_SET, "mismatchedSet") {
            Quorum.combine(listOf(a[0], b[1]))
        }
    }

    fun duplicateIndex() {
        val shares = Quorum.split("dup".toByteArray(), 2, 3)
        checkThrows(QuorumError.DUPLICATE_SHARE_INDEX, "duplicateIndex") {
            Quorum.combine(listOf(shares[0], shares[0]))
        }
    }

    fun garbageShareData() {
        checkThrows(QuorumError.INVALID_SHARE_DATA, "garbageShareData") {
            Share(byteArrayOf(0, 1, 2, 3))
        }
    }

    // --- Encodings --------------------------------------------------------

    fun armoredRoundTrip() {
        val shares = Quorum.split(ByteArray(40) { it.toByte() }, 3, 5)
        for (s in shares) {
            val restored = Share.parseArmored(s.armored())
            check(restored.rawData.contentEquals(s.rawData)) { "armored round trip failed" }
        }
    }

    fun armoredIsCaseInsensitiveAndAmbiguityTolerant() {
        val shares = Quorum.split("typeable".toByteArray(), 2, 3)
        val armored = shares[0].armored()
        val restored = Share.parseArmored(armored.lowercase())
        check(restored.rawData.contentEquals(shares[0].rawData)) { "lowercase armored failed" }
    }

    /**
     * A code copied out of a PDF viewer (or pasted from mail) carries line
     * breaks and other filler the card never printed. None of it is data.
     */
    fun armoredIgnoresCopyPasteFiller() {
        val shares = Quorum.split(ByteArray(120) { it.toByte() }, 5, 8)
        val armored = shares[0].armored()
        val wrapped = armored.chunked(48)
        val variants = listOf(
            wrapped.joinToString("\n"),
            wrapped.joinToString("\r\n"),
            wrapped.joinToString("\r"),
            wrapped.joinToString("\t"),
            wrapped.joinToString("\u00A0"),
            wrapped.joinToString("\u2028"),
            "\uFEFF" + wrapped.joinToString("\u200B\r\n") + "\r\n",
            armored.replace("-", "\u2010"),
            armored.replace("-", "\u2011"),
            armored.replace("-", "\u00AD"),
            armored.replace("-", " "),
            armored.replace("-", ""),
        )
        for ((i, v) in variants.withIndex()) {
            val restored = Share.parseArmored(v)
            check(restored.rawData.contentEquals(shares[0].rawData)) { "filler variant $i failed" }
        }
        // Real garbage is still rejected.
        val bad = runCatching { Share.parseArmored(armored.replaceFirst("-", "!")) }
        check(bad.isFailure) { "invalid character accepted" }
    }

    fun qrRoundTrip() {
        val shares = Quorum.split(ByteArray(20) { it.toByte() }, 2, 4)
        for (s in shares) {
            val restored = Share.parseQrPayload(s.qrPayload())
            check(restored.rawData.contentEquals(s.rawData)) { "qr round trip failed" }
        }
    }

    fun endToEndViaArmored() {
        val secret = "recover me from cards".toByteArray()
        val shares = Quorum.split(secret, 3, 5)
        val cards = shares.map { it.armored() }
        val chosen = listOf(cards[1], cards[3], cards[4])
        val parsed = chosen.map { Share.parseArmored(it) }
        check(Quorum.combine(parsed).contentEquals(secret)) { "end to end via armored failed" }
    }

    // --- Vectors ----------------------------------------------------------

    data class VectorFile(
        val sha256KatInput: String,
        val sha256KatDigest: String,
        val vectors: List<Vector>,
    )

    data class Vector(
        val name: String,
        val secretHex: String,
        val threshold: Int,
        val total: Int,
        val seedHex: String,
        val setIDHex: String,
        val wrappedHex: String,
        val shares: List<ShareVec>,
    )

    data class ShareVec(val index: Int, val rawHex: String, val base64: String, val armored: String)

    fun parseVectors(json: String): VectorFile {
        val root = MiniJson.parse(json) as Map<*, *>
        val kat = root["sha256_kat"] as Map<*, *>
        val vectors = (root["vectors"] as List<*>).map { v ->
            v as Map<*, *>
            val input = v["input"] as Map<*, *>
            Vector(
                name = v["name"] as String,
                secretHex = input["secretHex"] as String,
                threshold = (input["threshold"] as Number).toInt(),
                total = (input["total"] as Number).toInt(),
                seedHex = input["seedHex"] as String,
                setIDHex = v["setIDHex"] as String,
                wrappedHex = v["wrappedHex"] as String,
                shares = (v["shares"] as List<*>).map { s ->
                    s as Map<*, *>
                    ShareVec(
                        index = (s["index"] as Number).toInt(),
                        rawHex = s["rawHex"] as String,
                        base64 = s["base64"] as String,
                        armored = s["armored"] as String,
                    )
                },
            )
        }
        return VectorFile(kat["input"] as String, kat["digest"] as String, vectors)
    }

    fun sha256KnownAnswer(v: VectorFile) {
        val digest = SHA256Hash.digest(v.sha256KatInput.toByteArray(Charsets.UTF_8))
        check(hex(digest) == v.sha256KatDigest) { "SHA-256 KAT failed" }
    }

    fun splitMatchesVectorsByteForByte(v: VectorFile) {
        for (vec in v.vectors) {
            val rng = SeededRandomSource(fromHex(vec.seedHex))
            val secret = fromHex(vec.secretHex)
            val shares = Quorum.split(secret, vec.threshold, vec.total, rng)
            check(shares.size == vec.shares.size) { "${vec.name}: share count" }
            for ((i, expected) in vec.shares.withIndex()) {
                val got = shares[i]
                check(got.index == expected.index) { "${vec.name} share $i index" }
                check(hex(got.rawData) == expected.rawHex) { "${vec.name} share $i raw" }
                check(got.qrPayload() == expected.base64) { "${vec.name} share $i base64" }
                check(got.armored() == expected.armored) { "${vec.name} share $i armored" }
            }
        }
    }

    fun combineFromVectorsRecoversSecret(v: VectorFile) {
        for (vec in v.vectors) {
            val secret = fromHex(vec.secretHex)
            val parsed = vec.shares.map { Share(fromHex(it.rawHex)) }
            val firstK = parsed.subList(0, vec.threshold)
            check(Quorum.combine(firstK).contentEquals(secret)) { "${vec.name} firstK" }
            if (vec.total > vec.threshold) {
                val lastK = parsed.subList(parsed.size - vec.threshold, parsed.size)
                check(Quorum.combine(lastK).contentEquals(secret)) { "${vec.name} lastK" }
            }
        }
    }

    // --- Helpers ----------------------------------------------------------

    fun hex(data: ByteArray): String =
        data.joinToString("") { "%02x".format(it.toInt() and 0xFF) }

    fun fromHex(hex: String): ByteArray {
        require(hex.length % 2 == 0) { "odd hex length" }
        return ByteArray(hex.length / 2) {
            hex.substring(it * 2, it * 2 + 2).toInt(16).toByte()
        }
    }

    private fun combinations(items: List<Int>, choose: Int): List<List<Int>> {
        if (choose == 0) return listOf(emptyList())
        if (items.size < choose) return emptyList()
        val first = items.first()
        val rest = items.drop(1)
        val withFirst = combinations(rest, choose - 1).map { listOf(first) + it }
        val withoutFirst = combinations(rest, choose)
        return withFirst + withoutFirst
    }
}
