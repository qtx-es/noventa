package app.noventa

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@Composable
fun DayScreen(model: TrackViewModel, date: LocalDate, onBack: () -> Unit) {
    // The phone usually sits next to the video while training.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val data = model.data
    val ids = data.workoutsOn(date)

    // The session being followed set by set, if any.
    var live by rememberSaveable(date.toString()) { mutableStateOf<String?>(null) }
    WORKOUTS[live]?.let {
        LiveScreen(model, date, it) { live = null }
        return
    }
    var track by rememberSaveable(date.toString(), "track") { mutableStateOf<String?>(null) }
    WORKOUTS[track]?.let {
        TrackScreen(model, date, it) { track = null }
        return
    }

    val side = isLandscape()
    fun LazyListScope.add() = item {
        AddWorkout(exclude = ids) { workout ->
            model.update { it.addWorkout(date, workout.id) }
        }
    }
    // A tablet always keeps room under the sessions to show what they are made of;
    // a phone shows it only where the page leaves a gap.
    val tablet = !isPhone()
    Column(Modifier.fillMaxSize()) {
        Box(if (tablet) Modifier.weight(1f) else Modifier) {
        LazyPanes(firstWeight = if (isShort()) 0.72f else 0.5f, wrap = !tablet, first = {
            item {
                TextButton(onClick = onBack, if (isPhone()) Modifier.height(36.dp) else Modifier) { Text("‹ " + stringResource(R.string.nav_calendar)) }
                Hero(mainWorkout(ids)?.let(::workoutColor) ?: MaterialTheme.colorScheme.primary, isPhone()) {
                    Text(
                        date.show("EEEEdMMMM").capitalized(),
                        style = MaterialTheme.typography.run { if (isPhone()) titleLarge else headlineMedium },
                    )
                    data.cycleOn(date)?.let {
                        Text(stringResource(R.string.block_week, it.name, it.dayIndex(date)!! / 7 + 1, it.weeks))
                    }
                    Text(
                        if (ids.isEmpty()) stringResource(R.string.day_rest)
                        else stringResource(R.string.day_done, ids.count { it in data.day(date).done }, ids.size),
                    )
                }
            }
            item { HabitsCard(model, date) }
            if (side) add()
        }, second = {
            items(ids, key = { it }) { id ->
                WORKOUTS[id]?.let { WorkoutCard(model, date, it, onLive = { live = id }, onTrack = { track = id }) }
            }
            if (!side) add()
        })
        }
        if (tablet) {
            ExerciseCarousel(ids)
        } else {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), Alignment.BottomCenter) {
                if (maxHeight >= 150.dp) ExerciseCarousel(ids, minOf(maxHeight, 320.dp))
            }
        }
    }
}

