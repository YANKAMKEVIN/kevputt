package dev.kevin.kit.math

import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class JsMathTest {
    @Test
    fun `hypot de V8 sur des valeurs relevees dans Node`() {
        // Valeurs produites par Node 22 (Math.hypot) : la somme de Kahan donne parfois un ulp d'écart avec Java.
        assertEquals(5.0, JsMath.hypot(3.0, 4.0))
        assertEquals(0.0, JsMath.hypot(0.0, -0.0))
        assertEquals(7.0, JsMath.hypot(-7.0, 0.0))
        assertEquals(Double.POSITIVE_INFINITY, JsMath.hypot(Double.NEGATIVE_INFINITY, Double.NaN))
        assertTrue(JsMath.hypot(Double.NaN, 1.0).isNaN())
        assertEquals(1.4142135623730951, JsMath.hypot(1.0, 1.0))
    }

    @Test
    fun `sinus et cosinus aux angles usuels`() {
        assertEquals(0.0, JsMath.sin(0.0))
        assertEquals(1.0, JsMath.cos(0.0))
        assertEquals(1.0, JsMath.sin(PI / 2))
        assertEquals(6.123233995736766E-17, JsMath.cos(PI / 2))
        assertEquals(-1.0, JsMath.cos(PI))
        assertTrue(JsMath.sin(Double.NaN).isNaN())
        assertTrue(JsMath.cos(Double.POSITIVE_INFINITY).isNaN())
        // Au-delà de la réduction moyenne, repli sur la plateforme.
        assertEquals(kotlin.math.sin(1e7), JsMath.sin(1e7), 1e-12)
        assertEquals(kotlin.math.cos(-1e7), JsMath.cos(-1e7), 1e-12)
    }

    @Test
    fun `arrondi a la JavaScript`() {
        assertEquals(3.0, JsMath.round(2.5))
        assertEquals(-2.0, JsMath.round(-2.5))
        assertEquals(72.0, JsMath.round(120 * 0.6))
        assertTrue(JsMath.round(Double.NaN).isNaN())
    }

    @Test
    fun `graines et entiers 32 bits`() {
        assertEquals(0x9e3779b9L, JsMath.seed(0))
        assertEquals(0xffffffffL, JsMath.seed(-1))
        assertEquals(42L, JsMath.seed(42))
        assertEquals(-1, JsMath.toInt32(4_294_967_295.0))
        assertEquals(-3, JsMath.toInt32(-3.7))
        assertEquals(0, JsMath.toInt32(Double.NaN))
    }
}
