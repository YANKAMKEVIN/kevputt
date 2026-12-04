package dev.kevin.kevputt.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kevin.kevputt.ui.theme.Dimens
import dev.kevin.kevputt.ui.theme.KevColors
import dev.kevin.kevputt.ui.theme.KevTheme
import dev.kevin.kevputt.ui.theme.Spacing

/** Les rangs de bouton du web : `.btn`, `.primary` (terre cuite), `.gold`, `.ghost`. */
enum class ButtonStyle(
    val face: Color,
    val edge: Color,
    val text: Color,
    val shadow: Color,
) {
    NORMAL(KevColors.Paper, KevColors.PaperEdge, KevColors.Ink, Color(0x293C2314)),
    PRIMARY(KevColors.Accent, KevColors.AccentEdge, KevColors.White, Color(0x59B4402F)),
    GOLD(KevColors.Gold, KevColors.GoldEdge, KevColors.Ink, Color(0x4DC48A1A)),
    GHOST(Color(0xBFFFF8EC), KevColors.PaperEdge, KevColors.Ink, Color(0x293C2314)),
    SELECTED(KevColors.Ink, Color.Black, KevColors.Paper, Color(0x293C2314)),
}

/**
 * Bouton de papier découpé : face colorée sur sa tranche, qui s'enfonce sous le doigt (comme le
 * `:active` du web) et joue le « clic » d'interface.
 */
@Composable
fun PaperButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.NORMAL,
    small: Boolean = false,
    enabled: Boolean = true,
    role: Role = Role.Button,
    description: String? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val shape = RoundedCornerShape(Dimens.buttonRadius)
    val edge = if (pressed) 1.dp else Dimens.buttonEdge
    Box(
        modifier
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = role) {
                feedback()
                onClick()
            }.then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier)
            .padding(bottom = Dimens.buttonEdge),
    ) {
        Row(
            Modifier
                .graphicsLayer { translationY = if (pressed) Dimens.pressedShift.toPx() else 0f }
                .drawBehind {
                    paperShadow(
                        Dimens.buttonRadius,
                        edge,
                        style.edge,
                        style.shadow,
                        if (pressed) 4.dp else 8.dp,
                        if (pressed) 8.dp else 16.dp,
                    )
                }.clip(shape)
                .background(style.face)
                .defaultMinSize(minHeight = if (small) Dimens.buttonHeightSmall else Dimens.buttonHeight)
                .padding(horizontal = if (small) Spacing.l else Spacing.xl + 4.dp, vertical = if (small) Spacing.sm else Spacing.ml),
            horizontalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

/** Bouton texte (avec une icône dessinée en tête, au besoin). */
@Composable
fun PaperButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.NORMAL,
    small: Boolean = false,
    enabled: Boolean = true,
    icon: KevIcon? = null,
) {
    PaperButton(onClick, modifier, style, small, enabled) {
        if (icon != null) Icon(icon, color = style.text)
        Text(
            text,
            style = (if (small) KevTheme.type.buttonSmall else KevTheme.type.button).copy(color = style.text),
            textAlign = TextAlign.Center,
        )
    }
}

/** Bouton rond à icône (`.btn.icon` du web : retour, pause, vue d'ensemble). */
@Composable
fun RoundIconButton(
    icon: KevIcon,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier
            .clickable(interactionSource = interaction, indication = null, role = Role.Button) {
                feedback()
                onClick()
            }.semantics { contentDescription = description }
            .padding(bottom = Dimens.buttonEdge),
    ) {
        Box(
            Modifier
                .graphicsLayer { translationY = if (pressed) Dimens.pressedShift.toPx() else 0f }
                .size(Dimens.iconButton)
                .drawBehind {
                    paperShadow(Dimens.iconButton / 2, if (pressed) 1.dp else Dimens.buttonEdge, KevColors.PaperEdge, Color(0x293C2314))
                }.clip(CircleShape)
                .background(KevColors.Paper),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon)
        }
    }
}

private const val DISABLED_ALPHA = 0.45f
