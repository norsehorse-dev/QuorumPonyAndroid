// SPDX-License-Identifier: Apache-2.0
//
//  Sharing.kt — export helpers: stage bytes as a cache file and hand them to
//  the system share sheet via FileProvider (the Android analogue of the iOS
//  UIActivityViewController wrapper).
//
package app.quorumpony.model

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

object Sharing {

    private const val AUTHORITY = "app.quorumpony.fileprovider"

    /** Writes data to a uniquely named cache file and returns it. */
    fun writeTempFile(context: Context, data: ByteArray, name: String, ext: String): File {
        val safe = name.replace("/", "-").replace(" ", "_")
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "$safe.$ext")
        file.writeBytes(data)
        return file
    }

    /** System share sheet for a staged file. */
    fun shareFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, AUTHORITY, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, null))
    }

    /** System share sheet for plain text (armored share codes). */
    fun shareText(context: Context, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, null))
    }
}
