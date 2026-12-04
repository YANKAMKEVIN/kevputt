package dev.kevin.kevputt.ui.render

import androidx.compose.ui.graphics.Paint
import org.jetbrains.skia.FilterBlurMode
import org.jetbrains.skia.MaskFilter

actual fun Paint.blur(sigma: Float) {
    asFrameworkPaint().maskFilter = if (sigma > 0f) MaskFilter.makeBlur(FilterBlurMode.NORMAL, sigma) else null
}
