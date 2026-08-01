// SPDX-License-Identifier: Apache-2.0
//
//  GF256.kt
//  QuorumPonyCore (Kotlin port)
//
//  Arithmetic in GF(2^8) using the AES reduction polynomial 0x11B
//  (x^8 + x^4 + x^3 + x + 1).
//
//  Multiplication is constant-time in structure: no data-dependent branches
//  and no table lookups, mirroring the Swift implementation byte for byte.
//  (JIT compilers make absolute timing guarantees impossible on the JVM, but
//  the algorithm is branch-free by construction, and a split happens exactly
//  once, so the speed cost of avoiding log/exp tables is irrelevant.)
//

package app.quorumpony.core

internal object GF256 {

    /** Constant-time multiply in GF(2^8). Operands and result are 0..255. */
    fun mul(a: Int, b: Int): Int {
        var x = a and 0xFF
        var y = b and 0xFF
        var p = 0
        repeat(8) {
            // addMask = 0xFF if low bit of y is set, else 0x00
            val addMask = -(y and 1) and 0xFF
            p = p xor (x and addMask)
            // hiMask = 0xFF if high bit of x is set, else 0x00
            val hiMask = -((x shr 7) and 1) and 0xFF
            x = (x shl 1) and 0xFF
            x = x xor (0x1B and hiMask)
            y = y shr 1
        }
        return p and 0xFF
    }

    /**
     * Constant-time exponentiation by a fixed exponent (square-and-multiply).
     * The multiply runs every iteration and the result is selected with a
     * mask, so the operation count does not depend on `a`.
     */
    fun pow(a: Int, exponent: Int): Int {
        var result = 1
        var base = a and 0xFF
        var e = exponent and 0xFF
        repeat(8) {
            val selMask = -(e and 1) and 0xFF
            val multiplied = mul(result, base)
            result = (multiplied and selMask) or (result and selMask.inv() and 0xFF)
            base = mul(base, base)
            e = e shr 1
        }
        return result and 0xFF
    }

    /**
     * Multiplicative inverse in GF(2^8): a^254 = a^(-1), since the
     * multiplicative group has order 255 (a^255 = 1 for a != 0).
     * inv(0) is not defined; callers guarantee a nonzero argument by
     * requiring distinct, nonzero share indices.
     */
    fun inv(a: Int): Int = pow(a, 254)
}
