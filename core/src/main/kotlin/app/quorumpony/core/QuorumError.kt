// SPDX-License-Identifier: Apache-2.0
//
//  QuorumError.kt
//  QuorumPonyCore (Kotlin port)
//
//  Errors map one-to-one onto user-facing copy. The two-layer integrity
//  design is what lets the app distinguish "this one share is damaged"
//  (SHARE_CHECKSUM_FAILED, Concern A — detectable the instant a share is
//  scanned) from "the assembled set does not reconstruct a valid secret"
//  (RECONSTRUCTION_FAILED, Concern B — only knowable after combining K).
//

package app.quorumpony.core

enum class QuorumError {
    /** threshold (K) exceeds total (N), or values are out of the 1..255 range. */
    INVALID_THRESHOLD,

    /** Bytes are not a well-formed QuorumPony share (bad magic, version, or length). */
    INVALID_SHARE_DATA,

    /** A single share's checksum failed: it is corrupted or mistyped. (Concern A) */
    SHARE_CHECKSUM_FAILED,

    /** Shares come from different backups (their set identifiers differ). */
    MISMATCHED_SET,

    /** Fewer than K distinct shares were supplied. */
    INSUFFICIENT_SHARES,

    /** The same share index was supplied more than once. */
    DUPLICATE_SHARE_INDEX,

    /**
     * K shares were combined but the recovered secret failed its envelope
     * hash: the set does not form a valid backup. (Concern B)
     */
    RECONSTRUCTION_FAILED;

    /** Suggested user-facing message. The app localizes these. */
    val message: String
        get() = when (this) {
            INVALID_THRESHOLD -> "Threshold can't exceed the number of shares."
            INVALID_SHARE_DATA -> "This doesn't look like a QuorumPony share."
            SHARE_CHECKSUM_FAILED -> "This share looks damaged — re-scan or re-type it."
            MISMATCHED_SET -> "These shares are from different backups."
            INSUFFICIENT_SHARES -> "You need more shares to recover this secret."
            DUPLICATE_SHARE_INDEX -> "You added the same share twice."
            RECONSTRUCTION_FAILED -> "These shares don't form a valid backup."
        }
}

/** Thrown by the core; carries the typed error for exact matching in the app. */
class QuorumException(val error: QuorumError) : Exception(error.message)
