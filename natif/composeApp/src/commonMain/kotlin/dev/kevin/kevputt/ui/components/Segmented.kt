package dev.kevin.kevputt.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import dev.kevin.kevputt.ui.theme.KevTheme
import dev.kevin.kevputt.ui.theme.Spacing

/** Choix exclusif (`.seg` du web) : le bouton choisi passe à l'encre. */
@Composable
fun <T> Segmented(
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    tagPrefix: String = "choix",
) {
    Row(modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        options.forEachIndexed { i, (label, value) ->
            val on = value == selected
            val style = if (on) ButtonStyle.SELECTED else ButtonStyle.NORMAL
            PaperButton(
                onClick = { if (!on) onSelect(value) },
                modifier = Modifier.weight(1f).semantics { this.selected = on }.testTag("$tagPrefix-$i"),
                style = style,
                small = true,
                role = Role.RadioButton,
            ) {
                Text(label, style = KevTheme.type.buttonSmall.copy(color = style.text))
            }
        }
    }
}
