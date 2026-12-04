package dev.kevin.kevputt.presentation.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate

/**
 * Garde-fou avant de lancer une nouvelle partie : une seule partie est mise de côté à la fois,
 * donc en démarrer une autre efface celle en cours. Si une partie attend, le lancement attend que
 * le joueur confirme ; sinon il part tout de suite.
 */
class GameStartGuard(
    private val hasSavedRound: () -> Boolean,
    private val start: (PlayLaunch) -> Unit,
) {
    private val _pending = MutableStateFlow<PlayLaunch?>(null)

    /** Le lancement qui attend la confirmation du joueur, ou `null`. */
    val pending: StateFlow<PlayLaunch?> = _pending.asStateFlow()

    fun request(launch: PlayLaunch) {
        if (launch != PlayLaunch.Resume && hasSavedRound()) _pending.value = launch else start(launch)
    }

    fun confirm() {
        _pending.getAndUpdate { null }?.let(start)
    }

    fun dismiss() {
        _pending.value = null
    }
}
