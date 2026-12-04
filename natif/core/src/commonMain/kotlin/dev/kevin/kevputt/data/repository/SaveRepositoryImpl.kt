package dev.kevin.kevputt.data.repository

import dev.kevin.kevputt.data.save.KevputtSaveFormat
import dev.kevin.kevputt.domain.model.SaveData
import dev.kevin.kevputt.domain.repository.SaveRepository
import dev.kevin.kit.save.KeyValueStore
import dev.kevin.kit.save.SaveEnvelope
import dev.kevin.kit.save.SaveSource
import dev.kevin.kit.save.VersionedSave
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.updateAndGet

/** Même clé que le jeu web : `kevputt.save` (et `kevputt.save.bak` pour la copie de secours). */
const val SAVE_KEY = "kevputt.save"

class SaveRepositoryImpl(
    store: KeyValueStore,
    private val clock: () -> Long,
) : SaveRepository {
    private val save = VersionedSave(store, KevputtSaveFormat(clock), SAVE_KEY, SaveEnvelope.VersionedBase36)
    private val loaded = save.load()
    private val state = MutableStateFlow(loaded.data)

    /** D'où vient la sauvegarde chargée au démarrage (principale, secours ou neuve). */
    val source: SaveSource = loaded.source

    override val data: StateFlow<SaveData> = state.asStateFlow()

    override fun update(transform: (SaveData) -> SaveData): Boolean {
        val next = state.updateAndGet { transform(it).copy(updatedAt = clock()) }
        return save.write(next)
    }

    override fun reset() {
        save.erase()
        state.value = save.load().data
    }
}
