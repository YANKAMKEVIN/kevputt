package dev.kevin.kevputt.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import dev.kevin.kevputt.ui.theme.Dimens
import dev.kevin.kevputt.ui.theme.KevColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Icônes dessinées (les glyphes du web ← Ⅱ ◎ ★ 🔒 ⛳ ne sont pas tous dans Fredoka) :
 * mêmes formes, nettes à toutes les tailles.
 */
enum class KevIcon { BACK, PAUSE, OVERVIEW, STAR, LOCK, FLAG }

@Composable
fun Icon(
    icon: KevIcon,
    modifier: Modifier = Modifier,
    color: Color = KevColors.Ink,
    size: Dp = Dimens.icon,
) {
    Canvas(modifier.size(size)) { draw(icon, color) }
}

@Suppress("MagicNumber")
fun DrawScope.draw(
    icon: KevIcon,
    color: Color,
) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = w * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (icon) {
        KevIcon.BACK -> {
            val p =
                Path().apply {
                    moveTo(w * 0.85f, h * 0.5f)
                    lineTo(w * 0.15f, h * 0.5f)
                    moveTo(w * 0.45f, h * 0.2f)
                    lineTo(w * 0.15f, h * 0.5f)
                    lineTo(w * 0.45f, h * 0.8f)
                }
            drawPath(p, color, style = stroke)
        }
        KevIcon.PAUSE -> {
            drawLine(color, Offset(w * 0.35f, h * 0.2f), Offset(w * 0.35f, h * 0.8f), w * 0.16f, StrokeCap.Round)
            drawLine(color, Offset(w * 0.65f, h * 0.2f), Offset(w * 0.65f, h * 0.8f), w * 0.16f, StrokeCap.Round)
        }
        KevIcon.OVERVIEW -> {
            drawCircle(color, w * 0.4f, style = Stroke(w * 0.1f))
            drawCircle(color, w * 0.17f)
        }
        KevIcon.STAR -> drawPath(starPath(w / 2, h / 2, w * 0.5f, 0.45f), color)
        KevIcon.LOCK -> {
            drawRoundRect(
                color,
                Offset(w * 0.18f, h * 0.45f),
                androidx.compose.ui.geometry
                    .Size(w * 0.64f, h * 0.45f),
                androidx.compose.ui.geometry
                    .CornerRadius(w * 0.08f),
            )
            drawArc(
                color,
                180f,
                180f,
                false,
                Offset(w * 0.3f, h * 0.12f),
                androidx.compose.ui.geometry
                    .Size(w * 0.4f, h * 0.6f),
                style =
                    Stroke(w * 0.1f),
            )
            drawLine(color, Offset(w * 0.3f, h * 0.42f), Offset(w * 0.3f, h * 0.48f), w * 0.1f)
            drawLine(color, Offset(w * 0.7f, h * 0.42f), Offset(w * 0.7f, h * 0.48f), w * 0.1f)
        }
        KevIcon.FLAG -> {
            drawLine(color, Offset(w * 0.3f, h * 0.1f), Offset(w * 0.3f, h * 0.92f), w * 0.09f, StrokeCap.Round)
            val p =
                Path().apply {
                    moveTo(w * 0.32f, h * 0.12f)
                    lineTo(w * 0.86f, h * 0.3f)
                    lineTo(w * 0.32f, h * 0.5f)
                    close()
                }
            drawPath(p, KevColors.Accent)
            drawOval(
                color.copy(alpha = 0.35f),
                Offset(w * 0.12f, h * 0.84f),
                androidx.compose.ui.geometry
                    .Size(w * 0.4f, h * 0.14f),
            )
        }
    }
}

/** Étoile à cinq branches centrée en (cx, cy). */
fun starPath(
    cx: Float,
    cy: Float,
    r: Float,
    inner: Float,
): Path =
    Path().apply {
        for (i in 0 until 10) {
            val rr = if (i % 2 == 1) r * inner else r
            val a = -PI / 2 + i * PI / 5
            val x = cx + (cos(a) * rr).toFloat()
            val y = cy + (sin(a) * rr).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
