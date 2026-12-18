package app.noventa

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.border
import androidx.compose.foundation.background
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
        Choices(stringResource(R.string.theme), ThemeMode.entries, data.themeMode, { names.getValue(it) }, leading = { Swatch(it) }) { mode ->
            model.update { it.copy(theme = mode.name) }
        }
    })
}

/** A card that opens something else: its icon in a tinted tile, its name, and a chevron. */
@Composable
private fun Entry(icon: Int, label: String, onClick: () -> Unit) {
    NCard(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(Red.copy(alpha = 0.16f)),
                Alignment.Center,
            ) { Icon(painterResource(icon), contentDescription = null, tint = Ember) }
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            Text("›", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** One of a few, all in sight: a tile each, the chosen one lit like a chosen plan. */
@Composable
private fun <T> Choices(
    title: String,
    options: List<T>,
    current: T,
    label: (T) -> String,
    leading: (@Composable (T) -> Unit)? = null,
    onPick: (T) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    NCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(8.dp)) {
                options.forEach { option ->
                    val on = option == current
                    val shape = RoundedCornerShape(18.dp)
                    Column(
                        Modifier.weight(1f).fillMaxHeight().heightIn(min = 64.dp).clip(shape)
                            .then(if (on) Modifier.background(Brush.verticalGradient(listOf(Red.copy(alpha = 0.16f), Red.copy(alpha = 0.05f)))) else Modifier)
                            .border(if (on) 2.dp else 1.dp, if (on) Ember else colors.outlineVariant, shape)
                            .selectable(selected = on, role = Role.RadioButton) { onPick(option) }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        Arrangement.spacedBy(6.dp, if (leading != null) Alignment.Top else Alignment.CenterVertically),
                        Alignment.CenterHorizontally,
                    ) {
                        leading?.invoke(option)
                        Text(
                            label(option),
                            textAlign = TextAlign.Center,
                            color = if (on) Ember else colors.onSurface,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        }
    }
}

/** A small disc that shows a theme: dark, light, or both halves for the system's. */
@Composable
private fun Swatch(mode: ThemeMode) {
    val dark = Color(0xFF15161B)
    val light = Color(0xFFF4F2EE)
    val fill = when (mode) {
        ThemeMode.DARK -> Brush.linearGradient(listOf(dark, dark))
        ThemeMode.LIGHT -> Brush.linearGradient(listOf(light, light))
        ThemeMode.SYSTEM -> Brush.horizontalGradient(0f to light, 0.5f to light, 0.5f to dark, 1f to dark)
    }
    Box(Modifier.size(26.dp).clip(CircleShape).background(fill).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape))
}
