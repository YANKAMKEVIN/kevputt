package dev.kevin.kevputt.ui.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import dev.kevin.kevputt.domain.course.SurfaceKind
import dev.kevin.kevputt.domain.geometry.Vec
import dev.kevin.kevputt.domain.model.Quality
import dev.kevin.kevputt.domain.physics.CompiledHole
import dev.kevin.kevputt.domain.physics.Physics
import dev.kevin.kevputt.presentation.play.AimView
import dev.kevin.kevputt.presentation.play.Camera
import dev.kevin.kevputt.presentation.play.Fx
import dev.kevin.kevputt.presentation.play.Palette
import dev.kevin.kevputt.presentation.play.ParticleKind
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Ce que la scène montre à une image donnée. */
@Suppress("LongParameterList") // Instantané de l'image, comme `SceneState` du web.
class SceneFrame(
    val hole: CompiledHole,
    val pal: Palette,
    val camera: Camera,
    val t: Double,
    val ball: Vec,
    val sink: Double,
    val starTaken: Boolean,
    val aim: AimView?,
    val bumperHits: DoubleArray,
    val ballColor: Long,
    val fx: Fx,
    val quality: Quality,
)

/**
 * Compose fond, île pré-rendue et éléments animés (`Scene` du web). Ne garde que des caches :
 * le fond par taille d'écran, l'île par trou et par échelle. La qualité plafonne la résolution
 * des caches (« Économe » : 1 pixel par point).
 */
@Suppress("MagicNumber")
class SceneRenderer {
    private var bg: ImageBitmap? = null
    private var bgKey = ""
    private var island: ImageBitmap? = null
    private var islandKey = ""
    private var islandScale = 0.0
    private val imagePaint = Paint().apply { filterQuality = FilterQuality.Low }

    fun draw(
        scope: DrawScope,
        f: SceneFrame,
    ) = scope.drawIntoCanvas { canvas ->
        val density = scope.density.toDouble()
        val dpr = min(maxDpr(f.quality), max(1.0, density))
        val cam = f.camera
        val def = f.hole.def
        val key = "${def.world}:${cam.viewW.roundToInt()}x${cam.viewH.roundToInt()}@$dpr"
        val background =
            bg?.takeIf { bgKey == key } ?: BackgroundRenderer.render(def.world, f.pal, cam.viewW, cam.viewH, dpr).also {
                bg = it
                bgKey = key
            }
        canvas.drawImageRect(
            background,
            IntOffset.Zero,
            IntSize(background.width, background.height),
            IntOffset.Zero,
            IntSize(scope.size.width.roundToInt(), scope.size.height.roundToInt()),
            imagePaint,
        )
        val want = cam.scale * dpr
        val img =
            island?.takeIf { islandKey == def.id && abs(want - islandScale) <= 0.02 }
                ?: IslandRenderer.render(f.hole, f.pal, want).also {
                    island = it
                    islandKey = def.id
                    islandScale = want
                }
        val o = cam.toScreen(Vec.ZERO)
        val g = Pen(canvas)
        g.layer {
            translate(o.x * density, o.y * density)
            scale(cam.scale * density)
            layer {
                translate(-IslandRenderer.MARGIN, -IslandRenderer.MARGIN)
                scale(1 / islandScale)
                canvas.drawImage(img, Offset.Zero, imagePaint)
            }
            scene(this, f)
        }
    }

    private fun scene(
        g: Pen,
        f: SceneFrame,
    ) {
        val def = f.hole.def
        // Revêtements animés (sur le green).
        g.layer {
            clip(def.green)
            for (z in f.hole.zones) {
                if (z.kind != SurfaceKind.BOOST && z.kind != SurfaceKind.SLOPE && z.kind != SurfaceKind.WATER) continue
                layer {
                    clip(z.poly)
                    if (z.kind ==
                        SurfaceKind.WATER
                    ) {
                        shimmer(this, f.hole, z.poly, f.t)
                    } else {
                        chevrons(
                            this,
                            z.poly,
                            z.dir ?: Vec(0.0, -1.0),
                            f.t,
                            z.kind == SurfaceKind.BOOST,
                        )
                    }
                }
            }
        }
        for (p in def.portals) Props.portal(g, p, f.t, f.pal)
        def.bumpers.forEachIndexed { i, b -> Props.bumper(g, b, f.t, f.bumperHits.getOrElse(i) { 9.0 }, f.pal, def.world) }
        if (!f.starTaken) Props.star(g, def.star, f.t)
        f.aim?.let { aim(g, f.ball, it) }
        Props.ball(g, f.ball, f.sink, f.ballColor)
        for (s in def.sliders) Props.slider(g, s, f.t, f.pal)
        for (s in def.spinners) Props.spinner(g, s, f.t, f.pal)
        Props.flag(g, def.cup, f.t, f.pal, min(1.0, f.sink * 1.4))
        fx(g, f.fx)
    }

