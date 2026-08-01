// SPDX-License-Identifier: Apache-2.0
//
//  OnboardingScreen.kt — five-page intro ported from the iOS OnboardingView:
//  Welcome, Language, the interactive lose-a-card Concept demo, a hands-on
//  Generate page (real split, real cards, real PDF), and Finish.
//
package app.quorumpony.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import app.quorumpony.R
import app.quorumpony.core.Quorum
import app.quorumpony.core.Share
import app.quorumpony.model.CardPdf
import app.quorumpony.model.QuorumSessionViewModel
import app.quorumpony.model.ShareArtifacts
import app.quorumpony.model.Sharing
import app.quorumpony.ui.split.QTextField
import kotlinx.coroutines.launch

private data class OBLanguage(val tag: String, val name: String)

private val obLanguages = listOf(
    OBLanguage("en", "English"),
    OBLanguage("es", "Español"),
    OBLanguage("de", "Deutsch"),
    OBLanguage("fr", "Français"),
    OBLanguage("ja", "日本語"),
    OBLanguage("pt-BR", "Português (Brasil)"),
)

@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { 5 })
    val scope = rememberCoroutineScope()

    // Generate-page state (mirrors the iOS OBGeneratePage).
    var secret by remember { mutableStateOf("") }
    var shares by remember { mutableStateOf<List<Share>>(emptyList()) }
    var genError by remember { mutableStateOf<String?>(null) }

    val tooLargeMsg = stringResource(R.string.ob_gen_too_large)
    val couldntMsg = stringResource(R.string.ob_gen_couldnt)

    fun generate() {
        genError = null
        val text = secret.ifEmpty { "correct horse battery staple" }
        val data = text.toByteArray(Charsets.UTF_8)
        if (data.size > QuorumSessionViewModel.MAX_SECRET_BYTES) {
            genError = tooLargeMsg
            return
        }
        try {
            shares = Quorum.split(data, 3, 5)
        } catch (e: Exception) {
            genError = couldntMsg
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Palette.Ink),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
            userScrollEnabled = true,
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
            ) {
                when (page) {
                    0 -> WelcomePage()
                    1 -> LanguagePage()
                    2 -> ConceptPage()
                    3 -> GeneratePage(
                        secret = secret,
                        onSecretChange = { secret = it },
                        shares = shares,
                        genError = genError,
                        onGenerate = { generate() },
                        onStartOver = { shares = emptyList(); genError = null },
                    )
                    4 -> FinishPage()
                }
            }
        }

        // Controls (page dots + primary button), mirroring iOS.
        Column(modifier = Modifier.padding(24.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                repeat(5) { i ->
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(
                                if (i == pagerState.currentPage) Palette.Brass else Palette.Line,
                                CircleShape,
                            ),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            when {
                pagerState.currentPage == 3 && shares.isEmpty() -> {
                    PrimaryButton(title = stringResource(R.string.ob_gen_create)) { generate() }
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = { scope.launch { pagerState.animateScrollToPage(4) } },
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text(stringResource(R.string.skip), color = Palette.TextMuted)
                    }
                }

                pagerState.currentPage < 4 -> {
                    PrimaryButton(
                        title = stringResource(
                            if (pagerState.currentPage == 0) R.string.ob_get_started else R.string.continue_,
                        ),
                    ) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    }
                }

                else -> {
                    PrimaryButton(title = stringResource(R.string.ob_start_using)) { onFinished() }
                }
            }
        }
    }
}

@Composable
private fun WelcomePage() {
    Spacer(Modifier.height(60.dp))
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        QuorumPips(filled = 3, total = 5, size = 22)
    }
    Spacer(Modifier.height(32.dp))
    Text(
        stringResource(R.string.app_name),
        style = QFont.display(36, FontWeight.Bold),
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(12.dp))
    Text(
        stringResource(R.string.ob_welcome_tagline),
        style = QFont.ui(16),
        color = Palette.TextMuted,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun LanguagePage() {
    val currentTag = AppCompatDelegate.getApplicationLocales().toLanguageTags().ifEmpty { "en" }
    Text(stringResource(R.string.ob_lang_title), style = QFont.display(26))
    Spacer(Modifier.height(20.dp))
    Panel {
        obLanguages.forEachIndexed { idx, lang ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        AppCompatDelegate.setApplicationLocales(
                            LocaleListCompat.forLanguageTags(lang.tag),
                        )
                    }
                    .padding(vertical = 12.dp),
            ) {
                Text(lang.name, style = QFont.ui(16), color = Palette.TextPrimary, modifier = Modifier.weight(1f))
                if (currentTag.startsWith(lang.tag) ||
                    (lang.tag == "pt-BR" && currentTag.startsWith("pt"))
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Palette.Brass)
                }
            }
            if (idx < obLanguages.lastIndex) HorizontalDivider(color = Palette.Line)
        }
    }
    Spacer(Modifier.height(14.dp))
    Text(stringResource(R.string.ob_lang_more), style = QFont.ui(13), color = Palette.TextMuted)
}

