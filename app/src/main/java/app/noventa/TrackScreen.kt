package app.noventa

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.LocalDate

/** A whole session to write down, every exercise in sight and nothing moving. */
@Composable
fun TrackScreen(model: TrackViewModel, date: LocalDate, workout: Workout, onClose: () -> Unit) {
    val context = LocalContext.current
    val color = workoutColor(workout.id)
    val cardio = workout.id in CARDIO
    val steps = if (cardio) emptyList() else workout.steps
    // One set at a time, or the whole session in sight; the choice is kept.
    val prefs = remember { context.getSharedPreferences("ui", android.content.Context.MODE_PRIVATE) }
    var focus by remember { mutableStateOf(prefs.getBoolean("focus_log", true)) }
    fun chooseFocus(on: Boolean) { focus = on; prefs.edit().putBoolean("focus_log", on).apply() }
    if (focus && steps.isNotEmpty()) {
        FocusScreen(model, date, workout, onClose, onList = { chooseFocus(false) })
        return
    }
    fun isFilled(step: Step) =
        model.data.entry(date, setKey(workout, step.exercise, step.round)).let { it.reps.isNotBlank() || it.left.isNotBlank() }
    // Extras only count once they are done.
    val total = steps.count { !it.exercise.optional || isFilled(it) }
    val filled = steps.count(::isFilled)
    // Opens where it was left, as the step by step does.
    val grid = rememberLazyGridState(steps.indexOfFirst { !isFilled(it) }.coerceAtLeast(0))
    BackHandler(onBack = onClose)

    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onClose) { Text("‹ " + context.workoutName(workout.id)) }
            Box(Modifier.weight(1f))
            if (steps.isNotEmpty()) TextButton(onClick = { chooseFocus(true) }) { Text(stringResource(R.string.focus_mode)) }
            if (total > 0) Text("$filled / $total", style = MaterialTheme.typography.titleMedium)
        }
        if (total > 0) {
            LinearProgressIndicator(
                progress = { filled.toFloat() / total },
                modifier = Modifier.fillMaxWidth().height(5.dp),
                color = color,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                drawStopIndicator = {},
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth(), Alignment.TopCenter) {
            val side = isLandscape()
            // Lying down, two sets to a line, read from left to right.
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (side && !cardio) 2 else 1),
                modifier = if (side) Modifier.fillMaxSize() else Modifier.widthIn(max = 680.dp).fillMaxSize(),
                state = grid,
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (cardio) item {
                    NCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) { CardioRows(model, date, workout) }
                    }
                }
                steps.forEachIndexed { index, step ->
                    val (exercise, round) = step
                    item(key = setKey(workout, exercise, round), span = { GridItemSpan(1) }) {
                        NCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${index + 1}", color = color, style = MaterialTheme.typography.headlineSmall)
                                    Text(
                                        context.exerciseName(exercise.name) +
                                            (if (workout.rounds(exercise) > 1) " · R${round + 1}" else "") +
                                            (if (exercise.optional) " · " + stringResource(R.string.optional) else ""),
                                        Modifier.padding(start = 10.dp).weight(1f, fill = false),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    DoneCheck(isFilled(step), Modifier.padding(start = 8.dp))
                                }
                                SetRow(model, date, setKey(workout, exercise, round), exercise)
                            }
                        }
                    }
                }
            }
        }
        NButton(
            onClick = {
                model.update { all -> all.withDay(date) { it.copy(done = it.done + workout.id) } }
                onClose()
            },
            modifier = Modifier.fillMaxWidth().padding(vertical = if (isShort()) 4.dp else 8.dp).height(if (isShort()) 44.dp else 56.dp),
        ) { Text(stringResource(R.string.finish)) }
    }
}
