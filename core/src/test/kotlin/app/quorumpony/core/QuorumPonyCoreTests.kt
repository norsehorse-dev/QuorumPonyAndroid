// SPDX-License-Identifier: Apache-2.0
//
//  QuorumPonyCoreTests.kt
//  QuorumPonyCore (Kotlin port)
//
//  Thin JUnit wrappers over CoreChecks — the same assertions the Swift
//  QuorumPonyCoreTests makes.
//

package app.quorumpony.core

import org.junit.Test

class QuorumPonyCoreTests {

    @Test fun fieldInverse() = CoreChecks.fieldInverse()
    @Test fun fieldMulIdentityAndZero() = CoreChecks.fieldMulIdentityAndZero()

    @Test fun roundTripAllSubsets() = CoreChecks.roundTripAllSubsets()
    @Test fun reorderedSharesReconstruct() = CoreChecks.reorderedSharesReconstruct()

    @Test fun invalidThreshold() = CoreChecks.invalidThreshold()
    @Test fun insufficientShares() = CoreChecks.insufficientShares()
    @Test fun corruptedShareFailsChecksum() = CoreChecks.corruptedShareFailsChecksum()
    @Test fun mismatchedSet() = CoreChecks.mismatchedSet()
    @Test fun duplicateIndex() = CoreChecks.duplicateIndex()
    @Test fun garbageShareData() = CoreChecks.garbageShareData()

    @Test fun armoredRoundTrip() = CoreChecks.armoredRoundTrip()
    @Test fun armoredIsCaseInsensitiveAndAmbiguityTolerant() =
        CoreChecks.armoredIsCaseInsensitiveAndAmbiguityTolerant()
    @Test fun armoredIgnoresCopyPasteFiller() =
        CoreChecks.armoredIgnoresCopyPasteFiller()
    @Test fun qrRoundTrip() = CoreChecks.qrRoundTrip()
    @Test fun endToEndViaArmored() = CoreChecks.endToEndViaArmored()
}
