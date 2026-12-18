package app.noventa

import androidx.compose.foundation.layout.aspectRatio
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

/** The two daily questions, each in a square of its own. Tapping the chosen answer again clears it. */
@Composable
fun HabitsCard(model: TrackViewModel, date: LocalDate) {
    val day = model.data.day(date)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Habit(stringResource(R.string.food), day.food, stringResource(R.string.ate_well), stringResource(R.string.ate_badly), Modifier.weight(1f)) { value ->
            model.update { all -> all.withDay(date) { it.copy(food = value) } }
        }
        Habit(stringResource(R.string.alcohol), day.alcoholFree, stringResource(R.string.no_alcohol), stringResource(R.string.drank), Modifier.weight(1f)) { value ->
            model.update { all -> all.withDay(date) { it.copy(alcoholFree = value) } }
        }
    }
}

@Composable
private fun Habit(label: String, value: Boolean?, yes: String, no: String, modifier: Modifier, onChange: (Boolean?) -> Unit) {
    val tint = when (value) { true -> GOOD; false -> BAD; null -> MaterialTheme.colorScheme.outlineVariant }
    Surface(
        modifier.aspectRatio(if (isPhone()) 1.1f else 1.6f),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(if (value == null) 1.dp else 2.dp, tint),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label.uppercase(), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleMedium)
            Choice(yes, value == true, GOOD, Modifier.weight(1f).fillMaxWidth()) { onChange(if (value == true) null else true) }
            Choice(no, value == false, BAD, Modifier.weight(1f).fillMaxWidth()) { onChange(if (value == false) null else false) }
        }
    }
}

@Composable
private fun Choice(text: String, selected: Boolean, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) color else Color.Transparent,
        contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        border = BorderStroke(1.dp, if (selected) color else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text, Modifier.padding(horizontal = 6.dp), textAlign = TextAlign.Center, maxLines = 1, style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp))
        }
    }
}
