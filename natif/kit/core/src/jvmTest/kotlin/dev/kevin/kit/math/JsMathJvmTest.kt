package dev.kevin.kit.math

import dev.kevin.kit.random.Mulberry32
import kotlin.test.Test
import kotlin.test.assertEquals

/** Le portage de fdlibm doit donner exactement les bits de `StrictMath` (le même fdlibm que V8). */
class JsMathJvmTest {
    private fun sample(
        r: Mulberry32,
        k: Int,
    ): Double =
        when (k % 5) {
            0 -> (r.next() - 0.5) * 2000.0
            1 -> (r.next() - 0.5) * 20.0
            2 -> (r.next() - 0.5) * 1e-8
            3 -> (r.next() - 0.5) * 6.4
            else -> (r.next() - 0.5) * 1.5e6
        }

    @Test
    fun `sinus et cosinus identiques a StrictMath sur deux millions de valeurs`() {
        val r = Mulberry32(2024)
        var bad = 0
        repeat(2_000_000) { k ->
            val x = sample(r, k)
            if (JsMath.sin(x).toRawBits() != StrictMath.sin(x).toRawBits()) bad++
            if (JsMath.cos(x).toRawBits() != StrictMath.cos(x).toRawBits()) bad++
        }
        assertEquals(0, bad)
    }

    @Test
    fun `angles remarquables multiples de pi sur deux`() {
        for (n in -40..40) {
            for (d in listOf(-1e-12, 0.0, 1e-12)) {
                val x = n * Math.PI / 2 + d
                assertEquals(StrictMath.sin(x).toRawBits(), JsMath.sin(x).toRawBits(), "sin($x)")
                assertEquals(StrictMath.cos(x).toRawBits(), JsMath.cos(x).toRawBits(), "cos($x)")
            }
        }
    }
}
