package app.noventa

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

/** What it was done on, for how long and how far. Last time's figures are those of the same activity. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardioRows(model: TrackViewModel, date: LocalDate, workout: Workout) {
    val context = LocalContext.current
    val data = model.data
    val activity = data.activityFor(date, workout.id)

    FlowRow(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ACTIVITIES.forEach {
            FilterChip(
                selected = it == activity,
                onClick = { model.update { all -> all.withActivity(date, workout.id, it) } },
                label = { Text(context.activityName(it)) },
            )
        }
    }
    CardioRow(model, date, workout, "Minutos", activity, stringResource(R.string.minutes), "min", KeyboardType.Number, 5.0)
    val unit = unitOf(activity)
    CardioRow(
        model, date, workout, "Metros", activity, stringResource(R.string.distance), unit,
        KeyboardType.Decimal, if (unit == "m") 250.0 else 0.5,
    )
}

@Composable
private fun CardioRow(
    model: TrackViewModel,
    date: LocalDate,
    workout: Workout,
    field: String,
    activity: String,
    label: String,
    unit: String,
    type: KeyboardType,
    step: Double,
) {
    val key = setKey(workout, Exercise(field), 0)
    val value = model.data.entry(date, key).reps
    val last = model.data.previous(date, key) { it.activity(workout.id) == activity }
    fun save(text: String) = model.update {
        it.withEntry(date, key, SetEntry(text)).withActivity(date, workout.id, activity)
    }

    // From an empty field, the buttons start at what was done last time.
    fun bump(sign: Int) {
        val now = parseNumber(value)
        val next = if (now != null) now + sign * step else last?.second?.reps?.let(::parseNumber) ?: step
        save(plain(next.coerceAtLeast(0.0)))
    }

    Column(Modifier.padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StepButton("−") { bump(-1) }
            NumberField(value, last?.second?.reps, type, Modifier.weight(1f), unit) { save(it) }
            StepButton("+") { bump(1) }
        }
        if (last != null) {
            val (day, set) = last
            Text(
                stringResource(R.string.last_time, day.show("dMMM"), "${set.reps} $unit"),
                Modifier.clickable { save(set.reps) }.padding(vertical = 6.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** Without a trailing ".0" and without floating point noise. */
private fun plain(value: Double): String {
    val hundredths = (value * 100).roundToInt()
    return if (hundredths % 100 == 0) "${hundredths / 100}" else String.format(Locale.ROOT, "%.2f", hundredths / 100.0).trimEnd('0')
}
