package app.noventa

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/*
 * The opening of a session that has not begun: the figure walks in from far behind, plants its feet and snaps its
 * fists across the chest in an X, the camera swinging round it, and the message arrives word by word in red,
 * thick as if cut from metal, each one flying in from the distance and through the screen.
 */

internal const val ENCOURAGEMENT = "Do your best"

// The timeline, in seconds.
private const val WALKED = 4.48f
private const val WALK = 2.9f
private const val SLAM = 3.0f
private const val WORDS = 3.55f
private const val EACH = 0.5f
private const val WORD_COUNT = 7
private const val WHOLE = WORDS + WORD_COUNT * EACH + 0.25f
private const val END = WHOLE + 2.2f

private fun easeOut(u: Float) = 1f - (1f - u.coerceIn(0f, 1f)).pow(2)

private fun easeOutBack(u: Float): Float {
    val p = u.coerceIn(0f, 1f) - 1f
    return 1f + 2.70158f * p * p * p + 1.70158f * p * p
}

/** How far it has walked [t] seconds in: fast at first and slowing to a stop. */
private fun walked(t: Float) = WALKED * easeOut(t / WALK)

/** The fists, from hanging at the sides ([m] = 0) to crossed in front of the face ([m] = 1, a little more on the snap). */
private fun cross(m: Float): (Float, V) -> Arm = { side, shoulder ->
    val k = m.coerceIn(0f, 1.2f)
    val swing = sin(k.coerceIn(0f, 1f) * PI.toFloat())
    val down = shoulder + V(side * 0.06f, -0.6f, 0.04f)
    val over = shoulder + V(-side * 0.3f, 0.15f, if (side > 0) 0.3f else 0.22f)
    Arm(mix(down, over, k) + V(0f, 0f, 0.22f * swing), V(side, -0.7f, 0.1f), Grip.FIST, V(0f, 0f, 1f))
}

private fun figureAt(t: Float): Body {
    val x = walked(t)
    val z = x - WALKED
    // A step is 0.64 m; the phase is a half turn at each, so every walk ends with the feet level.
    val phase = (x / 0.64f) * PI.toFloat()
    val moving = (1f - t / WALK).coerceIn(0f, 1f).let { if (t >= WALK) 0f else 0.4f + 0.6f * it }
    fun leg(side: Float): Leg {
        val at = phase + if (side > 0) 0f else PI.toFloat()
        val reach = 0.3f * sin(at) * moving
        val lift = 0.13f * maxOf(0f, cos(at)) * moving
        return Leg(V(side * 0.1f, 0.08f + lift, z + reach), V(0f, 0.3f, 1f), V(0f, -0.035f, 0.13f))
    }
    val bob = 0.018f * abs(cos(phase)) * moving
    val m = ((t - SLAM) / 0.18f).coerceIn(0f, 1f).let { if (t < SLAM) 0f else easeOutBack(it) }
    val swing = sin(phase) * moving
    val walking = each(
        arms(V(0.05f, -1f, 0.6f * swing), V(0.02f, -0.85f, 0.75f * swing + 0.1f), grip = Grip.FIST),
        arms(V(0.05f, -1f, -0.6f * swing), V(0.02f, -0.85f, -0.75f * swing + 0.1f), grip = Grip.FIST),
    )
    val breath = if (t > WORDS) 0.008f * sin((t - WORDS) * 3f) else 0f
    return upright(
        V(0f, 0.89f + bob - breath, z), lean = 3f + 3f * moving,
        arms = if (t >= SLAM) cross(m) else walking,
        legs = { side, _ -> leg(side) },
    )
}

/** The camera: low and following from the front as it walks, a push-in with a shake at the snap, then round it. */
private fun shotAt(t: Float): Shot {
    val z = walked(t) - WALKED
    val shake = if (t > SLAM) 0.05f * exp(-(t - SLAM) * 9f) * sin((t - SLAM) * 70f) else 0f
    val push = easeOut((t - SLAM) / 0.5f)
    val roam = ((t - SLAM) / (END - SLAM)).coerceIn(0f, 1f)
    val angle = if (t < SLAM) 0.3f - 0.1f * t / SLAM else 0.2f - 0.9f * easeOut(roam * 1.6f) + 0.3f * sin(roam * PI.toFloat() * 2f)
    return Shot(
        V(shake, 0.85f + 0.12f * push, z * (1f - push)),
        height = 0.15f + 0.4f * push,
        zoom = 3.2f + 0.9f * push,
        angle = angle,
    )
}

