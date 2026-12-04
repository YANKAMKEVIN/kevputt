package dev.kevin.kevputt.data.repository

import dev.kevin.kevputt.data.save.RoundSnapshotFormat
import dev.kevin.kevputt.domain.game.RoundSnapshot
import dev.kevin.kevputt.domain.repository.CurrentRoundRepository
import dev.kevin.kit.save.KeyValueStore
import dev.kevin.kit.save.SaveEnvelope
import dev.kevin.kit.save.VersionedSave
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Clé de la partie en cours (absente du jeu web). */
const val ROUND_KEY = "kevputt.partie"

class CurrentRoundRepositoryImpl(
    store: KeyValueStore,
) : CurrentRoundRepository {
    private val save = VersionedSave(store, RoundSnapshotFormat, ROUND_KEY, SaveEnvelope.VersionedBase36)
    private val saved = MutableStateFlow(load() != null)

    override val hasSaved: StateFlow<Boolean> = saved.asStateFlow()

    override fun load(): RoundSnapshot? = save.load().data

    override fun save(snapshot: RoundSnapshot) {
        save.write(snapshot)
        saved.value = true
    }

    override fun clear() {
        save.erase()
        saved.value = false
    }
}
