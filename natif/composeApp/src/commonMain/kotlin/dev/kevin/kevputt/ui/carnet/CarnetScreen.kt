package dev.kevin.kevputt.ui.carnet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevputt.presentation.carnet.CarnetUiState
import dev.kevin.kevputt.presentation.carnet.CarnetViewModel
import dev.kevin.kevputt.presentation.carnet.CarnetWorld
import dev.kevin.kevputt.presentation.islands.HoleTile
import dev.kevin.kevputt.resources.Res
import dev.kevin.kevputt.resources.carnet_title
import dev.kevin.kevputt.resources.col_hole
import dev.kevin.kevputt.resources.col_par
import dev.kevin.kevputt.resources.col_record
import dev.kevin.kevputt.resources.col_star
import dev.kevin.kevputt.resources.hole_row
import dev.kevin.kevputt.resources.no_record
import dev.kevin.kevputt.resources.star_missing
import dev.kevin.kevputt.resources.star_won
import dev.kevin.kevputt.resources.stat_aces
import dev.kevin.kevputt.resources.stat_golds
import dev.kevin.kevputt.resources.stat_grand
import dev.kevin.kevputt.resources.stat_none
import dev.kevin.kevputt.resources.stat_rounds
import dev.kevin.kevputt.resources.stat_shots
import dev.kevin.kevputt.resources.stat_stars
import dev.kevin.kevputt.ui.components.Icon
import dev.kevin.kevputt.ui.components.KevIcon
import dev.kevin.kevputt.ui.components.MedalDot
import dev.kevin.kevputt.ui.components.MenuScaffold
import dev.kevin.kevputt.ui.components.PaperCard
import dev.kevin.kevputt.ui.components.label
import dev.kevin.kevputt.ui.theme.KevColors
import dev.kevin.kevputt.ui.theme.KevPuttTheme
import dev.kevin.kevputt.ui.theme.KevTheme
import dev.kevin.kevputt.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CarnetScreen(viewModel: CarnetViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    CarnetScreenContent(state, viewModel::onBack)
}

/** Carnet : six chiffres clés, puis le record de chaque trou île par île. */
@Composable
fun CarnetScreenContent(
    state: CarnetUiState,
    onBack: () -> Unit,
) {
    MenuScaffold(stringResource(Res.string.carnet_title), onBack, "ecran-carnet") {
        PaperCard(Modifier.fillMaxWidth()) { Stats(state) }
        state.worlds.forEach { WorldTable(it) }
    }
}

@Composable
private fun Stats(state: CarnetUiState) {
    val none = stringResource(Res.string.stat_none)
    val cells =
        listOf(
            "${state.stars}" to stringResource(Res.string.stat_stars, state.totalHoles),
            "${state.holesInOne}" to pluralStringResource(Res.plurals.stat_aces, state.holesInOne.toInt()),
            (state.bestGrand?.toString() ?: none) to stringResource(Res.string.stat_grand, state.totalPar),
            "${state.golds}" to pluralStringResource(Res.plurals.stat_golds, state.golds),
            "${state.rounds}" to pluralStringResource(Res.plurals.stat_rounds, state.rounds.toInt()),
            "${state.shots}" to pluralStringResource(Res.plurals.stat_shots, state.shots.toInt()),
        )
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        cells.withIndex().chunked(STAT_COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                row.forEach { (i, cell) ->
                    val (value, label) = cell
                    Column(
                        Modifier.weight(1f).testTag("stat-$i").clearAndSetSemantics { contentDescription = "$value $label" },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(value, style = KevTheme.type.stat)
                        Text(label, style = KevTheme.type.caption.copy(fontWeight = null), textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun WorldTable(world: CarnetWorld) {
    PaperCard(Modifier.fillMaxWidth()) {
        Column {
            Text(world.name, style = KevTheme.type.heading, modifier = Modifier.padding(bottom = Spacing.sm).semantics { heading() })
            TableRow(head = true) {
                Text(stringResource(Res.string.col_hole), Modifier.weight(NAME_WEIGHT), style = KevTheme.type.tableHead)
                Cell(stringResource(Res.string.col_par), head = true)
                Cell(stringResource(Res.string.col_record), head = true, weight = RECORD_WEIGHT)
                Cell(stringResource(Res.string.col_star), head = true)
            }
            world.holes.forEach { HoleRow(it) }
        }
    }
}

@Composable
private fun HoleRow(h: HoleTile) {
    val name = stringResource(Res.string.hole_row, h.num, h.name)
    val record =
        h.best?.let { b -> listOfNotNull(h.medal?.let { stringResource(it.label) }, "$b").joinToString(" ") }
            ?: stringResource(Res.string.no_record)
    val star = stringResource(if (h.star) Res.string.star_won else Res.string.star_missing)
    val desc = "$name, ${stringResource(Res.string.col_par)} ${h.par}, ${stringResource(Res.string.col_record)} $record, $star"
    TableRow(Modifier.clearAndSetSemantics { contentDescription = desc }) {
        Text(
            name,
            Modifier.weight(NAME_WEIGHT),
            style = KevTheme.type.table.copy(fontWeight = KevTheme.type.stat.fontWeight),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Cell("${h.par}")
        Row(
            Modifier.weight(RECORD_WEIGHT),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            h.medal?.let { MedalDot(it) }
            Text(h.best?.toString() ?: stringResource(Res.string.stat_none), style = KevTheme.type.table)
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center) {
            if (h.star) Icon(KevIcon.STAR, color = KevColors.GoldEdge, size = Spacing.l) else Text("·", style = KevTheme.type.table)
        }
    }
}

@Composable
private fun TableRow(
    modifier: Modifier = Modifier,
    head: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = if (head) Spacing.xs else Spacing.s),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
        HorizontalDivider(color = KevColors.PaperEdge)
    }
}

@Composable
private fun RowScope.Cell(
    text: String,
    head: Boolean = false,
    weight: Float = 1f,
) {
    Text(text, Modifier.weight(weight), style = if (head) KevTheme.type.tableHead else KevTheme.type.table, textAlign = TextAlign.Center)
}

private const val STAT_COLUMNS = 3
private const val NAME_WEIGHT = 3.4f
private const val RECORD_WEIGHT = 1.4f

@Preview
@Composable
private fun CarnetScreenPreview() {
    val holes = (1..5).map { HoleTile("h$it", it, "Le trou $it", 3, if (it < 3) 2 else null, null, it == 1) }
    KevPuttTheme {
        CarnetScreenContent(CarnetUiState(stars = 3, holesInOne = 1, worlds = listOf(CarnetWorld("Le Verger", holes))), onBack = {})
    }
}
