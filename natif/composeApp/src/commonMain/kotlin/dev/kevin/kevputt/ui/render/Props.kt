package dev.kevin.kevputt.ui.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RadialGradientShader
import dev.kevin.kevputt.domain.course.Bumper
import dev.kevin.kevputt.domain.course.Portal
import dev.kevin.kevputt.domain.course.Slider
import dev.kevin.kevputt.domain.course.Spinner
import dev.kevin.kevputt.domain.course.WorldId
import dev.kevin.kevputt.domain.geometry.Vec
import dev.kevin.kevputt.domain.physics.Movers
import dev.kevin.kevputt.domain.physics.Physics
import dev.kevin.kevputt.presentation.play.Palette
import dev.kevin.kit.math.JsMath
import dev.kevin.kit.random.Mulberry32
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

/** Décor et éléments animés du web (`props.ts`) : arbres, moulins, blocs, champignons, portails, drapeau, balle. */
@Suppress("MagicNumber", "TooManyFunctions")
object Props {
    /** Obstacle rond : pommier, rocher de grès, rocher-lanterne ou cristal selon l'île. */
    fun roundBlock(
        g: Pen,
        c: Vec,
        r: Double,
        pal: Palette,
        world: WorldId,
        seed: Long,
    ) {
        val rr = Mulberry32(JsMath.seed(seed.toInt().xor(JsMath.round(c.x * 13 + c.y * 7).toInt())))
        // Socle et ombre.
        g.shadowDisc(c.x, c.y + 2, r, rgba(0, 0, 0, 0.32), 8.0, 4.0, 7.0)
        g.disc(c.x, c.y + 2, r, pal.blockSide)
        when (world) {
            WorldId.VERGER -> appleTree(g, c, r, pal, rr)
            WorldId.DUNES -> sandstone(g, c, r, pal)
            WorldId.BAIE -> lantern(g, c, r, pal)
            WorldId.GLACIER -> crystal(g, c, r, pal)
        }
    }

    private fun appleTree(
        g: Pen,
        c: Vec,
        r: Double,
        pal: Palette,
        rr: Mulberry32,
    ) {
        // Feuillage en couches de papier, quelques pommes.
        for (i in 0 until 3) {
            val col = pal.leaf[i]
            val k = 1 - i * 0.22
            val off = -i * 3.0
            for (j in 0 until 6) {
                val a = j / 6.0 * PI * 2 + i
                g.disc(c.x + cos(a) * r * 0.42 * k, c.y + off + sin(a) * r * 0.42 * k, r * 0.62 * k, col)
            }
        }
        repeat(max(2, (r / 7).roundToInt())) {
            val a = rr.next() * PI * 2
            val d = rr.next() * r * 0.6
            g.disc(c.x + cos(a) * d, c.y - 5 + sin(a) * d, max(2.2, r * 0.13), pal.leaf[3])
            g.disc(c.x + cos(a) * d - 0.8, c.y - 5.8 + sin(a) * d, 0.9, rgba(255, 255, 255, 0.7))
        }
    }

    private fun sandstone(
        g: Pen,
        c: Vec,
        r: Double,
        pal: Palette,
    ) {
        g.disc(c.x, c.y, r, pal.block)
        g.disc(c.x - r * 0.12, c.y - r * 0.18, r * 0.8, pal.blockTop)
        for (i in 1..3) {
            g.arc(c.x - r * 0.12, c.y - r * 0.18, r * 0.8 * (i / 3.5), 0.1 * PI, 0.9 * PI, shade(pal.block, -0.15), 1.2)
        }
        g.disc(c.x - r * 0.35, c.y - r * 0.45, r * 0.18, rgba(255, 255, 255, 0.35))
    }

    private fun lantern(
        g: Pen,
        c: Vec,
        r: Double,
        pal: Palette,
    ) {
        g.disc(c.x, c.y, r, pal.block)
        g.disc(c.x - r * 0.15, c.y - r * 0.2, r * 0.75, pal.blockTop)
        g.disc(c.x, c.y - r * 0.3, r * 1.6, glow(c.x, c.y - r * 0.3, r * 1.6, rgba(255, 204, 102, 0.55)))
        val shell =
            Path().apply {
                addOval(
                    Rect(
                        (c.x - r * 0.28).toFloat(),
                        (c.y - r * 0.35 - r * 0.36).toFloat(),
                        (c.x + r * 0.28).toFloat(),
                        (
                            c.y - r * 0.35 +
                                r * 0.36
                        ).toFloat(),
                    ),
                )
            }
        g.fill(shell, 0xFFE7553FL)
        g.disc(c.x, c.y - r * 0.35, r * 0.14, 0xFFFFE08AL)
    }

