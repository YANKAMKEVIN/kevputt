package dev.kevin.kevputt.conformance

import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.physics.BallState
import dev.kevin.kevputt.domain.physics.CompiledHole
import dev.kevin.kevputt.domain.physics.Simulation
import kotlin.test.Test
import kotlin.test.assertEquals

/** 648 coups simulés (36 par trou) : trajectoire, événements et arrêt identiques au jeu web. */
class PhysicsConformanceTest {
    private val spec = Fixtures.load("physique")

    @Test
    fun `coups simules identiques au bit pres`() {
        var count = 0
        spec.arr.forEach { e ->
            val h = CompiledHole(Course.hole(e["id"].s))
            e["shots"].arr.forEachIndexed { k, shot ->
                val what = "${h.def.id} coup $k"
                val start = BallState.resting(shot["start"].vec(), shot["t"].d, shot["starTaken"].b)
                val res = Simulation.simulateShot(h, start, shot["angle"].d, shot["power"].d, 24)
                assertBall(shot["final"], res.final, what)
                assertVecs(shot["path"], res.path, "$what.path")
                assertEvents(shot["events"], res.events, "$what.events")
                count++
            }
        }
        assertEquals(648, count)
    }

    @Test
    fun `guide de visee long et court`() {
        spec.arr.forEach { e ->
            val def = Course.hole(e["id"].s)
            val h = CompiledHole(def)
            e["preview"].arr.forEach { p ->
                val a = p["angle"].d
                val pw = p["power"].d
                assertVecs(p["long"], Simulation.previewPath(h, BallState.resting(def.tee, 3.5), a, pw, 1.1), "${def.id} long")
                assertVecs(p["court"], Simulation.previewPath(h, BallState.resting(def.tee), a, pw, 0.3), "${def.id} court")
            }
        }
    }
}
