// SPDX-License-Identifier: Apache-2.0
//
//  Quorum.kt
//  QuorumPonyCore (Kotlin port)
//
//  Shamir's Secret Sharing over GF(2^8): split a secret into N shares such
//  that any K reconstruct it and any K-1 reveal nothing about it.
//
//  The secret is first wrapped in the QPW1 envelope (see Envelope.kt), then
//  each byte of the wrapped blob is shared independently with its own random
//  degree-(K-1) polynomial whose constant term is that byte.
//

package app.quorumpony.core

object Quorum {

    // --- Public API -------------------------------------------------------

    /**
     * Split [secret] into [total] shares, any [threshold] of which
     * reconstruct it. Uses the system CSPRNG.
     */
    @JvmStatic
    fun split(secret: ByteArray, threshold: Int, total: Int): List<Share> =
        split(secret, threshold, total, SystemRandomSource())

    /**
     * Reconstruct the secret from [shares]. Requires at least `threshold`
     * distinct shares from the same split.
     */
    @JvmStatic
    fun combine(shares: List<Share>): ByteArray {
        val first = shares.firstOrNull() ?: throw QuorumException(QuorumError.INSUFFICIENT_SHARES)

        val setID = first.setID
        for (s in shares) {
            if (!s.setID.contentEquals(setID)) throw QuorumException(QuorumError.MISMATCHED_SET)
        }

        val indices = shares.map { it.index }
        if (indices.toSet().size != indices.size) {
            throw QuorumException(QuorumError.DUPLICATE_SHARE_INDEX)
        }

        val k = first.threshold
        if (shares.size < k) throw QuorumException(QuorumError.INSUFFICIENT_SHARES)

        val use = shares.subList(0, k)
        val payloadLen = use[0].payload.size
        for (s in use) {
            if (s.payload.size != payloadLen) {
                throw QuorumException(QuorumError.RECONSTRUCTION_FAILED)
            }
        }

        val xs = IntArray(k) { use[it].index and 0xFF }
        val wrapped = ByteArray(payloadLen)

        for (j in 0 until payloadLen) {
            var acc = 0
            for (i in 0 until k) {
                val xi = xs[i]
                val yi = use[i].payload[j].toInt() and 0xFF
                // Lagrange basis L_i(0) = prod_{m != i} x_m / (x_i - x_m).
                // In GF(2^8): -x_m = x_m and x_i - x_m = x_i ^ x_m.
                var num = 1
                var den = 1
                for (m in 0 until k) {
                    if (m == i) continue
                    val xm = xs[m]
                    num = GF256.mul(num, xm)
                    den = GF256.mul(den, xi xor xm)
                }
                val li = GF256.mul(num, GF256.inv(den))
                acc = acc xor GF256.mul(yi, li)
            }
            wrapped[j] = acc.toByte()
        }

        return Envelope.unwrap(wrapped)
    }

    // --- Testing seam (deterministic randomness) --------------------------

    /**
     * Split using a caller-provided randomness source. Production code uses
     * the two-argument overload; this exists so tests and cross-implementation
     * vectors can inject a deterministic source.
     *
     * Randomness consumption order (must match every port):
     *   1. setID — 16 bytes
     *   2. envelope padding — drawn inside Envelope.wrap
     *   3. for each wrapped byte j: (K-1) coefficient bytes
     */
    internal fun split(secret: ByteArray, threshold: Int, total: Int, rng: RandomSource): List<Share> {
        if (threshold < 1 || total < 1 || threshold > total || total > 255) {
            throw QuorumException(QuorumError.INVALID_THRESHOLD)
        }

        val setID = rng.nextBytes(16)                        // 1
        val wrapped = Envelope.wrap(secret, rng)             // 2
        val length = wrapped.size

        val payloads = Array(total) { ByteArray(length) }

        for (j in 0 until length) {
            val coeffs = if (threshold > 1) rng.nextBytes(threshold - 1) else ByteArray(0)  // 3
            for (si in 0 until total) {
                val x = si + 1
                var y = wrapped[j].toInt() and 0xFF
                var xp = 1
                for (c in coeffs) {
                    xp = GF256.mul(xp, x)
                    y = y xor GF256.mul(c.toInt() and 0xFF, xp)
                }
                payloads[si][j] = y.toByte()
            }
        }

        return (0 until total).map { si ->
            Share(setID, threshold, total, si + 1, payloads[si])
        }
    }
}
