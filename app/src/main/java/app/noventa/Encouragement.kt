package app.noventa

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** The figure with its fists crossed over the chest in an X, shown behind the message that opens a session. */
internal val encouragementScene: Scene = run {
    // The left arm goes over the right: its fist ends up at the right of the chest, a little nearer the front.
    val crossed: (Float, V) -> Arm = { side, shoulder ->
        Arm(shoulder + V(-side * 0.3f, 0.15f, if (side > 0) 0.3f else 0.22f), V(side, -0.7f, 0.1f), Grip.FIST, V(0f, 0f, 1f))
    }
    fun at(breath: Float) = upright(V(0f, 0.89f - breath, 0f), arms = crossed, legs = feet(0.13f, 0f, 0.05f))
    val rest = at(0f)
    x3Stand(emptySet(), 4f, listOf(0f to rest, 0.5f to at(0.012f)), start = 0.15f, swing = 0.35f, zoom = 3.4f)
}

internal const val ENCOURAGEMENT = "Do your best"

private val CHEER_RED = Color(0xFFFF3B30)

/**
 * The opening message: the words come one by one in red, then the whole message jumps over the figure, and two
 * seconds later the session starts. [onDone] is called then, or at once if it is skipped.
 */
@Composable
internal fun Encouragement(color: Color, onDone: () -> Unit) {
    val words = stringResource(R.string.live_cheer).uppercase().split(" ")
    var shown by remember { mutableIntStateOf(0) }
    val whole = shown >= words.size
    LaunchedEffect(Unit) {
        while (shown < words.size) {
            delay(450)
            shown++
        }
        delay(2000)
        onDone()
    }
    // Once complete the message drops from the top to the figure's chest, bouncing, and grows.
    val height by animateFloatAsState(if (whole) 0f else -0.75f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow), label = "height")
    val size by animateFloatAsState(if (whole) 1.15f else 1f, spring(Spring.DampingRatioHighBouncy, Spring.StiffnessMedium), label = "size")
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).clickable(onClick = onDone)) {
        ExerciseFigure3D(ENCOURAGEMENT, color, Modifier.fillMaxSize(), turnable = false)
        Text(
            buildAnnotatedString {
                words.forEachIndexed { i, word ->
                    withStyle(SpanStyle(color = if (i < shown) CHEER_RED else Color.Transparent)) { append(word) }
                    if (i < words.lastIndex) append(" ")
                }
            },
            Modifier.align(BiasAlignment(0f, height)).fillMaxWidth().padding(horizontal = 24.dp).scale(size),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onDone, Modifier.align(Alignment.TopEnd).padding(top = 32.dp, end = 8.dp)) { Text(stringResource(R.string.live_skip)) }
    }
}
