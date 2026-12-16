package app.noventa

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.LocalDate

/** The runs that are alive, as small as they can be; a touch says what each one is. */
@Composable
fun Streaks(data: AppData, today: LocalDate) {
    val runs = listOf(
        Triple("🔥", R.string.streak_training, trainingStreak(data, today)),
        Triple("🍎", R.string.streak_food, streak(data, today) { it.food }),
        Triple("💧", R.string.streak_dry, streak(data, today) { it.alcoholFree }),
    )
    val alive = runs.filter { it.third > 0 }
    if (alive.isEmpty()) return
    var open by remember { mutableStateOf(false) }

    Box {
        Row(Modifier.clip(CircleShape).clickable { open = true }, Arrangement.spacedBy(6.dp)) {
            alive.forEach { (icon, _, days) ->
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(Modifier.padding(horizontal = 9.dp, vertical = 3.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
                        Text(icon, style = MaterialTheme.typography.labelMedium)
                        Text("$days", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            runs.forEach { (icon, label, days) ->
                DropdownMenuItem(
                    text = { Text("$icon  ${stringResource(label)}: ${stringResource(R.string.days_short, days)}") },
                    onClick = { open = false },
                )
            }
        }
    }
}
