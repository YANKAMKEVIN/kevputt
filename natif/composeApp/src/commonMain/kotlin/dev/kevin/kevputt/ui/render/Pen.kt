package dev.kevin.kevputt.ui.render

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import dev.kevin.kevputt.domain.geometry.Vec
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Petit pinceau à la manière du canvas 2D du web, sur le `Canvas` de Compose : le rendu natif reprend
 * les mêmes appels (polygones, disques, ombres floues, transparence globale). Les ombres sont données
 * en pixels comme sur le web ([pxScale] = pixels par unité du dessin courant).
 */
@Suppress("TooManyFunctions")
class Pen(
    val canvas: Canvas,
    var pxScale: Float = 1f,
) {
    private val fill = Paint().apply { isAntiAlias = true }
    private val line =
        Paint().apply {
            isAntiAlias = true
            style = PaintingStyle.Stroke
            strokeCap = StrokeCap.Round
            strokeJoin = StrokeJoin.Round
        }
    private val shadowPaint = Paint().apply { isAntiAlias = true }
    private val scratch = Path()
    private val stack = ArrayList<FloatArray>()

    /** Transparence globale (`globalAlpha`). */
    var alpha = 1f

    fun save() {
        canvas.save()
        stack += floatArrayOf(alpha, pxScale)
    }

    fun restore() {
        canvas.restore()
        val s = stack.removeAt(stack.lastIndex)
        alpha = s[0]
        pxScale = s[1]
    }

    inline fun layer(block: Pen.() -> Unit) {
        save()
        try {
            block()
        } finally {
            restore()
        }
    }

    fun translate(
        x: Double,
        y: Double,
    ) = canvas.translate(x.toFloat(), y.toFloat())

    fun scale(s: Double) {
        canvas.scale(s.toFloat(), s.toFloat())
        pxScale *= s.toFloat()
    }

    fun rotate(rad: Double) = canvas.rotate((rad * DEG).toFloat())

    fun clip(poly: List<Vec>) = canvas.clipPath(poly(poly))

    fun clip(path: Path) = canvas.clipPath(path)

    /** Chemin d'un polygone, réutilisé : à consommer tout de suite. */
    fun poly(
        poly: List<Vec>,
        dx: Double = 0.0,
        dy: Double = 0.0,
    ): Path {
        scratch.reset()
        poly.forEachIndexed { i, p ->
            val x = (p.x + dx).toFloat()
            val y = (p.y + dy).toFloat()
            if (i == 0) scratch.moveTo(x, y) else scratch.lineTo(x, y)
        }
        scratch.close()
        return scratch
    }

    private fun Paint.paint(color: Long) {
        this.shader = null
        this.color = Color(color)
        this.alpha = this.alpha * this@Pen.alpha
    }

    fun fill(
        path: Path,
        color: Long,
    ) {
        fill.paint(color)
        canvas.drawPath(path, fill)
    }

    fun fill(
        path: Path,
        shader: Shader,
    ) {
        fill.color = Color.Black
        fill.alpha = alpha
        fill.shader = shader
        canvas.drawPath(path, fill)
        fill.shader = null
    }

    fun fillPoly(
        poly: List<Vec>,
        color: Long,
        dx: Double = 0.0,
        dy: Double = 0.0,
    ) = fill(poly(poly, dx, dy), color)

    fun stroke(
        path: Path,
        color: Long,
        width: Double,
        dash: FloatArray? = null,
        cap: StrokeCap = StrokeCap.Round,
    ) {
        line.paint(color)
        line.strokeWidth = width.toFloat()
        line.strokeCap = cap
        line.pathEffect = dash?.let { PathEffect.dashPathEffect(it) }
        canvas.drawPath(path, line)
        line.pathEffect = null
    }

    fun strokePoly(
        poly: List<Vec>,
        color: Long,
        width: Double,
        dx: Double = 0.0,
        dy: Double = 0.0,
        dash: FloatArray? = null,
    ) = stroke(poly(poly, dx, dy), color, width, dash)

    fun disc(
        x: Double,
        y: Double,
        r: Double,
        color: Long,
    ) {
        if (r <= 0) return
        fill.paint(color)
        canvas.drawCircle(Offset(x.toFloat(), y.toFloat()), r.toFloat(), fill)
    }

    fun disc(
        x: Double,
        y: Double,
        r: Double,
        shader: Shader,
    ) {
        if (r <= 0) return
        fill.color = Color.Black
        fill.alpha = alpha
        fill.shader = shader
        canvas.drawCircle(Offset(x.toFloat(), y.toFloat()), r.toFloat(), fill)
        fill.shader = null
    }

    fun rect(
        x: Double,
        y: Double,
        w: Double,
        h: Double,
        color: Long,
    ) {
        fill.paint(color)
        canvas.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), fill)
    }

    fun rect(
        x: Double,
        y: Double,
        w: Double,
        h: Double,
        shader: Shader,
    ) {
        fill.color = Color.Black
        fill.alpha = alpha
        fill.shader = shader
        canvas.drawRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), fill)
        fill.shader = null
    }

    fun segment(
        x0: Double,
        y0: Double,
        x1: Double,
        y1: Double,
        color: Long,
        width: Double,
        cap: StrokeCap = StrokeCap.Round,
    ) {
        line.paint(color)
        line.strokeWidth = width.toFloat()
        line.strokeCap = cap
        canvas.drawLine(Offset(x0.toFloat(), y0.toFloat()), Offset(x1.toFloat(), y1.toFloat()), line)
    }

    /** Arc de cercle tracé dans le sens horaire de `from` à `to` (radians, repère écran). */
    fun arc(
        cx: Double,
        cy: Double,
        r: Double,
        from: Double,
        to: Double,
        color: Long,
        width: Double,
    ) {
        if (r <= 0) return
        line.paint(color)
        line.strokeWidth = width.toFloat()
        line.strokeCap = StrokeCap.Butt
        canvas.drawArc(
            (cx - r).toFloat(),
            (cy - r).toFloat(),
            (cx + r).toFloat(),
            (cy + r).toFloat(),
            (from * DEG).toFloat(),
            ((to - from) * DEG).toFloat(),
            false,
            line,
        )
    }

    /**
     * Ombre portée floue d'une forme (`shadowColor`, `shadowBlur`, `shadowOffset` du web, en pixels).
     * À dessiner juste avant la forme elle-même.
     */
    fun shadow(
        path: Path,
        color: Long,
        blurPx: Double,
        offXPx: Double,
        offYPx: Double,
    ) {
        val k = if (pxScale > 0f) 1f / pxScale else 1f
        shadowPaint.color = Color(color)
        shadowPaint.alpha = shadowPaint.alpha * alpha
        shadowPaint.blur((blurPx / 2).toFloat() * k)
        canvas.save()
        canvas.translate(offXPx.toFloat() * k, offYPx.toFloat() * k)
        canvas.drawPath(path, shadowPaint)
        canvas.restore()
    }

    fun shadowDisc(
        x: Double,
        y: Double,
        r: Double,
        color: Long,
        blurPx: Double,
        offXPx: Double,
        offYPx: Double,
    ) {
        scratch.reset()
        scratch.addOval(Rect(Offset(x.toFloat(), y.toFloat()), r.toFloat()))
        shadow(scratch, color, blurPx, offXPx, offYPx)
    }

    /** Rectangle arrondi (chemin neuf). */
    fun roundRect(
        x: Double,
        y: Double,
        w: Double,
        h: Double,
        r: Double,
    ): Path =
        Path().apply {
            addRoundRect(RoundRect(x.toFloat(), y.toFloat(), (x + w).toFloat(), (y + h).toFloat(), CornerRadius(r.toFloat())))
        }

    /** Étoile à cinq branches (chemin réutilisé). */
    fun star(
        x: Double,
        y: Double,
        r: Double,
        inner: Double = STAR_INNER,
        rot: Double = -PI / 2,
    ): Path {
        scratch.reset()
        for (i in 0 until STAR_POINTS * 2) {
            val rr = if (i % 2 == 1) r * inner else r
            val a = rot + i * PI / STAR_POINTS
            val px = (x + cos(a) * rr).toFloat()
            val py = (y + sin(a) * rr).toFloat()
            if (i == 0) scratch.moveTo(px, py) else scratch.lineTo(px, py)
        }
        scratch.close()
        return scratch
    }

    companion object {
        const val DEG = 180.0 / PI
        const val STAR_INNER = 0.45
        const val STAR_POINTS = 5
    }
}
