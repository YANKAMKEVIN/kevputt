package dev.kevin.kevputt.presentation.islands

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.course.WorldId
import dev.kevin.kevputt.domain.game.Medal
import dev.kevin.kevputt.domain.game.Progress
import dev.kevin.kevputt.domain.game.Scoring
import dev.kevin.kevputt.domain.model.Records
import dev.kevin.kevputt.domain.usecase.ObserveSaveUseCase
import dev.kevin.kevputt.presentation.navigation.AppNavigator
import dev.kevin.kevputt.presentation.navigation.RoundStarter
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HoleTile(
    val id: String,
    val num: Int,
    val name: String,
    val par: Int,
    val best: Int?,
    val medal: Medal?,
    val star: Boolean,
)

data class IslandCard(
    val id: WorldId,
    val index: Int,
    val name: String,
    val subtitle: String,
    val open: Boolean,
    /** Île à terminer pour ouvrir celle-ci. */
    val previousName: String?,
    val stars: Int,
    val bestRound: Int?,
    val holes: List<HoleTile>,
)

data class IslandsUiState(
    val islands: List<IslandCard> = emptyList(),
    val isReplaceConfirmVisible: Boolean = false,
)

sealed interface IslandsEvent {
    data object BackClicked : IslandsEvent

    data class IslandClicked(
        val id: WorldId,
    ) : IslandsEvent

    data class HoleClicked(
        val id: String,
    ) : IslandsEvent

    data object ReplaceConfirmed : IslandsEvent

    data object ReplaceDismissed : IslandsEvent
}

class IslandsViewModel(
    observeSave: ObserveSaveUseCase,
    private val navigator: AppNavigator,
    private val starter: RoundStarter,
) : ViewModel() {
    val state: StateFlow<IslandsUiState> =
        combine(observeSave(), starter.guard.pending) { save, pending -> IslandsUiState(cards(save.records), pending != null) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, IslandsUiState(cards(observeSave().value.records)))

    fun onEvent(event: IslandsEvent) {
        when (event) {
            IslandsEvent.BackClicked -> navigator.back()
            is IslandsEvent.IslandClicked -> if (isOpen(event.id)) starter.island(event.id)
            is IslandsEvent.HoleClicked -> if (isOpen(Course.hole(event.id).world)) starter.hole(event.id)
            IslandsEvent.ReplaceConfirmed -> starter.guard.confirm()
            IslandsEvent.ReplaceDismissed -> starter.guard.dismiss()
        }
    }

    private fun isOpen(id: WorldId) =
        state.value.islands
            .first { it.id == id }
            .open

    private fun cards(rec: Records): List<IslandCard> =
        Course.worlds.mapIndexed { i, w ->
            IslandCard(
                id = w.id,
                index = i + 1,
                name = w.name,
                subtitle = w.subtitle,
                open = Progress.worldUnlocked(rec, w.id),
                previousName = Course.worlds.getOrNull(i - 1)?.name,
                stars = w.holes.count { it.id in rec.stars },
                bestRound = rec.bestRound[w.id.code],
                holes =
                    w.holes.map { h ->
                        val best = rec.best[h.id]
                        HoleTile(h.id, h.num, h.name, h.par, best, Scoring.medalFor(best, h.par), h.id in rec.stars)
                    },
            )
        }
}
