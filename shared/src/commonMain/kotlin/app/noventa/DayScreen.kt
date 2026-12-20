package app.noventa

import androidx.compose.foundation.lazy.LazyRow
import app.noventa.res.*
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.lazy.LazyListScope
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.ui.unit.dp
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Path
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Composable
fun DayScreen(model: TrackViewModel, date: LocalDate, onBack: () -> Unit, start: String? = null) {
    // The phone usually sits next to the video while training.
    KeepScreenOn()

    val data = model.data
    val ids = data.workoutsOn(date)

    var track by rememberSaveable(date.toString(), "track") { mutableStateOf(start) }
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
    val burning = date == LocalDate.now() && ids.isNotEmpty() && !ids.all { it in data.day(date).done }
    Box(Modifier.fillMaxSize()) {
    // Today's session still to do: the sparks of the fire fall behind it.
    if (burning) FireFallBackdrop(Modifier.fillMaxSize())
    val head: LazyListScope.() -> Unit = {
        item {
            TextButton(onClick = onBack, Modifier.heightIn(min = 48.dp)) { Text("‹ " + stringResource(Res.string.nav_calendar)) }
            DayHeader(model, date, ids)
        }
        item { HabitsCard(model, date) }
        add()
    }
    if (side && ids.isEmpty() && !isShort()) {
        // A day with nothing planned has only the one column: it is centred rather than left with a blank half beside it.
        Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
            androidx.compose.foundation.lazy.LazyColumn(
                Modifier.widthIn(max = 560.dp).fillMaxHeight().padding(horizontal = 12.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
                content = head,
            )
        }
    } else
    LazyPanes(firstWeight = if (isShort()) 0.72f else 0.5f, first = {
        item {
            TextButton(onClick = onBack, Modifier.heightIn(min = 48.dp)) { Text("‹ " + stringResource(Res.string.nav_calendar)) }
            DayHeader(model, date, ids)
        }
        item { HabitsCard(model, date) }
        if (side) add()
    }, second = {
        items(ids, key = { it }) { id ->
            val index = ids.indexOf(id)
            // The exercise strips drift in turn: the first to the left, the second to the right, the third to the left...
            WORKOUTS[id]?.let { WorkoutCard(model, date, it, if (index % 2 == 0) 1f else -1f, onTrack = { track = id }) }
        }
        if (!side) add()
    })
    }
}

private fun isFilled(data: AppData, date: LocalDate, workout: Workout, step: Step) =
    data.entry(date, setKey(workout, step.exercise, step.round)).isDone

/** Sets written down and sets to write, the extras only counting once they are done. */
internal fun setProgress(data: AppData, date: LocalDate, workout: Workout): Pair<Int, Int> {
    val total = workout.steps.count { !it.exercise.optional || isFilled(data, date, workout, it) }
    // A session marked as done counts every one of its sets, written down or not.
    val filled = if (workout.id in data.day(date).done) total else workout.steps.count { isFilled(data, date, workout, it) }
    return filled to total
}

