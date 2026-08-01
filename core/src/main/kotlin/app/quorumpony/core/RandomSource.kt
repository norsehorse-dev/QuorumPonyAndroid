// SPDX-License-Identifier: Apache-2.0
//
//  RandomSource.kt
//  QuorumPonyCore (Kotlin port)
//
//  Randomness is injected so that production uses the platform CSPRNG while
//  tests can use a deterministic source to reproduce the committed test
//  vectors. Real splits MUST use SystemRandomSource.
//

package app.quorumpony.core

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * A source of bytes used during splitting (for the random polynomial
 * coefficients, the set identifier, and the envelope padding).
 */
interface RandomSource {
    /** Returns exactly [count] bytes. */
    fun nextBytes(count: Int): ByteArray
}

/** Production randomness backed by the platform CSPRNG. */
class SystemRandomSource : RandomSource {
    private val rng = SecureRandom()

    override fun nextBytes(count: Int): ByteArray {
        if (count == 0) return ByteArray(0)
        val bytes = ByteArray(count)
        rng.nextBytes(bytes)
        return bytes
    }
}

/**
 * Deterministic randomness for tests and cross-implementation vectors.
 *
 * Defines a continuous keystream as the concatenation of
 * SHA256(seed || counter_be64) for counter = 0, 1, 2, …, with bytes served
 * sequentially. Any implementation (Swift, Kotlin, the Python reference)
 * that follows this definition produces identical output, which is what
 * makes the vectors reproducible across platforms.
 *
 * This is NOT a CSPRNG and must never be used for real key splitting.
 */
class SeededRandomSource(private val seed: ByteArray) : RandomSource {
    private var counter: Long = 0
    private var buffer = ByteArray(0)

    override fun nextBytes(count: Int): ByteArray {
        while (buffer.size < count) {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(seed)
            digest.update(counterBigEndian(counter))
            buffer += digest.digest()
            counter++
        }
        val out = buffer.copyOfRange(0, count)
        buffer = buffer.copyOfRange(count, buffer.size)
        return out
    }

    private fun counterBigEndian(value: Long): ByteArray {
        val out = ByteArray(8)
        for (i in 0 until 8) {
            out[i] = ((value ushr ((7 - i) * 8)) and 0xFF).toByte()
        }
        return out
    }
}