@Composable
private fun ConceptPage() {
    var total by remember { mutableIntStateOf(5) }
    var threshold by remember { mutableIntStateOf(3) }
    var lost by remember { mutableStateOf(setOf<Int>()) }

    val present = total - lost.size
    val safe = present >= threshold

    Text(stringResource(R.string.ob_concept_title), style = QFont.display(26))
    Spacer(Modifier.height(10.dp))
    Text(
        stringResource(R.string.ob_concept_intro, "$threshold", "$total"),
        style = QFont.ui(15),
        color = Palette.TextMuted,
    )
    Spacer(Modifier.height(20.dp))

    Panel {
        // Tappable cards: tap to lose/restore.
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) {
            repeat(total) { i ->
                val isLost = i in lost
                Box(
                    modifier = Modifier
                        .size(width = 34.dp, height = 46.dp)
                        .background(
                            if (isLost) Palette.Slate else Palette.Parchment,
                            RoundedCornerShape(6.dp),
                        )
                        .clickable {
                            lost = if (isLost) lost - i else lost + i
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "${i + 1}",
                        style = QFont.display(16, FontWeight.Bold),
                        color = if (isLost) Palette.TextMuted else Palette.ParchmentInk,
                    )
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            stringResource(if (safe) R.string.ob_concept_safe else R.string.ob_concept_lost),
            style = QFont.ui(17, FontWeight.SemiBold),
            color = if (safe) Palette.Verdigris else Palette.Danger,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            if (safe) {
                stringResource(
                    R.string.ob_concept_safe_detail,
                    "$present", "$threshold", "${present - threshold}",
                )
            } else {
                stringResource(R.string.ob_concept_lost_detail, "$present", "$threshold")
            },
            style = QFont.ui(13),
            color = Palette.TextMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
    Spacer(Modifier.height(16.dp))

    ObStepper(stringResource(R.string.ob_concept_total), total, 2..8) {
        total = it
        threshold = threshold.coerceAtMost(total)
        lost = emptySet()
    }
    Spacer(Modifier.height(10.dp))
    ObStepper(stringResource(R.string.ob_concept_needed), threshold, 2..total) {
        threshold = it
        lost = emptySet()
    }
}

@Composable
private fun ObStepper(title: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Panel {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(title, style = QFont.ui(15, FontWeight.Medium), color = Palette.TextPrimary, modifier = Modifier.weight(1f))
            IconButton(onClick = { if (value > range.first) onChange(value - 1) }) {
                Icon(Icons.Filled.Remove, contentDescription = null, tint = Palette.Brass)
            }
            Text("$value", style = QFont.mono(18, FontWeight.SemiBold), color = Palette.Brass)
            IconButton(onClick = { if (value < range.last) onChange(value + 1) }) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = Palette.Brass)
            }
        }
    }
}

@Composable
private fun GeneratePage(
    secret: String,
    onSecretChange: (String) -> Unit,
    shares: List<Share>,
    genError: String?,
    onGenerate: () -> Unit,
    onStartOver: () -> Unit,
) {
    val context = LocalContext.current

    Text(stringResource(R.string.ob_gen_title), style = QFont.display(26))
    Spacer(Modifier.height(10.dp))

    if (shares.isEmpty()) {
        Text(
            stringResource(R.string.ob_gen_intro, "5", "3"),
            style = QFont.ui(15),
            color = Palette.TextMuted,
        )
        Spacer(Modifier.height(20.dp))
        Panel {
            Text(
                stringResource(R.string.ob_gen_secret_optional),
                style = QFont.ui(13, FontWeight.Medium),
                color = Palette.TextMuted,
            )
            Spacer(Modifier.height(8.dp))
            QTextField(
                value = secret,
                onValueChange = onSecretChange,
                placeholder = "correct horse battery staple",
                singleLine = false,
                mono = true,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.ob_gen_sample_note), style = QFont.ui(12), color = Palette.TextMuted)
        if (genError != null) {
            Spacer(Modifier.height(10.dp))
            Text(genError, style = QFont.ui(14), color = Palette.Danger)
        }
    } else {
        Text(
            stringResource(R.string.ob_gen_cards_recover, "5", "3"),
            style = QFont.ui(15),
            color = Palette.TextMuted,
        )
        Spacer(Modifier.height(14.dp))
        QuorumPips(filled = 3, total = 5, size = 16)
        Spacer(Modifier.height(14.dp))

        val first = shares.firstOrNull()
        val qr = remember(first) { first?.let { ShareArtifacts.qrBitmap(it) } }
        if (qr != null) {
            Panel {
                androidx.compose.foundation.Image(
                    bitmap = qr.asImageBitmap(),
                    contentDescription = null,
                    filterQuality = androidx.compose.ui.graphics.FilterQuality.None,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .widthIn(max = 200.dp)
                        .fillMaxWidth()
                        .background(Color.White, RoundedCornerShape(8.dp))
                        .padding(8.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.ob_gen_card1_caption),
                    style = QFont.ui(12),
                    color = Palette.TextMuted,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
            Spacer(Modifier.height(14.dp))
        }

        GhostButton(
            title = stringResource(R.string.ob_gen_export_pdf),
            icon = Icons.Filled.Share,
        ) {
            val data = CardPdf.render(shares, "Sample")
            val file = Sharing.writeTempFile(context, data, "QuorumPony-Sample", "pdf")
            Sharing.shareFile(context, file, "application/pdf")
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onStartOver) {
            Text(stringResource(R.string.ob_gen_start_over), color = Palette.Brass)
        }
    }
}

@Composable
private fun FinishPage() {
    Spacer(Modifier.height(60.dp))
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        QuorumPips(filled = 5, total = 5, size = 20)
    }
    Spacer(Modifier.height(28.dp))
    Text(stringResource(R.string.ob_finish_title), style = QFont.display(28))
    Spacer(Modifier.height(12.dp))
    Text(stringResource(R.string.ob_finish_body), style = QFont.ui(15), color = Palette.TextMuted)
}
