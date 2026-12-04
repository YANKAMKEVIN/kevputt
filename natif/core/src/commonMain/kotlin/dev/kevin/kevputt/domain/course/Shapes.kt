package dev.kevin.kevputt.domain.course

import dev.kevin.kevputt.domain.geometry.Vec
import dev.kevin.kit.math.JsMath
import kotlin.math.PI
import kotlin.math.min

/** Outils de construction des trous (en unités monde), mêmes formules que le jeu web. */
object Shapes {
    fun p(
        x: Number,
        y: Number,
    ): Vec = Vec(x.toDouble(), y.toDouble())

    fun rect(
        x: Double,
        y: Double,
        w: Double,
        h: Double,
    ): List<Vec> = listOf(Vec(x, y), Vec(x + w, y), Vec(x + w, y + h), Vec(x, y + h))

    fun rect(
        x: Int,
        y: Int,
        w: Int,
        h: Int,
    ): List<Vec> = rect(x.toDouble(), y.toDouble(), w.toDouble(), h.toDouble())

    fun circle(
        cx: Int,
        cy: Int,
        r: Int,
        n: Int = 18,
    ): List<Vec> =
        List(n) { i ->
            val a = (i.toDouble() / n) * PI * 2
            Vec(cx + JsMath.cos(a) * r, cy + JsMath.sin(a) * r)
        }

    fun ellipse(
        cx: Int,
        cy: Int,
        rx: Int,
        ry: Int,
        n: Int = 22,
    ): List<Vec> =
        List(n) { i ->
            val a = (i.toDouble() / n) * PI * 2
            Vec(cx + JsMath.cos(a) * rx, cy + JsMath.sin(a) * ry)
        }

    /** Arrondit chaque coin (rayon borné par la moitié des arêtes voisines), par Bézier quadratique. */
    fun rounded(
        poly: List<Vec>,
        r: Double,
        steps: Int = 4,
    ): List<Vec> {
        val out = ArrayList<Vec>()
        val n = poly.size
        for (i in 0 until n) {
            val p = poly[i]
            val a = poly[(i - 1 + n) % n]
            val b = poly[(i + 1) % n]
            val da = a - p
            val db = b - p
            val rr = min(min(r, da.length / 2), db.length / 2)
            if (rr < 1) {
                out.add(p)
                continue
            }
            val na = da.normalized()
            val nb = db.normalized()
            val p0 = Vec(p.x + na.x * rr, p.y + na.y * rr)
            val p1 = Vec(p.x + nb.x * rr, p.y + nb.y * rr)
            for (k in 0..steps) {
                val t = k.toDouble() / steps
                val u = 1 - t
                out.add(
                    Vec(
                        u * u * p0.x + 2 * u * t * p.x + t * t * p1.x,
                        u * u * p0.y + 2 * u * t * p.y + t * t * p1.y,
                    ),
                )
            }
        }
        return out
    }

    fun rounded(
        poly: List<Vec>,
        r: Int,
        steps: Int = 4,
    ): List<Vec> = rounded(poly, r.toDouble(), steps)

    fun roundRect(
        x: Int,
        y: Int,
        w: Int,
        h: Int,
        r: Int,
    ): List<Vec> = rounded(rect(x, y, w, h), r.toDouble(), 5)

    /** Bande épaisse le long d'un segment (muret, ponton). */
    fun bar(
        a: Vec,
        b: Vec,
        half: Int,
    ): List<Vec> {
        val d = (b - a).normalized()
        val n = Vec(-d.y * half, d.x * half)
        return listOf(Vec(a.x + n.x, a.y + n.y), Vec(b.x + n.x, b.y + n.y), Vec(b.x - n.x, b.y - n.y), Vec(a.x - n.x, a.y - n.y))
    }

    fun dir(
        x: Number,
        y: Number,
    ): Vec = Vec(x.toDouble(), y.toDouble()).normalized()
}
