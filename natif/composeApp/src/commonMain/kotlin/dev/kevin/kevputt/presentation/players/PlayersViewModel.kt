package dev.kevin.kevputt.presentation.players

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevputt.domain.game.Round
import dev.kevin.kevputt.domain.model.SaveData
import dev.kevin.kevputt.domain.usecase.ObserveSaveUseCase
import dev.kevin.kevputt.domain.usecase.RenamePlayerUseCase
import dev.kevin.kevputt.presentation.navigation.AppNavigator
import dev.kevin.kevputt.presentation.session.PlayerSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class PlayersUiState(
    val count: Int = 1,
    /** Texte des champs tel que tapé (un champ vide redevient « Joueur N » dans la sauvegarde). */
    val names: List<String> = SaveData.DEFAULT_NAMES,
    val colors: List<Long> = Round.PLAYER_COLORS,
)

sealed interface PlayersEvent {
    data class CountSelected(
        val count: Int,
    ) : PlayersEvent

    data class NameChanged(
        val index: Int,
        val text: String,
    ) : PlayersEvent

    data object DoneClicked : PlayersEvent
}

class PlayersViewModel(
    observeSave: ObserveSaveUseCase,
    private val rename: RenamePlayerUseCase,
    private val session: PlayerSession,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val fields = MutableStateFlow(observeSave().value.names)

    val state: StateFlow<PlayersUiState> =
        combine(session.count, fields) { count, names -> PlayersUiState(count, names) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, PlayersUiState(session.count.value, fields.value))

    fun onEvent(event: PlayersEvent) {
        when (event) {
            is PlayersEvent.CountSelected -> session.setCount(event.count)
            is PlayersEvent.NameChanged -> {
                val text = event.text.replace("\n", "").take(SaveData.NAME_MAX)
                fields.update { it.toMutableList().also { list -> list[event.index] = text } }
                rename(event.index, text)
            }
            PlayersEvent.DoneClicked -> navigator.back()
        }
    }
}