/** A ring that fills as [fraction] goes up; it turns green when [complete]. */
@Composable
internal fun DayRing(
    fraction: Float,
    color: Color,
    complete: Boolean,
    modifier: Modifier,
    track: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit,
) {
    val fill by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(500), label = "ring")
    val a by animateColorAsState(if (complete) Lime else color, tween(400), label = "a")
    val b by animateColorAsState(if (complete) Mint else Ember, tween(400), label = "b")
    Box(modifier, Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = size.minDimension * 0.11f
            val r = size.minDimension / 2 - stroke
            val corner = Offset(center.x - r, center.y - r)
            val box = Size(2 * r, 2 * r)
            drawArc(track, -90f, 360f, false, corner, box, style = Stroke(stroke))
            if (fill > 0.004f) {
                val brush = Brush.linearGradient(listOf(a, b), Offset(size.width, 0f), Offset(0f, size.height))
                drawArc(brush, -90f, 360f * fill, false, corner, box, alpha = 0.16f, style = Stroke(stroke * 1.3f, cap = StrokeCap.Round))
                drawArc(brush, -90f, 360f * fill, false, corner, box, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        content()
    }
}

/** The day at a glance: how much of it is written down, and which day it is. */
@Composable
private fun DayHeader(model: TrackViewModel, date: LocalDate, ids: List<String>) {
    val data = model.data
    val log = data.day(date)
    val progress = ids.mapNotNull { WORKOUTS[it] }.map { setProgress(data, date, it) }
    val sets = progress.sumOf { it.second }
    val filled = progress.sumOf { it.first }
    val sessions = ids.count { it in log.done }
    val bySets = sets > 0
    val done = ids.isNotEmpty() && sessions == ids.size
    val color = mainWorkout(ids)?.let(::workoutColor) ?: MaterialTheme.colorScheme.primary
    val small = isPhone()
    // Today, still to do, stands out in the colour of its workout.
    val hot = date == LocalDate.now() && !done && ids.isNotEmpty()
    Surface(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (hot) BorderStroke(1.5.dp, Brush.verticalGradient(listOf(color, androidx.compose.ui.graphics.lerp(color, Color.White, 0.45f)))) else BorderStroke(1.dp, (if (done) Mint else color).copy(alpha = 0.7f)),
    ) {
        Row(
            Modifier.background(Brush.verticalGradient(listOf(color.copy(alpha = if (hot) 0.5f else 0.34f), color.copy(alpha = 0.08f))))
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val shown = if (bySets) filled else sessions
            val of = if (bySets) sets else ids.size
            DayRing(
                if (of == 0) 0f else shown.toFloat() / of, color, done, Modifier.size(if (small) 92.dp else 128.dp),
            ) {
                if (ids.isEmpty()) {
                    Text("—", style = MaterialTheme.typography.headlineLarge)
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "$shown", style = MaterialTheme.typography.displayLarge.copy(fontSize = 34.sp, lineHeight = 34.sp),
                            color = if (done) Mint else MaterialTheme.colorScheme.onSurface,
                        )
                        Text("/ $of", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    date.show("EEEEdMMMM").capitalized(),
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = if (small) 28.sp else 32.sp, lineHeight = if (small) 30.sp else 34.sp),
                )
                data.cycleOn(date)?.let {
                    Text(
                        stringResource(Res.string.block_week, it.name, it.dayIndex(date)!! / 7 + 1, it.weeks),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    if (ids.isEmpty()) stringResource(Res.string.day_rest) else stringResource(Res.string.day_done, sessions, ids.size),
                    Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (done) Mint else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/**
 * The one control on a session: a round check you tap to mark it done and tap again to undo. Empty ring when
 * open, filled green with a drawn check when done; it pops a little on every change.
 */
@Composable
private fun DoneButton(done: Boolean, label: String, onToggle: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    val fill by animateColorAsState(if (done) Mint else Color.Transparent, tween(220), label = "fill")
    val edge by animateColorAsState(if (done) Mint else colors.outline, tween(220), label = "edge")
    val ink by animateColorAsState(if (done) Color.White else colors.onSurfaceVariant.copy(alpha = 0.55f), tween(220), label = "ink")
    val pop = remember { Animatable(1f) }
    var seen by remember { mutableStateOf(false) }
    LaunchedEffect(done) {
        if (seen) {
            pop.snapTo(0.8f)
            pop.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 500f))
        }
        seen = true
    }
    // The touch area is larger than the circle drawn in it.
    Box(
        Modifier.size(52.dp).clip(CircleShape)
            .toggleable(value = done, role = Role.Checkbox, onValueChange = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onToggle()
            })
            .semantics { contentDescription = label },
        Alignment.Center,
    ) {
        Box(
            Modifier.size(40.dp)
                .graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                .background(fill, CircleShape)
                .border(2.dp, edge, CircleShape),
            Alignment.Center,
        ) {
            Canvas(Modifier.size(20.dp)) {
                val check = Path().apply {
                    moveTo(size.width * 0.14f, size.height * 0.54f)
                    lineTo(size.width * 0.40f, size.height * 0.78f)
                    lineTo(size.width * 0.86f, size.height * 0.24f)
                }
                drawPath(check, ink, style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

@Composable
private fun WorkoutCard(model: TrackViewModel, date: LocalDate, workout: Workout, drift: Float, onTrack: () -> Unit) {
    val still = animationsOff()
    val vocab = LocalNames.current
    val data = model.data
    val done = workout.id in data.day(date).done
    val color = workoutColor(workout.id)
    val (filled, total) = setProgress(data, date, workout)
    val remove = stringResource(Res.string.remove)
    var asking by rememberSaveable(date.toString(), workout.id) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme

    Surface(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = colors.surfaceContainerHigh,
        border = BorderStroke(1.dp, (if (done) Mint else colors.outlineVariant).copy(alpha = if (done) 0.5f else 0.6f)),
    ) {
        Column(Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 10.dp)) {
            Row(
                // Taking a session off the day is rare and not easy to undo, so it is a long press, not a button.
                Modifier.combinedClickable(
                    onClick = {},
                    onLongClick = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); asking = true },
                ),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DayRing(if (total == 0) (if (done) 1f else 0f) else filled.toFloat() / total, color, done, Modifier.size(46.dp)) {
                    if (done) Text(symbolic("✓"), style = MaterialTheme.typography.titleLarge, color = Mint)
                    else if (total > 0) Text("$filled", style = MaterialTheme.typography.titleMedium)
                }
                Column(Modifier.weight(1f)) {
                    Text(vocab.workoutName(workout.id), style = MaterialTheme.typography.titleLarge)
                    if (total > 0) {
                        Text(
                            stringResource(Res.string.sets_filled, filled, total),
                            style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                        )
                    }
                }
                DoneButton(done, stringResource(if (done) Res.string.mark_undone else Res.string.mark_done)) {
                    model.update { all ->
                        all.withDay(date) { it.copy(done = if (done) it.done - workout.id else it.done + workout.id) }
                    }
                }
                if (asking) {
                    AlertDialog(
                        onDismissRequest = { asking = false },
                        title = { Text(stringResource(Res.string.remove_workout_q, vocab.workoutName(workout.id))) },
                        text = { Text(stringResource(Res.string.remove_workout_text)) },
                        confirmButton = {
                            TextButton(onClick = {
                                asking = false
                                model.update { it.removeWorkout(date, workout.id) }
                            }) { Text(remove) }
                        },
                        dismissButton = { TextButton(onClick = { asking = false }) { Text(stringResource(Res.string.cancel)) } },
                    )
                }
            }
            if (total > 0) {
                Box(Modifier.padding(end = 8.dp, top = 8.dp)) {
                    Segments(workout.steps.size, -1, { done || isFilled(data, date, workout, workout.steps[it]) }, color, colors.surface)
                }
            }
            // Its exercises, moving, to scroll through.
            if (workout.exercises.isNotEmpty()) {
                val names = workout.exercises.map { it.name }
                // It goes round without end: a long run of repeats, started in the middle so it can go either way.
                val loop = names.size * 1000
                val state = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = loop)
                val speed = with(androidx.compose.ui.platform.LocalDensity.current) { 26.dp.toPx() }
                LaunchedEffect(names, still, drift) {
                    if (still) return@LaunchedEffect
                    var last = 0L
                    while (true) {
                        androidx.compose.runtime.withFrameNanos { now ->
                            // A finger on the strip holds it; it carries on from where it was left.
                            if (last != 0L && !state.isScrollInProgress) state.dispatchRawDelta(drift * speed * (now - last) / 1_000_000_000f)
                            last = now
                        }
                    }
                }
                LazyRow(
                    Modifier.padding(top = 10.dp)
                        // The ends fade out, so the tiles come and go softly.
                        .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                Brush.horizontalGradient(0f to Color.Transparent, 0.06f to Color.Black, 0.94f to Color.Black, 1f to Color.Transparent),
                                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                            )
                        },
                    state = state,
                    contentPadding = PaddingValues(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(loop * 2) { i ->
                        val name = names[i % names.size]
                        ExerciseTile(name, color, vocab.exerciseName(name))
                    }
                }
            }
            if (workout.exercises.isNotEmpty()) {
                Box(
                    Modifier.fillMaxWidth().padding(top = 10.dp, end = 8.dp).height(if (isPhone()) 46.dp else 58.dp)
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(Red, Ember)))
                        .clickable(onClick = onTrack),
                    Alignment.Center,
                ) {
                    Text(
                        symbolic(if (workout.steps.isNotEmpty() && workout.id !in CARDIO) "▶  " + stringResource(Res.string.live_start)
                        else stringResource(Res.string.only_track)),
                        style = MaterialTheme.typography.titleMedium, color = Color.White,
                    )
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
    val counted = stringResource(if (exercise.seconds) Res.string.seconds else Res.string.reps)

    Column(Modifier.padding(vertical = 4.dp)) {
        fun side(name: String) = "$counted · $name"
        ValuePicker(
            if (exercise.sides) side(stringResource(Res.string.side_right)) else counted,
            entry.reps, last?.second?.reps, unit, count,
            note = last?.second?.repsNext.orEmpty(), mark = entry.repsNext,
            onNote = { save(entry.copy(repsNext = it)) },
        ) { if (it.isBlank()) save(SetEntry()) else save(entry.withReps(it, last?.second)) }
        if (exercise.sides) {
            ValuePicker(
                side(stringResource(Res.string.side_left)), entry.left, last?.second?.left, unit, count,
                note = last?.second?.repsNext.orEmpty(),
            ) { if (it.isBlank()) save(SetEntry()) else save(entry.copy(left = it)) }
        }
        if (exercise.weighted) {
            ValuePicker(
                stringResource(Res.string.weight),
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
                stringResource(Res.string.last_time, day.show("dMMM"), done + (unit?.let { " $it" } ?: "") + lifted),
                Modifier.clickable { save(set.withoutNotes().copy(repsNext = entry.repsNext, weightNext = entry.weightNext)) }.padding(vertical = 6.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun AddWorkout(exclude: List<String>, onAdd: (Workout) -> Unit) {
    val vocab = LocalNames.current
    var open by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { open = true }, Modifier.fillMaxWidth()) { Text(stringResource(Res.string.add_workout)) }
    if (open) {
        ChoiceSheet(
            stringResource(Res.string.add_workout),
            WORKOUTS.values.filter { it.id !in exclude },
            { vocab.workoutName(it.id) },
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