    private fun crystal(
        g: Pen,
        c: Vec,
        r: Double,
        pal: Palette,
    ) {
        g.disc(c.x, c.y, r, pal.block)
        val n = 6
        for (i in 0 until n) {
            val a0 = i.toDouble() / n * PI * 2 - PI / 2
            val a1 = (i + 1.0) / n * PI * 2 - PI / 2
            g.fillPoly(
                listOf(
                    Vec(c.x, c.y - r * 0.15),
                    Vec(c.x + cos(a0) * r * 0.92, c.y + sin(a0) * r * 0.92),
                    Vec(c.x + cos(a1) * r * 0.92, c.y + sin(a1) * r * 0.92),
                ),
                if (i % 2 == 1) pal.blockTop else shade(pal.blockTop, 0.35),
            )
        }
        g.disc(c.x - r * 0.3, c.y - r * 0.4, r * 0.12, 0xFFFFFFFFL)
    }

    /** Halo radial d'une couleur vers sa transparence. */
    fun glow(
        x: Double,
        y: Double,
        r: Double,
        color: Long,
    ) = RadialGradientShader(Offset(x.toFloat(), y.toFloat()), r.toFloat(), listOf(Color(color), Color(color.withAlpha(0.0))))

    fun spinner(
        g: Pen,
        s: Spinner,
        t: Double,
        pal: Palette,
    ) {
        val base = Movers.spinnerAngle(s, t)
        for (pass in 0..1) {
            for (i in 0 until s.arms) {
                val a = base + i * PI * 2 / s.arms
                g.layer {
                    translate(s.c.x + if (pass == 1) 0.0 else 3.0, s.c.y + if (pass == 1) 0.0 else 5.0)
                    rotate(a)
                    if (pass == 0) {
                        rect(0.0, -s.half - 1, s.len, s.half * 2 + 2, rgba(0, 0, 0, 0.25))
                    } else {
                        rect(0.0, -s.half, s.len, s.half * 2, shade(pal.rail, -0.2))
                        // Toile de la pale.
                        fillPoly(
                            listOf(Vec(s.len * 0.25, -s.half), Vec(s.len, -s.half - 8), Vec(s.len, -s.half)),
                            if (i % 2 == 1) pal.accent else pal.railTop,
                        )
                        rect(2.0, -s.half, s.len - 2, 1.4, pal.railTop)
                    }
                }
            }
        }
        g.disc(s.c.x, s.c.y, s.half + 5, shade(pal.block, -0.2))
        g.disc(s.c.x, s.c.y - 1, s.half + 3, pal.accent)
        g.disc(s.c.x - 1, s.c.y - 2, 2.0, rgba(255, 255, 255, 0.7))
    }

    fun slider(
        g: Pen,
        s: Slider,
        t: Double,
        pal: Palette,
    ) {
        val poly = Movers.sliderPoly(s, t)
        g.shadow(g.poly(poly, 0.0, 3.0), rgba(0, 0, 0, 0.3), 6.0, 0.0, 6.0)
        g.fillPoly(poly, pal.blockSide, 0.0, 3.0)
        g.fillPoly(poly, pal.block)
        g.fillPoly(poly, pal.blockTop, 0.0, -3.0)
        // Bandes d'avertissement.
        val a = poly[0]
        val b = poly[1]
        val c2 = poly[2]
        g.layer {
            clip(poly(poly, 0.0, -3.0))
            val w = hypot(b.x - a.x, b.y - a.y)
            var k = 0.0
            while (k < w + 30) {
                segment(a.x + k, a.y - 6, a.x + k - 14, c2.y + 2, pal.accent, 4.0, androidx.compose.ui.graphics.StrokeCap.Butt)
                k += 12
            }
        }
        g.strokePoly(poly, shade(pal.blockTop, 0.4), 1.2, 0.0, -3.5)
    }

