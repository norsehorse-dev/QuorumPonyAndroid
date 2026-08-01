// SPDX-License-Identifier: Apache-2.0
//
//  Theme.kt — Vault-card identity, ported from the iOS Theme.swift.
//  Dark slate base, brass accent, parchment card stock. Display type is a
//  serif; data is monospace. The signature element is QuorumPips — a row of
//  filled/hollow marks showing K-of-N.
//
package app.quorumpony.ui


import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Palette {
    val Ink = Color(0xFF14161D)
    val Slate = Color(0xFF1E222D)
    val SlateRaised = Color(0xFF262B38)
    val Line = Color(0xFF333A49)
    val Parchment = Color(0xFFECE6DA)
    val ParchmentInk = Color(0xFF2A2722)
    val Brass = Color(0xFFC8932B)
    val Verdigris = Color(0xFF4E8C7D)
    val Danger = Color(0xFFB5483D)
    val TextPrimary = Color(0xFFF2EFE9)
    val TextMuted = Color(0xFF9AA0AD)
}

object QFont {
    fun display(size: Int, weight: FontWeight = FontWeight.SemiBold) = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = weight,
        fontSize = size.sp,
        color = Palette.TextPrimary,
    )

    fun ui(size: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = weight,
        fontSize = size.sp,
    )

    fun mono(size: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = weight,
        fontSize = size.sp,
    )
}

private val DarkScheme = darkColorScheme(
    primary = Palette.Brass,
    onPrimary = Palette.Ink,
    secondary = Palette.Verdigris,
    background = Palette.Ink,
    onBackground = Palette.TextPrimary,
    surface = Palette.Slate,
    onSurface = Palette.TextPrimary,
    surfaceVariant = Palette.SlateRaised,
    onSurfaceVariant = Palette.TextMuted,
    outline = Palette.Line,
    error = Palette.Danger,
)

/** The app is dark-only, matching iOS (`.preferredColorScheme(.dark)`). */
@Composable
fun QuorumPonyTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkScheme, content = content)
}
