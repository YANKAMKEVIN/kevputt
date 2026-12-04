package dev.kevin.kevputt.ui.results

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.course.HoleDef
import dev.kevin.kevputt.domain.game.HoleCard
import dev.kevin.kevputt.domain.game.PlayerSetup
import dev.kevin.kevputt.presentation.navigation.RoundSummary
import dev.kevin.kevputt.presentation.results.ResultsEvent
import dev.kevin.kevputt.presentation.results.ResultsUiState
import dev.kevin.kevputt.presentation.results.ResultsViewModel
import dev.kevin.kevputt.presentation.results.ScoreRow
import dev.kevin.kevputt.resources.Res
import dev.kevin.kevputt.resources.results_above
import dev.kevin.kevputt.resources.results_again
import dev.kevin.kevputt.resources.results_cell
import dev.kevin.kevputt.resources.results_menu
import dev.kevin.kevputt.resources.results_par
import dev.kevin.kevputt.resources.results_record
import dev.kevin.kevputt.resources.results_row_total
import dev.kevin.kevputt.resources.results_strokes
import dev.kevin.kevputt.resources.results_sub
import dev.kevin.kevputt.resources.results_table
import dev.kevin.kevputt.resources.results_total
import dev.kevin.kevputt.resources.results_under
import dev.kevin.kevputt.resources.results_winner
import dev.kevin.kevputt.resources.star_won
import dev.kevin.kevputt.ui.components.ButtonStyle
import dev.kevin.kevputt.ui.components.PaperButton
import dev.kevin.kevputt.ui.components.PaperCard
import dev.kevin.kevputt.ui.components.PlayerDot
import dev.kevin.kevputt.ui.components.skyBackground
import dev.kevin.kevputt.ui.theme.Dimens
import dev.kevin.kevputt.ui.theme.KevColors
import dev.kevin.kevputt.ui.theme.KevPuttTheme
import dev.kevin.kevputt.ui.theme.KevTheme
import dev.kevin.kevputt.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ResultsScreen(
    summary: RoundSummary,
    viewModel: ResultsViewModel = koinViewModel { parametersOf(summary) },
) {
    ResultsScreenContent(viewModel.state, viewModel::onEvent)
}

/** Carte de score de fin de partie : gagnant (ou total), écart au par, étoiles, tableau trou par trou. */
@Composable
fun ResultsScreenContent(
    state: ResultsUiState,
    onEvent: (ResultsEvent) -> Unit,
) {
    Box(Modifier.fillMaxSize().skyBackground().testTag("ecran-resultats"), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .safeDrawingPadding()
                .padding(Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
                PaperCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Headline(state)
                        Text(
                            stringResource(Res.string.results_sub, state.toPar, state.par, state.stars, state.holes.size),
                            style = KevTheme.type.body.copy(color = KevColors.InkSoft),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = Spacing.xs),
                        )
                        if (state.record) {
                            Text(
                                stringResource(Res.string.results_record),
                                style = KevTheme.type.body.copy(color = KevColors.Accent, fontWeight = FontWeight.ExtraBold),
                                modifier = Modifier.padding(top = Spacing.s).testTag("record-parcours"),
                            )
                        }
                        ScoreTable(state, Modifier.padding(top = Spacing.l))
                    }
                }
                PaperButton(stringResource(Res.string.results_again), {
                    onEvent(ResultsEvent.AgainClicked)
                }, Modifier.fillMaxWidth().testTag("rejouer"), ButtonStyle.PRIMARY)
                PaperButton(
                    stringResource(Res.string.results_menu),
                    { onEvent(ResultsEvent.MenuClicked) },
                    Modifier.fillMaxWidth().testTag("menu"),
                )
            }
        }
    }
}

/** Le gros score qui « pope » à l'arrivée (`.result-big` du web). */
@Composable
private fun Headline(state: ResultsUiState) {
    val pop = remember { Animatable(POP_FROM) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = POP_DAMPING)) }
    val text =
        state.winner?.let { stringResource(Res.string.results_winner, it) }
            ?: pluralStringResource(Res.plurals.results_strokes, state.strokes, state.strokes)
    Text(
        text,
        style = KevTheme.type.bigScore,
        textAlign = TextAlign.Center,
        modifier =
            Modifier
                .graphicsLayer {
                    scaleX = pop.value
                    scaleY = pop.value
                }.semantics { heading() }
                .testTag("score-final"),
    )
}

