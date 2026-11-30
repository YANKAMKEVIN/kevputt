package dev.kevin.kevputt.ui.play

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kevin.kevputt.domain.game.ScoreName
import dev.kevin.kevputt.presentation.play.BannerUi
import dev.kevin.kevputt.presentation.play.HoleEndUi
import dev.kevin.kevputt.presentation.play.NextStep
import dev.kevin.kevputt.presentation.play.PlayEvent
import dev.kevin.kevputt.presentation.play.PlayUiState
import dev.kevin.kevputt.presentation.play.ToastKind
import dev.kevin.kevputt.resources.Res
import dev.kevin.kevputt.resources.banner_meta
import dev.kevin.kevputt.resources.end_best
import dev.kevin.kevputt.resources.end_star
import dev.kevin.kevputt.resources.end_strokes
import dev.kevin.kevputt.resources.next_card
import dev.kevin.kevputt.resources.next_hole
import dev.kevin.kevputt.resources.pause_quit
import dev.kevin.kevputt.resources.pause_resume
import dev.kevin.kevputt.resources.pause_settings
import dev.kevin.kevputt.resources.pause_title
import dev.kevin.kevputt.resources.score_ace
import dev.kevin.kevputt.resources.score_albatross
import dev.kevin.kevputt.resources.score_birdie
import dev.kevin.kevputt.resources.score_bogey
import dev.kevin.kevputt.resources.score_double
import dev.kevin.kevputt.resources.score_eagle
import dev.kevin.kevputt.resources.score_over
import dev.kevin.kevputt.resources.score_par
import dev.kevin.kevputt.resources.score_picked
import dev.kevin.kevputt.resources.toast_picked
import dev.kevin.kevputt.resources.toast_water
import dev.kevin.kevputt.resources.turn_of
import dev.kevin.kevputt.ui.components.ButtonStyle
import dev.kevin.kevputt.ui.components.PaperButton
import dev.kevin.kevputt.ui.components.PaperCard
import dev.kevin.kevputt.ui.components.PlayerDot
import dev.kevin.kevputt.ui.theme.Dimens
import dev.kevin.kevputt.ui.theme.KevColors
import dev.kevin.kevputt.ui.theme.KevTheme
import dev.kevin.kevputt.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Tout ce qui se pose sur la scène : HUD, bandeau du trou, petit message, fin de trou, pause. */
@Composable
fun PlayOverlays(
    ui: PlayUiState,
    onEvent: (PlayEvent) -> Unit,
) {
    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        Hud(ui, onEvent, Modifier.align(Alignment.TopCenter))
        Banner(ui.banner, Modifier.align(Alignment.TopCenter).padding(top = BANNER_TOP))
        Toast(ui.toast, Modifier.align(Alignment.TopCenter).padding(top = TOAST_TOP))
    }
    ui.holeEnd?.let { HoleEnd(it) { onEvent(PlayEvent.NextClicked) } }
    if (ui.paused) PauseMenu(onEvent)
}

/** Bandeau d'entrée du trou : numéro, par, nom, à qui de jouer, phrase d'ambiance. */
@Composable
private fun Banner(
    banner: BannerUi?,
    modifier: Modifier = Modifier,
) {
    // Garde le dernier contenu le temps du fondu de sortie.
    var last by remember { mutableStateOf(banner) }
    if (banner != null) last = banner
    AnimatedVisibility(
        visible = banner != null,
        modifier = modifier.widthIn(max = Dimens.bannerMaxWidth).fillMaxWidth(BANNER_WIDTH),
        enter = fadeIn(tween(POP_MS)) + scaleIn(spring(Spring.DampingRatioMediumBouncy), initialScale = POP_FROM),
        exit = fadeOut(tween(FADE_MS)),
    ) {
        val b = last ?: return@AnimatedVisibility
        PaperCard(Modifier.fillMaxWidth().testTag("bandeau"), PaddingValues(horizontal = Spacing.l, vertical = Spacing.m)) {
            Column(
                Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(Res.string.banner_meta, b.num, b.par), style = KevTheme.type.label.copy(color = KevColors.Accent))
                Text(
                    b.name,
                    style = KevTheme.type.title.copy(fontSize = KevTheme.type.heading.fontSize * BANNER_TITLE),
                    textAlign = TextAlign.Center,
                )
                b.player?.let { name ->
                    Row(
                        Modifier.padding(top = Spacing.s),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                    ) {
                        PlayerDot(b.playerColor)
                        Text(
                            stringResource(Res.string.turn_of, name),
                            style =
                                KevTheme.type.label.copy(
                                    fontSize =
                                        KevTheme.type.caption.fontSize * CHIP_SCALE,
                                ),
                        )
                    }
                }
                Text(b.tip, style = KevTheme.type.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.padding(top = Spacing.xs))
            }
        }
    }
}

