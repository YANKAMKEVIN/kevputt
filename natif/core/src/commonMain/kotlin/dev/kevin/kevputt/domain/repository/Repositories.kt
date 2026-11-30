package dev.kevin.kevputt.domain.repository

import dev.kevin.kevputt.domain.game.RoundSnapshot
import dev.kevin.kevputt.domain.model.SaveData
import kotlinx.coroutines.flow.StateFlow

/** Le carnet et les réglages de l'appareil (sauvegarde principale, compatible avec le jeu web). */
interface SaveRepository {
    val data: StateFlow<SaveData>

    /** Applique une modification et l'écrit ; faux si le système a refusé l'écriture (la partie continue en mémoire). */
    fun update(transform: (SaveData) -> SaveData): Boolean

    /** Efface toute la progression. */
    fun reset()
}

/** La partie en cours, mise de côté entre deux coups pour survivre à la fermeture de l'appli. */
interface CurrentRoundRepository {
    /** Vrai tant qu'une partie attend d'être reprise. */
    val hasSaved: StateFlow<Boolean>

    fun load(): RoundSnapshot?

    fun save(snapshot: RoundSnapshot)

    fun clear()
}
