package dev.kevin.kevputt.conformance

import dev.kevin.kevputt.domain.bot.Caddie
import dev.kevin.kevputt.domain.bot.FlowField
import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.geometry.Vec
import dev.kevin.kevputt.domain.physics.BallState
import dev.kevin.kevputt.domain.physics.BallStatus
import dev.kevin.kevputt.domain.physics.CompiledHole
import kotlin.test.Test
import kotlin.test.assertEquals

/** Le caddie choisit les mêmes coups que celui du jeu web, sur les 18 trous. */
class CaddieConformanceTest {
    private val spec = Fixtures.load("caddie")

    @Test
    fun `cartes des distances identiques`() {
        spec.arr.forEach { e ->
            val h = CompiledHole(Course.hole(e["id"].s))
            val f = FlowField.build(h)
            assertEquals(e["field"][0].i, f.cols)
            assertEquals(e["field"][1].i, f.rows)
            assertEquals(e["field"][2].s, digest(f.d.map { it.toDouble() }), "${h.def.id} carte")
            e["samples"].arr.forEach { s -> assertBits(s[2].d, f.distance(Vec(s[0].d, s[1].d)), "${h.def.id} distance") }
        }
    }

    @Test
    fun `partie parfaite de chaque trou coup pour coup`() {
        spec.arr.forEach { e ->
            val def = Course.hole(e["id"].s)
            val c = Caddie(CompiledHole(def))
            var b = BallState.resting(def.tee)
            var strokes = 0
            var k = 0
            while (strokes < 10) {
                val p = c.plan(b, 0.5)
                val ep = e["plays"][k]
                val what = "${def.id} coup $k"
                assertBits(ep["angle"].d, p.angle, "$what.angle")
                assertBits(ep["power"].d, p.power, "$what.power")
                assertBits(ep["score"].d, p.score, "$what.score")
                assertBall(ep["final"], p.result.final, what)
                k++
                strokes++
                val fb = p.result.final
                if (fb.status == BallStatus.SUNK) break
                if (fb.status == BallStatus.WATER) strokes++
                b = BallState.resting(if (fb.status == BallStatus.WATER) b.pos else fb.pos, fb.t, fb.starTaken)
            }
            assertEquals(e["strokes"].i, strokes, def.id)
            assertEquals(e["plays"].arr.size, k, def.id)
        }
    }
}
