package app.noventa

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.unit.sp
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
    Surface(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = if (isPhone()) 6.dp else 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
    Surface(
        onClick = onClick,
        modifier = modifier.height(40.dp),
        shape = CircleShape,
        color = if (selected) color else Color.Transparent,
        contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        border = BorderStroke(1.dp, if (selected) color else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text, Modifier.padding(horizontal = 6.dp), textAlign = TextAlign.Center, maxLines = 1, style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp))
        }
    }
}
