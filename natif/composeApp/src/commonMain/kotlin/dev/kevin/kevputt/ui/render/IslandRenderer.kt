package dev.kevin.kevputt.ui.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RadialGradientShader
import dev.kevin.kevputt.domain.course.HoleDef
import dev.kevin.kevputt.domain.course.SurfaceKind
import dev.kevin.kevputt.domain.course.Zone
import dev.kevin.kevputt.domain.geometry.Vec
import dev.kevin.kevputt.domain.geometry.polyBounds
import dev.kevin.kevputt.domain.physics.CompiledHole
import dev.kevin.kevputt.domain.physics.Physics
import dev.kevin.kevputt.presentation.play.Palette
import dev.kevin.kit.math.JsMath
import dev.kevin.kit.random.Mulberry32
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

/**
 * Pré-rend toute la partie fixe d'un trou (île, revêtements, murets, décor) dans une image, comme
 * `renderIsland` du web : rendue une fois par trou et par échelle, le jeu ne redessine ensuite que la
 * balle et les éléments animés.
 */
@Suppress("MagicNumber", "TooManyFunctions")
object IslandRenderer {
    /** Marge (unités monde) autour du trou dans l'image. */
    const val MARGIN = 60.0
    const val DEPTH = 30.0

    fun render(
        h: CompiledHole,
        pal: Palette,
        pxPerUnit: Double,
    ): ImageBitmap {
        val def = h.def
        val w = def.size.w + MARGIN * 2
        val hh = def.size.h + MARGIN * 2 + DEPTH
        val img = ImageBitmap(max(1, ceil(w * pxPerUnit).toInt()), max(1, ceil(hh * pxPerUnit).toInt()))
        val canvas = Canvas(img)
        val g = Pen(canvas)
        g.scale(pxPerUnit)
        g.translate(MARGIN, MARGIN)
        drawBody(g, def, pal)
        drawTop(g, def, pal)
        g.layer {
            clip(def.green)
            for (z in h.zones) drawZone(this, z, pal, def.seed)
            drawInnerShade(this, def)
            drawTeeAndCup(this, def, pal)
        }
        drawRails(g, def, pal)
        for (b in def.blocks) drawBlock(g, b, pal, def)
        PaperGrain.apply(Canvas(img), img.width.toFloat(), img.height.toFloat(), 0.1f, BlendMode.SrcAtop)
        return img
    }

    private fun seeded(x: Long): Mulberry32 = Mulberry32(JsMath.seed(x.toInt()))

    private fun drawBody(
        g: Pen,
        def: HoleDef,
        pal: Palette,
    ) {
        // Ombre portée de l'île sur le ciel.
        val body = g.poly(def.green, 0.0, DEPTH)
        g.shadow(body, if (pal.night) rgba(5, 6, 25, 0.55) else rgba(70, 40, 30, 0.32), 26.0, 10.0, 26.0)
        g.fill(g.poly(def.green, 0.0, DEPTH), pal.earthDark)
        // Tranche de terre en couches de papier.
        var d = DEPTH - 2
        while (d > 0) {
            g.fillPoly(def.green, shade(pal.earth, -0.25 * (d / DEPTH)), 0.0, d)
            d -= 2
        }
        // Strates.
        g.layer {
            alpha = 0.35f
            strokePoly(def.green, pal.earthDark, 1.2, 0.0, DEPTH * 0.45)
            strokePoly(def.green, pal.earthDark, 1.0, 0.0, DEPTH * 0.75)
        }
        // Petites racines qui pendent sous l'île.
        val r =
            seeded(
                def.seed
                    .toInt()
                    .xor(0x55)
                    .toLong(),
            )
        val bb = polyBounds(def.green)
        repeat(14) {
            val x = bb.minX + 20 + r.next() * (bb.maxX - bb.minX - 40)
            val y = bottomAt(def.green, x) ?: return@repeat
            val l = 8 + r.next() * 16
            val root =
                Path().apply {
                    moveTo(x.toFloat(), (y + DEPTH - 2).toFloat())
                    quadraticTo(
                        (x + (r.next() - 0.5) * 10).toFloat(),
                        (y + DEPTH + l * 0.6).toFloat(),
                        (x + (r.next() - 0.5) * 8).toFloat(),
                        (y + DEPTH + l).toFloat(),
                    )
                }
            g.stroke(root, pal.earthDark, 1.4)
        }
    }

