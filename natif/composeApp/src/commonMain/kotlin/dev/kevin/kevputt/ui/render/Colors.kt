package dev.kevin.kevputt.ui.render

import kotlin.math.roundToInt

/** Couleur ARGB depuis `rgba(r, g, b, a)` du web. */
fun rgba(
    r: Int,
    g: Int,
    b: Int,
    a: Double = 1.0,
): Long = ((a.coerceIn(0.0, 1.0) * MAX).roundToInt().toLong() shl ALPHA) or (r.toLong() shl RED) or (g.toLong() shl GREEN) or b.toLong()

/** Même couleur, autre opacité. */
fun Long.withAlpha(a: Double): Long = (this and RGB) or ((a.coerceIn(0.0, 1.0) * MAX).roundToInt().toLong() shl ALPHA)

/** Éclaircit (k > 0, vers le blanc) ou assombrit (k < 0) une couleur : `shade` du web. */
fun shade(
    color: Long,
    k: Double,
): Long {
    fun f(c: Int): Int = (if (k >= 0) c + (MAX - c) * k else c * (1 + k)).roundToInt().coerceIn(0, MAX)
    val r = f(((color shr RED) and BYTE).toInt())
    val g = f(((color shr GREEN) and BYTE).toInt())
    val b = f((color and BYTE).toInt())
    return rgba(r, g, b)
}

private const val MAX = 255
private const val BYTE = 0xFFL
private const val RGB = 0xFFFFFFL
private const val ALPHA = 24
private const val RED = 16
private const val GREEN = 8
