package app.noventa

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

    LazyColumn(
        Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            TextButton(onClick = onBack) { Text("‹ " + stringResource(R.string.nav_calendar)) }
            Hero(mainWorkout(ids)?.let(::workoutColor) ?: MaterialTheme.colorScheme.primary) {
                Text(
                    date.show("EEEEdMMMM").capitalized(),
                    style = MaterialTheme.typography.headlineMedium,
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
        items(ids, key = { it }) { id ->
            WORKOUTS[id]?.let { WorkoutCard(model, date, it) { live = id } }
        }
        item {
            AddWorkout(exclude = ids) { workout ->
                model.update { all -> all.withDay(date) { it.copy(extra = it.extra + workout.id) } }
            }
        }
    }
}

@Composable
private fun WorkoutCard(model: TrackViewModel, date: LocalDate, workout: Workout, onLive: () -> Unit) {
    val context = LocalContext.current
    val data = model.data
    val done = workout.id in data.day(date).done
    var expanded by rememberSaveable(date.toString(), workout.id) { mutableStateOf(false) }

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
                .padding(start = 14.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    Modifier.weight(1f)
                        .clickable(enabled = workout.exercises.isNotEmpty()) { expanded = !expanded }
                        .padding(vertical = 8.dp),
                ) {
                    Text(
                        context.workoutName(workout.id) + if (workout.exercises.isEmpty()) "" else if (expanded) "  ▴" else "  ▾",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    if (total > 0) {
                        Text(
                            stringResource(R.string.sets_filled, filled, total),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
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
            if (workout.steps.isNotEmpty() && workout.id !in CARDIO) {
                Button(onClick = onLive, Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    Text("▶  " + stringResource(R.string.live_start))
                }
            }
            if (expanded && workout.id in CARDIO) {
                CardioRows(model, date, workout)
            } else if (expanded) {
                workout.steps.forEachIndexed { index, step ->
                    val (exercise, round) = step
                    if (exercise.optional && workout.steps.getOrNull(index - 1)?.exercise?.optional != true) {
                        Text(
                            stringResource(R.string.optional),
                            Modifier.padding(top = 20.dp),
                            style = MaterialTheme.typography.titleLarge,
                            color = color,
                        )
                    }
                    Row(Modifier.padding(top = 16.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${index + 1}", color = color, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            context.exerciseName(exercise.name) +
                                if (workout.rounds(exercise) > 1) " · R${round + 1}" else "",
                            Modifier.padding(start = 10.dp),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    SetRow(model, date, setKey(workout, exercise, round), exercise)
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
    // Time goes in steps of five seconds.
    val delta = if (exercise.seconds) 5 else 1
    val unit = if (exercise.seconds) "s" else null

    Column(Modifier.padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (exercise.sides) Text(stringResource(R.string.side_right), Modifier.width(64.dp))
            fun bump(by: Int) =
                save(entry.withReps(step(entry.reps, last?.second?.reps, by), last?.second))
            StepButton("−") { bump(-delta) }
            NumberField(entry.reps, last?.second?.reps, KeyboardType.Number, Modifier.weight(1f), unit) {
                save(entry.withReps(it, last?.second))
            }
            StepButton("+") { bump(delta) }
            if (exercise.weighted) {
                NumberField(entry.weight, last?.second?.weight, KeyboardType.Decimal, Modifier.weight(1f), "kg") {
                    save(entry.copy(weight = it))
                }
            }
        }
        if (exercise.sides) {
            Row(
                Modifier.padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(stringResource(R.string.side_left), Modifier.width(64.dp))
                fun bump(by: Int) = save(entry.copy(left = step(entry.left, last?.second?.left, by)))
                StepButton("−") { bump(-delta) }
                NumberField(entry.left, last?.second?.left, KeyboardType.Number, Modifier.weight(1f), unit) {
                    save(entry.copy(left = it))
                }
                StepButton("+") { bump(delta) }
            }
        }
        if (last != null) {
            val (day, set) = last
            val count = if (exercise.sides) "${set.reps} / ${set.left}" else set.reps
            val weight = if (set.weight.isBlank()) "" else " × ${set.weight} kg"
            Text(
                stringResource(R.string.last_time, day.show("dMMM"), count + (unit?.let { " $it" } ?: "") + weight),
                Modifier.clickable { save(set) }.padding(vertical = 6.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
fun StepButton(label: String, onClick: () -> Unit) {
    FilledTonalButton(onClick, Modifier.size(52.dp), contentPadding = PaddingValues(0.dp)) {
        Text(label, fontSize = 24.sp)
    }
}

@Composable
fun NumberField(
    value: String,
    hint: String?,
    type: KeyboardType,
    modifier: Modifier,
    suffix: String? = null,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.take(7)) },
        modifier = modifier,
        singleLine = true,
        placeholder = hint?.takeIf { it.isNotBlank() }?.let {
            {
                Text(
                    it,
                    Modifier.fillMaxWidth(),
                    style = TextStyle(fontSize = 20.sp, textAlign = TextAlign.Center),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                )
            }
        },
        suffix = suffix?.let { { Text(it) } },
        textStyle = TextStyle(fontSize = 20.sp, textAlign = TextAlign.Center),
        keyboardOptions = KeyboardOptions(keyboardType = type, imeAction = ImeAction.Next),
    )
}

@Composable
private fun AddWorkout(exclude: List<String>, onAdd: (Workout) -> Unit) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.add_workout)) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            WORKOUTS.values.filter { it.id !in exclude }.forEach { workout ->
                DropdownMenuItem(
                    text = { Text(context.workoutName(workout.id)) },
                    onClick = {
                        open = false
                        onAdd(workout)
                    },
                )
            }
        }
    }
}