    fun bumper(
        g: Pen,
        bu: Bumper,
        t: Double,
        hitAge: Double,
        pal: Palette,
        world: WorldId,
    ) {
        val pulse = if (hitAge < 0.35) 1 + sin(hitAge / 0.35 * PI) * 0.25 else 1 + sin(t * 2 + bu.c.x) * 0.03
        val r = bu.r * pulse
        g.disc(bu.c.x + 3, bu.c.y + 5, r, rgba(0, 0, 0, 0.22))
        if (world == WorldId.BAIE) {
            // Méduse lumineuse.
            g.disc(bu.c.x, bu.c.y, r * 2.2, glow(bu.c.x, bu.c.y, r * 2.2, rgba(232, 137, 196, 0.5)))
        }
        g.disc(bu.c.x, bu.c.y, r, pal.bumper)
        g.disc(bu.c.x - r * 0.1, bu.c.y - r * 0.15, r * 0.72, pal.bumperTop)
        g.disc(bu.c.x, bu.c.y, r * 0.3, pal.bumper)
        for (i in 0 until 5) {
            val a = i / 5.0 * PI * 2 + t * 0.5
            g.disc(bu.c.x + cos(a) * r * 0.55, bu.c.y + sin(a) * r * 0.55, r * 0.09, 0xFFFFFFFFL)
        }
    }

    fun portal(
        g: Pen,
        p: Portal,
        t: Double,
        pal: Palette,
    ) {
        for ((pos, k) in listOf(p.a to 1, p.b to -1)) {
            val halo =
                RadialGradientShader(
                    Offset(pos.x.toFloat(), pos.y.toFloat()),
                    (p.r * 2.2).toFloat(),
                    listOf(Color(rgba(160, 230, 255, 0.75)), Color(rgba(120, 160, 255, 0.0))),
                )
            g.disc(pos.x, pos.y, p.r * 2.2, halo)
            g.disc(pos.x, pos.y, p.r, 0xFF1B1640L)
            g.layer {
                translate(pos.x, pos.y)
                rotate(t * 2.4 * k)
                for (i in 0 until 3) {
                    arc(0.0, 0.0, p.r * (0.35 + i * 0.22), i * 2.0, i * 2.0 + PI * 1.2, if (k > 0) pal.accent else 0xFF9FE8FFL, 2.0)
                }
            }
        }
    }

    fun star(
        g: Pen,
        at: Vec,
        t: Double,
    ) {
        val bob = sin(t * 3) * 2
        g.disc(at.x + 2, at.y + 6, 6.0, rgba(0, 0, 0, 0.18))
        val path = g.star(at.x, at.y - 4 + bob, 10.0, 0.48, -PI / 2 + sin(t * 1.5) * 0.15)
        g.fill(path, 0xFFFFCF3FL)
        g.stroke(path, 0xFFD68A12L, 1.5)
        g.disc(at.x - 3, at.y - 8 + bob, 1.6, rgba(255, 255, 255, 0.9))
    }

    fun flag(
        g: Pen,
        cup: Vec,
        t: Double,
        pal: Palette,
        lowered: Double,
    ) {
        val h = 46 * (1 - lowered)
        if (h < 2) return
        val x = cup.x + 0.5
        val y = cup.y
        g.segment(x + 2, y + 1, x + 2 + h * 0.5, y + 1 + h * 0.15, rgba(0, 0, 0, 0.2), 2.5)
        g.segment(x, y, x, y - h, 0xFFF4ECD8L, 2.2)
        val cloth = Path()
        cloth.moveTo(x.toFloat(), (y - h).toFloat())
        for (i in 0..8) {
            val u = i / 8.0
            cloth.lineTo((x + u * 24).toFloat(), (y - h + 1 + sin(t * 5 - u * 4) * 2.4 * u).toFloat())
        }
        for (i in 8 downTo 0) {
            val u = i / 8.0
            cloth.lineTo((x + u * 24).toFloat(), (y - h + 15 + sin(t * 5 - u * 4) * 2.4 * u - u * 2).toFloat())
        }
        cloth.close()
        g.fill(cloth, pal.flag)
    }

    fun ball(
        g: Pen,
        p: Vec,
        sink: Double,
        color: Long,
    ) {
        val r = Physics.BALL_R * (1 - sink * 0.5)
        g.disc(p.x + 2.2, p.y + 3, r * 0.95, rgba(0, 0, 0, 0.28 * (1 - sink)))
        val grd =
            RadialGradientShader(
                Offset((p.x - r * 0.4).toFloat(), (p.y - r * 0.45).toFloat()),
                (r * 1.45).toFloat(),
                listOf(Color(0xFFFFFFFF), Color(color), Color(shade(color, -0.32))),
                listOf(0f, 0.5f, 0.95f),
            )
        g.disc(p.x, p.y, r, grd)
    }
}
