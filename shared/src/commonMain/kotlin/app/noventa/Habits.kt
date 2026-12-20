package app.noventa

import androidx.compose.ui.graphics.Brush
import app.noventa.res.*
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import org.jetbrains.compose.resources.stringResource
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

val GOOD = Color(0xFF1F9D55)
val BAD = Color(0xFFD64541)

/** The two daily habits as pills: pressed, the day went well and it turns green; pressed again, it clears. */
@Composable
fun HabitsCard(model: TrackViewModel, date: LocalDate) {
    val day = model.data.day(date)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        HabitPill(stringResource(Res.string.habit_food), day.food == true, Modifier.weight(1f)) { on ->
            model.update { all -> all.withDay(date) { it.copy(food = if (on) true else null) } }
        }
        HabitPill(stringResource(Res.string.no_alcohol), day.alcoholFree == true, Modifier.weight(1f)) { on ->
            model.update { all -> all.withDay(date) { it.copy(alcoholFree = if (on) true else null) } }
        }
    }
}

@Composable
private fun HabitPill(label: String, on: Boolean, modifier: Modifier, onChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier.height(58.dp).clip(CircleShape)
            .then(
                if (on) Modifier.background(Brush.horizontalGradient(listOf(GOOD, Color(0xFF2FBF71))))
                else Modifier.background(colors.surfaceContainerHigh).border(1.dp, colors.outlineVariant, CircleShape),
            )
            .clickable { onChange(!on) },
        Arrangement.Center,
        Alignment.CenterVertically,
    ) {
        if (on) Text(symbolic("✓  "), color = Color.White, style = MaterialTheme.typography.titleMedium)
        FitText(
            label.uppercase(),
            Modifier.weight(1f, fill = false).padding(horizontal = 10.dp),
            color = if (on) Color.White else colors.onSurfaceVariant,
        )
    }
}
