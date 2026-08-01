// SPDX-License-Identifier: Apache-2.0
package app.quorumpony.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** Standard screen chrome: ink background, centered serif title, back arrow. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QScreen(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        containerColor = Palette.Ink,
        topBar = {
            TopAppBar(
                title = {
                    Text(title, style = QFont.ui(17, FontWeight.SemiBold), color = Palette.TextPrimary)
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                tint = Palette.Brass,
                            )
                        }
                    }
                },
                actions = { actions() },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Palette.Ink,
                    titleContentColor = Palette.TextPrimary,
                ),
            )
        },
    ) { padding ->
        val base = Modifier
            .fillMaxSize()
            .background(Palette.Ink)
            .padding(padding)
        Column(
            modifier = if (scrollable) {
                base.verticalScroll(rememberScrollState()).padding(20.dp)
            } else {
                base.padding(20.dp)
            },
            content = content,
        )
    }
}
