package dev.kevin.kevputt.ui.players

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevputt.presentation.players.PlayersEvent
import dev.kevin.kevputt.presentation.players.PlayersUiState
import dev.kevin.kevputt.presentation.players.PlayersViewModel
import dev.kevin.kevputt.resources.Res
import dev.kevin.kevputt.resources.players_count
import dev.kevin.kevputt.resources.players_help
import dev.kevin.kevputt.resources.players_name
import dev.kevin.kevputt.resources.players_ok
import dev.kevin.kevputt.resources.players_title
import dev.kevin.kevputt.ui.components.ButtonStyle
import dev.kevin.kevputt.ui.components.MenuScaffold
import dev.kevin.kevputt.ui.components.PaperButton
import dev.kevin.kevputt.ui.components.PaperCard
import dev.kevin.kevputt.ui.components.PlayerDot
import dev.kevin.kevputt.ui.components.Segmented
import dev.kevin.kevputt.ui.theme.Dimens
import dev.kevin.kevputt.ui.theme.KevColors
import dev.kevin.kevputt.ui.theme.KevPuttTheme
import dev.kevin.kevputt.ui.theme.KevTheme
import dev.kevin.kevputt.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun PlayersScreen(viewModel: PlayersViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    PlayersScreenContent(state, viewModel::onEvent)
}

/** Nombre de joueurs (1 à 4) et noms : chacun joue le trou à son tour sur le même téléphone. */
@Composable
fun PlayersScreenContent(
    state: PlayersUiState,
    onEvent: (PlayersEvent) -> Unit,
) {
    MenuScaffold(stringResource(Res.string.players_title), { onEvent(PlayersEvent.DoneClicked) }, "ecran-joueurs") {
        PaperCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.ml)) {
                Text(stringResource(Res.string.players_count), style = KevTheme.type.label)
                Segmented(
                    options = (1..MAX).map { "$it" to it },
                    selected = state.count,
                    onSelect = { onEvent(PlayersEvent.CountSelected(it)) },
                    tagPrefix = "nombre",
                )
                Text(stringResource(Res.string.players_help), style = KevTheme.type.bodySmall)
                repeat(state.count) { i -> NameField(i, state, onEvent) }
            }
        }
        PaperButton(
            stringResource(Res.string.players_ok),
            { onEvent(PlayersEvent.DoneClicked) },
            Modifier.fillMaxWidth().testTag("joueurs-ok"),
            ButtonStyle.PRIMARY,
        )
    }
}

@Composable
private fun NameField(
    i: Int,
    state: PlayersUiState,
    onEvent: (PlayersEvent) -> Unit,
) {
    val focus = LocalFocusManager.current
    val label = stringResource(Res.string.players_name, i + 1)
    val shape = RoundedCornerShape(Dimens.fieldRadius)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        PlayerDot(state.colors[i], size = Dimens.dotLarge)
        BasicTextField(
            value = state.names.getOrElse(i) { "" },
            onValueChange = { onEvent(PlayersEvent.NameChanged(i, it)) },
            singleLine = true,
            textStyle = KevTheme.type.button.copy(fontSize = KevTheme.type.button.fontSize * FIELD_SCALE),
            cursorBrush = SolidColor(KevColors.Accent),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
            modifier =
                Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(KevColors.White)
                    .border(Dimens.border, KevColors.PaperEdge, shape)
                    .padding(horizontal = Spacing.ml, vertical = Spacing.m)
                    .semantics { contentDescription = label }
                    .testTag("nom-$i"),
        )
    }
}

private const val MAX = 4
private const val FIELD_SCALE = 17f / 18f

@Preview
@Composable
private fun PlayersScreenPreview() {
    KevPuttTheme { PlayersScreenContent(PlayersUiState(count = 3, names = listOf("Kevin", "Awa", "Joueur 3", "Joueur 4")), onEvent = {}) }
}
