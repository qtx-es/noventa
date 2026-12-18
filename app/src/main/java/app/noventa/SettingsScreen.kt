package app.noventa

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Everything that is set once and left: reminders, the server, units and theme. */
@Composable
fun SettingsScreen(model: TrackViewModel, onServer: () -> Unit) {
    val data = model.data
    var reminders by rememberSaveable { mutableStateOf(false) }
    if (reminders) ReminderDialog { reminders = false }

    Panes(first = {
        Text(stringResource(R.string.nav_settings).uppercase(textLocale), style = MaterialTheme.typography.headlineSmall)
        Entry(R.drawable.ic_bell, stringResource(R.string.reminders)) { reminders = true }
        Entry(R.drawable.ic_cloud, stringResource(R.string.server), onServer)
    }, second = {
        Choices(
            stringResource(R.string.units),
            Units.entries,
            data.unitSystem,
            { units -> listOf(units.weight, units.long, units.short).joinToString(" · ") { it.symbol } },
        ) { units -> model.update { it.copy(units = units.name) } }
        val names = ThemeMode.entries.associateWith { stringResource(it.label) }
        Choices(stringResource(R.string.theme), ThemeMode.entries, data.themeMode, { names.getValue(it) }) { mode ->
            model.update { it.copy(theme = mode.name) }
        }
    })
}

/** A card that opens something else. */
@Composable
private fun Entry(icon: Int, label: String, onClick: () -> Unit) {
    NCard(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(18.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** One of a few, all in sight. */
@Composable
private fun <T> Choices(title: String, options: List<T>, current: T, label: (T) -> String, onPick: (T) -> Unit) {
    NCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 10.dp)) {
            Text(
                title,
                Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            options.forEach { option ->
                Row(
                    Modifier.fillMaxWidth()
                        .selectable(selected = option == current, role = Role.RadioButton) { onPick(option) }
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    Arrangement.spacedBy(14.dp),
                    Alignment.CenterVertically,
                ) {
                    RadioButton(selected = option == current, onClick = null)
                    Text(label(option))
                }
            }
        }
    }
}