    /** Ordonnée la plus basse du contour pour une abscisse (approximation). */
    private fun bottomAt(
        poly: List<Vec>,
        x: Double,
    ): Double? {
        var best: Double? = null
        var j = poly.size - 1
        for (i in poly.indices) {
            val a = poly[j]
            val b = poly[i]
            if ((a.x <= x && b.x >= x) || (b.x <= x && a.x >= x)) {
                val t = if (abs(b.x - a.x) < 1e-6) 0.0 else (x - a.x) / (b.x - a.x)
                val y = a.y + (b.y - a.y) * t
                if (best == null || y > best) best = y
            }
            j = i
        }
        return best
    }

    private fun drawTop(
        g: Pen,
        def: HoleDef,
        pal: Palette,
    ) {
        g.fillPoly(def.green, pal.grassA)
        g.layer {
            clip(def.green)
            // Bandes de tonte diagonales.
            val span = def.size.w + def.size.h
            var k = -def.size.h
            while (k < span) {
                val band =
                    listOf(
                        Vec(k, 0.0),
                        Vec(k + 28, 0.0),
                        Vec(k + 28 - def.size.h * 0.6, def.size.h),
                        Vec(k - def.size.h * 0.6, def.size.h),
                    )
                fillPoly(band, pal.grassB)
                k += 56
            }
            // Brins d'herbe clairs.
            val r = seeded(def.seed)
            alpha = 0.35f
            repeat(160) {
                val x = r.next() * def.size.w
                val y = r.next() * def.size.h
                val dx = (r.next() - 0.5) * 2
                val dy = -3 - r.next() * 2
                segment(x, y, x + dx, y + dy, pal.grassEdge, 1.0)
            }
        }
    }

    private fun zoneRng(
        seed: Long,
        z: Zone,
    ): Mulberry32 {
        val p = z.poly[0]
        return Mulberry32(JsMath.seed(seed.toInt().xor(JsMath.round(p.x * 31 + p.y * 17).toInt())))
    }

    private fun drawZone(
        g: Pen,
        z: Zone,
        pal: Palette,
        seed: Long,
    ) {
        val r = zoneRng(seed, z)
        val bb = polyBounds(z.poly)
        val bw = bb.maxX - bb.minX
        val bh = bb.maxY - bb.minY
        val box = ZoneBox(bb.minX, bb.minY, bw, bh)
        when (z.kind) {
            SurfaceKind.SAND -> sand(g, z, pal, r, box)
            SurfaceKind.WATER -> water(g, z, pal, r, box)
            SurfaceKind.ICE -> ice(g, z, pal, r, box)
            SurfaceKind.MOSS -> moss(g, z, pal, r, box)
            SurfaceKind.DECK -> deck(g, z, pal, bb.minX, bb.minY, bw, bh)
            SurfaceKind.SLOPE -> slope(g, z, bb.minX, bb.minY, bw, bh)
            SurfaceKind.BOOST -> boost(g, z, pal)
        }
    }

    private fun sand(
        g: Pen,
        z: Zone,
        pal: Palette,
        r: Mulberry32,
        b: ZoneBox,
    ) {
        val (x0, y0, w, h) = b
        g.shadow(g.poly(z.poly), rgba(80, 50, 20, 0.25), 4.0, 0.0, 1.5)
        g.fillPoly(z.poly, pal.sand)
        g.layer {
            clip(z.poly)
            strokePoly(z.poly, pal.sandDot, 5.0)
            val n = (w * h) / 60
            var i = 0
            while (i < n) {
                rect(x0 + r.next() * w, y0 + r.next() * h, 1.2, 1.2, pal.sandDot)
                i++
            }
            // Traces de râteau.
            alpha = 0.35f
            var y = y0 + 6
            while (y < y0 + h) {
                val p = Path()
                var x = x0
                var first = true
                while (x <= x0 + w) {
                    val yy = (y + sin(x * 0.08 + y) * 1.4).toFloat()
                    if (first) p.moveTo(x.toFloat(), yy) else p.lineTo(x.toFloat(), yy)
                    first = false
                    x += 6
                }
                stroke(p, pal.sandDot, 0.8)
                y += 6
            }
        }
    }

