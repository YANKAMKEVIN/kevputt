package dev.kevin.kevputt.domain

import dev.kevin.kevputt.domain.game.Medal
import dev.kevin.kevputt.domain.game.ScoreName
import dev.kevin.kevputt.domain.game.Scoring
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ScoringTest {
    @Test
    fun nommeChaqueEcartAuPar() {
        assertEquals(ScoreName.HOLE_IN_ONE, Scoring.scoreName(1, 3))
        assertEquals(ScoreName.ALBATROSS, Scoring.scoreName(2, 5))
        assertEquals(ScoreName.EAGLE, Scoring.scoreName(2, 4))
        assertEquals(ScoreName.BIRDIE, Scoring.scoreName(2, 3))
        assertEquals(ScoreName.PAR, Scoring.scoreName(3, 3))
        assertEquals(ScoreName.BOGEY, Scoring.scoreName(4, 3))
        assertEquals(ScoreName.DOUBLE_BOGEY, Scoring.scoreName(5, 3))
        assertEquals(ScoreName.OVER, Scoring.scoreName(7, 3))
    }

    @Test
    fun libellesDuJeuWeb() {
        assertEquals("Trou en un !", Scoring.scoreLabel(1, 2))
        assertEquals("Albatros !", Scoring.scoreLabel(2, 5))
        assertEquals("Aigle !", Scoring.scoreLabel(2, 4))
        assertEquals("Birdie !", Scoring.scoreLabel(2, 3))
        assertEquals("Par", Scoring.scoreLabel(3, 3))
        assertEquals("Bogey", Scoring.scoreLabel(4, 3))
        assertEquals("Double bogey", Scoring.scoreLabel(5, 3))
        assertEquals("+4", Scoring.scoreLabel(7, 3))
    }

    @Test
    fun medaillesEtEcarts() {
        assertNull(Scoring.medalFor(null, 3))
        assertEquals(Medal.OR, Scoring.medalFor(2, 3))
        assertEquals(Medal.ARGENT, Scoring.medalFor(3, 3))
        assertEquals(Medal.BRONZE, Scoring.medalFor(5, 3))
        assertEquals("Par", Scoring.formatToPar(0))
        assertEquals("+2", Scoring.formatToPar(2))
        assertEquals("-3", Scoring.formatToPar(-3))
        assertEquals(7, Scoring.maxStrokes(3))
    }
}
