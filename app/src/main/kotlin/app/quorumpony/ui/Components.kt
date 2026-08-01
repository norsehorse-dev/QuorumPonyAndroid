// SPDX-License-Identifier: Apache-2.0
//
//  Components.kt — shared building blocks ported from the iOS Theme.swift:
//  QuorumPips, Panel, PrimaryButton, GhostButton, and the brass nav row.
//
package app.quorumpony.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** The signature: K-of-N as a row of marks, `filled` of them solid. */
@Composable
fun QuorumPips(
    filled: Int,
    total: Int,
    accent: Color = Palette.Brass,
    size: Int = 12,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy((size * 0.55).dp),
    ) {
        repeat(maxOf(total, 0)) { i ->
            val isFilled = i < filled
            val alpha by animateFloatAsState(if (isFilled) 1f else 0.5f, label = "pip")
            Box(
                modifier = Modifier
                    .size(size.dp)
                    .background(if (isFilled) accent else Color.Transparent, CircleShape)
                    .border(1.5.dp, accent.copy(alpha = alpha), CircleShape),
            )
        }
    }
}

/** A raised panel used for grouped content on the dark base. */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Palette.SlateRaised, RoundedCornerShape(14.dp))
            .border(1.dp, Palette.Line, RoundedCornerShape(14.dp))
            .padding(18.dp),
        content = content,
    )
}

/** Primary brass action button. */
@Composable
fun PrimaryButton(
    title: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg = if (enabled) Palette.Brass else Palette.Brass.copy(alpha = 0.35f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(bg, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 15.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(title, style = QFont.ui(17, FontWeight.SemiBold), color = Palette.Ink)
    }
}

/** Quiet secondary button. */
@Composable
fun GhostButton(
    title: String,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Palette.SlateRaised, RoundedCornerShape(12.dp))
            .border(1.dp, Palette.Line, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = Palette.TextPrimary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(title, style = QFont.ui(16, FontWeight.Medium), color = Palette.TextPrimary)
    }
}

/** Brass navigation row used on Home (icon + label + chevron). */
@Composable
fun BrassNavRow(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Palette.Brass, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Palette.Ink, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(title, style = QFont.ui(16, FontWeight.SemiBold), color = Palette.Ink)
        Spacer(Modifier.weight(1f))
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = Palette.Ink,
        )
    }
}
