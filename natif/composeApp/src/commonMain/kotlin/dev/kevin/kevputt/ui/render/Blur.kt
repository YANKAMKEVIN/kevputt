package dev.kevin.kevputt.ui.render

import androidx.compose.ui.graphics.Paint

/**
 * Flou gaussien du pinceau (ombres douces du papier, `shadowBlur` du canvas web).
 * `sigma` en unités du dessin courant ; 0 retire le flou.
 */
expect fun Paint.blur(sigma: Float)
