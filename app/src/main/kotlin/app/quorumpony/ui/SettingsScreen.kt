// SPDX-License-Identifier: Apache-2.0
//
//  SettingsScreen.kt — language (live switch via per-app locales), the
//  biometric-lock toggle, the open-source core link, and an about section.
//
package app.quorumpony.ui

import android.content.Intent
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.core.os.LocaleListCompat
import app.quorumpony.Prefs
import app.quorumpony.R

private data class LanguageOption(val tag: String, val name: String)

private val languages = listOf(
    LanguageOption("en", "English"),
    LanguageOption("es", "Español"),
    LanguageOption("de", "Deutsch"),
    LanguageOption("fr", "Français"),
    LanguageOption("ja", "日本語"),
    LanguageOption("pt-BR", "Português (Brasil)"),
)

private const val CORE_GITHUB = "https://github.com/norsehorse-dev/QuorumPonyCore"

@Composable
fun SettingsScreen(
    requireBiometric: MutableState<Boolean>,
    onReplayIntro: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val currentTag = AppCompatDelegate.getApplicationLocales().toLanguageTags().ifEmpty { "en" }

    QScreen(title = stringResource(R.string.set_title), onBack = onBack) {

        SectionTitle(stringResource(R.string.set_language))
        Panel {
            languages.forEachIndexed { idx, lang ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            AppCompatDelegate.setApplicationLocales(
                                LocaleListCompat.forLanguageTags(lang.tag),
                            )
                        }
                        .padding(vertical = 13.dp),
                ) {
                    Text(
                        lang.name,
                        style = QFont.ui(16),
                        color = Palette.TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    if (currentTag.startsWith(lang.tag) ||
                        (lang.tag == "pt-BR" && currentTag.startsWith("pt"))
                    ) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = Palette.Brass,
                        )
                    }
                }
                if (idx < languages.lastIndex) HorizontalDivider(color = Palette.Line)
            }
        }
        Spacer(Modifier.height(22.dp))

        SectionTitle(stringResource(R.string.set_security))
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.set_require_bio),
                    style = QFont.ui(16),
                    color = Palette.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = requireBiometric.value,
                    onCheckedChange = {
                        requireBiometric.value = it
                        Prefs.setRequireBiometric(context, it)
                    },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = Palette.Brass,
                        checkedThumbColor = Palette.Ink,
                    ),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.set_require_bio_sub),
                style = QFont.ui(13),
                color = Palette.TextMuted,
            )
        }
        Spacer(Modifier.height(22.dp))

        SectionTitle(stringResource(R.string.set_opensource))
        Panel {
            LinkRow(
                icon = Icons.Filled.Code,
                title = stringResource(R.string.set_core_repo),
                subtitle = stringResource(R.string.set_core_repo_sub),
            ) {
                context.startActivity(Intent(Intent.ACTION_VIEW, CORE_GITHUB.toUri()))
            }
        }
        Spacer(Modifier.height(22.dp))

        SectionTitle(stringResource(R.string.set_about))
        Panel {
            LinkRow(
                icon = Icons.Filled.Replay,
                title = stringResource(R.string.set_replay_intro),
                subtitle = stringResource(R.string.set_replay_intro_sub),
            ) {
                onReplayIntro()
            }
            HorizontalDivider(color = Palette.Line)
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.set_privacy_note),
                style = QFont.ui(13),
                color = Palette.TextMuted,
            )
            Spacer(Modifier.height(12.dp))
            val (version, build) = try {
                val info = context.packageManager.getPackageInfo(context.packageName, 0)
                (info.versionName ?: "1.0") to
                    "${androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(info)}"
            } catch (e: Exception) {
                "1.0" to "1"
            }
            Text(
                stringResource(R.string.set_version, version, build),
                style = QFont.mono(12),
                color = Palette.TextMuted,
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        title.uppercase(),
        style = QFont.ui(12, FontWeight.SemiBold),
        color = Palette.Brass,
        modifier = Modifier.padding(bottom = 10.dp),
    )
}

@Composable
private fun LinkRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Palette.Brass)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = QFont.ui(16, FontWeight.Medium), color = Palette.TextPrimary)
            Text(subtitle, style = QFont.ui(13), color = Palette.TextMuted)
        }
    }
}
