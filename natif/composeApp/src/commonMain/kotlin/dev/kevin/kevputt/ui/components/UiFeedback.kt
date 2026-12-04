package dev.kevin.kevputt.ui.components

import androidx.compose.runtime.staticCompositionLocalOf

/** Son « clic » d'un bouton d'interface (fourni par l'appli, muet dans les aperçus). */
val LocalUiFeedback = staticCompositionLocalOf<() -> Unit> { {} }
