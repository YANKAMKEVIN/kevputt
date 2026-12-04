package dev.kevin.kevputt.domain.bot

import dev.kevin.kevputt.domain.course.SurfaceKind
import dev.kevin.kevputt.domain.geometry.Vec
import dev.kevin.kevputt.domain.geometry.closestOnSegment
import dev.kevin.kevputt.domain.geometry.dist
import dev.kevin.kevputt.domain.physics.CompiledHole
import dev.kevin.kevputt.domain.physics.Physics
import dev.kevin.kit.math.JsMath
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Carte des distances « à pied » jusqu'au trou, en contournant murs et eau.
 * Sert au caddie pour juger qu'une position est meilleure qu'une autre.
 * Les distances sont stockées en flottants 32 bits, comme le `Float32Array` du jeu web.
 */
class FlowField(
    val res: Double,
    val cols: Int,
    val rows: Int,
    internal val d: FloatArray,
) {
    /** Distance au trou depuis un point (1e6 hors de la carte). */
    fun distance(p: Vec): Double {
        val xf = floor(p.x / res)
        val yf = floor(p.y / res)
        if (xf < 0 || yf < 0 || xf >= cols || yf >= rows) return 1e6
        val x = xf.toInt()
        val y = yf.toInt()
        val v = d[y * cols + x].toDouble()
        if (v.isFinite()) return v
        // Case bloquée (balle collée à un mur) : on prend le meilleur voisin.
        var best = 1e6
        for (dy in -2..2) {
            for (dx in -2..2) {
                val nx = x + dx
                val ny = y + dy
                if (nx < 0 || ny < 0 || nx >= cols || ny >= rows) continue
                val w = d[ny * cols + nx].toDouble()
                if (w < best) best = w + JsMath.hypot(dx.toDouble(), dy.toDouble()) * res
            }
        }
        return best
    }

    companion object {
        private val SQRT2 = sqrt(2.0)

        private fun clear(
            h: CompiledHole,
            p: Vec,
        ): Boolean {
            if (!h.isPlayable(p)) return false
            if (h.zoneAt(p)?.kind == SurfaceKind.WATER) return false
            for (s in h.segs) {
                if (abs(s.a.x - p.x) > 80 && abs(s.b.x - p.x) > 80) continue
                if (dist(p, closestOnSegment(p, s.a, s.b)) < Physics.BALL_R + 1) return false
            }
            return true
        }

        /** Dijkstra sur une grille de [res] unités (8 voisins), portails compris. */
        @Suppress("CyclomaticComplexMethod", "LongMethod", "NestedBlockDepth")
        fun build(
            h: CompiledHole,
            res: Double = 6.0,
        ): FlowField {
            val w = h.def.size.w
            val hh = h.def.size.h
            val cols = ceil(w / res).toInt()
            val rows = ceil(hh / res).toInt()
            val n = cols * rows
            val ok = BooleanArray(n)
            for (y in 0 until rows) for (x in 0 until cols) ok[y * cols + x] = clear(h, Vec((x + 0.5) * res, (y + 0.5) * res))
            val d = FloatArray(n) { Float.POSITIVE_INFINITY }
            val idx = { p: Vec ->
                min(rows - 1, max(0, floor(p.y / res).toInt())) * cols + min(cols - 1, max(0, floor(p.x / res).toInt()))
            }
            // Portails : la sortie b « hérite » de la distance de l'entrée a (on va de a vers b).
            val portalFromExit = HashMap<Int, List<Int>>()
            for (p in h.def.portals) {
                val bi = idx(p.b)
                val ai = idx(p.a)
                portalFromExit[bi] = (portalFromExit[bi] ?: emptyList()) + ai
            }
            val heap = BinaryHeap()
            val src = idx(h.def.cup)
            d[src] = 0f
            heap.push(src, 0.0)
            val nb =
                arrayOf(
                    doubleArrayOf(1.0, 0.0, 1.0),
                    doubleArrayOf(-1.0, 0.0, 1.0),
                    doubleArrayOf(0.0, 1.0, 1.0),
                    doubleArrayOf(0.0, -1.0, 1.0),
                    doubleArrayOf(1.0, 1.0, SQRT2),
                    doubleArrayOf(1.0, -1.0, SQRT2),
                    doubleArrayOf(-1.0, 1.0, SQRT2),
                    doubleArrayOf(-1.0, -1.0, SQRT2),
                )
            while (heap.size > 0) {
                val i = heap.pop()
                val di = d[i].toDouble()
                val x = i % cols
                val y = i / cols
                for (e in nb) {
                    val nx = x + e[0].toInt()
                    val ny = y + e[1].toInt()
                    if (nx < 0 || ny < 0 || nx >= cols || ny >= rows) continue
                    val j = ny * cols + nx
                    if (!ok[j]) continue
                    val nd = di + e[2] * res
                    if (nd < d[j]) {
                        d[j] = nd.toFloat()
                        heap.push(j, nd)
                    }
                }
                portalFromExit[i]?.forEach { j ->
                    if (di + res < d[j]) {
                        d[j] = (di + res).toFloat()
                        heap.push(j, di + res)
                    }
                }
            }
            return FlowField(res, cols, rows, d)
        }
    }
}

/** Tas binaire minimal (mêmes échanges que le jeu web, pour départager les égalités pareil). */
private class BinaryHeap {
    private var items = IntArray(256)
    private var pri = DoubleArray(256)
    var size = 0
        private set

    fun push(
        i: Int,
        v: Double,
    ) {
        if (size == items.size) {
            items = items.copyOf(size * 2)
            pri = pri.copyOf(size * 2)
        }
        items[size] = i
        pri[size] = v
        var k = size
        size++
        while (k > 0) {
            val p = (k - 1) shr 1
            if (pri[p] <= pri[k]) break
            swap(p, k)
            k = p
        }
    }

    fun pop(): Int {
        val top = items[0]
        size--
        val lastI = items[size]
        val lastP = pri[size]
        if (size > 0) {
            items[0] = lastI
            pri[0] = lastP
            var k = 0
            while (true) {
                val l = 2 * k + 1
                val r = l + 1
                var m = k
                if (l < size && pri[l] < pri[m]) m = l
                if (r < size && pri[r] < pri[m]) m = r
                if (m == k) break
                swap(m, k)
                k = m
            }
        }
        return top
    }

    private fun swap(
        a: Int,
        b: Int,
    ) {
        val ti = items[a]
        items[a] = items[b]
        items[b] = ti
        val tp = pri[a]
        pri[a] = pri[b]
        pri[b] = tp
    }
}
