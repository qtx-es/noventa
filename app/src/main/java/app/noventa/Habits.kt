package app.noventa

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate

val GOOD = Color(0xFF1F9D55)
val BAD = Color(0xFFD64541)

/** The two daily questions. Tapping the chosen answer again clears it. */
@Composable
fun HabitsCard(model: TrackViewModel, date: LocalDate) {
    val day = model.data.day(date)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = if (isPhone()) 0.dp else 8.dp)) {
            Habit(stringResource(R.string.food), day.food, stringResource(R.string.ate_well), stringResource(R.string.ate_badly)) { value ->
                model.update { all -> all.withDay(date) { it.copy(food = value) } }
            }
            Habit(stringResource(R.string.alcohol), day.alcoholFree, stringResource(R.string.no_alcohol), stringResource(R.string.drank)) { value ->
                model.update { all -> all.withDay(date) { it.copy(alcoholFree = value) } }
            }
        }
    }
}

@Composable
private fun Habit(label: String, value: Boolean?, yes: String, no: String, onChange: (Boolean?) -> Unit) {
    @Composable
    fun RowScope.Answers() {
        Choice(yes, value == true, GOOD, Modifier.weight(1f)) { onChange(if (value == true) null else true) }
        Choice(no, value == false, BAD, Modifier.weight(1f)) { onChange(if (value == false) null else false) }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val apart = Arrangement.spacedBy(8.dp)
        if (maxWidth < 280.dp) {
            Column {
                Text(label, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = apart) { Answers() }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = apart) {
                Text(label, Modifier.weight(0.8f), style = MaterialTheme.typography.titleMedium)
                Answers()
            }
        }
    }
}

@Composable
private fun Choice(text: String, selected: Boolean, color: Color, modifier: Modifier, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text, Modifier.fillMaxWidth(), textAlign = TextAlign.Center, maxLines = 1) },
        modifier = modifier,
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = color,
            selectedLabelColor = Color.White,
        ),
    )
}
