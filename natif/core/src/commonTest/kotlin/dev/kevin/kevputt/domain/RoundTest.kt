package dev.kevin.kevputt.domain

import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.course.WorldId
import dev.kevin.kevputt.domain.game.Advance
import dev.kevin.kevputt.domain.game.Phase
import dev.kevin.kevputt.domain.game.PlayerSetup
import dev.kevin.kevputt.domain.game.Progress
import dev.kevin.kevputt.domain.game.Round
import dev.kevin.kevputt.domain.game.RoundConfig
import dev.kevin.kevputt.domain.game.RoundMode
import dev.kevin.kevputt.domain.game.Settled
import dev.kevin.kevputt.domain.geometry.Vec
import dev.kevin.kevputt.domain.model.Records
import dev.kevin.kevputt.domain.physics.Physics
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RoundTest {
    private val verger = Course.world(WorldId.VERGER).holes.map { it.id }

    private fun players(n: Int) = List(n) { PlayerSetup("J${it + 1}", Round.PLAYER_COLORS[it % Round.PLAYER_COLORS.size]) }

    @Test
    fun refuseLesConfigurationsInvalides() {
        assertFailsWith<IllegalArgumentException> { Round(RoundConfig(RoundMode.TROU, emptyList(), players(1))) }
        assertFailsWith<IllegalArgumentException> { Round(RoundConfig(RoundMode.TROU, verger.take(1), players(5))) }
        assertFailsWith<IllegalArgumentException> { Round(RoundConfig(RoundMode.TROU, listOf("nulle-part"), players(1))) }
    }

    @Test
    fun unCoupTropFaibleEstRefuse() {
        val r = Round(RoundConfig(RoundMode.TROU, verger.take(1), players(1)))
        assertFalse(r.shoot(0.0, Physics.MIN_SHOT_POWER / 2))
        assertEquals(0, r.card.strokes)
        assertTrue(r.shoot(0.0, 0.2))
        assertFalse(r.shoot(0.0, 0.2), "pas de second coup pendant que la balle roule")
        assertNull(r.snapshot(), "pas de photo pendant que la balle roule")
    }

    @Test
    fun deuxJoueursJouentChacunLeurTourPuisChangentDeTrou() {
        val r = Round(RoundConfig(RoundMode.ILE, verger.take(2), players(2)))
        r.finishHoleForCurrentPlayer()
        assertEquals(1, r.nextPlayerIndex())
        assertFalse(r.holeFinishedByAll)
        assertEquals(Advance.NEXT_PLAYER, r.advance())
        assertEquals(1, r.playerIndex)
        assertEquals(r.hole.tee, r.ball.pos)
        r.finishHoleForCurrentPlayer()
        assertTrue(r.holeFinishedByAll)
        assertEquals(1, r.nextPlayerIndex())
        assertEquals(Advance.NEXT_HOLE, r.advance())
        assertEquals(1, r.holeIndex)
        assertEquals(0.0, r.holeT)
        r.finishHoleForCurrentPlayer()
        r.advance()
        r.finishHoleForCurrentPlayer()
        assertTrue(r.isLastHole)
        assertEquals(Advance.OVER, r.advance())
        assertEquals(Phase.OVER, r.phase)
        val t = r.totals()
        assertEquals(2, t.size)
        assertEquals(Course.hole(verger[0]).par + Course.hole(verger[1]).par, t[0].par)
        assertEquals(2, r.ranking().size)
        assertEquals(2, r.cards().size)
        assertTrue(r.card(1, 1).done)
    }

    @Test
    fun advanceExigeUnTrouTermine() {
        val r = Round(RoundConfig(RoundMode.TROU, verger.take(1), players(1)))
        assertFailsWith<IllegalStateException> { r.advance() }
    }

    @Test
    fun laBalleEstRamasseeAParPlusQuatre() {
        val r = Round(RoundConfig(RoundMode.TROU, verger.take(1), players(1)))
        var settled: Settled? = null
        var guard = 0
        while (r.phase == Phase.AIM && guard++ < 20) {
            assertTrue(r.shoot(PI, 0.05))
            var ticks = 0
            while (r.phase == Phase.ROLLING && ticks++ < 60 * 30) settled = r.tick(1.0 / 60).settled ?: settled
        }
        assertEquals(Settled.PICKED_UP, settled)
        assertTrue(r.card.pickedUp)
        assertEquals(r.hole.par + 4, r.card.strokes)
    }

    @Test
    fun photoEtReprise() {
        val r = Round(RoundConfig(RoundMode.ILE, verger.take(2), players(2)))
        r.playShortShot()
        val snap = assertNotNull(r.snapshot())
        val back = assertNotNull(Round.restore(snap))
        assertEquals(r.ball.pos, back.ball.pos)
        assertEquals(r.card.strokes, back.card.strokes)
        assertEquals(r.holeT, back.holeT)
        assertNull(Round.restore(snap.copy(holeIndex = 5)))
        assertNull(Round.restore(snap.copy(playerIndex = -1)))
        assertNull(Round.restore(snap.copy(cards = snap.cards.take(1))))
        assertNull(Round.restore(snap.copy(cards = snap.cards.map { it.take(1) })))
        val doneCards =
            snap.cards.mapIndexed { p, row ->
                if (p ==
                    0
                ) {
                    row.mapIndexed { h, c -> if (h == 0) c.copy(done = true) else c }
                } else {
                    row
                }
            }
        assertNull(Round.restore(snap.copy(cards = doneCards)))
        assertNull(Round.restore(snap.copy(config = snap.config.copy(holeIds = listOf("inconnu")))))
        assertEquals(Vec(0.0, 0.0), Vec.ZERO)
    }

    @Test
    fun carnetEtDeblocage() {
        var rec = Records()
        assertTrue(Progress.worldUnlocked(rec, WorldId.VERGER))
        assertFalse(Progress.worldUnlocked(rec, WorldId.DUNES))
        val r = Round(RoundConfig(RoundMode.ILE, verger, players(1)))
        do {
            r.finishHoleForCurrentPlayer(1.0)
            val (next, outcome) = Progress.recordHole(rec, r.hole.id, r.card)
            assertTrue(outcome.newBest)
            rec = next
        } while (r.advance() != Advance.OVER)
        assertTrue(Progress.worldDone(rec, WorldId.VERGER))
        assertTrue(Progress.worldUnlocked(rec, WorldId.DUNES))
        val (afterRound, record) = Progress.recordRound(rec, r)
        assertTrue(record)
        assertEquals(1, afterRound.rounds)
        assertEquals("verger", Progress.roundKey(r.config))
        val (again, record2) = Progress.recordRound(afterRound, r)
        assertFalse(record2)
        assertEquals(2, again.rounds)
    }

    @Test
    fun recordsDeTrou() {
        val id = verger[0]
        val base = Records()
        val (r0, o0) =
            Progress.recordHole(
                base,
                id,
                dev.kevin.kevputt.domain.game
                    .HoleCard(3, done = false),
            )
        assertEquals(3, r0.shots)
        assertFalse(o0.newBest)
        val (r1, o1) =
            Progress.recordHole(
                base,
                id,
                dev.kevin.kevputt.domain.game
                    .HoleCard(1, star = true, done = true),
            )
        assertTrue(o1.newBest && o1.newStar && o1.holeInOne)
        assertEquals(1, r1.holesInOne)
        val (r2, o2) =
            Progress.recordHole(
                r1,
                id,
                dev.kevin.kevputt.domain.game
                    .HoleCard(2, star = true, done = true),
            )
        assertFalse(o2.newBest || o2.newStar || o2.holeInOne)
        assertEquals(1, r2.best[id])
        val (r3, o3) =
            Progress.recordHole(
                base,
                id,
                dev.kevin.kevputt.domain.game
                    .HoleCard(7, pickedUp = true, done = true),
            )
        assertFalse(o3.newBest)
        assertEquals(7, r3.best[id])
        assertNull(Progress.roundKey(RoundConfig(RoundMode.TROU, listOf(id), players(1))))
        assertEquals("grand", Progress.roundKey(RoundConfig(RoundMode.GRAND, listOf(id), players(1))))
        val trou = Round(RoundConfig(RoundMode.TROU, listOf(id), players(1)))
        assertFalse(Progress.recordRound(base, trou).second)
    }

    @Test
    fun codesEtParcours() {
        assertEquals(RoundMode.ILE, RoundMode.fromCode("ile"))
        assertNull(RoundMode.fromCode("x"))
        assertEquals(WorldId.GLACIER, WorldId.fromCode("glacier"))
        assertNull(WorldId.fromCode("x"))
        assertEquals(18, Course.allHoleIds().size)
        assertNull(Course.holeOrNull("x"))
        assertEquals(Course.holes.sumOf { it.par }, Course.totalPar)
    }
}
