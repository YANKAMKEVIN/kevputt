package dev.kevin.kevputt.presentation

import dev.kevin.kevputt.domain.usecase.ObserveSaveUseCase
import dev.kevin.kevputt.presentation.feedback.GameFeedback
import dev.kevin.kevputt.presentation.feedback.Sounds
import dev.kevin.kit.ui.SoundPlayer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Vie de l'appli hors écrans : charge la banque de sons, suit le volume de la musique,
 * coupe le son quand l'appli passe en arrière-plan.
 */
class AppController(
    private val observeSave: ObserveSaveUseCase,
    private val feedback: GameFeedback,
    private val sounds: SoundPlayer,
) {
    var isLoaded: Boolean = false
        private set

    /** Charge les sons (un fichier illisible est ignoré : le jeu reste jouable en silence). */
    suspend fun loadSounds(read: suspend (path: String) -> ByteArray) {
        val bank = LinkedHashMap<String, ByteArray>()
        for (name in Sounds.ALL) {
            try {
                bank[name] = read(soundPath(name))
            } catch (e: CancellationException) {
                throw e
            } catch (
                @Suppress("TooGenericExceptionCaught") e: Exception,
            ) {
                println("Son introuvable : $name (${e.message})")
            }
        }
        sounds.load(bank)
        isLoaded = true
        feedback.refreshMusic()
    }

    /** Suit le volume de la musique au gré des réglages (suspend tant que l'appli vit). */
    suspend fun followMusic() {
        observeSave()
            .map { it.settings.master to it.settings.music }
            .distinctUntilChanged()
            .collect { feedback.refreshMusic() }
    }

    fun onBackground(background: Boolean) = feedback.suspend(background)

    fun uiTap() = feedback.ui()

    companion object {
        fun soundPath(name: String) = "files/sons/$name.wav"
    }
}
