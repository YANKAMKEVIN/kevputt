package dev.kevin.kevputt.domain

import dev.kevin.kevputt.domain.course.Shapes
import dev.kevin.kevputt.domain.geometry.Vec
import dev.kevin.kevputt.domain.geometry.clamp
import dev.kevin.kevputt.domain.geometry.closestOnSegment
import dev.kevin.kevputt.domain.geometry.dist
import dev.kevin.kevputt.domain.geometry.distToPoly
import dev.kevin.kevputt.domain.geometry.lerp
import dev.kevin.kevputt.domain.geometry.pointInPoly
import dev.kevin.kevputt.domain.geometry.polyArea
import dev.kevin.kevputt.domain.geometry.polyBounds
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GeometryTest {
    @Test
    fun projetteSurUnSegmentAvecBornes() {
        assertEquals(Vec(5.0, 0.0), closestOnSegment(Vec(5.0, 5.0), Vec.ZERO, Vec(10.0, 0.0)))
        assertEquals(Vec(0.0, 0.0), closestOnSegment(Vec(-5.0, 3.0), Vec.ZERO, Vec(10.0, 0.0)))
        assertEquals(Vec(10.0, 0.0), closestOnSegment(Vec(50.0, 3.0), Vec.ZERO, Vec(10.0, 0.0)))
        assertEquals(Vec(1.0, 1.0), closestOnSegment(Vec(4.0, 4.0), Vec(1.0, 1.0), Vec(1.0, 1.0)))
    }

    @Test
    fun polygones() {
        val sq = Shapes.rect(0.0, 0.0, 10.0, 10.0)
        assertTrue(pointInPoly(Vec(5.0, 5.0), sq))
        assertFalse(pointInPoly(Vec(15.0, 5.0), sq))
        assertEquals(100.0, abs(polyArea(sq)))
        val b = polyBounds(sq)
        assertEquals(10.0, b.width)
        assertEquals(10.0, b.height)
        assertEquals(5.0, distToPoly(Vec(5.0, 5.0), sq), 1e-9)
    }

    @Test
    fun vecteurs() {
        val n = Vec(3.0, 4.0).normalized()
        assertTrue(dist(n, Vec(0.6, 0.8)) < 1e-9)
        assertEquals(Vec.ZERO, Vec(0.0, 0.0).normalized())
        assertTrue(dist(Vec(1.0, 0.0).rotated(PI / 2), Vec(0.0, 1.0)) < 1e-9)
        assertTrue(dist(Vec.fromAngle(PI, 2.0), Vec(-2.0, 0.0)) < 1e-9)
        assertEquals(5.0, Vec(3.0, 4.0).length)
        assertEquals(Vec(4.0, 6.0), Vec(1.0, 2.0) + Vec(3.0, 4.0))
        assertEquals(Vec(-2.0, -2.0), Vec(1.0, 2.0) - Vec(3.0, 4.0))
        assertEquals(Vec(2.0, 4.0), Vec(1.0, 2.0) * 2.0)
        assertEquals(11.0, Vec(1.0, 2.0) dot Vec(3.0, 4.0))
        assertEquals(-2.0, Vec(1.0, 2.0) cross Vec(3.0, 4.0))
        assertEquals(2.5, lerp(0.0, 10.0, 0.25))
        assertEquals(1.0, clamp(4.0, 0.0, 1.0))
        assertEquals(0.0, clamp(-4.0, 0.0, 1.0))
    }

    @Test
    fun formes() {
        assertEquals(18, Shapes.circle(0, 0, 10).size)
        assertEquals(22, Shapes.ellipse(0, 0, 10, 5).size)
        assertTrue(Shapes.rounded(listOf(Vec.ZERO, Vec(10.0, 0.0), Vec(10.0, 10.0)), 2).size > 3)
        assertTrue(Shapes.roundRect(0, 0, 20, 20, 4).size > 4)
        assertEquals(4, Shapes.bar(Vec.ZERO, Vec(10.0, 0.0), 4).size)
        assertEquals(Vec(0.0, 1.0), Shapes.dir(0, 3))
        assertEquals(Vec(1.0, 2.0), Shapes.p(1, 2.0))
    }
}
