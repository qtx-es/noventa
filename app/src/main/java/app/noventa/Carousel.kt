package app.noventa

import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.currentCoroutineContext
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val SPEED = 30.dp // per second
private const val PAUSE = 2000L // ms, before it starts and after a touch

/** The movements of the day, moving, side by side. Only those in sight are drawn. */
@Composable
fun ExerciseCarousel(ids: List<String>, height: Dp? = null) {
    val context = LocalContext.current
    // Each movement once, in the order of the sessions, in the colour of its own.
    val moves = ids.flatMap { id -> WORKOUTS[id]?.exercises.orEmpty().map { it.name to workoutColor(id) } }
        .distinctBy { it.first }
        .filter { hasFigure(it.first) }
    if (moves.isEmpty()) return
    val screen = LocalConfiguration.current
    val tall = height ?: (screen.screenHeightDp * 0.36f).coerceIn(240f, 360f).dp
    val wide = tall * 0.85f
    // More than fit on the screen go round without end; a few stay where they are.
    val round = (wide + 12.dp) * moves.size > screen.screenWidthDp.dp
    // Far from the start, so that a finger can also go back.
    val strip = rememberLazyListState(if (round) moves.size * 1000 else 0)
    val speed = with(LocalDensity.current) { SPEED.toPx() }

    LaunchedEffect(strip, round, speed) {
        while (round) {
            delay(PAUSE)
            try {
                strip.scroll {
                    var last = withFrameNanos { it }
                    while (true) {
                        val now = withFrameNanos { it }
                        scrollBy(speed * (now - last) / 1e9f)
                        last = now
                    }
                }
            } catch (e: CancellationException) {
                // A finger took over: wait, and carry on from wherever it leaves the row.
                currentCoroutineContext().ensureActive()
            }
        }
    }

    LazyRow(
        Modifier.fillMaxWidth().height(tall).fadeWhereThereIsMore(strip),
        state = strip,
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(if (round) Int.MAX_VALUE else moves.size) { index ->
            val (name, color) = moves[index % moves.size]
            // The 3D figures stand on the colour of the screen: the frame is that colour too.
            Surface(
                Modifier.width(wide).fillMaxHeight(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val size = Modifier.weight(1f).fillMaxWidth()
                    // Not turned by the finger here: a swipe moves the row.
                    if (name in SCENES) ExerciseFigure3D(name, color, size, turnable = false)
                    else ExerciseFigure(name, color, size)
                    Text(
                        context.exerciseName(name),
                        Modifier.height(48.dp),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
