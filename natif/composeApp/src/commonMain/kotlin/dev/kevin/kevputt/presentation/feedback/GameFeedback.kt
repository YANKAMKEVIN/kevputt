package dev.kevin.kevputt.presentation.feedback

import dev.kevin.kevputt.domain.course.WorldId
import dev.kevin.kevputt.domain.model.Settings
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer
import kotlin.random.Random

/** Noms des sons de la banque (rendue depuis le synthé du jeu web, voir natif/outils/sons.ts). */
object Sounds {
    const val PUTT = "putt"
    const val BUMPER = "champignon"
    const val LIP = "levre"
    const val SINK = "trou"
    const val WATER = "eau"
    const val STAR = "etoile"
    const val PORTAL = "portail"
    const val CLICK = "clic"
    const val CHEER = "bravo"

    /** Le web tire la hauteur du choc contre un muret au hasard : trois variantes rendues. */
    const val WALL_VARIANTS = 3

    fun wall(variant: Int) = "mur_$variant"

    fun music(world: WorldId) = "musique_${world.code}"

    val ALL: List<String> =
        listOf(PUTT, BUMPER, LIP, SINK, WATER, STAR, PORTAL, CLICK, CHEER) +
            (0 until WALL_VARIANTS).map(::wall) +
            WorldId.entries.map(::music)
}

/**
 * Sons et vibrations du jeu, selon les réglages (mêmes bus que le web : effets = général × bruitages,
 * musique = général × musique × 0,5).
 */
class GameFeedback(
    private val sounds: SoundPlayer,
    private val haptics: Haptics,
    private val settings: () -> Settings,
    private val random: Random = Random.Default,
) {
    /** Musique de l'île en cours (aucune sur les menus, comme sur le web). */
    var musicWorld: WorldId? = null
        private set

    private fun sfx(
        name: String,
        intensity: Double = 1.0,
    ) {
        val s = settings()
        val k = intensity.coerceIn(MIN_INTENSITY, 1.0)
        sounds.play(name, (s.master * s.sfx * k).toFloat())
    }

    /** Coup de putter, plus fort avec la puissance ; effleurement haptique. */
    fun putt(power: Double) {
        sfx(Sounds.PUTT, PUTT_BASE + power * PUTT_GAIN)
        if (settings().vibration) haptics.tick()
    }

    fun wall(force: Double) = sfx(Sounds.wall(random.nextInt(Sounds.WALL_VARIANTS)), force)

    fun bumper() {
        sfx(Sounds.BUMPER)
        if (settings().vibration) haptics.click()
    }

    fun lip() = sfx(Sounds.LIP)

    fun sink() = sfx(Sounds.SINK)

    fun water() = sfx(Sounds.WATER)

    fun star() = sfx(Sounds.STAR)

    fun portal() = sfx(Sounds.PORTAL)

    fun cheer() {
        sfx(Sounds.CHEER)
        if (settings().vibration) haptics.success()
    }

    fun ui() = sfx(Sounds.CLICK)

    /** Change de musique (null : silence) et suit le volume des réglages. */
    fun music(world: WorldId?) {
        musicWorld = world
        refreshMusic()
    }

    fun refreshMusic() {
        val s = settings()
        val v = (s.master * s.music * MUSIC_BUS).toFloat()
        val w = musicWorld
        if (w == null || v <= 0f) sounds.stopLoop() else sounds.loop(Sounds.music(w), v)
    }

    fun suspend(background: Boolean) = sounds.suspendAll(background)

    private companion object {
        const val MIN_INTENSITY = 0.15
        const val PUTT_BASE = 0.4
        const val PUTT_GAIN = 0.6
        const val MUSIC_BUS = 0.5
    }
}