    private fun chevrons(
        g: Pen,
        poly: List<Vec>,
        dir: Vec,
        t: Double,
        strong: Boolean,
    ) {
        val cx = poly.sumOf { it.x } / poly.size
        val cy = poly.sumOf { it.y } / poly.size
        g.translate(cx, cy)
        g.rotate(atan2(dir.y, dir.x))
        val speed = if (strong) 60.0 else 18.0
        val gap = if (strong) 22.0 else 34.0
        val off = (t * speed) % gap
        val color = if (strong) rgba(255, 230, 140, 0.9) else rgba(255, 255, 255, 0.35)
        val width = if (strong) 3.5 else 2.5
        val p = Path()
        var x = -200 + off
        while (x < 200) {
            var y = -240.0
            while (y <= 240) {
                val yy = if (strong) 0.0 else y
                p.moveTo((x - 7).toFloat(), (yy - 9).toFloat())
                p.lineTo(x.toFloat(), yy.toFloat())
                p.lineTo((x - 7).toFloat(), (yy + 9).toFloat())
                if (strong) break
                y += 40
            }
            x += gap
        }
        g.stroke(p, color, width)
    }

    private fun shimmer(
        g: Pen,
        h: CompiledHole,
        poly: List<Vec>,
        t: Double,
    ) {
        val minX = poly.minOf { it.x }
        val maxX = poly.maxOf { it.x }
        val minY = poly.minOf { it.y }
        val maxY = poly.maxOf { it.y }
        val p = Path()
        var y = minY + 10
        while (y < maxY) {
            var pen = false
            var x = minX
            while (x <= maxX) {
                val yy = y + sin(x * 0.06 + t * 1.6 + y) * 2.2
                // On ne fait pas miroiter les pontons posés sur l'eau.
                if (h.zoneAt(Vec(x, yy))?.kind != SurfaceKind.WATER) {
                    pen = false
                } else {
                    if (pen) p.lineTo(x.toFloat(), yy.toFloat()) else p.moveTo(x.toFloat(), yy.toFloat())
                    pen = true
                }
                x += 8
            }
            y += 22
        }
        g.stroke(p, rgba(255, 255, 255, 0.35), 1.2, cap = StrokeCap.Butt)
    }

    private fun aim(
        g: Pen,
        ball: Vec,
        aim: AimView,
    ) {
        // Guide de trajectoire : pointillés qui s'estompent.
        val n = max(1, aim.preview.size)
        aim.preview.forEachIndexed { i, p ->
            if (i % 2 == 1) return@forEachIndexed
            g.disc(p.x, p.y, 1.8, rgba(255, 255, 255, 0.85 * (1 - i.toDouble() / n)))
        }
        // Flèche de puissance.
        val len = 22 + aim.power * 70
        val dx = cos(aim.angle)
        val dy = sin(aim.angle)
        val tipX = ball.x + dx * len
        val tipY = ball.y + dy * len
        val col =
            if (aim.power < 0.5) {
                rgba((120 + aim.power * 2 * 135).roundToInt(), 210, 90)
            } else {
                rgba(255, (210 - (aim.power - 0.5) * 2 * 150).roundToInt(), 70)
            }
        val start = Physics.BALL_R + 3
        g.segment(ball.x + dx * start + 1.5, ball.y + dy * start + 2.5, tipX + 1.5, tipY + 2.5, rgba(0, 0, 0, 0.25), 7.0)
        g.segment(ball.x + dx * start, ball.y + dy * start, tipX, tipY, col, 5.0)
        g.fillPoly(listOf(Vec(tipX + dx * 9, tipY + dy * 9), Vec(tipX - dy * 7, tipY + dx * 7), Vec(tipX + dy * 7, tipY - dx * 7)), col)
        // Anneau de puissance autour de la balle.
        g.arc(ball.x, ball.y, Physics.BALL_R + 7, -PI / 2, -PI / 2 + aim.power * PI * 2, rgba(255, 255, 255, 0.9), 2.5)
    }

    private fun fx(
        g: Pen,
        fx: Fx,
    ) {
        for (p in fx.particles) {
            val k = 1 - p.life / p.max
            g.layer {
                alpha = (k * 1.5).coerceIn(0.0, 1.0).toFloat()
                when (p.kind) {
                    ParticleKind.DOT, ParticleKind.SPLASH -> disc(p.x, p.y, p.size * (0.5 + k * 0.5), p.color)
                    ParticleKind.RING -> arc(p.x, p.y, p.size * (1.4 - k), 0.0, PI * 2, p.color, 2.5 * k)
                    ParticleKind.CONFETTI -> {
                        translate(p.x, p.y)
                        rotate(p.rot)
                        rect(-p.size / 2, -p.size / 4, p.size, p.size / 2 * abs(cos(p.rot * 2)) + 0.5, p.color)
                    }
                    ParticleKind.STAR -> fill(star(p.x, p.y, p.size * k + 1, 0.45, p.rot), p.color)
                }
            }
        }
    }

    companion object {
        /** Plafond de résolution des caches selon la qualité (valeurs du web). */
        fun maxDpr(q: Quality): Double =
            when (q) {
                Quality.BASSE -> 1.0
                Quality.AUTO -> 2.0
                Quality.HAUTE -> 2.5
            }
    }
}
