package dev.kevin.kevputt.ui.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RadialGradientShader
import dev.kevin.kevputt.domain.course.WorldId
import dev.kevin.kevputt.presentation.play.Palette
import dev.kevin.kit.random.Mulberry32
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.sin

/**
 * Fond d'une île (`renderBackground` du web) : ciel, astre, reliefs lointains en couches de papier,
 * nuages et îlots flottants. Rendu une fois par taille d'écran.
 */
@Suppress("MagicNumber")
object BackgroundRenderer {
    fun render(
        world: WorldId,
        pal: Palette,
        w: Double,
        h: Double,
        dpr: Double,
    ): ImageBitmap {
        val img = ImageBitmap(max(1, ceil(w * dpr).toInt()), max(1, ceil(h * dpr).toInt()))
        val g = Pen(Canvas(img))
        g.scale(dpr)
        val sky = LinearGradientShader(Offset.Zero, Offset(0f, h.toFloat()), listOf(Color(pal.skyTop), Color(pal.skyBottom)))
        g.rect(0.0, 0.0, w, h, sky)
        val r = Mulberry32(world.code.length * 977L + 3)
        if (pal.night) moon(g, pal, r, w, h) else sun(g, world, w, h)
        farHills(g, world, pal, r, w, h)
        if (world == WorldId.BAIE) bay(g, r, w, h)
        repeat(6) { cloud(g, r.next() * w, h * (0.08 + r.next() * 0.5), 18 + r.next() * 26, pal) }
        repeat(5) { islet(g, r.next() * w, h * (0.15 + r.next() * 0.75), 14 + r.next() * 22, pal, r.next()) }
        PaperGrain.apply(Canvas(img), img.width.toFloat(), img.height.toFloat(), 0.12f, BlendMode.Multiply)
        return img
    }

    private fun moon(
        g: Pen,
        pal: Palette,
        r: Mulberry32,
        w: Double,
        h: Double,
    ) {
        repeat(120) {
            val x = r.next() * w
            val y = r.next() * h * 0.7
            val rad = r.next() * 1.3 + 0.3
            g.disc(x, y, rad, rgba(255, 250, 220, 0.3 + r.next() * 0.6))
        }
        val mx = w * 0.78
        val my = h * 0.16
        g.disc(mx, my, 90.0, Props.glow(mx, my, 90.0, rgba(255, 240, 200, 0.5)))
        g.disc(mx, my, 26.0, 0xFFFFF1C9L)
        g.disc(mx + 9, my - 6, 22.0, pal.skyTop)
    }

    private fun sun(
        g: Pen,
        world: WorldId,
        w: Double,
        h: Double,
    ) {
        val sx = w * 0.24
        val sy = if (world == WorldId.GLACIER) h * 0.18 else h * 0.3
        val halo =
            RadialGradientShader(
                Offset(sx.toFloat(), sy.toFloat()),
                170f,
                listOf(Color(rgba(255, 250, 225, 0.95)), Color(rgba(255, 240, 200, 0.55)), Color(rgba(255, 240, 200, 0.0))),
                listOf(0f, 0.25f, 1f),
            )
        g.disc(sx, sy, 170.0, halo)
        g.disc(sx, sy, 34.0, 0xFFFFF6DCL)
    }

    private fun farHills(
        g: Pen,
        world: WorldId,
        pal: Palette,
        r: Mulberry32,
        w: Double,
        h: Double,
    ) {
        pal.far.forEachIndexed { i, col ->
            val base = h * (0.52 + i * 0.14)
            val amp =
                when (world) {
                    WorldId.GLACIER -> 70.0 - i * 12
                    WorldId.DUNES -> 26.0
                    WorldId.BAIE -> 10.0
                    WorldId.VERGER -> 34.0
                }
            val freq = if (world == WorldId.GLACIER) 0.018 else 0.008 + i * 0.003
            val step = if (world == WorldId.GLACIER) 34.0 else 8.0
            val p = Path().apply { moveTo(0f, h.toFloat()) }
            var x = 0.0
            while (x <= w + 10) {
                val y =
                    if (world == WorldId.GLACIER) {
                        base - abs(sin(x * freq + i * 2.1)) * amp - r.next() * 10
                    } else {
                        base - sin(x * freq + i * 1.7) * amp - sin(x * freq * 2.3 + i) * amp * 0.4
                    }
                p.lineTo(x.toFloat(), y.toFloat())
                x += step
            }
            p.lineTo(w.toFloat(), h.toFloat())
            p.close()
            g.shadow(p, rgba(0, 0, 0, 0.12), 10.0, 0.0, -2.0)
            g.fill(p, col)
            if (world == WorldId.GLACIER) {
                g.layer {
                    clip(p)
                    rect(0.0, 0.0, w, base - amp * 0.7, rgba(255, 255, 255, 0.35))
                }
            }
        }
    }

