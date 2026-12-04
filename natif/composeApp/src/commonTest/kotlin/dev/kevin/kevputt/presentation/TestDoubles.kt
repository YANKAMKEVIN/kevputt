package dev.kevin.kevputt.presentation

import dev.kevin.kevputt.data.repository.CurrentRoundRepositoryImpl
import dev.kevin.kevputt.data.repository.SaveRepositoryImpl
import dev.kevin.kevputt.domain.usecase.FinishRoundUseCase
import dev.kevin.kevputt.domain.usecase.KeepRoundUseCase
import dev.kevin.kevputt.domain.usecase.LoadRoundUseCase
import dev.kevin.kevputt.domain.usecase.ObserveSaveUseCase
import dev.kevin.kevputt.domain.usecase.RecordHoleUseCase
import dev.kevin.kevputt.domain.usecase.RenamePlayerUseCase
import dev.kevin.kevputt.domain.usecase.ResetProgressUseCase
import dev.kevin.kevputt.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kevputt.presentation.feedback.GameFeedback
import dev.kevin.kevputt.presentation.navigation.AppNavigator
import dev.kevin.kevputt.presentation.navigation.PlayLaunch
import dev.kevin.kevputt.presentation.navigation.RoundStarter
import dev.kevin.kevputt.presentation.play.PlayDeps
import dev.kevin.kevputt.presentation.play.PlayViewModel
import dev.kevin.kevputt.presentation.session.PlayerSession
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.random.Random

class RecordingSounds : SoundPlayer {
    val played = mutableListOf<Pair<String, Float>>()
    val loaded = mutableMapOf<String, ByteArray>()
    var looping: Pair<String, Float>? = null
    var suspended = false

    val names: List<String> get() = played.map { it.first }

    override suspend fun load(sounds: Map<String, ByteArray>) {
        loaded += sounds
    }

    override fun play(
        name: String,
        volume: Float,
    ) {
        played += name to volume
    }

    override fun loop(
        name: String,
        volume: Float,
    ) {
        looping = name to volume
    }

    override fun stopLoop() {
        looping = null
    }

    override fun suspendAll(suspended: Boolean) {
        this.suspended = suspended
    }
}

class RecordingHaptics : Haptics {
    val calls = mutableListOf<String>()

    override fun tick() {
        calls += "tick"
    }

    override fun click() {
        calls += "click"
    }

    override fun thud(strength: Float) {
        calls += "thud"
    }

    override fun success() {
        calls += "success"
    }

    override fun failure() {
        calls += "failure"
    }
}

/** L'appli entière branchée sur une sauvegarde en mémoire (vrais dépôts, vrais cas d'usage). */
class TestEnv(
    val store: MemoryStore = MemoryStore(),
    val config: AppConfig = AppConfig(version = "test"),
) {
    var now = 1_000L
    val saveRepo = SaveRepositoryImpl(store) { now }
    val roundRepo = CurrentRoundRepositoryImpl(store)
    val observe = ObserveSaveUseCase(saveRepo)
    val loadRound = LoadRoundUseCase(roundRepo)
    val keepRound = KeepRoundUseCase(roundRepo)
    val recordHole = RecordHoleUseCase(saveRepo)
    val finishRound = FinishRoundUseCase(saveRepo, roundRepo)
    val updateSettings = UpdateSettingsUseCase(saveRepo)
    val rename = RenamePlayerUseCase(saveRepo)
    val reset = ResetProgressUseCase(saveRepo, roundRepo)
    val navigator = AppNavigator()
    val session = PlayerSession()
    val starter = RoundStarter(loadRound, navigator)
    val sounds = RecordingSounds()
    val haptics = RecordingHaptics()
    val feedback = GameFeedback(sounds, haptics, { observe().value.settings }, Random(1))

    fun playDeps(caddie: CoroutineDispatcher = Dispatchers.Main) =
        PlayDeps(observe, loadRound, keepRound, recordHole, finishRound, session, navigator, feedback, config, caddie)

    fun play(launch: PlayLaunch) = PlayViewModel(launch, playDeps())
}

/** Exécute un test avec un fil principal de test (les ViewModels lancent leurs tâches sur Dispatchers.Main). */
@OptIn(ExperimentalCoroutinesApi::class)
fun withMain(block: () -> Unit) {
    Dispatchers.setMain(UnconfinedTestDispatcher())
    try {
        block()
    } finally {
        Dispatchers.resetMain()
    }
}
