package dev.kevin.kevputt.ui.title

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevputt.presentation.title.TitleEvent
import dev.kevin.kevputt.presentation.title.TitleUiState
import dev.kevin.kevputt.presentation.title.TitleViewModel
import dev.kevin.kevputt.resources.Res
import dev.kevin.kevputt.resources.title_carnet
import dev.kevin.kevputt.resources.title_grand
import dev.kevin.kevputt.resources.title_islands
import dev.kevin.kevputt.resources.title_logo
import dev.kevin.kevputt.resources.title_players
import dev.kevin.kevputt.resources.title_resume
import dev.kevin.kevputt.resources.title_rounds
import dev.kevin.kevputt.resources.title_settings
import dev.kevin.kevputt.resources.title_stars
import dev.kevin.kevputt.resources.title_tagline
import dev.kevin.kevputt.ui.components.ButtonStyle
import dev.kevin.kevputt.ui.components.Icon
import dev.kevin.kevputt.ui.components.KevIcon
import dev.kevin.kevputt.ui.components.PaperButton
import dev.kevin.kevputt.ui.components.Pill
import dev.kevin.kevputt.ui.components.ReplaceRoundDialog
import dev.kevin.kevputt.ui.components.skyBackground
import dev.kevin.kevputt.ui.render.Thumbs
import dev.kevin.kevputt.ui.theme.Dimens
import dev.kevin.kevputt.ui.theme.KevColors
import dev.kevin.kevputt.ui.theme.KevPuttTheme
import dev.kevin.kevputt.ui.theme.KevTheme
import dev.kevin.kevputt.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun TitleScreen(viewModel: TitleViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TitleScreenContent(state, viewModel::onEvent)
}

/** Écran titre : îles suspendues qui flottent, logo, menu, et le compte d'étoiles en pied. */
@Composable
fun TitleScreenContent(
    state: TitleUiState,
    onEvent: (TitleEvent) -> Unit,
    animate: Boolean = true,
) {
    val clock = rememberInfiniteTransition(label = "titre")
    val t by clock.animateFloat(0f, LOOP_S, infiniteRepeatable(tween((LOOP_S * MS).toInt(), easing = LinearEasing)), label = "temps")
    val float by clock.animateFloat(0f, -FLOAT_DP, infiniteRepeatable(tween(FLOAT_MS), RepeatMode.Reverse), label = "logo")
    Box(Modifier.fillMaxSize().skyBackground().testTag("ecran-titre")) {
        Canvas(Modifier.fillMaxSize().clearAndSetSemantics {}) { Thumbs.drawTitle(this, if (animate) t.toDouble() else 0.0) }
        // Le menu reste en bas, le logo en haut ; sur un petit écran (ou en paysage), tout défile.
        BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
            val logoSize = (maxWidth.value * LOGO_VW).coerceIn(LOGO_MIN, LOGO_MAX)
            val minHeight = maxHeight
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = minHeight)
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.xl, vertical = Spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Logo(
                    logoSize,
                    Modifier.padding(top = Spacing.xl, bottom = Spacing.xxxl).graphicsLayer {
                        translationY =
                            if (animate) float * density else 0f
                    },
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Menu(state, onEvent)
                    Footnote(state, Modifier.padding(top = Spacing.m))
                }
            }
        }
        if (state.isReplaceConfirmVisible) {
            ReplaceRoundDialog(
                onConfirm = { onEvent(TitleEvent.ReplaceConfirmed) },
                onDismiss = { onEvent(TitleEvent.ReplaceDismissed) },
            )
        }
    }
}

