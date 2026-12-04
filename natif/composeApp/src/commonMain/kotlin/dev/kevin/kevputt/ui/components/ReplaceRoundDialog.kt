package dev.kevin.kevputt.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import dev.kevin.kevputt.resources.Res
import dev.kevin.kevputt.resources.replace_body
import dev.kevin.kevputt.resources.replace_cancel
import dev.kevin.kevputt.resources.replace_confirm
import dev.kevin.kevputt.resources.replace_title
import dev.kevin.kevputt.ui.theme.Dimens
import dev.kevin.kevputt.ui.theme.KevPuttTheme
import dev.kevin.kevputt.ui.theme.KevTheme
import dev.kevin.kevputt.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview

/** Demande avant de lancer une partie qui effacerait celle en cours (une seule partie est mise de côté). */
@Composable
fun ReplaceRoundDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        PaperCard(Modifier.widthIn(max = Dimens.dialogMaxWidth).testTag("confirmer-nouvelle-partie"), PaddingValues(Spacing.xxxl)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.ml)) {
                Text(
                    stringResource(Res.string.replace_title),
                    style = KevTheme.type.title,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Text(stringResource(Res.string.replace_body), style = KevTheme.type.body, textAlign = TextAlign.Center)
                val w = Modifier.fillMaxWidth()
                PaperButton(stringResource(Res.string.replace_confirm), onConfirm, w.testTag("nouvelle-partie"), ButtonStyle.PRIMARY)
                PaperButton(stringResource(Res.string.replace_cancel), onDismiss, w.testTag("garder-partie"))
            }
        }
    }
}

@Preview
@Composable
private fun ReplaceRoundDialogPreview() {
    KevPuttTheme { ReplaceRoundDialog(onConfirm = {}, onDismiss = {}) }
}