@Composable
private fun ScoreTable(
    state: ResultsUiState,
    modifier: Modifier = Modifier,
) {
    val tableName = stringResource(Res.string.results_table)
    Box(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .semantics { contentDescription = tableName }
            .testTag("carte-score"),
    ) {
        Column {
            Line(Modifier.clearAndSetSemantics {}) {
                NameCell("", head = true)
                state.holes.forEach { Num("${it.num}", head = true) }
                Num(stringResource(Res.string.results_total), head = true, wide = true)
            }
            Line(Modifier.clearAndSetSemantics {}) {
                NameCell(stringResource(Res.string.results_par))
                state.holes.forEach { Num("${it.par}") }
                Num("${state.par}", wide = true)
            }
            state.rows.forEach { PlayerLine(it, state.holes) }
        }
    }
}

@Composable
private fun PlayerLine(
    row: ScoreRow,
    holes: List<HoleDef>,
) {
    val cells =
        holes.mapIndexed { i, h ->
            val c = row.cards[i]
            val parts =
                listOfNotNull(
                    pluralStringResource(Res.plurals.results_strokes, c.strokes, c.strokes),
                    when {
                        c.strokes < h.par -> stringResource(Res.string.results_under)
                        c.strokes > h.par -> stringResource(Res.string.results_above)
                        else -> null
                    },
                    if (c.star) stringResource(Res.string.star_won) else null,
                )
            stringResource(Res.string.results_cell, h.num, parts.joinToString(", "))
        }
    val total = stringResource(Res.string.results_row_total, pluralStringResource(Res.plurals.results_strokes, row.total, row.total))
    val desc = (listOf(row.player.name) + cells + total).joinToString(" ; ")
    Line(Modifier.clearAndSetSemantics { contentDescription = desc }) {
        Row(Modifier.width(NAME_W), verticalAlignment = Alignment.CenterVertically) {
            PlayerDot(row.player.color, Modifier.padding(end = Spacing.xs), Dimens.dotSmall)
            Text(
                row.player.name,
                style = KevTheme.type.table.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        holes.forEachIndexed { i, h ->
            val c = row.cards[i]
            val style =
                when {
                    c.strokes < h.par -> KevTheme.type.table.copy(color = KevColors.Under, fontWeight = FontWeight.ExtraBold)
                    c.strokes > h.par -> KevTheme.type.table.copy(color = KevColors.Over)
                    else -> KevTheme.type.table
                }
            Text("${c.strokes}${if (c.star) "★" else ""}", Modifier.width(CELL_W), style = style, textAlign = TextAlign.Center)
        }
        Text(
            "${row.total}",
            Modifier.width(TOTAL_W),
            style = KevTheme.type.table.copy(fontWeight = FontWeight.ExtraBold),
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Line(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(modifier) {
        Row(Modifier.padding(vertical = Spacing.s), verticalAlignment = Alignment.CenterVertically) { content() }
        HorizontalDivider(color = KevColors.PaperEdge)
    }
}

@Composable
private fun NameCell(
    text: String,
    head: Boolean = false,
) {
    Text(
        text,
        Modifier.width(NAME_W),
        style = if (head) KevTheme.type.tableHead else KevTheme.type.table.copy(fontWeight = FontWeight.Bold),
    )
}

@Composable
private fun Num(
    text: String,
    head: Boolean = false,
    wide: Boolean = false,
) {
    Text(
        text,
        Modifier.width(if (wide) TOTAL_W else CELL_W),
        style = if (head) KevTheme.type.tableHead else KevTheme.type.table,
        textAlign = TextAlign.Center,
    )
}

private val NAME_W = 84.dp
private val CELL_W = 30.dp
private val TOTAL_W = 44.dp
private const val POP_FROM = 0.6f
private const val POP_DAMPING = 0.45f
private const val PREVIEW_HOLES = 6

@Preview
@Composable
private fun ResultsScreenPreview() {
    val holes = Course.holes.take(PREVIEW_HOLES)
    val cards = holes.map { HoleCard(strokes = it.num % 4 + 1, star = it.num == 2, done = true) }
    val rows = listOf(ScoreRow(PlayerSetup("Kevin", 0xFFFFFFFFL), cards, cards.sumOf { it.strokes }))
    val state = ResultsUiState(null, 17, "−1", 18, 1, holes, rows, record = true)
    KevPuttTheme { ResultsScreenContent(state, onEvent = {}) }
}