@Composable
private fun WorkoutCard(model: TrackViewModel, date: LocalDate, workout: Workout, onLive: () -> Unit, onTrack: () -> Unit) {
    val context = LocalContext.current
    val data = model.data
    val done = workout.id in data.day(date).done

    val color = workoutColor(workout.id)
    fun isFilled(step: Step) =
        data.entry(date, setKey(workout, step.exercise, step.round)).let { it.reps.isNotBlank() || it.left.isNotBlank() }
    // Extras only count once they are done.
    val total = workout.steps.count { !it.exercise.optional || isFilled(it) }
    val filled = workout.steps.count(::isFilled)

    Card(Modifier.fillMaxWidth()) {
        // A stripe of the session colour down the left side.
        Column(
            Modifier.drawBehind { drawRect(color, size = Size(6.dp.toPx(), size.height)) }
                .padding(start = 14.dp, end = 10.dp, top = if (isPhone()) 4.dp else 6.dp, bottom = if (isPhone()) 2.dp else 6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(vertical = if (isPhone()) 2.dp else 8.dp)) {
                    Text(context.workoutName(workout.id), style = MaterialTheme.typography.titleLarge)
                    if (total > 0) {
                        Text(
                            stringResource(R.string.sets_filled, filled, total),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                val remove = stringResource(R.string.remove)
                var asking by rememberSaveable(date.toString(), workout.id) { mutableStateOf(false) }
                TextButton(
                    onClick = { asking = true },
                    modifier = Modifier.semantics { contentDescription = remove },
                ) {
                    Text("✕", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (asking) {
                    AlertDialog(
                        onDismissRequest = { asking = false },
                        title = { Text(stringResource(R.string.remove_workout_q, context.workoutName(workout.id))) },
                        text = { Text(stringResource(R.string.remove_workout_text)) },
                        confirmButton = {
                            TextButton(onClick = {
                                asking = false
                                model.update { it.removeWorkout(date, workout.id) }
                            }) { Text(remove) }
                        },
                        dismissButton = { TextButton(onClick = { asking = false }) { Text(stringResource(R.string.cancel)) } },
                    )
                }
                Checkbox(
                    checked = done,
                    onCheckedChange = { checked ->
                        model.update { all ->
                            all.withDay(date) {
                                it.copy(done = if (checked) it.done + workout.id else it.done - workout.id)
                            }
                        }
                    },
                    colors = CheckboxDefaults.colors(checkedColor = color, checkmarkColor = Color.White),
                )
            }
            if (total > 0) {
                LinearProgressIndicator(
                    progress = { filled.toFloat() / total },
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    color = color,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    drawStopIndicator = {},
                )
            }
            if (workout.exercises.isNotEmpty()) {
                OutlinedButton(onClick = onTrack, Modifier.fillMaxWidth().padding(top = if (isPhone()) 4.dp else 10.dp)) {
                    Text(stringResource(R.string.only_track))
                }
            }
            if (workout.steps.isNotEmpty() && workout.id !in CARDIO) {
                Button(onClick = onLive, Modifier.fillMaxWidth()) {
                    Text("▶  " + stringResource(R.string.live_start))
                }
            }
        }
    }
}

@Composable
fun SetRow(model: TrackViewModel, date: LocalDate, key: String, exercise: Exercise) {
    val entry = model.data.entry(date, key)
    val last = model.data.previous(date, key)
    fun save(value: SetEntry) = model.update { it.withEntry(date, key, value) }
    val weight = model.data.unitSystem.weight
    val count = if (exercise.seconds) SECONDS else REPS
    val unit = if (exercise.seconds) "s" else null
    val counted = stringResource(if (exercise.seconds) R.string.seconds else R.string.reps)

    Column(Modifier.padding(vertical = 4.dp)) {
        fun side(name: String) = "$counted · $name"
        ValuePicker(
            if (exercise.sides) side(stringResource(R.string.side_right)) else counted,
            entry.reps, last?.second?.reps, unit, count,
            note = last?.second?.repsNext.orEmpty(), mark = entry.repsNext,
            onNote = { save(entry.copy(repsNext = it)) },
        ) { if (it.isBlank()) save(SetEntry()) else save(entry.withReps(it, last?.second)) }
        if (exercise.sides) {
            ValuePicker(
                side(stringResource(R.string.side_left)), entry.left, last?.second?.left, unit, count,
                note = last?.second?.repsNext.orEmpty(),
            ) { if (it.isBlank()) save(SetEntry()) else save(entry.copy(left = it)) }
        }
        if (exercise.weighted) {
            ValuePicker(
                stringResource(R.string.weight),
                weight.shown(entry.weight),
                last?.second?.weight?.let(weight::shown),
                weight.symbol,
                weights(weight),
                note = last?.second?.weightNext.orEmpty(), mark = entry.weightNext,
                onNote = { save(entry.copy(weightNext = it)) },
            ) { if (it.isBlank()) save(SetEntry()) else save(entry.copy(weight = weight.stored(it))) }
        }
        if (last != null) {
            val (day, set) = last
            val done = if (exercise.sides) "${set.reps} / ${set.left}" else set.reps
            val lifted = if (set.weight.isBlank()) "" else " × ${weight.shown(set.weight)} ${weight.symbol}"
            Text(
                stringResource(R.string.last_time, day.show("dMMM"), done + (unit?.let { " $it" } ?: "") + lifted),
                Modifier.clickable { save(set.withoutNotes().copy(repsNext = entry.repsNext, weightNext = entry.weightNext)) }.padding(vertical = 6.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun AddWorkout(exclude: List<String>, onAdd: (Workout) -> Unit) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { open = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.add_workout)) }
    if (open) {
        ChoiceSheet(
            stringResource(R.string.add_workout),
            WORKOUTS.values.filter { it.id !in exclude },
            { context.workoutName(it.id) },
            { false },
            {
                open = false
                onAdd(it)
            },
            { open = false },
            color = { workoutColor(it.id) },
        )
    }
}
