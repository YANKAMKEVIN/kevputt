package dev.kevin.kevputt.ui.render

import android.graphics.BlurMaskFilter
import androidx.compose.ui.graphics.Paint

/** Android convertit le rayon en sigma (sigma = 0,57735 × rayon + 0,5) : on fait l'inverse. */
actual fun Paint.blur(sigma: Float) {
    asFrameworkPaint().maskFilter =
        if (sigma > 0f) BlurMaskFilter(maxOf(MIN_RADIUS, (sigma - HALF) / SIGMA_PER_RADIUS), BlurMaskFilter.Blur.NORMAL) else null
}

private const val SIGMA_PER_RADIUS = 0.57735f
private const val HALF = 0.5f
private const val MIN_RADIUS = 0.1f