    private fun water(
        g: Pen,
        z: Zone,
        pal: Palette,
        r: Mulberry32,
        b: ZoneBox,
    ) {
        val (x0, y0, w, h) = b
        g.fillPoly(z.poly, pal.water)
        g.layer {
            clip(z.poly)
            val grd =
                LinearGradientShader(
                    Offset(0f, y0.toFloat()),
                    Offset(0f, (y0 + h).toFloat()),
                    listOf(Color(rgba(255, 255, 255, 0.12)), Color(rgba(0, 0, 40, 0.18))),
                )
            rect(x0, y0, w, h, grd)
            alpha = 0.5f
            val n = (w * h) / 1800
            var i = 0
            while (i < n) {
                val x = x0 + r.next() * w
                val y = y0 + r.next() * h
                arc(x, y, 5 + r.next() * 4, PI * 1.15, PI * 1.85, pal.waterLight, 1.4)
                i++
            }
            alpha = 0.85f
            strokePoly(z.poly, rgba(255, 255, 255, 0.7), 3.0)
        }
    }

    private fun ice(
        g: Pen,
        z: Zone,
        pal: Palette,
        r: Mulberry32,
        b: ZoneBox,
    ) {
        val (x0, y0, w, h) = b
        g.fillPoly(z.poly, pal.ice)
        g.layer {
            clip(z.poly)
            alpha = 0.55f
            var k = x0 - 200
            while (k < x0 + w) {
                fillPoly(listOf(Vec(k, y0 + h), Vec(k + 18, y0 + h), Vec(k + 18 + 160, y0), Vec(k + 160, y0)), pal.iceLine)
                k += 70
            }
            alpha = 0.5f
            repeat(10) {
                var x = x0 + r.next() * w
                var y = y0 + r.next() * h
                val p = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
                repeat(4) {
                    x += (r.next() - 0.5) * 30
                    y += (r.next() - 0.5) * 30
                    p.lineTo(x.toFloat(), y.toFloat())
                }
                stroke(p, shade(pal.ice, -0.2), 0.8)
            }
        }
        g.strokePoly(z.poly, rgba(255, 255, 255, 0.8), 2.0)
    }

    private fun moss(
        g: Pen,
        z: Zone,
        pal: Palette,
        r: Mulberry32,
        b: ZoneBox,
    ) {
        val (x0, y0, w, h) = b
        g.fillPoly(z.poly, pal.moss)
        g.layer {
            clip(z.poly)
            repeat(90) {
                val x = x0 + r.next() * w
                val y = y0 + r.next() * h
                val rr = 1 + r.next() * 2.2
                disc(x, y, rr, if (r.next() < 0.5) shade(pal.moss, 0.18) else shade(pal.moss, -0.15))
            }
        }
    }

    private fun deck(
        g: Pen,
        z: Zone,
        pal: Palette,
        x0: Double,
        y0: Double,
        w: Double,
        h: Double,
    ) {
        g.shadow(g.poly(z.poly), rgba(0, 0, 30, 0.45), 6.0, 0.0, 4.0)
        g.fillPoly(z.poly, pal.deck)
        g.layer {
            clip(z.poly)
            if (w > h) {
                var x = x0
                while (x < x0 + w) {
                    segment(x, y0, x, y0 + h, pal.deckLine, 1.0)
                    x += 11
                }
            } else {
                var y = y0
                while (y < y0 + h) {
                    segment(x0, y, x0 + w, y, pal.deckLine, 1.0)
                    y += 11
                }
            }
        }
        g.strokePoly(z.poly, pal.deckLine, 1.5)
    }

    private fun slope(
        g: Pen,
        z: Zone,
        x0: Double,
        y0: Double,
        w: Double,
        h: Double,
    ) {
        g.layer {
            clip(z.poly)
            val d = z.dir ?: Vec(0.0, 1.0)
            val cx = x0 + w / 2
            val cy = y0 + h / 2
            val ext = max(w, h) / 2
            val grd =
                LinearGradientShader(
                    Offset((cx - d.x * ext).toFloat(), (cy - d.y * ext).toFloat()),
                    Offset((cx + d.x * ext).toFloat(), (cy + d.y * ext).toFloat()),
                    listOf(Color(rgba(255, 255, 230, 0.28)), Color(rgba(40, 30, 10, 0.22))),
                )
            rect(x0, y0, w, h, grd)
            // Courbes de niveau perpendiculaires à la pente.
            var k = -ext
            while (k <= ext) {
                val px = cx + d.x * k
                val py = cy + d.y * k
                segment(
                    px - d.y * ext * 1.5,
                    py + d.x * ext * 1.5,
                    px + d.y * ext * 1.5,
                    py - d.x * ext * 1.5,
                    rgba(255, 255, 255, 0.22),
                    1.0,
                )
                k += 16
            }
        }
    }

