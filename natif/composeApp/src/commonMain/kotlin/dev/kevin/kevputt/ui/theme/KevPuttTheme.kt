package dev.kevin.kevputt.ui.theme

import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : papier découpé sur ciel doré, typographie embarquée, Material 3 pour les composants système. */
@Composable
fun KevPuttTheme(content: @Composable () -> Unit) {
    val scheme =
        lightColorScheme(
            primary = KevColors.Accent,
            onPrimary = KevColors.White,
            secondary = KevColors.Gold,
            onSecondary = KevColors.Ink,
            background = KevColors.Sky,
            onBackground = KevColors.Ink,
            surface = KevColors.Paper,
            onSurface = KevColors.Ink,
            surfaceVariant = KevColors.Paper2,
            onSurfaceVariant = KevColors.InkSoft,
            outline = KevColors.PaperEdge,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalKevTypography provides kevTypography(),
            LocalTextSelectionColors provides TextSelectionColors(KevColors.Accent, KevColors.Accent.copy(alpha = SELECTION_ALPHA)),
            content = content,
        )
    }
}

/** Accès court aux styles du jeu : `KevTheme.type.title`. */
object KevTheme {
    val type: KevTypography
        @Composable @ReadOnlyComposable
        get() = LocalKevTypography.current
}

private const val SELECTION_ALPHA = 0.35f
