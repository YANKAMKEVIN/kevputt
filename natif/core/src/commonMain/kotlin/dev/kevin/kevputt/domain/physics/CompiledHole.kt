package dev.kevin.kevputt.domain.physics

import dev.kevin.kevputt.domain.course.HoleDef
import dev.kevin.kevputt.domain.course.Zone
import dev.kevin.kevputt.domain.geometry.Vec
import dev.kevin.kevputt.domain.geometry.pointInPoly
import dev.kevin.kevputt.domain.geometry.polyBounds
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

data class Segment(
    val a: Vec,
    val b: Vec,
)

/**
 * Trou « compilé » pour la simulation : segments indexés dans une grille,
 * revêtements rasterisés pour une lecture en O(1) à chaque pas.
 */
class CompiledHole(
    val def: HoleDef,
) {
    val segs: List<Segment>
    val cell = 32.0
    val cols: Int
    val rows: Int
    internal val segGrid: Array<IntArray>
    val zoneRes = 4.0
    val zoneCols: Int
    val zoneRows: Int

    /** Index de zone + 1 par case (0 = herbe). */
    internal val zoneGrid: IntArray

    /** Zones triées par priorité (la dernière gagne). */
    val zones: List<Zone>

    init {
        val s = ArrayList<Segment>()
        edges(def.green, s)
        for (b in def.blocks) edges(b, s)
        segs = s
        cols = ceil(def.size.w / cell).toInt() + 1
        rows = ceil(def.size.h / cell).toInt() + 1
        val grid = Array(cols * rows) { ArrayList<Int>() }
        val pad = Physics.BALL_R + 4
        segs.forEachIndexed { i, sg ->
            val x0 = max(0, floor((min(sg.a.x, sg.b.x) - pad) / cell).toInt())
            val x1 = min(cols - 1, floor((max(sg.a.x, sg.b.x) + pad) / cell).toInt())
            val y0 = max(0, floor((min(sg.a.y, sg.b.y) - pad) / cell).toInt())
            val y1 = min(rows - 1, floor((max(sg.a.y, sg.b.y) + pad) / cell).toInt())
            for (y in y0..y1) for (x in x0..x1) grid[y * cols + x].add(i)
        }
        segGrid = Array(grid.size) { grid[it].toIntArray() }
        zones =
            def.zones
                .map { z -> z.copy(dir = z.dir?.normalized()) }
                .sortedBy { it.kind.priority }
        zoneCols = ceil(def.size.w / zoneRes).toInt() + 1
        zoneRows = ceil(def.size.h / zoneRes).toInt() + 1
        zoneGrid = IntArray(zoneCols * zoneRows)
        zones.forEachIndexed { zi, z ->
            val bb = polyBounds(z.poly)
            val x0 = max(0, floor(bb.minX / zoneRes).toInt())
            val x1 = min(zoneCols - 1, ceil(bb.maxX / zoneRes).toInt())
            val y0 = max(0, floor(bb.minY / zoneRes).toInt())
            val y1 = min(zoneRows - 1, ceil(bb.maxY / zoneRes).toInt())
            for (y in y0..y1) {
                for (x in x0..x1) {
                    if (pointInPoly(Vec((x + 0.5) * zoneRes, (y + 0.5) * zoneRes), z.poly)) zoneGrid[y * zoneCols + x] = zi + 1
                }
            }
        }
    }

    /** Revêtement sous un point (null = herbe ou hors du trou). */
    fun zoneAt(p: Vec): Zone? {
        val x = floor(p.x / zoneRes)
        val y = floor(p.y / zoneRes)
        if (x < 0 || y < 0 || x >= zoneCols || y >= zoneRows) return null
        val i = zoneGrid[y.toInt() * zoneCols + x.toInt()]
        return if (i > 0) zones[i - 1] else null
    }

    /** Indices des segments proches d'un point. */
    fun segsNear(p: Vec): IntArray {
        val x = floor(p.x / cell)
        val y = floor(p.y / cell)
        if (x < 0 || y < 0 || x >= cols || y >= rows) return EMPTY
        return segGrid[y.toInt() * cols + x.toInt()]
    }

    /** Vrai si la position est jouable : dans le green, hors obstacles fixes. */
    fun isPlayable(p: Vec): Boolean {
        if (!pointInPoly(p, def.green)) return false
        return def.blocks.none { pointInPoly(p, it) }
    }

    private companion object {
        val EMPTY = IntArray(0)

        fun edges(
            poly: List<Vec>,
            out: MutableList<Segment>,
        ) {
            var j = poly.size - 1
            for (i in poly.indices) {
                out.add(Segment(poly[j], poly[i]))
                j = i
            }
        }
    }
}
