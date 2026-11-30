package dev.kevin.kevputt.presentation.title

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.model.SaveData
import dev.kevin.kevputt.domain.usecase.LoadRoundUseCase
import dev.kevin.kevputt.domain.usecase.ObserveSaveUseCase
import dev.kevin.kevputt.presentation.AppConfig
import dev.kevin.kevputt.presentation.navigation.AppNavigator
import dev.kevin.kevputt.presentation.navigation.PlayLaunch
import dev.kevin.kevputt.presentation.navigation.RoundStarter
import dev.kevin.kevputt.presentation.navigation.Route
import dev.kevin.kevputt.presentation.session.PlayerSession
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class TitleUiState(
    val canResume: Boolean = false,
    val stars: Int = 0,
    val totalHoles: Int = Course.holes.size,
    val rounds: Long = 0,
    val playerCount: Int = 1,
    val version: String = "",
    val isReplaceConfirmVisible: Boolean = false,
)

sealed interface TitleEvent {
    data object ResumeClicked : TitleEvent

    data object GrandClicked : TitleEvent

    data object IslandsClicked : TitleEvent

    data object PlayersClicked : TitleEvent

    data object CarnetClicked : TitleEvent

    data object SettingsClicked : TitleEvent

    data object ReplaceConfirmed : TitleEvent

    data object ReplaceDismissed : TitleEvent
}

class TitleViewModel(
    observeSave: ObserveSaveUseCase,
    loadRound: LoadRoundUseCase,
    private val session: PlayerSession,
    private val navigator: AppNavigator,
    private val starter: RoundStarter,
    private val config: AppConfig,
) : ViewModel() {
    val state: StateFlow<TitleUiState> =
        combine(observeSave(), loadRound.observe(), session.count, starter.guard.pending) { save, resume, count, pending ->
            toUiState(save, resume, count, pending != null)
        }.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            toUiState(observeSave().value, loadRound.exists(), session.count.value, false),
        )

    fun onEvent(event: TitleEvent) {
        when (event) {
            TitleEvent.ResumeClicked -> starter.resume()
            TitleEvent.GrandClicked -> starter.grand()
            TitleEvent.IslandsClicked -> navigator.open(Route.Islands)
            TitleEvent.PlayersClicked -> navigator.open(Route.Players)
            TitleEvent.CarnetClicked -> navigator.open(Route.Carnet)
            TitleEvent.SettingsClicked -> navigator.open(Route.Settings)
            TitleEvent.ReplaceConfirmed -> starter.guard.confirm()
            TitleEvent.ReplaceDismissed -> starter.guard.dismiss()
        }
    }

    private fun toUiState(
        save: SaveData,
        canResume: Boolean,
        count: Int,
        confirm: Boolean,
    ) = TitleUiState(
        canResume = canResume,
        stars = save.records.starCount,
        rounds = save.records.rounds,
        playerCount = count,
        version = config.version,
        isReplaceConfirmVisible = confirm,
    )

    /** Pour les tests : le lancement en attente. */
    internal val pending: PlayLaunch? get() = starter.guard.pending.value
}