    private fun boost(
        g: Pen,
        z: Zone,
        pal: Palette,
    ) {
        g.shadow(g.poly(z.poly), rgba(40, 10, 10, 0.3), 3.0, 0.0, 1.5)
        g.fillPoly(z.poly, pal.boost)
        g.layer {
            clip(z.poly)
            strokePoly(z.poly, pal.boostLine, 5.0)
            strokePoly(z.poly, shade(pal.boost, 0.3), 12.0, dash = floatArrayOf(2f, 4f))
        }
    }

    private fun drawInnerShade(
        g: Pen,
        def: HoleDef,
    ) {
        g.layer {
            alpha = 0.22f
            strokePoly(def.green, 0xFF1D1A12L, 16.0, 0.0, 3.0)
        }
    }

    private fun drawTeeAndCup(
        g: Pen,
        def: HoleDef,
        pal: Palette,
    ) {
        // Tapis de départ.
        val mat = g.roundRect(def.tee.x - 16, def.tee.y - 12, 32.0, 24.0, 6.0)
        g.shadow(mat, rgba(0, 0, 0, 0.25), 3.0, 0.0, 1.5)
        g.fill(mat, shade(pal.grassA, -0.25))
        g.stroke(g.roundRect(def.tee.x - 13, def.tee.y - 9, 26.0, 18.0, 4.0), rgba(255, 255, 255, 0.55), 1.2, floatArrayOf(3f, 3f))
        // Trou : anneau clair puis cuvette sombre.
        val cup = def.cup
        val cr = Physics.CUP_R
        g.disc(cup.x, cup.y + 1, cr + 3.5, shade(pal.grassA, 0.25))
        val grd =
            RadialGradientShader(
                Offset(cup.x.toFloat(), (cup.y - 3).toFloat()),
                cr.toFloat(),
                listOf(Color(0xFF0D0B10), Color(0xFF2D2630)),
            )
        g.disc(cup.x, cup.y, cr, grd)
        g.arc(cup.x, cup.y, cr, 0.15 * PI, 0.85 * PI, rgba(255, 255, 255, 0.35), 1.5)
    }

    private fun drawRails(
        g: Pen,
        def: HoleDef,
        pal: Palette,
    ) {
        g.layer {
            alpha = 0.3f
            strokePoly(def.green, 0xFF000000L, 9.0, 0.0, 4.0)
        }
        g.strokePoly(def.green, shade(pal.rail, -0.25), 9.0, 0.0, 2.0)
        g.strokePoly(def.green, pal.rail, 8.0)
        g.strokePoly(def.green, pal.railTop, 2.2, 0.0, -1.5)
    }

    private fun drawBlock(
        g: Pen,
        poly: List<Vec>,
        pal: Palette,
        def: HoleDef,
    ) {
        val round = roundInfo(poly)
        if (round != null) {
            Props.roundBlock(g, round.first, round.second, pal, def.world, def.seed)
            return
        }
        val hgt = 10.0
        g.shadow(g.poly(poly, 0.0, hgt * 0.4), rgba(0, 0, 0, 0.3), 6.0, 0.0, 5.0)
        g.fillPoly(poly, pal.blockSide, 0.0, hgt * 0.4)
        var d = hgt * 0.4
        while (d > 0) {
            g.fillPoly(poly, pal.blockSide, 0.0, d - hgt * 0.4 + 2)
            d -= 1.5
        }
        g.fillPoly(poly, pal.block, 0.0, -hgt * 0.3)
        g.fillPoly(poly, pal.blockTop, 0.0, -hgt * 0.6)
        g.layer {
            alpha = 0.6f
            strokePoly(poly, shade(pal.blockTop, 0.4), 1.4, 0.0, -hgt * 0.6 - 0.5)
        }
    }

    /** Le polygone ressemble-t-il à un disque ? (arbres et rochers ronds) : centre et rayon. */
    fun roundInfo(poly: List<Vec>): Pair<Vec, Double>? {
        if (poly.size < 10) return null
        var cx = 0.0
        var cy = 0.0
        for (p in poly) {
            cx += p.x
            cy += p.y
        }
        cx /= poly.size
        cy /= poly.size
        val rs = poly.map { hypot(it.x - cx, it.y - cy) }
        val r = rs.sum() / rs.size
        return if (rs.all { abs(it - r) < r * 0.08 }) Vec(cx, cy) to r else null
    }
}

/** Boîte englobante d'une zone (coin haut-gauche, largeur, hauteur). */
private data class ZoneBox(
    val x0: Double,
    val y0: Double,
    val w: Double,
    val h: Double,
)
