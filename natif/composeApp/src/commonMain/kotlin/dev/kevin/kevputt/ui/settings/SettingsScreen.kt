package dev.kevin.kevputt.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevputt.domain.model.GuideLength
import dev.kevin.kevputt.domain.model.Quality
import dev.kevin.kevputt.presentation.settings.SettingsEvent
import dev.kevin.kevputt.presentation.settings.SettingsUiState
import dev.kevin.kevputt.presentation.settings.SettingsViewModel
import dev.kevin.kevputt.presentation.settings.Volume
import dev.kevin.kevputt.resources.Res
import dev.kevin.kevputt.resources.calm
import dev.kevin.kevputt.resources.guide
import dev.kevin.kevputt.resources.guide_aucun
import dev.kevin.kevputt.resources.guide_court
import dev.kevin.kevputt.resources.guide_long
import dev.kevin.kevputt.resources.percent
import dev.kevin.kevputt.resources.quality
import dev.kevin.kevputt.resources.quality_auto
import dev.kevin.kevputt.resources.quality_basse
import dev.kevin.kevputt.resources.quality_haute
import dev.kevin.kevputt.resources.settings_title
import dev.kevin.kevputt.resources.state_off
import dev.kevin.kevputt.resources.state_on
import dev.kevin.kevputt.resources.vibration
import dev.kevin.kevputt.resources.vol_master
import dev.kevin.kevputt.resources.vol_music
import dev.kevin.kevputt.resources.vol_sfx
import dev.kevin.kevputt.resources.wipe
import dev.kevin.kevputt.resources.wipe_confirm
import dev.kevin.kevputt.ui.components.ButtonStyle
import dev.kevin.kevputt.ui.components.LocalUiFeedback
import dev.kevin.kevputt.ui.components.MenuScaffold
import dev.kevin.kevputt.ui.components.PaperButton
import dev.kevin.kevputt.ui.components.PaperCard
import dev.kevin.kevputt.ui.components.Segmented
import dev.kevin.kevputt.ui.theme.KevColors
import dev.kevin.kevputt.ui.theme.KevPuttTheme
import dev.kevin.kevputt.ui.theme.KevTheme
import dev.kevin.kevputt.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SettingsScreenContent(state, viewModel::onEvent)
}

/** Réglages : trois volumes, guide de visée, qualité d'image, vibrations, animations réduites, effacement. */
@Composable
fun SettingsScreenContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    MenuScaffold(stringResource(Res.string.settings_title), { onEvent(SettingsEvent.BackClicked) }, "ecran-reglages") {
        PaperCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                VolumeSlider(
                    stringResource(Res.string.vol_master),
                    state.master,
                    "general",
                ) { onEvent(SettingsEvent.VolumeChanged(Volume.MASTER, it)) }
                VolumeSlider(
                    stringResource(Res.string.vol_music),
                    state.music,
                    "musique",
                ) { onEvent(SettingsEvent.VolumeChanged(Volume.MUSIC, it)) }
                VolumeSlider(
                    stringResource(Res.string.vol_sfx),
                    state.sfx,
                    "bruitages",
                ) { onEvent(SettingsEvent.VolumeChanged(Volume.SFX, it)) }
            }
        }
        PaperCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.ml)) {
                Text(stringResource(Res.string.guide), style = KevTheme.type.label)
                Segmented(
                    options =
                        listOf(
                            stringResource(Res.string.guide_long) to GuideLength.LONG,
                            stringResource(Res.string.guide_court) to GuideLength.COURT,
                            stringResource(Res.string.guide_aucun) to GuideLength.AUCUN,
                        ),
                    selected = state.guide,
                    onSelect = { onEvent(SettingsEvent.GuideSelected(it)) },
                    tagPrefix = "guide",
                )
                Text(stringResource(Res.string.quality), style = KevTheme.type.label)
                Segmented(
                    options =
                        listOf(
                            stringResource(Res.string.quality_auto) to Quality.AUTO,
                            stringResource(Res.string.quality_basse) to Quality.BASSE,
                            stringResource(Res.string.quality_haute) to Quality.HAUTE,
                        ),
                    selected = state.quality,
                    onSelect = { onEvent(SettingsEvent.QualitySelected(it)) },
                    tagPrefix = "qualite",
                )
                Toggle(stringResource(Res.string.vibration), state.vibration, "vibrations") { onEvent(SettingsEvent.VibrationToggled) }
                Toggle(stringResource(Res.string.calm), state.calm, "calme") { onEvent(SettingsEvent.CalmToggled) }
            }
        }
        PaperCard(Modifier.fillMaxWidth()) {
            PaperButton(
                stringResource(if (state.isWipeArmed) Res.string.wipe_confirm else Res.string.wipe),
                { onEvent(SettingsEvent.WipeClicked) },
                Modifier.fillMaxWidth().testTag("effacer"),
                if (state.isWipeArmed) ButtonStyle.PRIMARY else ButtonStyle.NORMAL,
                small = true,
            )
        }
    }
}

@Composable
private fun VolumeSlider(
    label: String,
    value: Float,
    tag: String,
    onChange: (Float) -> Unit,
) {
    val feedback = LocalUiFeedback.current
    val percent = stringResource(Res.string.percent, (value * PERCENT).roundToInt())
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            Text(label, style = KevTheme.type.label, modifier = Modifier.weight(1f))
            Text(percent, style = KevTheme.type.bodySmall)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            onValueChangeFinished = feedback,
            valueRange = 0f..1f,
            steps = STEPS,
            colors =
                SliderDefaults.colors(
                    thumbColor = KevColors.Accent,
                    activeTrackColor = KevColors.Accent,
                    inactiveTrackColor = KevColors.PaperEdge,
                    activeTickColor = KevColors.Transparent,
                    inactiveTickColor = KevColors.Transparent,
                ),
            modifier =
                Modifier.testTag("volume-$tag").semantics {
                    contentDescription = label
                    stateDescription = percent
                },
        )
    }
}

@Composable
private fun Toggle(
    label: String,
    checked: Boolean,
    tag: String,
    onToggle: () -> Unit,
) {
    val feedback = LocalUiFeedback.current
    val state = stringResource(if (checked) Res.string.state_on else Res.string.state_off)
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(checked, role = Role.Switch) {
                    feedback()
                    onToggle()
                }.semantics { stateDescription = state }
                .testTag("interrupteur-$tag"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Text(label, style = KevTheme.type.label, modifier = Modifier.weight(1f))
        Switch(
            modifier = Modifier.clearAndSetSemantics {},
            checked = checked,
            onCheckedChange = null,
            colors =
                SwitchDefaults.colors(
                    checkedThumbColor = KevColors.Paper,
                    checkedTrackColor = KevColors.Ink,
                    uncheckedThumbColor = KevColors.PaperEdge,
                    uncheckedTrackColor = KevColors.Paper2,
                    uncheckedBorderColor = KevColors.PaperEdge,
                ),
        )
    }
}

/** De 0 à 1 par pas de 0,05, comme les curseurs du web. */
private const val STEPS = 19
private const val PERCENT = 100

@Preview
@Composable
private fun SettingsScreenPreview() {
    KevPuttTheme { SettingsScreenContent(SettingsUiState(isWipeArmed = true), onEvent = {}) }
}