/** Petit message noir (« À l'eau ! +1 coup », « Balle ramassée »). */
@Composable
private fun Toast(
    toast: ToastKind?,
    modifier: Modifier = Modifier,
) {
    var last by remember { mutableStateOf(toast) }
    if (toast != null) last = toast
    AnimatedVisibility(
        visible = toast != null,
        modifier = modifier,
        enter = fadeIn(tween(FADE_MS)) + scaleIn(spring(Spring.DampingRatioMediumBouncy), initialScale = POP_FROM),
        exit = fadeOut(tween(FADE_MS)),
    ) {
        val text =
            when (last) {
                ToastKind.WATER -> stringResource(Res.string.toast_water)
                ToastKind.PICKED_UP, null -> stringResource(Res.string.toast_picked)
            }
        Text(
            text,
            style = KevTheme.type.label.copy(color = KevColors.Paper),
            modifier =
                Modifier
                    .clip(RoundedCornerShape(PILL))
                    .background(KevColors.Ink)
                    .padding(horizontal = Spacing.xl, vertical = Spacing.sm)
                    .semantics { liveRegion = LiveRegionMode.Polite }
                    .testTag("message"),
        )
    }
}

/** Voile qui arrête les touchers destinés à la scène, sous une fenêtre centrée. */
@Composable
private fun Scrim(
    tag: String,
    content: @Composable () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(KevColors.Scrim)
            .pointerInput(Unit) { awaitEachGesture { awaitFirstDown().consume() } }
            .verticalScroll(rememberScrollState())
            .safeDrawingPadding()
            .padding(Spacing.xl)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.widthIn(max = Dimens.dialogMaxWidth).fillMaxWidth()) { content() }
    }
}

@Composable
private fun HoleEnd(
    end: HoleEndUi,
    onNext: () -> Unit,
) {
    Scrim("fin-de-trou") {
        PaperCard(Modifier.fillMaxWidth()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    scoreLabel(end),
                    style = KevTheme.type.bigScore,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() }.testTag("score-trou"),
                )
                val sub = KevTheme.type.body.copy(color = KevColors.InkSoft)
                Text(
                    pluralStringResource(Res.plurals.end_strokes, end.strokes, end.strokes, end.par),
                    style = sub,
                    modifier = Modifier.padding(top = Spacing.xs),
                )
                if (end.newBest) Text(stringResource(Res.string.end_best), style = sub)
                if (end.newStar) Text(stringResource(Res.string.end_star) + " ★", style = sub)
                val label =
                    when (val n = end.next) {
                        is NextStep.Player -> stringResource(Res.string.turn_of, n.name)
                        NextStep.Hole -> stringResource(Res.string.next_hole)
                        NextStep.Card -> stringResource(Res.string.next_card)
                    }
                PaperButton(label, onNext, Modifier.fillMaxWidth().padding(top = Spacing.l).testTag("suivant"), ButtonStyle.PRIMARY)
            }
        }
    }
}

@Composable
private fun scoreLabel(end: HoleEndUi): String =
    when (end.score) {
        null -> stringResource(Res.string.score_picked)
        ScoreName.HOLE_IN_ONE -> stringResource(Res.string.score_ace)
        ScoreName.ALBATROSS -> stringResource(Res.string.score_albatross)
        ScoreName.EAGLE -> stringResource(Res.string.score_eagle)
        ScoreName.BIRDIE -> stringResource(Res.string.score_birdie)
        ScoreName.PAR -> stringResource(Res.string.score_par)
        ScoreName.BOGEY -> stringResource(Res.string.score_bogey)
        ScoreName.DOUBLE_BOGEY -> stringResource(Res.string.score_double)
        ScoreName.OVER -> stringResource(Res.string.score_over, end.over)
    }

@Composable
private fun PauseMenu(onEvent: (PlayEvent) -> Unit) {
    Scrim("menu-pause") {
        PaperCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text(
                    stringResource(Res.string.pause_title),
                    style = KevTheme.type.title,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().semantics { heading() },
                )
                val w = Modifier.fillMaxWidth()
                PaperButton(
                    stringResource(Res.string.pause_resume),
                    { onEvent(PlayEvent.ResumeClicked) },
                    w.testTag("reprendre-jeu"),
                    ButtonStyle.PRIMARY,
                )
                PaperButton(stringResource(Res.string.pause_settings), { onEvent(PlayEvent.SettingsClicked) }, w.testTag("reglages-jeu"))
                PaperButton(stringResource(Res.string.pause_quit), { onEvent(PlayEvent.QuitClicked) }, w.testTag("quitter"))
            }
        }
    }
}

private val BANNER_TOP = 74.dp
private val TOAST_TOP = 70.dp
private val PILL = 99.dp
private const val BANNER_WIDTH = 0.92f
private const val BANNER_TITLE = 24f / 22f
private const val CHIP_SCALE = 13f / 12f
private const val POP_FROM = 0.6f
private const val POP_MS = 300
private const val FADE_MS = 250
