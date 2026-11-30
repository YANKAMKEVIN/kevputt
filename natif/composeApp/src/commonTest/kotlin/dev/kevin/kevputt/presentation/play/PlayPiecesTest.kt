package dev.kevin.kevputt.presentation.play

import dev.kevin.kevputt.domain.course.WorldId
import dev.kevin.kevputt.domain.geometry.Vec
import kotlin.math.PI
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlayPiecesTest {
    @Test
    fun `la visee tire a l'oppose du doigt, avec zone morte et pleine puissance`() {
        val aim = AimController()
        assertFalse(aim.down(0.0, 0.0))
        aim.enabled = true
        assertTrue(aim.down(100.0, 100.0))
        assertFalse(aim.down(0.0, 0.0))
        assertTrue(aim.isActive)
        aim.move(100.0, 105.0)
        assertNull(aim.aim)
        aim.move(100.0, 100.0 + AimController.FULL_PULL * 2)
        val a = assertNotNull(aim.aim)
        assertEquals(1.0, a.power)
        assertEquals(-PI / 2, a.angle, 1e-9)
        val shot = assertNotNull(aim.up(100.0, 100.0 + AimController.FULL_PULL * 2))
        assertEquals(1.0, shot.power)
        assertFalse(aim.isActive)
        assertNull(aim.up(0.0, 0.0))

        aim.down(0.0, 0.0)
        aim.move(-AimController.DEAD_ZONE - 0.01, 0.0)
        assertEquals(0.02, assertNotNull(aim.aim).power, 1e-9)
        aim.enabled = false
        assertNull(aim.aim)
        assertFalse(aim.isActive)
    }

    @Test
    fun `la camera montre le trou en entier quand c'est lisible et suit la balle sinon`() {
        val cam = Camera()
        cam.resize(360.0, 720.0)
        cam.setHole(300.0, 400.0)
        cam.follow(Vec(150.0, 200.0), snap = true)
        assertEquals(cam.fitScale(), cam.scale)
        assertFalse(cam.isMoving)
        val p = Vec(42.0, 77.0)
        val back = cam.toWorld(cam.toScreen(p))
        assertEquals(p.x, back.x, 1e-9)
        assertEquals(p.y, back.y, 1e-9)

        cam.setHole(300.0, 1600.0)
        val near = cam.fitScale()
        cam.overview = true
        assertTrue(cam.fitScale() < near)
        cam.overview = false
        cam.follow(Vec(150.0, 1500.0))
        assertTrue(cam.isMoving)
        repeat(600) { cam.update(1.0 / 60) }
        assertFalse(cam.isMoving)
        assertTrue(cam.y > 800)
    }

    @Test
    fun `les effets vivent puis disparaissent, dans un pool borne`() {
        val fx = Fx(cap = 30, random = Random(3))
        fx.burst(Vec.ZERO, 0xFF000000)
        fx.ring(Vec.ZERO, 0xFF000000)
        fx.stars(Vec.ZERO)
        fx.splash(Vec.ZERO)
        assertEquals(30, fx.count)
        fx.confetti(Vec.ZERO, listOf(1L, 2L), n = 10)
        assertEquals(30, fx.count)
        assertTrue(fx.particles.any { it.kind == ParticleKind.CONFETTI })
        val y = fx.particles.last().y
        fx.update(0.1)
        assertTrue(fx.particles.last().y != y)
        repeat(200) { fx.update(0.05) }
        assertEquals(0, fx.count)
        fx.ring(Vec.ZERO, 0)
        fx.clear()
        assertEquals(0, fx.count)
    }

    @Test
    fun `chaque ile a sa palette`() {
        val all = WorldId.entries.map { Palettes[it] }
        assertEquals(all.size, all.toSet().size)
        assertTrue(Palettes[WorldId.BAIE].night)
        assertFalse(Palettes[WorldId.VERGER].night)
    }
}
