package app.noventa

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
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
    // Nothing done yet in this session: it opens with a word of encouragement.
    var cheering by remember {
        mutableStateOf(steps.all {
            val set = model.data.entry(date, setKey(workout, it.exercise, it.round))
            set.reps.isBlank() && set.left.isBlank()
        })
    }
    fun go(page: Int) = scope.launch { pager.animateScrollToPage(page) }
    BackHandler(onBack = onClose)

    val short = isShort()
    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onClose, modifier = if (short) Modifier.height(36.dp) else Modifier) { Text("‹ " + context.workoutName(workout.id)) }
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
        val beside = isLandscape()
        @Composable
        fun Buttons(modifier: Modifier) {
            Row(modifier.padding(vertical = if (short) 4.dp else 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { go(pager.currentPage - 1) },
                    enabled = pager.currentPage > 0,
                    modifier = Modifier.weight(1f).height(if (short) 44.dp else 56.dp),
                ) { Text(stringResource(R.string.previous), maxLines = 1) }
                Button(
                    onClick = {
                        if (pager.currentPage < steps.lastIndex) {
                            go(pager.currentPage + 1)
                        } else {
                            model.update { all -> all.withDay(date) { it.copy(done = it.done + workout.id) } }
                            onClose()
                        }
                    },
                    modifier = Modifier.weight(2f).height(if (short) 44.dp else 56.dp),
                ) { Text(stringResource(if (pager.currentPage < steps.lastIndex) R.string.next else R.string.finish), maxLines = 1) }
            }
        }

        BoxWithConstraints(Modifier.weight(1f)) {
            // A tablet has height to spare for the figure; a phone leaves it for the numbers.
            val tall = if (LocalConfiguration.current.smallestScreenWidthDp >= 600) maxHeight * 0.6f else 300.dp
            HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                val (exercise, round) = steps[page]

                @Composable
                fun Figure(modifier: Modifier) = Card(modifier) {
                    val size = if (beside) Modifier.fillMaxSize() else Modifier.fillMaxWidth().height(tall)
                    if (exercise.name in SCENES) ExerciseFigure3D(exercise.name, color, size)
                    else ExerciseFigure(exercise.name, color, size)
                }

                // What last time asked for, above the figure; nothing if it asked for nothing.
                @Composable
                fun Hint() {
                    model.data.pendingNotes(date, setKey(workout, exercise, round)).forEach { (note, weight) ->
                        val more = note == MORE
                        Text(
                            (if (more) "▲  " else "▼  ") + stringResource(
                                when {
                                    more && weight -> R.string.hint_more_weight
                                    more -> R.string.hint_more_reps
                                    weight -> R.string.hint_less_weight
                                    else -> R.string.hint_less_reps
                                },
                            ),
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            style = MaterialTheme.typography.titleMedium,
                            color = if (more) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                @Composable
                fun Numbers() {
                    val title = MaterialTheme.typography.run { if (short) titleLarge else headlineMedium }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(context.exerciseName(exercise.name), Modifier.weight(1f, fill = false), style = title)
                        DoneCheck(model.data.entry(date, setKey(workout, exercise, round)).isDone, Modifier.padding(start = 8.dp))
                    }
                    val notes = listOfNotNull(
                        if (workout.rounds(exercise) > 1) "R${round + 1}" else null,
                        if (exercise.optional) stringResource(R.string.optional) else null,
                    )
                    if (notes.isNotEmpty()) {
                        Text(notes.joinToString(" · "), style = MaterialTheme.typography.titleMedium, color = color)
                    }
                    SetRow(model, date, setKey(workout, exercise, round), exercise)
                }

                if (beside) {
                    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        if (hasFigure(exercise.name)) {
                            Column(Modifier.weight(1.2f).fillMaxHeight()) {
                                Hint()
                                Figure(Modifier.fillMaxWidth().weight(1f).padding(vertical = 8.dp))
                            }
                        }
                        Column(
                            // Clear of the buttons, which stay put at the foot of this half.
                            Modifier.weight(1f).fillMaxHeight().padding(bottom = if (short) 52.dp else 72.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            if (!hasFigure(exercise.name)) Hint()
                            Numbers()
                        }
                    }
                } else {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(4.dp)) {
                        Hint()
                        if (hasFigure(exercise.name)) Figure(Modifier.fillMaxWidth().padding(vertical = 8.dp))
                        Numbers()
                    }
                }
            }
            if (beside) Buttons(Modifier.align(Alignment.BottomEnd).fillMaxWidth(0.45f))
        }
        if (!beside) Buttons(Modifier.fillMaxWidth())
    }
    if (cheering) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).clickable { cheering = false }) {
            ExerciseFigure3D(ENCOURAGEMENT, color, Modifier.fillMaxSize(), turnable = false)
            Text(
                stringResource(R.string.live_cheer),
                Modifier.align(Alignment.TopCenter).padding(top = 72.dp, start = 24.dp, end = 24.dp),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Button(onClick = { cheering = false }, Modifier.align(Alignment.BottomCenter).padding(24.dp).fillMaxWidth().height(56.dp)) {
                Text(stringResource(R.string.next))
            }
        }
    }
    }
}
