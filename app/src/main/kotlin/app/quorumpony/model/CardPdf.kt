// SPDX-License-Identifier: Apache-2.0
//
//  CardPdf.kt — the offline-distribution artifact: a printable PDF, one card
//  per share. Ported from the iOS CardPDF (same US Letter geometry, same
//  content). Uses android.graphics.pdf.PdfDocument — a pure platform API,
//  Skia-backed with real embedded fonts, zero APK or licence cost.
//
//  Each card carries the share's QR (when it fits), its full armored text for
//  hand entry, the K-of-N it belongs to, and a plain note that one card alone
//  reveals nothing. The armored code can be long for large keys (e.g. RSA), so
//  it flows across as many continuation pages as it needs. It is never
//  truncated — a clipped recovery code on paper would be silent data loss.
//
package app.quorumpony.model

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import app.quorumpony.core.Share
import java.io.ByteArrayOutputStream

object CardPdf {

    // US Letter in PostScript points (PdfDocument uses 1/72" units).
    private const val PAGE_W = 612
    private const val PAGE_H = 792
    private const val MARGIN = 54f

    fun render(shares: List<Share>, secretLabel: String): ByteArray {
        val doc = PdfDocument()
        var pageNumber = 0
        for (share in shares) {
            pageNumber = drawShare(doc, share, secretLabel, pageNumber)
        }
        val out = ByteArrayOutputStream()
        doc.writeTo(out)
        doc.close()
        return out.toByteArray()
    }

    private fun paint(size: Float, gray: Float, bold: Boolean = false, mono: Boolean = false): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            val level = (gray * 255).toInt()
            color = Color.rgb(level, level, level)
            typeface = when {
                mono -> Typeface.MONOSPACE
                bold -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                else -> Typeface.SANS_SERIF
            }
        }

    private fun lineHeight(p: Paint): Float = p.fontMetrics.let { it.descent - it.ascent }

    private fun drawTextLine(canvas: Canvas, text: String, x: Float, top: Float, p: Paint): Float {
        canvas.drawText(text, x, top - p.fontMetrics.ascent, p)
        return top + lineHeight(p)
    }

    /** Word-wraps short text; returns the y after the last line. */
    private fun drawWrapping(canvas: Canvas, text: String, x: Float, top: Float, width: Float, p: Paint): Float {
        var y = top
        var line = StringBuilder()
        for (word in text.split(" ")) {
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (p.measureText(candidate) <= width) {
                line = StringBuilder(candidate)
            } else {
                y = drawTextLine(canvas, line.toString(), x, y, p)
                line = StringBuilder(word)
            }
        }
        if (line.isNotEmpty()) y = drawTextLine(canvas, line.toString(), x, y, p)
        return y
    }

    private fun drawRule(canvas: Canvas, y: Float, left: Float, width: Float) {
        val p = Paint().apply {
            color = Color.rgb(204, 204, 204)
            strokeWidth = 1f
        }
        canvas.drawLine(left, y, left + width, y, p)
    }

    /** Draws one share; returns the page count so far. */
    private fun drawShare(doc: PdfDocument, share: Share, secretLabel: String, pagesSoFar: Int): Int {
        var pages = pagesSoFar
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, ++pages).create())
        var canvas = page.canvas

        val left = MARGIN
        val width = PAGE_W - MARGIN * 2
        var y = MARGIN

        val label = secretLabel.ifEmpty { "Secret backup" }

        y = drawTextLine(canvas, "QuorumPony backup share", left, y, paint(22f, 0.10f, bold = true))
        y += 6f
        y = drawTextLine(canvas, label, left, y, paint(13f, 0.35f))
        y += 18f
        drawRule(canvas, y, left, width)
        y += 18f

        val needLine =
            "Share ${share.index} of ${share.total}   —   any ${share.threshold} of ${share.total} recover the secret"
        y = drawTextLine(canvas, needLine, left, y, paint(15f, 0.10f, bold = true))
        y += 4f
        y = drawTextLine(
            canvas,
            "Backup ID  ${ShareArtifacts.setIDFingerprint(share.setID)}",
            left, y, paint(12f, 0.40f, mono = true),
        )
        y += 10f

        // Safety note lives in the header so it's always on page 1, out of the
        // way of the flowing code below.
        val note = "Keep this card safe. On its own it reveals nothing — recovering the secret needs " +
            "${share.threshold} different cards."
        y = drawWrapping(canvas, note, left, y, width, paint(11f, 0.45f))
        y += 16f

        val qr = ShareArtifacts.qrBitmap(share, scale = 12)
        if (qr != null) {
            val side = 200f
            val qrPaint = Paint().apply { isFilterBitmap = false }  // nearest-neighbour: never smooth a QR
            canvas.drawBitmap(qr, null, android.graphics.RectF(left, y, left + side, y + side), qrPaint)
            y += side + 10f
            y = drawTextLine(
                canvas, "Scan to add this share when recovering.",
                left, y, paint(11f, 0.45f),
            )
            y += 8f
        } else {
            y = drawTextLine(
                canvas, "This share is too large for a QR code — use the code below.",
                left, y, paint(11f, 0.45f),
            )
            y += 8f
        }

        y = drawTextLine(
            canvas, "Share code (type this exactly if you can't scan):",
            left, y, paint(12f, 0.25f),
        )
        y += 6f

        // Flow the armored code across as many pages as needed (char wrap).
        val mono = paint(11f, 0.12f, mono = true)
        val code = share.armored()
        val lineH = lineHeight(mono) + 2f
        var pos = 0
        while (pos < code.length) {
            if (y + lineH > PAGE_H - MARGIN) {
                doc.finishPage(page)
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, ++pages).create())
                canvas = page.canvas
                y = MARGIN
                y = drawTextLine(canvas, label, left, y, paint(14f, 0.10f, bold = true))
                y = drawTextLine(
                    canvas, "Card ${share.index} of ${share.total} (continued)",
                    left, y, paint(11f, 0.40f),
                )
                y += 6f
                drawRule(canvas, y, left, width)
                y += 12f
            }
            val fit = mono.breakText(code, pos, code.length, true, width, null)
            if (fit == 0) break  // safety: avoid an infinite loop
            canvas.drawText(code, pos, pos + fit, left, y - mono.fontMetrics.ascent, mono)
            y += lineH
            pos += fit
        }

        doc.finishPage(page)
        return pages
    }
}
