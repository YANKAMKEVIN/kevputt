package dev.kevin.kevputt.ui.play

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.kevin.kevputt.presentation.play.PlayEvent
import dev.kevin.kevputt.presentation.play.PlayUiState
import dev.kevin.kevputt.resources.Res
import dev.kevin.kevputt.resources.hud_overview
import dev.kevin.kevputt.resources.hud_par
import dev.kevin.kevputt.resources.hud_pause
import dev.kevin.kevputt.resources.hud_star_off
import dev.kevin.kevputt.resources.hud_star_on
import dev.kevin.kevputt.resources.hud_strokes
import dev.kevin.kevputt.resources.hud_strokes_label
import dev.kevin.kevputt.resources.state_off
import dev.kevin.kevputt.resources.state_on
import dev.kevin.kevputt.ui.components.Icon
import dev.kevin.kevputt.ui.components.KevIcon
import dev.kevin.kevputt.ui.components.PlayerDot
import dev.kevin.kevputt.ui.components.RoundIconButton
import dev.kevin.kevputt.ui.components.paperShadow
import dev.kevin.kevputt.ui.theme.Dimens
import dev.kevin.kevputt.ui.theme.KevColors
import dev.kevin.kevputt.ui.theme.KevTheme
import dev.kevin.kevputt.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Bandeau du haut (`.hud` du web) : pause, numéro et nom du trou, étoile, coups, vue d'ensemble. */
@Composable
fun Hud(
    ui: PlayUiState,
    onEvent: (PlayEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.widthIn(max = Dimens.hudMaxWidth).fillMaxWidth().padding(start = Spacing.m, end = Spacing.m, top = Spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
        verticalAlignment = Alignment.Top,
    ) {
        RoundIconButton(KevIcon.PAUSE, stringResource(Res.string.hud_pause), { onEvent(PlayEvent.PauseClicked) }, Modifier.testTag("pause"))
        HudMain(ui, Modifier.weight(1f))
        val overview = stringResource(if (ui.overview) Res.string.state_on else Res.string.state_off)
        RoundIconButton(
            KevIcon.OVERVIEW,
            stringResource(Res.string.hud_overview),
            { onEvent(PlayEvent.OverviewToggled) },
            Modifier.semantics { stateDescription = overview }.testTag("vue-ensemble"),
        )
    }
}

@Composable
private fun HudMain(
    ui: PlayUiState,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(HUD_RADIUS)
    val sub = if (ui.multi) ui.playerName else stringResource(Res.string.hud_par, ui.par, ui.holeIndex + 1, ui.holeCount)
    val strokes = pluralStringResource(Res.plurals.hud_strokes, ui.strokes, ui.strokes)
    val star = stringResource(if (ui.starOn) Res.string.hud_star_on else Res.string.hud_star_off)
    val desc = "${ui.holeNum}. ${ui.holeName}, $sub, $strokes, $star"
    Row(
        modifier
            .padding(bottom = 3.dp)
            .drawBehind { paperShadow(HUD_RADIUS, 3.dp, KevColors.PaperEdge, HUD_SHADOW, 6.dp, 14.dp) }
            .clip(shape)
            .background(HUD_FACE)
            .padding(horizontal = Spacing.ml, vertical = Spacing.s)
            .testTag("hud")
            .clearAndSetSemantics { contentDescription = desc },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Text(
            "${ui.holeNum}",
            style = KevTheme.type.heading.copy(color = KevColors.Accent, fontSize = KevTheme.type.heading.fontSize * NUM_SCALE),
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = NUM_MIN),
        )
        Column(Modifier.weight(1f)) {
            Text(ui.holeName, style = KevTheme.type.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (ui.multi) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    PlayerDot(ui.playerColor)
                    Text(
                        ui.playerName,
                        style = KevTheme.type.label.copy(fontSize = KevTheme.type.caption.fontSize * CHIP_SCALE),
                        maxLines = 1,
                    )
                }
            } else {
                Text(sub, style = KevTheme.type.caption.copy(fontWeight = null), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        val starAlpha by animateFloatAsState(if (ui.starOn) 1f else STAR_OFF, tween(STAR_MS), label = "etoile")
        Icon(KevIcon.STAR, Modifier.alpha(starAlpha), color = KevColors.GoldEdge, size = STAR_SIZE)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "${ui.strokes}",
                style = KevTheme.type.heading.copy(lineHeight = KevTheme.type.heading.fontSize),
                modifier = Modifier.testTag("coups"),
            )
            Text(
                stringResource(Res.string.hud_strokes_label).uppercase(),
                style =
                    KevTheme.type.caption.copy(
                        fontSize =
                            KevTheme.type.caption.fontSize * LABEL_SCALE,
                    ),
            )
        }
    }
}

private val HUD_RADIUS = 16.dp
private val HUD_FACE = Color(0xF0FFF8EC)
private val HUD_SHADOW = Color(0x1F000000)
private val NUM_MIN = 30.dp
private val STAR_SIZE = 18.dp
private const val NUM_SCALE = 24f / 22f
private const val CHIP_SCALE = 13f / 12f
private const val LABEL_SCALE = 10f / 12f
private const val STAR_OFF = 0.25f
private const val STAR_MS = 300
