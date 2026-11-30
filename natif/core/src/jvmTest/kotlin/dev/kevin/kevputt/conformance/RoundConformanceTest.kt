package dev.kevin.kevputt.conformance

import dev.kevin.kevputt.domain.bot.Caddie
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
import dev.kevin.kevputt.domain.model.Records
import dev.kevin.kit.math.JsMath
import dev.kevin.kit.random.Mulberry32
import kotlin.math.floor
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals

/** L'île du Verger jouée à deux, à pas d'images irréguliers : cartes, carnet et classement identiques au web. */
class RoundConformanceTest {
    private val spec = Fixtures.load("partie")

    @Test
    fun `partie complete identique au jeu web`() {
        val round =
            Round(
                RoundConfig(
                    RoundMode.ILE,
                    Course.world(WorldId.VERGER).holes.map { it.id },
                    listOf(PlayerSetup("Kev", Round.PLAYER_COLORS[0]), PlayerSetup("Zoé", Round.PLAYER_COLORS[1])),
                ),
            )
        var rec = Records()
        val r = Mulberry32(JsMath.seed(77))
        val log = spec["log"].arr
        var k = 0
        val caddies = HashMap<String, Caddie>()
        var guard = 0
        while (guard < 400 && round.phase != Phase.OVER) {
            guard++
            if (round.phase == Phase.AIM) {
                val c = caddies.getOrPut(round.hole.id) { Caddie(round.compiled) }
                val plan = c.plan(round.ballNow(), 0.3)
                val angle = plan.angle + (r.next() - 0.5) * 0.06
                val power = min(1.0, plan.power * (1 + (r.next() - 0.5) * 0.1))
                round.shoot(angle, power)
                val e = log[k++]["shot"]
                assertEquals(e[0].i, round.holeIndex)
                assertEquals(e[1].i, round.playerIndex)
                assertBits(e[2].d, angle, "angle $k")
                assertBits(e[3].d, power, "puissance $k")
            }
            while (round.phase == Phase.ROLLING) {
                val dt = listOf(1.0 / 60, 1.0 / 30, 0.05, 1.0 / 120)[floor(r.next() * 4).toInt()]
                val res = round.tick(dt)
                val settled = res.settled ?: continue
                val e = log[k++]
                assertEquals(e["settled"].s, settled.code(), "fin du coup $k")
                assertVec(e["ball"], round.ball.pos, "balle $k")
                assertBits(e["holeT"].d, round.holeT, "temps $k")
                assertEquals(e["card"]["strokes"].i, round.card.strokes)
                assertEquals(e["card"]["star"].b, round.card.star)
                assertEquals(e["card"]["pickedUp"].b, round.card.pickedUp)
                assertEquals(e["card"]["done"].b, round.card.done)
                assertEquals(e["events"].i, res.events.size)
            }
            if (round.phase == Phase.HOLED) {
                val (next, out) = Progress.recordHole(rec, round.hole.id, round.card)
                rec = next
                val a = round.advance()
                val e = log[k++]
                assertEquals(e["outcome"]["newBest"].b, out.newBest)
                assertEquals(e["outcome"]["newStar"].b, out.newStar)
                assertEquals(e["outcome"]["holeInOne"].b, out.holeInOne)
                assertEquals(e["advance"].s, a.code())
            }
        }
        assertEquals(log.size, k)
        assertFinal(round, rec)
    }

    /** Cartes, totaux, classement et carnet de fin de partie. */
    private fun assertFinal(
        round: Round,
        rec: Records,
    ) {
        val (finalRec, record) = Progress.recordRound(rec, round)
        assertEquals(spec["record"].b, record)
        val cards = round.cards()
        spec["cards"].arr.forEachIndexed { p, row ->
            row.arr.forEachIndexed { h, c ->
                assertEquals(c["strokes"].i, cards[p][h].strokes)
                assertEquals(c["star"].b, cards[p][h].star)
            }
        }
        spec["totals"].arr.forEachIndexed { p, t ->
            val mine = round.totals()[p]
            assertEquals(listOf(t["strokes"].i, t["par"].i, t["stars"].i), listOf(mine.strokes, mine.par, mine.stars))
        }
        assertEquals(spec["ranking"].arr.map { it.i }, round.ranking())
        val er = spec["records"]
        assertEquals(er["best"].obj.mapValues { it.value.i }, finalRec.best)
        assertEquals(er["best"].obj.keys.toList(), finalRec.best.keys.toList())
        assertEquals(er["stars"].obj.keys, finalRec.stars)
        assertEquals(er["bestRound"].obj.mapValues { it.value.i }, finalRec.bestRound)
        assertEquals(er["rounds"].l, finalRec.rounds)
        assertEquals(er["holesInOne"].l, finalRec.holesInOne)
        assertEquals(er["shots"].l, finalRec.shots)
    }

    private fun Settled.code(): String =
        when (this) {
            Settled.STOPPED -> "stopped"
            Settled.SUNK -> "sunk"
            Settled.WATER -> "water"
            Settled.PICKED_UP -> "pickedUp"
        }

    private fun Advance.code(): String =
        when (this) {
            Advance.NEXT_PLAYER -> "nextPlayer"
            Advance.NEXT_HOLE -> "nextHole"
            Advance.OVER -> "over"
        }
}
