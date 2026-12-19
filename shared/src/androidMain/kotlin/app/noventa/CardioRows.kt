package app.noventa

import androidx.compose.foundation.clickable
import app.noventa.res.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp

/** What it was done on, for how long and how far. Last time's figures are those of the same activity. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardioRows(model: TrackViewModel, date: LocalDate, workout: Workout) {
    val context = LocalContext.current
    val vocab = LocalNames.current
    val data = model.data
    val activity = data.activityFor(date, workout.id)

    FlowRow(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ACTIVITIES.forEach {
            FilterChip(
                selected = it == activity,
                onClick = { model.update { all -> all.withActivity(date, workout.id, it) } },
                label = { Text(vocab.activityName(it)) },
            )
        }
    }
    CardioRow(model, date, workout, "Minutes", activity, stringResource(Res.string.minutes), "min", MINUTES)
    val far = data.unitSystem.distance(activity)
    CardioRow(
        model, date, workout, "Meters", activity, stringResource(Res.string.distance), far.symbol,
        distances(far), far,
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
    scale: Scale,
    measured: Measured? = null,
) {
    val key = setKey(workout, Exercise(field), 0)
    val value = model.data.entry(date, key).reps
    val last = model.data.previous(date, key) { it.activity(workout.id) == activity }
    fun shown(stored: String) = measured?.shown(stored) ?: stored
    fun save(stored: String) = model.update {
        it.withEntry(date, key, SetEntry(stored)).withActivity(date, workout.id, activity)
    }

    Column(Modifier.padding(vertical = 4.dp)) {
        ValuePicker(label, shown(value), last?.second?.reps?.let(::shown), unit, scale) {
            save(measured?.stored(it) ?: it)
        }
        if (last != null) {
            val (day, set) = last
            Text(
                stringResource(Res.string.last_time, day.show("dMMM"), "${shown(set.reps)} $unit"),
                Modifier.clickable { save(set.reps) }.padding(vertical = 6.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
