package dev.kevin.kevputt.ui.render

import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import dev.kevin.kit.random.Mulberry32
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Grain de papier du web (bruit doux et fibres), généré une fois puis posé en motif. */
object PaperGrain {
    private const val SIZE = 256
    private const val BASE = 200
    private const val SPREAD = 55
    private const val FIBERS = 70
    private const val FIBER_ALPHA = 0.08
    private const val FIBER_COLOR = 0xFF6B5A4AL
    private const val GREEN_SHIFT = 4
    private const val BLUE_SHIFT = 10

    val texture: ImageBitmap by lazy(::build)

    private fun build(): ImageBitmap {
        val img = ImageBitmap(SIZE, SIZE)
        val c = Canvas(img)
        val r = Mulberry32(7)
        // Un niveau de gris par pixel, regroupés par niveau pour ne dessiner que quelques lots de points.
        val levels = Array(SPREAD + 1) { ArrayList<Float>() }
        for (i in 0 until SIZE * SIZE) {
            val n = (r.next() * SPREAD).toInt()
            levels[n].add((i % SIZE) + 0.5f)
            levels[n].add((i / SIZE) + 0.5f)
        }
        val dot =
            Paint().apply {
                strokeWidth = 1f
                strokeCap = StrokeCap.Square
                isAntiAlias = false
            }
        levels.forEachIndexed { k, pts ->
            if (pts.isEmpty()) return@forEachIndexed
            val n = BASE + k
            dot.color = Color(n, n - GREEN_SHIFT, n - BLUE_SHIFT)
            c.drawRawPoints(PointMode.Points, pts.toFloatArray(), dot)
        }
        val fiber =
            Paint().apply {
                style = PaintingStyle.Stroke
                strokeWidth = 1f
                color = Color(FIBER_COLOR).copy(alpha = FIBER_ALPHA.toFloat())
            }
        repeat(FIBERS) {
            val x = r.next() * SIZE
            val y = r.next() * SIZE
            val a = r.next() * PI
            val l = 6 + r.next() * 18
            c.drawLine(
                androidx.compose.ui.geometry
                    .Offset(x.toFloat(), y.toFloat()),
                androidx.compose.ui.geometry
                    .Offset((x + cos(a) * l).toFloat(), (y + sin(a) * l).toFloat()),
                fiber,
            )
        }
        return img
    }

    /** Pose le grain sur toute une image (`applyGrain` du web). */
    fun apply(
        canvas: Canvas,
        w: Float,
        h: Float,
        alpha: Float,
        mode: BlendMode,
    ) {
        val p =
            Paint().apply {
                shader = ImageShader(texture, TileMode.Repeated, TileMode.Repeated)
                this.alpha = alpha
                blendMode = mode
            }
        canvas.drawRect(0f, 0f, w, h, p)
    }
}
