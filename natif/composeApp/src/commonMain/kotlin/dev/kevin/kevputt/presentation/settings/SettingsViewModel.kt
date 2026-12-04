package dev.kevin.kevputt.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevputt.domain.model.GuideLength
import dev.kevin.kevputt.domain.model.Quality
import dev.kevin.kevputt.domain.model.Settings
import dev.kevin.kevputt.domain.usecase.ObserveSaveUseCase
import dev.kevin.kevputt.domain.usecase.ResetProgressUseCase
import dev.kevin.kevputt.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevputt.presentation.navigation.AppNavigator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlin.math.roundToInt

data class SettingsUiState(
    val master: Float = 0.8f,
    val music: Float = 0.45f,
    val sfx: Float = 0.85f,
    val guide: GuideLength = GuideLength.LONG,
    val quality: Quality = Quality.AUTO,
    val vibration: Boolean = true,
    val calm: Boolean = false,
    /** Premier toucher sur « Effacer la progression » : le second efface. */
    val isWipeArmed: Boolean = false,
)

enum class Volume { MASTER, MUSIC, SFX }

sealed interface SettingsEvent {
    data class VolumeChanged(
        val which: Volume,
        val value: Float,
    ) : SettingsEvent

    data class GuideSelected(
        val guide: GuideLength,
    ) : SettingsEvent

    data class QualitySelected(
        val quality: Quality,
    ) : SettingsEvent

    data object VibrationToggled : SettingsEvent

    data object CalmToggled : SettingsEvent

    data object WipeClicked : SettingsEvent

    data object BackClicked : SettingsEvent
}

class SettingsViewModel(
    observeSave: ObserveSaveUseCase,
    private val updateSettings: UpdateSettingsUseCase,
    private val resetProgress: ResetProgressUseCase,
    private val navigator: AppNavigator,
) : ViewModel() {
    private val armed = MutableStateFlow(false)

    val state: StateFlow<SettingsUiState> =
        combine(observeSave(), armed) { save, a -> toUiState(save.settings, a) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(observeSave().value.settings, false))

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.VolumeChanged -> {
                val v = step(event.value)
                updateSettings {
                    when (event.which) {
                        Volume.MASTER -> it.copy(master = v)
                        Volume.MUSIC -> it.copy(music = v)
                        Volume.SFX -> it.copy(sfx = v)
                    }
                }
            }
            is SettingsEvent.GuideSelected -> updateSettings { it.copy(guide = event.guide) }
            is SettingsEvent.QualitySelected -> updateSettings { it.copy(quality = event.quality) }
            SettingsEvent.VibrationToggled -> updateSettings { it.copy(vibration = !it.vibration) }
            SettingsEvent.CalmToggled -> updateSettings { it.copy(calm = !it.calm) }
            SettingsEvent.WipeClicked ->
                if (armed.value) {
                    resetProgress()
                    armed.value = false
                    navigator.back()
                } else {
                    armed.value = true
                }
            SettingsEvent.BackClicked -> navigator.back()
        }
    }

    private fun toUiState(
        s: Settings,
        wipeArmed: Boolean,
    ) = SettingsUiState(
        master = s.master.toFloat(),
        music = s.music.toFloat(),
        sfx = s.sfx.toFloat(),
        guide = s.guide,
        quality = s.quality,
        vibration = s.vibration,
        calm = s.calm,
        isWipeArmed = wipeArmed,
    )

    private companion object {
        /** Curseurs du web : de 0 à 1 par pas de 0,05. */
        const val STEPS = 20

        fun step(v: Float): Double = (v.coerceIn(0f, 1f) * STEPS).roundToInt() / STEPS.toDouble()
    }
}
