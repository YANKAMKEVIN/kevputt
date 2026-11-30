package dev.kevin.kevputt.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.kevin.kevputt.resources.Res
import dev.kevin.kevputt.resources.fredoka_bold
import dev.kevin.kevputt.resources.fredoka_medium
import dev.kevin.kevputt.resources.fredoka_semibold
import dev.kevin.kevputt.resources.nunito_bold
import dev.kevin.kevputt.resources.nunito_extrabold
import dev.kevin.kevputt.resources.nunito_regular
import org.jetbrains.compose.resources.Font

/** Typographie du web : Fredoka (titres, boutons, chiffres) et Nunito (texte), embarquées. */
@Immutable
data class KevTypography(
    val logo: TextStyle,
    val title: TextStyle,
    val heading: TextStyle,
    val bigScore: TextStyle,
    val button: TextStyle,
    val buttonSmall: TextStyle,
    val label: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
    val caption: TextStyle,
    val stat: TextStyle,
    val tableHead: TextStyle,
    val table: TextStyle,
)

@Composable
fun kevTypography(): KevTypography {
    val fredoka =
        FontFamily(
            Font(Res.font.fredoka_medium, FontWeight.Medium),
            Font(Res.font.fredoka_semibold, FontWeight.SemiBold),
            Font(Res.font.fredoka_bold, FontWeight.Bold),
        )
    val nunito =
        FontFamily(
            Font(Res.font.nunito_regular, FontWeight.Normal),
            Font(Res.font.nunito_bold, FontWeight.Bold),
            Font(Res.font.nunito_extrabold, FontWeight.ExtraBold),
        )
    val ink = KevColors.Ink
    return KevTypography(
        logo =
            TextStyle(
                fontFamily = fredoka,
                fontWeight = FontWeight.SemiBold,
                fontSize = 72.sp,
                lineHeight = 66.sp,
                letterSpacing = 0.02.em,
            ),
        title = TextStyle(fontFamily = fredoka, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, color = ink),
        heading = TextStyle(fontFamily = fredoka, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, color = ink),
        bigScore =
            TextStyle(
                fontFamily = fredoka,
                fontWeight = FontWeight.Bold,
                fontSize = 42.sp,
                lineHeight = 46.sp,
                color = KevColors.Accent,
            ),
        button = TextStyle(fontFamily = fredoka, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, color = ink),
        buttonSmall = TextStyle(fontFamily = fredoka, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = ink),
        label = TextStyle(fontFamily = fredoka, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = ink),
        body = TextStyle(fontFamily = nunito, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp, color = ink),
        bodySmall =
            TextStyle(
                fontFamily = nunito,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                color = KevColors.InkSoft,
            ),
        caption = TextStyle(fontFamily = nunito, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = KevColors.InkSoft),
        stat = TextStyle(fontFamily = fredoka, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = KevColors.Accent),
        tableHead = TextStyle(fontFamily = fredoka, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = KevColors.InkSoft),
        table = TextStyle(fontFamily = nunito, fontWeight = FontWeight.Normal, fontSize = 13.sp, color = ink),
    )
}

val LocalKevTypography = staticCompositionLocalOf<KevTypography> { error("KevPuttTheme absent") }
