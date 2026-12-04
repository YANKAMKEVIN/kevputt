package dev.kevin.kevputt.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.kevin.kevputt.ui.render.blur
import dev.kevin.kevputt.ui.theme.Dimens
import dev.kevin.kevputt.ui.theme.KevColors
import dev.kevin.kevputt.ui.theme.Spacing

/**
 * Ombre douce et tranche de papier sous une forme arrondie (`box-shadow` du web :
 * une tranche pleine de [edge] puis une ombre floue).
 */
fun DrawScope.paperShadow(
    radius: Dp,
    edge: Dp,
    edgeColor: Color,
    shadowColor: Color = KevColors.Shadow,
    shadowY: Dp = 8.dp,
    shadowBlur: Dp = 16.dp,
) {
    val r = CornerRadius(radius.toPx())
    drawIntoCanvas { c ->
        val p =
            Paint().apply {
                color = shadowColor
                blur(shadowBlur.toPx() / 2)
            }
        c.drawRoundRect(0f, shadowY.toPx(), size.width, size.height + shadowY.toPx(), r.x, r.y, p)
    }
    if (edge > 0.dp) drawRoundRect(edgeColor, Offset(0f, edge.toPx()), size, r)
}

/** Grain pointillé des cartes (`radial-gradient` 1 px tous les 5 px du web). */
fun DrawScope.paperDots(color: Color = DOT_COLOR) {
    val step = 5.dp.toPx()
    val r = 0.5.dp.toPx()
    var y = step / 2
    while (y < size.height) {
        var x = step / 2
        while (x < size.width) {
            drawCircle(color, r, Offset(x, y))
            x += step
        }
        y += step
    }
}

private val DOT_COLOR = Color(0x0F785A3C)

/** Carte en papier crème avec tranche et ombre douce (`.card` du web). */
@Composable
fun PaperCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(Spacing.xxl),
    color: Color = KevColors.Paper,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = RoundedCornerShape(Dimens.cardRadius)
    Box(
        modifier
            .padding(bottom = Dimens.cardEdge)
            .drawBehind { paperShadow(Dimens.cardRadius, Dimens.cardEdge, KevColors.PaperEdge) }
            .clip(shape)
            .background(color)
            .drawWithContent {
                drawContent()
                paperDots()
            }.padding(padding),
        content = content,
    )
}

/** Fond des menus : le ciel doré du web (`linear-gradient(#f7c58c, #fbe7c6)`). */
fun Modifier.skyBackground(): Modifier = background(Brush.verticalGradient(listOf(KevColors.Sky, KevColors.SkyLight)))

/** Petite pastille (étoiles, compteurs). */
@Composable
fun Pill(
    modifier: Modifier = Modifier,
    color: Color = KevColors.Paper,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier
            .drawBehind { paperShadow(PILL_RADIUS, 2.dp, KevColors.PaperEdge, KevColors.Transparent) }
            .clip(RoundedCornerShape(PILL_RADIUS))
            .background(color)
            .padding(horizontal = Spacing.ml, vertical = Spacing.xs),
        content = content,
    )
}

private val PILL_RADIUS = 99.dp

/** Pastille de couleur d'un joueur, cerclée d'encre. */
@Composable
fun PlayerDot(
    color: Long,
    modifier: Modifier = Modifier,
    size: Dp = Dimens.dot,
) {
    Box(
        modifier.size(size).drawBehind {
            drawCircle(KevColors.Ink, this.size.minDimension / 2)
            drawCircle(Color(color), this.size.minDimension / 2 - Dimens.border.toPx())
        },
    )
}