    /** Reflets de lune sur la mer et phare lointain. */
    private fun bay(
        g: Pen,
        r: Mulberry32,
        w: Double,
        h: Double,
    ) {
        repeat(26) {
            val y = h * 0.6 + r.next() * h * 0.38
            val a = 0.15 + r.next() * 0.25
            val x = w * 0.78 - 20 - r.next() * 30
            val len = 30 + r.next() * 60
            g.rect(x, y, len, 1.5, rgba(255, 230, 170, a))
        }
        g.rect(w * 0.12, h * 0.48, 10.0, 46.0, 0xFF151A3DL)
        val roof =
            Path().apply {
                moveTo((w * 0.12 - 3).toFloat(), (h * 0.48).toFloat())
                lineTo((w * 0.12 + 5).toFloat(), (h * 0.455).toFloat())
                lineTo((w * 0.12 + 13).toFloat(), (h * 0.48).toFloat())
                close()
            }
        g.fill(roof, 0xFF151A3DL)
        g.disc(w * 0.12 + 5, h * 0.47, 3.0, 0xFFFFD77AL)
    }

    private fun arcRect(
        x: Double,
        y: Double,
        r: Double,
    ) = Rect((x - r).toFloat(), (y - r).toFloat(), (x + r).toFloat(), (y + r).toFloat())

    /** Nuage en papier : une seule forme (union des bosses) pour éviter les superpositions translucides. */
    private fun cloud(
        g: Pen,
        x: Double,
        y: Double,
        s: Double,
        pal: Palette,
    ) {
        val deg = 180.0 / PI
        val p = Path()
        p.arcTo(arcRect(x, y, s), 180f, 180f, true)
        p.arcTo(arcRect(x + s * 0.9, y + s * 0.2, s * 0.75), (1.25 * 180).toFloat(), ((0.5 - 1.25 + 2) * PI * deg).toFloat(), false)
        p.lineTo((x - s * 0.9).toFloat(), (y + s * 0.9).toFloat())
        p.arcTo(arcRect(x - s * 0.9, y + s * 0.25, s * 0.65), 90f, ((1.7 - 0.5) * PI * deg).toFloat(), false)
        p.close()
        g.shadow(p, rgba(0, 0, 0, 0.08), 6.0, 0.0, 3.0)
        g.fill(p, if (pal.night) rgba(120, 125, 190, 0.4) else rgba(255, 255, 255, 0.82))
    }

    private fun islet(
        g: Pen,
        x: Double,
        y: Double,
        s: Double,
        pal: Palette,
        k: Double,
    ) {
        g.layer {
            alpha = 0.85f
            val under =
                Path().apply {
                    moveTo((x - s).toFloat(), y.toFloat())
                    quadraticTo(x.toFloat(), (y + s * 1.6).toFloat(), (x + s).toFloat(), y.toFloat())
                    close()
                }
            fill(under, shade(pal.earth, -0.1))
            val top =
                Path().apply {
                    addOval(
                        Rect((x - s).toFloat(), (y - s * 0.32).toFloat(), (x + s).toFloat(), (y + s * 0.32).toFloat()),
                    )
                }
            fill(top, pal.grassA)
            if (k > 0.4) {
                disc(x - s * 0.3, y - s * 0.45, s * 0.38, pal.leaf[0])
                disc(x - s * 0.15, y - s * 0.6, s * 0.28, pal.leaf[1])
            }
        }
    }
}