internal val encouragementScene: Scene = Scene(emptySet(), 40f, V(0f, 0.85f, 0f), 0.2f, 3.2f, 0f, null, ::shotAt) { x, parts -> parts(figureAt(x * 40f)) }

private val RED = Color(0xFFFF2D2D)
private val DEEP = Color(0xFF4A0507)

/** A heavy word: a stack of darker copies behind it, as if it were a thick slab, and a bright face with a glow. */
@Composable
private fun Slab(text: String, size: TextUnit, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Center) {
    val density = LocalDensity.current.density
    val style = TextStyle(fontSize = size, fontWeight = FontWeight.Black, letterSpacing = 2.sp, textAlign = align, lineHeight = size * 1.05f)
    Box(modifier) {
        val depth = 18
        for (i in depth downTo 1) {
            Text(
                text,
                Modifier.graphicsLayer {
                    translationX = i * 1.5f * density
                    translationY = i * 1.5f * density
                },
                style = style,
                color = lerpColor(RED, DEEP, i / depth.toFloat()),
            )
        }
        Text(
            text,
            style = style.copy(brush = Brush.verticalGradient(listOf(Color(0xFFFFB199), RED, Color(0xFFD70F1B))), shadow = Shadow(RED.copy(alpha = 0.9f), blurRadius = 40f)),
        )
    }
}

private fun lerpColor(a: Color, b: Color, t: Float) = Color(
    a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, 1f,
)

@Composable
internal fun Encouragement(color: Color, onDone: () -> Unit) {
    val words = stringResource(R.string.live_cheer).uppercase().split(" ")
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var first = 0L
        while (t < END) {
            val now = withFrameNanos { it }
            if (first == 0L) first = now
            t = (now - first) / 1e9f
        }
        onDone()
    }
    val density = LocalDensity.current.density
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).clickable(onClick = onDone)) {
        ExerciseFigure3D(ENCOURAGEMENT, color, Modifier.fillMaxSize(), turnable = false)

        // The flash of the snap.
        val flash = ((1f - (t - SLAM - 0.12f) / 0.3f).coerceIn(0f, 1f)) * (if (t > SLAM + 0.12f) 0.45f else 0f)
        if (flash > 0f) Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = flash)))

        if (t < WHOLE) {
            words.forEachIndexed { i, word ->
                val u = t - (WORDS + i * EACH)
                if (u < 0f) return@forEachIndexed
                // In from the distance with a bounce, then on through the camera as the next one comes.
                val arrive = (u / 0.34f).coerceIn(0f, 1f)
                val leave = ((u - EACH) / 0.35f).coerceIn(0f, 1f).let { if (i == words.lastIndex && t < WHOLE - 0.35f) 0f else it }
                if (leave >= 1f) return@forEachIndexed
                val size = (0.03f + 0.97f * easeOutBack(arrive)) * (1f + 2.2f * leave * leave)
                Slab(
                    word, 84.sp,
                    Modifier.align(Alignment.Center).graphicsLayer {
                        scaleX = size
                        scaleY = size
                        alpha = (arrive * 2.5f).coerceAtMost(1f) * (1f - leave)
                        translationY = -150f * density
                        rotationY = (1f - easeOut(arrive)) * 50f
                        rotationX = (1f - easeOut(arrive)) * -25f
                        cameraDistance = 14f * density
                    },
                )
            }
        } else {
            // The whole message at once, dropped over the figure.
            val u = ((t - WHOLE) / 0.5f).coerceIn(0f, 1f)
            val size = 0.5f + 0.5f * easeOutBack(u)
            Slab(
                words.take(3).joinToString(" ") + "\n" + words.drop(3).take(2).joinToString(" ") + "\n" + words.drop(5).joinToString(" "), 44.sp,
                Modifier.align(Alignment.Center).graphicsLayer {
                    scaleX = size
                    scaleY = size
                    alpha = u
                    translationY = -130f * density
                    cameraDistance = 14f * density
                    rotationX = (1f - u) * 40f
                },
            )
        }
        TextButton(onClick = onDone, Modifier.align(Alignment.TopEnd).padding(top = 32.dp, end = 8.dp)) { Text(stringResource(R.string.live_skip)) }
    }
}
