package app.noventa

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import kotlinx.coroutines.launch

/** A session one set at a time: how it is done, and what was done. */
@Composable
fun LiveScreen(model: TrackViewModel, date: LocalDate, workout: Workout, onClose: () -> Unit) {
    val context = LocalContext.current
    val steps = workout.steps
    val color = workoutColor(workout.id)
    val pager = rememberPagerState(
        // Where it was left: the first set with nothing written.
        initialPage = steps.indexOfFirst {
            val set = model.data.entry(date, setKey(workout, it.exercise, it.round))
            set.reps.isBlank() && set.left.isBlank()
        }.coerceAtLeast(0),
    ) { steps.size }
    val scope = rememberCoroutineScope()
    fun go(page: Int) = scope.launch { pager.animateScrollToPage(page) }
    BackHandler(onBack = onClose)

    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onClose) { Text("‹ " + context.workoutName(workout.id)) }
            Box(Modifier.weight(1f))
            Text("${pager.currentPage + 1} / ${steps.size}", style = MaterialTheme.typography.titleMedium)
        }
        LinearProgressIndicator(
            progress = { (pager.currentPage + 1f) / steps.size },
            modifier = Modifier.fillMaxWidth().height(5.dp),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            drawStopIndicator = {},
        )
        HorizontalPager(pager, Modifier.weight(1f)) { page ->
            val (exercise, round) = steps[page]
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(4.dp)) {
                if (hasFigure(exercise.name)) Card(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    val size = Modifier.fillMaxWidth().height(300.dp)
                    if (exercise.name in SCENES) ExerciseFigure3D(exercise.name, color, size)
                    else ExerciseFigure(exercise.name, color, size)
                }
                Text(context.exerciseName(exercise.name), style = MaterialTheme.typography.headlineMedium)
                val notes = listOfNotNull(
                    if (workout.rounds(exercise) > 1) "R${round + 1}" else null,
                    if (exercise.optional) stringResource(R.string.optional) else null,
                )
                if (notes.isNotEmpty()) {
                    Text(notes.joinToString(" · "), style = MaterialTheme.typography.titleMedium, color = color)
                }
                SetRow(model, date, setKey(workout, exercise, round), exercise)
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { go(pager.currentPage - 1) },
                enabled = pager.currentPage > 0,
                modifier = Modifier.weight(1f).height(56.dp),
            ) { Text(stringResource(R.string.previous)) }
            Button(
                onClick = {
                    if (pager.currentPage < steps.lastIndex) {
                        go(pager.currentPage + 1)
                    } else {
                        model.update { all -> all.withDay(date) { it.copy(done = it.done + workout.id) } }
                        onClose()
                    }
                },
                modifier = Modifier.weight(2f).height(56.dp),
            ) { Text(stringResource(if (pager.currentPage < steps.lastIndex) R.string.next else R.string.finish)) }
        }
    }
}
