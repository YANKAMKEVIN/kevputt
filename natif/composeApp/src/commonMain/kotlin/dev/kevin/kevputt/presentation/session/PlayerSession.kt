package dev.kevin.kevputt.presentation.session

import dev.kevin.kevputt.domain.game.PlayerSetup
import dev.kevin.kevputt.domain.game.Round
import dev.kevin.kevputt.domain.model.SaveData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Nombre de joueurs de la prochaine partie : gardé le temps de la session, comme sur le web (1 au lancement). */
class PlayerSession {
    private val _count = MutableStateFlow(1)
    val count: StateFlow<Int> = _count.asStateFlow()

    fun setCount(n: Int) {
        _count.value = n.coerceIn(1, Round.MAX_PLAYERS)
    }

    /** Les joueurs de la prochaine partie, avec leurs noms mémorisés et la couleur de leur balle. */
    fun players(names: List<String>): List<PlayerSetup> =
        List(_count.value) { i ->
            PlayerSetup(names.getOrNull(i) ?: SaveData.DEFAULT_NAMES[i], Round.PLAYER_COLORS[i])
        }
}
