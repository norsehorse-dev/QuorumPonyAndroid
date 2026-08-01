// SPDX-License-Identifier: Apache-2.0
//
//  ShareArtifacts.kt — turns a Share into a QR bitmap, ported from the iOS
//  ShareArtifacts. Uses Nayuki's QR generator (MIT): explicit error-correction
//  control, all 40 versions, zero dependencies — the same generator family the
//  iOS 2.0 plan standardizes on.
//
//  A share's dense base64 form is small for short secrets (age keys, Ed25519
//  keys, seed phrases) and fits a single QR. Larger secrets push toward the
//  QR's physical ceiling: a version-40 code holds roughly 2331 bytes at medium
//  error correction and 2953 at low. We pick the densest level that still
//  fits, and only fall back to the printable card / text when the secret can't
//  fit any single QR at all.
//
package app.quorumpony.model

import android.graphics.Bitmap
import android.graphics.Color
import app.quorumpony.core.Share
import io.nayuki.qrcodegen.QrCode

object ShareArtifacts {

    /** Approx byte-mode capacities for a version-40 QR. */
    const val QR_CAPACITY_MEDIUM = 2331   // correction level M
    const val QR_CAPACITY_LOW = 2953      // correction level L

    fun qrFits(share: Share): Boolean =
        share.qrPayload().toByteArray(Charsets.UTF_8).size <= QR_CAPACITY_LOW

    /**
     * QR for a share, choosing the highest error correction that still fits.
     * Returns null only if the payload exceeds even low-correction capacity.
     */
    fun qrBitmap(share: Share, scale: Int = 10): Bitmap? {
        val payload = share.qrPayload()
        val count = payload.toByteArray(Charsets.UTF_8).size
        val ecl = when {
            count <= QR_CAPACITY_MEDIUM -> QrCode.Ecc.MEDIUM
            count <= QR_CAPACITY_LOW -> QrCode.Ecc.LOW
            else -> return null
        }
        return qrBitmap(payload, ecl, scale)
    }

    fun qrBitmap(text: String, ecl: QrCode.Ecc = QrCode.Ecc.MEDIUM, scale: Int = 10): Bitmap? {
        val qr = try {
            QrCode.encodeText(text, ecl)
        } catch (e: Exception) {
            return null
        }
        val size = qr.size * scale
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val module = qr.getModule(x / scale, y / scale)
                bitmap.setPixel(x, y, if (module) Color.BLACK else Color.WHITE)
            }
        }
        return bitmap
    }

    /** Short, human-readable fingerprint of a split's setID for labelling. */
    fun setIDFingerprint(setID: ByteArray): String {
        val hex = setID.take(4).joinToString("") { "%02X".format(it.toInt() and 0xFF) }
        return "${hex.substring(0, 4)}-${hex.substring(4)}"
    }
}
