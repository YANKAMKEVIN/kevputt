package dev.kevin.kevputt.presentation.carnet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.game.Medal
import dev.kevin.kevputt.domain.game.Scoring
import dev.kevin.kevputt.domain.model.Records
import dev.kevin.kevputt.domain.usecase.ObserveSaveUseCase
import dev.kevin.kevputt.presentation.islands.HoleTile
import dev.kevin.kevputt.presentation.navigation.AppNavigator
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class CarnetWorld(
    val name: String,
    val holes: List<HoleTile>,
)

data class CarnetUiState(
    val stars: Int = 0,
    val totalHoles: Int = Course.holes.size,
    val holesInOne: Long = 0,
    val bestGrand: Int? = null,
    val totalPar: Int = Course.totalPar,
    val golds: Int = 0,
    val rounds: Long = 0,
    val shots: Long = 0,
    val worlds: List<CarnetWorld> = emptyList(),
)

class CarnetViewModel(
    observeSave: ObserveSaveUseCase,
    private val navigator: AppNavigator,
) : ViewModel() {
    val state: StateFlow<CarnetUiState> =
        observeSave()
            .map { toUiState(it.records) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(observeSave().value.records))

    fun onBack() {
        navigator.back()
    }

    private fun toUiState(r: Records) =
        CarnetUiState(
            stars = r.starCount,
            holesInOne = r.holesInOne,
            bestGrand = r.bestRound["grand"],
            golds = Course.holes.count { Scoring.medalFor(r.best[it.id], it.par) == Medal.OR },
            rounds = r.rounds,
            shots = r.shots,
            worlds =
                Course.worlds.map { w ->
                    CarnetWorld(
                        w.name,
                        w.holes.map { h ->
                            val best = r.best[h.id]
                            HoleTile(h.id, h.num, h.name, h.par, best, Scoring.medalFor(best, h.par), h.id in r.stars)
                        },
                    )
                },
        )
}
