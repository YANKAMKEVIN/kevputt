package dev.kevin.kevputt.ui.play

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevputt.presentation.navigation.PlayLaunch
import dev.kevin.kevputt.presentation.play.Palettes
import dev.kevin.kevputt.presentation.play.PlayEvent
import dev.kevin.kevputt.presentation.play.PlayViewModel
import dev.kevin.kevputt.resources.Res
import dev.kevin.kevputt.resources.caddie_action
import dev.kevin.kevputt.resources.game_desc
import dev.kevin.kevputt.resources.hud_strokes
import dev.kevin.kevputt.ui.navigation.LocalEdgeSwipeBack
import dev.kevin.kevputt.ui.render.SceneFrame
import dev.kevin.kevputt.ui.render.SceneRenderer
import dev.kevin.kit.ui.ImmersiveMode
import dev.kevin.kit.ui.KeepScreenOn
import dev.kevin.kit.ui.PlatformBackHandler
import dev.kevin.kit.ui.edgeSwipeBack
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** Écran de jeu : la scène peinte, la visée au doigt, le HUD et les fenêtres de fin de trou et de pause. */
@Composable
fun PlayScreen(
    launch: PlayLaunch,
    viewModel: PlayViewModel = koinViewModel { parametersOf(launch) },
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    KeepScreenOn()
    ImmersiveMode()
    PlatformBackHandler(enabled = true) { viewModel.onEvent(PlayEvent.BackPressed) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.onEvent(PlayEvent.Backgrounded) }
    GameLoop(viewModel)
    Box(
        Modifier
            .fillMaxSize()
            .edgeSwipeBack(LocalEdgeSwipeBack.current && ui.holeEnd == null) { viewModel.onEvent(PlayEvent.BackPressed) }
            .testTag("ecran-jeu"),
    ) {
        Scene(viewModel, ui.canAim, ui.strokes)
        PlayOverlays(ui, viewModel::onEvent)
    }
}

/**
 * Boucle d'images calée sur l'écran. Elle s'arrête pendant la pause ; dans les parcours
 * automatisés, elle s'endort aussi dès que plus rien ne bouge (l'horloge des tests peut alors s'arrêter).
 */
@Composable
private fun GameLoop(vm: PlayViewModel) {
    LaunchedEffect(vm) {
        var last = 0L
        while (isActive) {
            val idle = vm.ui.value.paused || (vm.fast && !vm.isAnimating)
            if (idle) {
                val seen = vm.wake.value
                vm.wake.first { it != seen }
                last = 0L
                continue
            }
            withFrameNanos { now ->
                vm.frame(if (last == 0L) 0.0 else (now - last) / NANOS)
                last = now
            }
        }
    }
}

@Composable
private fun Scene(
    vm: PlayViewModel,
    canAim: Boolean,
    strokes: Int,
) {
    val renderer = remember { SceneRenderer() }
    val density = LocalDensity.current.density
    val caddie = stringResource(Res.string.caddie_action)
    val desc = stringResource(Res.string.game_desc)
    val count = pluralStringResource(Res.plurals.hud_strokes, strokes, strokes)
    Canvas(
        Modifier
            .fillMaxSize()
            .onSizeChanged { vm.resize(it.width / density.toDouble(), it.height / density.toDouble()) }
            .pointerInput(vm) { aimGestures(vm, density) }
            .semantics {
                contentDescription = desc
                stateDescription = count
                // Le caddie ne joue que balle au repos : l'action n'existe qu'à ce moment-là.
                if (canAim) {
                    customActions =
                        listOf(
                            CustomAccessibilityAction(caddie) {
                                vm.onEvent(PlayEvent.CaddieShot)
                                true
                            },
                        )
                }
            }.testTag("terrain"),
    ) {
        // Lu ici pour que chaque image redessine la scène (et seulement elle).
        vm.frame
        val round = vm.round
        val def = round.hole
        renderer.draw(
            this,
            SceneFrame(
                hole = round.compiled,
                pal = Palettes[def.world],
                camera = vm.camera,
                t = round.holeT,
                ball = round.ball.pos,
                sink = vm.sink,
                starTaken = round.ball.starTaken || round.card.star,
                aim = vm.aimView(),
                bumperHits = vm.bumperHits,
                ballColor = round.player.color,
                fx = vm.fx,
                quality = vm.settings.quality,
            ),
        )
    }
}

/** Visée au doigt (en dp) : poser, tirer vers l'arrière, lâcher. Un geste interrompu annule la visée. */
private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.aimGestures(
    vm: PlayViewModel,
    density: Float,
) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        vm.aimDown(down.position.x / density.toDouble(), down.position.y / density.toDouble())
        try {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                val x = change.position.x / density.toDouble()
                val y = change.position.y / density.toDouble()
                if (!change.pressed) {
                    vm.aimUp(x, y)
                    change.consume()
                    return@awaitEachGesture
                }
                vm.aimMove(x, y)
                change.consume()
            }
            vm.aimCancel()
        } catch (e: CancellationException) {
            vm.aimCancel()
            throw e
        }
    }
}

private const val NANOS = 1e9