/** Le logo du web : lettres crème sur deux tranches de terre cuite et une ombre portée. */
@Composable
private fun Logo(
    sizeSp: Float,
    modifier: Modifier = Modifier,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        val logo = stringResource(Res.string.title_logo)
        val base = KevTheme.type.logo.copy(fontSize = sizeSp.sp, lineHeight = (sizeSp * LOGO_LINE).sp)
        Box(Modifier.semantics { heading() }) {
            Text(
                logo,
                style = base.copy(color = KevColors.LogoDeep, shadow = Shadow(LOGO_SHADOW, Offset(0f, LOGO_SHADOW_Y), LOGO_SHADOW_BLUR)),
                modifier =
                    Modifier
                        .graphicsLayer {
                            translationY =
                                6.dp.toPx()
                        }.clearAndSetSemantics {},
            )
            Text(
                logo,
                style = base.copy(color = KevColors.LogoShade),
                modifier =
                    Modifier
                        .graphicsLayer {
                            translationY = 3.dp.toPx()
                        }.clearAndSetSemantics {},
            )
            Text(logo, style = base.copy(color = KevColors.Paper))
        }
        Pill(Modifier.padding(top = Spacing.m), color = TAGLINE_BG) {
            Text(
                stringResource(Res.string.title_tagline),
                style = KevTheme.type.label.copy(color = KevColors.Brick, fontSize = KevTheme.type.button.fontSize),
            )
        }
    }
}

@Composable
private fun Menu(
    state: TitleUiState,
    onEvent: (TitleEvent) -> Unit,
) {
    Column(Modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.ml)) {
        val w = Modifier.fillMaxWidth()
        if (state.canResume) {
            PaperButton(
                stringResource(Res.string.title_resume),
                { onEvent(TitleEvent.ResumeClicked) },
                w.testTag("reprendre"),
                ButtonStyle.PRIMARY,
            )
        }
        PaperButton(
            stringResource(Res.string.title_grand),
            { onEvent(TitleEvent.GrandClicked) },
            w.testTag("grand-parcours"),
            if (state.canResume) ButtonStyle.NORMAL else ButtonStyle.PRIMARY,
            icon = KevIcon.FLAG,
        )
        PaperButton(stringResource(Res.string.title_islands), { onEvent(TitleEvent.IslandsClicked) }, w.testTag("iles"), ButtonStyle.GOLD)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.ml)) {
            PaperButton(
                stringResource(Res.string.title_players, state.playerCount),
                { onEvent(TitleEvent.PlayersClicked) },
                Modifier.weight(1f).testTag("joueurs"),
            )
            PaperButton(
                stringResource(Res.string.title_carnet),
                { onEvent(TitleEvent.CarnetClicked) },
                Modifier.weight(1f).testTag("carnet"),
            )
        }
        PaperButton(stringResource(Res.string.title_settings), {
            onEvent(TitleEvent.SettingsClicked)
        }, w.testTag("reglages"), ButtonStyle.GHOST, small = true)
    }
}

@Composable
private fun Footnote(
    state: TitleUiState,
    modifier: Modifier = Modifier,
) {
    val stars = stringResource(Res.string.title_stars, state.stars, state.totalHoles)
    val rounds = pluralStringResource(Res.plurals.title_rounds, state.rounds.toInt(), state.rounds.toInt())
    val text = "$stars · $rounds"
    Pill(modifier.testTag("pied-titre").clearAndSetSemantics { contentDescription = text }, color = FOOT_BG) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Icon(KevIcon.STAR, color = KevColors.GoldEdge, size = Spacing.ml)
            Text(text, style = KevTheme.type.bodySmall.copy(fontSize = KevTheme.type.table.fontSize), textAlign = TextAlign.Center)
        }
    }
}

private const val LOOP_S = 3600f
private const val MS = 1000
private const val FLOAT_DP = 6f
private const val FLOAT_MS = 2500
private const val LOGO_VW = 0.15f
private const val LOGO_MIN = 52f
private const val LOGO_MAX = 92f
private const val LOGO_LINE = 0.95f
private const val LOGO_SHADOW_Y = 16f
private const val LOGO_SHADOW_BLUR = 22f
private val LOGO_SHADOW = Color(0x59501E14)
private val TAGLINE_BG = Color(0xD9FFF8EC)
private val FOOT_BG = Color(0xB3FFF8EC)

@Preview
@Composable
private fun TitleScreenPreview() {
    KevPuttTheme {
        TitleScreenContent(
            TitleUiState(canResume = true, stars = 7, rounds = 3, playerCount = 2),
            onEvent = {},
            animate = false,
        )
    }
}
