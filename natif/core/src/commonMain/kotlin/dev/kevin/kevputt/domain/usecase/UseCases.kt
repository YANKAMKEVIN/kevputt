package dev.kevin.kevputt.domain.usecase

import dev.kevin.kevputt.domain.game.HoleCard
import dev.kevin.kevputt.domain.game.HoleOutcome
import dev.kevin.kevputt.domain.game.Progress
import dev.kevin.kevputt.domain.game.Round
import dev.kevin.kevputt.domain.game.RoundSnapshot
import dev.kevin.kevputt.domain.model.SaveData
import dev.kevin.kevputt.domain.model.Settings
import dev.kevin.kevputt.domain.repository.CurrentRoundRepository
import dev.kevin.kevputt.domain.repository.SaveRepository
import kotlinx.coroutines.flow.StateFlow

/** Le carnet et les réglages, observables. */
class ObserveSaveUseCase(
    private val save: SaveRepository,
) {
    operator fun invoke(): StateFlow<SaveData> = save.data
}

/** Inscrit au carnet le résultat d'un joueur sur un trou. */
class RecordHoleUseCase(
    private val save: SaveRepository,
) {
    operator fun invoke(
        holeId: String,
        card: HoleCard,
    ): HoleOutcome {
        var outcome = HoleOutcome()
        save.update { data ->
            val (records, out) = Progress.recordHole(data.records, holeId, card)
            outcome = out
            data.copy(records = records)
        }
        return outcome
    }
}

/** Fin de partie : compte la partie, garde la meilleure carte et oublie la partie en cours. Vrai si record. */
class FinishRoundUseCase(
    private val save: SaveRepository,
    private val current: CurrentRoundRepository,
) {
    operator fun invoke(round: Round): Boolean {
        var record = false
        save.update { data ->
            val (records, isRecord) = Progress.recordRound(data.records, round)
            record = isRecord
            data.copy(records = records)
        }
        current.clear()
        return record
    }
}

/** Met de côté la partie en cours (ou l'oublie si elle est finie). */
class KeepRoundUseCase(
    private val current: CurrentRoundRepository,
) {
    operator fun invoke(snapshot: RoundSnapshot?) {
        if (snapshot == null) current.clear() else current.save(snapshot)
    }
}

/** La partie mise de côté, s'il y en a une qui se reprend encore. */
class LoadRoundUseCase(
    private val current: CurrentRoundRepository,
) {
    operator fun invoke(): Round? {
        val snap = current.load() ?: return null
        return Round.restore(snap) ?: run {
            current.clear()
            null
        }
    }

    fun exists(): Boolean = current.hasSaved.value

    /** Suit la présence d'une partie à reprendre (bouton « Reprendre » du titre). */
    fun observe(): StateFlow<Boolean> = current.hasSaved
}

class UpdateSettingsUseCase(
    private val save: SaveRepository,
) {
    operator fun invoke(transform: (Settings) -> Settings) {
        save.update { it.copy(settings = transform(it.settings)) }
    }
}

/** Renomme un joueur ; un nom vide redevient « Joueur N », comme sur le web. */
class RenamePlayerUseCase(
    private val save: SaveRepository,
) {
    operator fun invoke(
        index: Int,
        name: String,
    ) {
        require(index in 0 until SaveData.DEFAULT_NAMES.size) { "Joueur inconnu" }
        val clean = name.take(SaveData.NAME_MAX).ifEmpty { "Joueur ${index + 1}" }
        save.update { data ->
            val names = data.names.toMutableList()
            while (names.size <= index) names += SaveData.DEFAULT_NAMES[names.size]
            names[index] = clean
            data.copy(names = names)
        }
    }
}

/** Efface toute la progression, et la partie en cours avec. */
class ResetProgressUseCase(
    private val save: SaveRepository,
    private val current: CurrentRoundRepository,
) {
    operator fun invoke() {
        save.reset()
        current.clear()
    }
}
