// SPDX-License-Identifier: Apache-2.0
//
//  VectorTests.kt
//  QuorumPonyCore (Kotlin port)
//
//  Pins this implementation byte-for-byte against the canonical vectors in
//  src/test/resources/test_vectors.json — the same file the Swift core and
//  the Python reference (qpref.py) verify against. If these pass on every
//  platform, the implementations interoperate; if a port diverges, the
//  failing vector pinpoints where.
//

package app.quorumpony.core

import org.junit.Test

class VectorTests {

    private fun load(): CoreChecks.VectorFile {
        val stream = javaClass.classLoader!!.getResourceAsStream("test_vectors.json")
            ?: throw AssertionError("test_vectors.json not found on test classpath")
        return CoreChecks.parseVectors(stream.reader(Charsets.UTF_8).readText())
    }

    @Test fun sha256KnownAnswer() = CoreChecks.sha256KnownAnswer(load())
    @Test fun splitMatchesVectorsByteForByte() = CoreChecks.splitMatchesVectorsByteForByte(load())
    @Test fun combineFromVectorsRecoversSecret() = CoreChecks.combineFromVectorsRecoversSecret(load())
}
