package dev.kevin.kevputt.domain

import dev.kevin.kevputt.data.repository.CurrentRoundRepositoryImpl
import dev.kevin.kevputt.data.repository.SaveRepositoryImpl
import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.course.WorldId
import dev.kevin.kevputt.domain.game.Advance
import dev.kevin.kevputt.domain.game.HoleCard
import dev.kevin.kevputt.domain.game.PlayerSetup
import dev.kevin.kevputt.domain.game.Round
import dev.kevin.kevputt.domain.game.RoundConfig
import dev.kevin.kevputt.domain.game.RoundMode
import dev.kevin.kevputt.domain.model.GuideLength
import dev.kevin.kevputt.domain.usecase.FinishRoundUseCase
import dev.kevin.kevputt.domain.usecase.KeepRoundUseCase
import dev.kevin.kevputt.domain.usecase.LoadRoundUseCase
import dev.kevin.kevputt.domain.usecase.ObserveSaveUseCase
import dev.kevin.kevputt.domain.usecase.RecordHoleUseCase
import dev.kevin.kevputt.domain.usecase.RenamePlayerUseCase
import dev.kevin.kevputt.domain.usecase.ResetProgressUseCase
import dev.kevin.kevputt.domain.usecase.UpdateSettingsUseCase
import dev.kevin.kit.save.MemoryStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UseCasesTest {
    private val store = MemoryStore()
    private val save = SaveRepositoryImpl(store) { 42L }
    private val current = CurrentRoundRepositoryImpl(store)
    private val ids =
        Course
            .world(WorldId.VERGER)
            .holes
            .take(2)
            .map { it.id }

    private fun round(players: Int = 2) =
        Round(RoundConfig(RoundMode.ILE, ids, List(players) { PlayerSetup("J$it", Round.PLAYER_COLORS[it]) }))

    @Test
    fun laPhotoApresLeTrouCorrespondAuTrouSuivant() {
        val r = round()
        r.finishHoleForCurrentPlayer()
        val toNextPlayer = assertNotNull(r.snapshotAfterHole())
        assertEquals(Advance.NEXT_PLAYER, r.advance())
        assertEquals(r.snapshot(), toNextPlayer)
        r.finishHoleForCurrentPlayer()
        val toNextHole = assertNotNull(r.snapshotAfterHole())
        assertEquals(Advance.NEXT_HOLE, r.advance())
        assertEquals(r.snapshot(), toNextHole)
        assertNotNull(Round.restore(toNextHole))
        r.finishHoleForCurrentPlayer()
        r.advance()
        r.finishHoleForCurrentPlayer()
        assertNull(r.snapshotAfterHole(), "dernier trou du dernier joueur : partie finie")
        assertFailsWith<IllegalStateException> { round().snapshotAfterHole() }
    }

    @Test
    fun carnetPartieEtReglages() {
        val observe = ObserveSaveUseCase(save)
        val out = RecordHoleUseCase(save)(ids[0], HoleCard(1, star = true, done = true))
        assertTrue(out.holeInOne && out.newStar && out.newBest)
        assertEquals(1, observe().value.records.holesInOne)

        val keep = KeepRoundUseCase(current)
        val load = LoadRoundUseCase(current)
        assertFalse(load.exists())
        assertNull(load())
        val r = round()
        r.playShortShot()
        keep(r.snapshot())
        assertTrue(load.exists())
        assertTrue(load.observe().value)
        assertEquals(r.ball.pos, assertNotNull(load()).ball.pos)
        keep(null)
        assertFalse(load.exists())

        val solo = round(1)
        do solo.finishHoleForCurrentPlayer() while (solo.advance() != Advance.OVER)
        keep(round().snapshot())
        assertTrue(FinishRoundUseCase(save, current)(solo))
        assertFalse(load.exists(), "la partie finie est oubliée")
        assertEquals(1, observe().value.records.rounds)

        UpdateSettingsUseCase(save).invoke { it.copy(guide = GuideLength.AUCUN) }
        assertEquals(GuideLength.AUCUN, observe().value.settings.guide)

        val rename = RenamePlayerUseCase(save)
        rename(1, "Awa la championne")
        rename(2, "")
        assertEquals(listOf("Kev", "Awa la champ", "Joueur 3", "Joueur 4"), observe().value.names)
        assertFailsWith<IllegalArgumentException> { rename(4, "x") }

        keep(round().snapshot())
        ResetProgressUseCase(save, current)()
        assertEquals(0, observe().value.records.rounds)
        assertFalse(load.exists())
    }

    @Test
    fun unePhotoQuiNeSeReprendPlusEstOubliee() {
        val r = round()
        val snap = assertNotNull(r.snapshot())
        current.save(snap.copy(holeIndex = 7))
        assertNull(LoadRoundUseCase(current)())
        assertNull(current.load())
    }
}
