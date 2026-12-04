package dev.kevin.kit.math

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sqrt

/**
 * Les fonctions de `Math` de JavaScript (V8), bit pour bit.
 *
 * Un jeu web porté en natif doit calculer exactement comme lui pour que les fixtures de conformité
 * passent et qu'un coup rejoué donne la même trajectoire : `kotlin.math.hypot` et `kotlin.math.sin`
 * n'arrondissent pas toujours comme V8.
 */
object JsMath {
    /** `Math.hypot(x, y)` de V8 : division par le plus grand, somme de Kahan, racine. */
    fun hypot(
        x: Double,
        y: Double,
    ): Double {
        if (x.isNaN() || y.isNaN()) {
            return if (x.isInfinite() || y.isInfinite()) Double.POSITIVE_INFINITY else Double.NaN
        }
        val ax = abs(x)
        val ay = abs(y)
        val max = if (ay > ax) ay else ax
        if (max == Double.POSITIVE_INFINITY) return Double.POSITIVE_INFINITY
        if (max == 0.0) return 0.0
        var sum = 0.0
        var compensation = 0.0
        val nx = ax / max
        var summand = nx * nx - compensation
        var preliminary = sum + summand
        compensation = (preliminary - sum) - summand
        sum = preliminary
        val ny = ay / max
        summand = ny * ny - compensation
        preliminary = sum + summand
        sum = preliminary
        return sqrt(sum) * max
    }

    /** `Math.sin` de V8 (fdlibm). */
    fun sin(x: Double): Double = Fdlibm.sin(x)

    /** `Math.cos` de V8 (fdlibm). */
    fun cos(x: Double): Double = Fdlibm.cos(x)

    /** `Math.round` : au plus proche, les demis vers +∞ (et non au pair comme `kotlin.math.round`). */
    fun round(x: Double): Double = if (x.isNaN() || x.isInfinite()) x else floor(x + 0.5)

    /** `x >>> 0` puis `|| repli` : graine non nulle pour mulberry32, comme dans les jeux web. */
    fun seed(
        x: Int,
        fallback: Long = 0x9e3779b9L,
    ): Long = if (x == 0) fallback else x.toLong() and 0xffffffffL

    /** Conversion d'un nombre en entier 32 bits, comme les opérateurs bit à bit de JavaScript (`x | 0`). */
    fun toInt32(x: Double): Int {
        if (x.isNaN() || x.isInfinite()) return 0
        val t = if (x < 0) -floor(-x) else floor(x)
        val m = t % 4_294_967_296.0
        return m.toLong().toInt()
    }
}
