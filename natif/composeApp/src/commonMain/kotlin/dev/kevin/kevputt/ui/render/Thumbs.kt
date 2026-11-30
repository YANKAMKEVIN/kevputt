package dev.kevin.kevputt.ui.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.course.HoleDef
import dev.kevin.kevputt.domain.course.WorldId
import dev.kevin.kevputt.domain.game.Round
import dev.kevin.kevputt.domain.geometry.Vec
import dev.kevin.kevputt.presentation.play.Palettes
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/** Illustrations des menus (`thumbs.ts` du web) : vignettes des îles et ciel de l'écran titre. */
@Suppress("MagicNumber")
object Thumbs {
    private val paint = Paint().apply { filterQuality = FilterQuality.Low }

    /** Vignette d'une île : son fond et un de ses trous en miniature, posé en biais. */
    fun islandThumb(
        world: WorldId,
        w: Double,
        h: Double,
        density: Double,
    ): ImageBitmap {
        val dpr = min(2.0, max(1.0, density))
        val pal = Palettes[world]
        val img = ImageBitmap(max(1, ceil(w * dpr).toInt()), max(1, ceil(h * dpr).toInt()))
        val canvas = Canvas(img)
        // Pinceau propre à la vignette : elle se peint hors du fil de l'interface.
        val own = Paint().apply { filterQuality = FilterQuality.Low }
        canvas.drawImage(BackgroundRenderer.render(world, pal, w, h, dpr), Offset.Zero, own)
        val def = Course.world(world).holes[1]
        val s = h * dpr * 1.25 / def.size.h
        drawHoleTilted(
            Pen(canvas),
            def,
            Vec(w * dpr * 0.5, h * dpr * 0.55),
            s,
            -1.2,
            IslandRenderer.render(Round.compiledHole(def), pal, s),
            0.0,
            own,
        )
        return img
    }

    private fun drawHoleTilted(
        g: Pen,
        def: HoleDef,
        at: Vec,
        s: Double,
        rot: Double,
        island: ImageBitmap,
        t: Double,
        imagePaint: Paint = paint,
    ) {
        g.layer {
            translate(at.x, at.y)
            rotate(rot)
            canvas.drawImage(
                island,
                Offset(
                    (-(def.size.w / 2 + IslandRenderer.MARGIN) * s).toFloat(),
                    (
                        -(
                            def.size.h / 2 +
                                IslandRenderer.MARGIN
                        ) *
                            s
                    ).toFloat(),
                ),
                imagePaint,
            )
            scale(s)
            translate(-def.size.w / 2, -def.size.h / 2)
            Props.flag(this, def.cup, t, Palettes[def.world], 0.0)
        }
    }

    private class Isle(
        val img: ImageBitmap,
        val def: HoleDef,
        val s: Double,
    )

    private class TitleCache(
        val key: String,
        val bg: ImageBitmap,
        val isles: List<Isle>,
    )

    private var title: TitleCache? = null

    private val spots = listOf(Triple(0.5, 0.6, -0.08), Triple(0.16, 0.36, 0.25), Triple(0.86, 0.3, -0.3), Triple(0.83, 0.78, 0.2))
    private val holeOf = listOf(2, 0, 4, 0)

    /** Écran titre : quatre îles suspendues dans un ciel doré, qui flottent doucement. */
    fun drawTitle(
        scope: DrawScope,
        t: Double,
    ) = scope.drawIntoCanvas { canvas ->
        val density = scope.density.toDouble()
        val dpr = min(2.0, max(1.0, density))
        val w = scope.size.width / density
        val h = scope.size.height / density
        val key = "${w.roundToInt()}x${h.roundToInt()}@$dpr"
        val cache =
            title?.takeIf { it.key == key } ?: TitleCache(
                key,
                BackgroundRenderer.render(WorldId.VERGER, Palettes[WorldId.VERGER], w, h, dpr),
                Course.worlds.mapIndexed { i, wd ->
                    val def = wd.holes[holeOf[i]]
                    val s = min(w, h * 0.75) * dpr * (if (i == 0) 0.36 else 0.22) / def.size.w
                    Isle(IslandRenderer.render(Round.compiledHole(def), Palettes[wd.id], s), def, s)
                },
            ).also { title = it }
        canvas.drawImageRect(
            cache.bg,
            IntOffset.Zero,
            IntSize(cache.bg.width, cache.bg.height),
            IntOffset.Zero,
            IntSize(scope.size.width.roundToInt(), scope.size.height.roundToInt()),
            paint,
        )
        val g = Pen(canvas)
        g.layer {
            scale(density / dpr)
            val ww = w * dpr
            val hh = h * dpr
            cache.isles.forEachIndexed { i, isl ->
                val (sx, sy, sr) = spots[i]
                val bob = sin(t * 0.8 + i * 1.7) * 6 * dpr
                drawHoleTilted(this, isl.def, Vec(sx * ww, sy * hh + bob), isl.s, sr + sin(t * 0.5 + i) * 0.015, isl.img, t + i)
            }
        }
    }
}
