package dev.marco.smartspacer.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role

/** One card of mutually exclusive choices */
@Composable
fun <T> SettingsChoiceGroup(options: List<T>, selected: T, label: (T) -> Int, onSelect: (T) -> Unit) {
    Surface(
        shape = Position.Single.shape(),
        color = MaterialTheme.colorScheme.surfaceBright,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.selectableGroup().padding(vertical = SettingsTokens.CHOICE_GROUP_PADDING)) {
            options.forEach { option ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(selected == option, role = Role.RadioButton) { onSelect(option) }
                        .padding(horizontal = SettingsTokens.ROW_PADDING, vertical = SettingsTokens.CHOICE_PADDING),
                ) {
                    RadioButton(selected = selected == option, onClick = null)
                    Text(
                        stringResource(label(option)),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(start = SettingsTokens.ROW_PADDING),
                    )
                }
            }
        }
    }
}
