package dev.kevin.kevputt.ui.islands

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevputt.domain.course.WorldId
import dev.kevin.kevputt.presentation.islands.HoleTile
import dev.kevin.kevputt.presentation.islands.IslandCard
import dev.kevin.kevputt.presentation.islands.IslandsEvent
import dev.kevin.kevputt.presentation.islands.IslandsUiState
import dev.kevin.kevputt.presentation.islands.IslandsViewModel
import dev.kevin.kevputt.resources.Res
import dev.kevin.kevputt.resources.hole_desc
import dev.kevin.kevputt.resources.hole_par
import dev.kevin.kevputt.resources.island_heading
import dev.kevin.kevputt.resources.island_locked
import dev.kevin.kevputt.resources.island_play
import dev.kevin.kevputt.resources.island_record
import dev.kevin.kevputt.resources.island_sub
import dev.kevin.kevputt.resources.islands_title
import dev.kevin.kevputt.resources.star_won
import dev.kevin.kevputt.ui.components.ButtonStyle
import dev.kevin.kevputt.ui.components.Icon
import dev.kevin.kevputt.ui.components.KevIcon
import dev.kevin.kevputt.ui.components.MedalDot
import dev.kevin.kevputt.ui.components.MenuScaffold
import dev.kevin.kevputt.ui.components.PaperButton
import dev.kevin.kevputt.ui.components.PaperCard
import dev.kevin.kevputt.ui.components.ReplaceRoundDialog
import dev.kevin.kevputt.ui.components.label
import dev.kevin.kevputt.ui.render.Thumbs
import dev.kevin.kevputt.ui.theme.Dimens
import dev.kevin.kevputt.ui.theme.KevColors
import dev.kevin.kevputt.ui.theme.KevPuttTheme
import dev.kevin.kevputt.ui.theme.KevTheme
import dev.kevin.kevputt.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun IslandsScreen(viewModel: IslandsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    IslandsScreenContent(state, viewModel::onEvent)
}

/** Les quatre îles : vignette, étoiles, record, grille des trous et bouton pour jouer l'île. */
@Composable
fun IslandsScreenContent(
    state: IslandsUiState,
    onEvent: (IslandsEvent) -> Unit,
    thumbnails: Boolean = true,
) {
    MenuScaffold(stringResource(Res.string.islands_title), { onEvent(IslandsEvent.BackClicked) }, "ecran-iles") {
        state.islands.forEach { IslandCardView(it, onEvent, thumbnails) }
    }
    if (state.isReplaceConfirmVisible) {
        ReplaceRoundDialog({ onEvent(IslandsEvent.ReplaceConfirmed) }, { onEvent(IslandsEvent.ReplaceDismissed) })
    }
}

@Composable
private fun IslandCardView(
    card: IslandCard,
    onEvent: (IslandsEvent) -> Unit,
    thumbnails: Boolean,
) {
    PaperCard(Modifier.fillMaxWidth().testTag("ile-${card.id.code}"), PaddingValues()) {
        Column {
            IslandArt(card, thumbnails)
            Column(Modifier.padding(start = Spacing.xl, end = Spacing.xl, top = Spacing.l, bottom = Spacing.xl)) {
                Text(
                    stringResource(Res.string.island_heading, card.index, card.name),
                    style = KevTheme.type.heading,
                    modifier = Modifier.semantics { heading() },
                )
                val sub = stringResource(Res.string.island_sub, card.subtitle, card.stars, card.holes.size)
                val record = card.bestRound?.let { " · " + stringResource(Res.string.island_record, it) }.orEmpty()
                Text(sub + record, style = KevTheme.type.bodySmall, modifier = Modifier.padding(top = Spacing.xxs, bottom = Spacing.m))
                HoleGrid(card, onEvent)
                PaperButton(
                    pluralStringResource(Res.plurals.island_play, card.holes.size, card.holes.size),
                    { onEvent(IslandsEvent.IslandClicked(card.id)) },
                    Modifier.fillMaxWidth().padding(top = Spacing.ml).testTag("jouer-${card.id.code}"),
                    ButtonStyle.PRIMARY,
                    enabled = card.open,
                )
            }
        }
    }
}

@Composable
private fun IslandArt(
    card: IslandCard,
    thumbnails: Boolean,
) {
    BoxWithConstraints(Modifier.fillMaxWidth().height(Dimens.islandArt).background(KevColors.Sky)) {
        val density = LocalDensity.current.density.toDouble()
        val w = maxWidth.value.toDouble()
        val h = Dimens.islandArt.value.toDouble()
        if (thumbnails) {
            val img by produceState<ImageBitmap?>(null, card.id, w) { value = thumbnail(card.id, w, h, density) }
            img?.let {
                Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
            }
        }
        if (!card.open) {
            val text = stringResource(Res.string.island_locked, card.previousName.orEmpty())
            Box(Modifier.fillMaxSize().background(LOCK_SCRIM).padding(Spacing.m), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(KevIcon.LOCK, color = KevColors.White)
                    Text(text, style = KevTheme.type.button.copy(color = KevColors.White), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

/** Vignette calculée hors du fil de l'interface, une à la fois (les peintres partagent leurs pinceaux). */
private suspend fun thumbnail(
    world: WorldId,
    w: Double,
    h: Double,
    density: Double,
): ImageBitmap = withContext(Dispatchers.Default) { thumbLock.withLock { Thumbs.islandThumb(world, w, h, density) } }

private val thumbLock = Mutex()

@Composable
private fun HoleGrid(
    card: IslandCard,
    onEvent: (IslandsEvent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        card.holes.chunked(COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                row.forEach { HoleButton(it, card.open, Modifier.weight(1f)) { onEvent(IslandsEvent.HoleClicked(it.id)) } }
                repeat(COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun HoleButton(
    tile: HoleTile,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val parts =
        buildList {
            add(stringResource(Res.string.hole_desc, tile.num, tile.name, tile.par))
            tile.medal?.let { add(stringResource(it.label)) }
            if (tile.star) add(stringResource(Res.string.star_won))
        }
    PaperButton(
        onClick,
        modifier.heightIn(min = Dimens.holeButton).testTag("trou-${tile.num}"),
        small = true,
        enabled = enabled,
        description = parts.joinToString(", "),
    ) {
        Column(Modifier.clearAndSetSemantics {}, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${tile.num}", style = KevTheme.type.button)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                val medal = tile.medal
                if (medal != null) MedalDot(medal) else Text(stringResource(Res.string.hole_par, tile.par), style = KevTheme.type.caption)
                if (tile.star) Icon(KevIcon.STAR, color = KevColors.GoldEdge, size = Spacing.m)
            }
        }
    }
}

private const val COLUMNS = 5
private val LOCK_SCRIM = Color(0x732B2233)

@Preview
@Composable
private fun IslandsScreenPreview() {
    val tiles = (1..5).map { HoleTile("h$it", it, "Trou $it", 3, if (it < 3) 2 else null, null, it == 1) }
    val cards =
        listOf(
            IslandCard(WorldId.VERGER, 1, "Le Verger", "Prairies et pommiers", true, null, 1, 15, tiles),
            IslandCard(WorldId.DUNES, 2, "Les Dunes", "Sable et cactus", false, "Le Verger", 0, null, tiles),
        )
    KevPuttTheme { IslandsScreenContent(IslandsUiState(cards), onEvent = {}, thumbnails = false) }
}
