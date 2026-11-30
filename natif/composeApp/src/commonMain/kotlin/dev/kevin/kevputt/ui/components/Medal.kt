package dev.kevin.kevputt.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import dev.kevin.kevputt.domain.game.Medal
import dev.kevin.kevputt.resources.Res
import dev.kevin.kevputt.resources.medal_argent
import dev.kevin.kevputt.resources.medal_bronze
import dev.kevin.kevputt.resources.medal_or
import dev.kevin.kevputt.ui.theme.Dimens
import dev.kevin.kevputt.ui.theme.KevColors
import org.jetbrains.compose.resources.StringResource

/** Pastille de médaille du web (or cerclé, argent, bronze). Le libellé est porté par l'élément parent. */
@Composable
fun MedalDot(
    medal: Medal,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier.size(Dimens.medal + 4.dp).drawBehind {
            val r = Dimens.medal.toPx() / 2
            when (medal) {
                Medal.OR -> {
                    drawCircle(KevColors.Gold, r)
                    drawCircle(KevColors.GoldRing, r + 1.dp.toPx(), style = Stroke(2.dp.toPx()))
                }
                Medal.ARGENT -> drawCircle(KevColors.Silver, r)
                Medal.BRONZE -> drawCircle(KevColors.Bronze, r)
            }
        },
    )
}

/** Nom de la médaille pour les lecteurs d'écran (pas seulement une couleur). */
val Medal.label: StringResource
    get() =
        when (this) {
            Medal.OR -> Res.string.medal_or
            Medal.ARGENT -> Res.string.medal_argent
            Medal.BRONZE -> Res.string.medal_bronze
        }
