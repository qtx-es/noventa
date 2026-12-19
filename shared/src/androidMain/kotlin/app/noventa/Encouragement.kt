package app.noventa

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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

// The timeline, in seconds: the camera closes in on the figure, and as the fists cross the first word lands.
private const val WORDS = 0.05f
private const val EACH = 0.45f
private const val WORD_COUNT = 6
// A breath between BEST and FORGET.
private const val PAUSE = 0.45f
private fun startOf(word: Int) = WORDS + word * EACH + if (word >= 3) PAUSE else 0f
// REST stays on a second longer than the others before it goes.
private const val LAST_HOLD = 1f
private const val END_AFTER = 0.2f + LAST_HOLD
private val END = startOf(WORD_COUNT) + END_AFTER

// The fists cross as FORGET lands.
private val SLAM = startOf(3)

private fun easeOut(u: Float) = 1f - (1f - u.coerceIn(0f, 1f)).pow(2)

private fun easeOutBack(u: Float): Float {
    val p = u.coerceIn(0f, 1f) - 1f
    return 1f + 2.70158f * p * p * p + 1.70158f * p * p
}

/** The fists, from hanging at the sides ([m] = 0) to crossed in front of the face ([m] = 1, a little more on the snap). */
private fun cross(m: Float): (Float, V) -> Arm = { side, shoulder ->
    val k = m.coerceIn(0f, 1.2f)
    val swing = sin(k.coerceIn(0f, 1f) * PI.toFloat())
    val down = shoulder + V(side * 0.06f, -0.6f, 0.04f)
    val over = shoulder + V(-side * 0.3f, 0.15f, if (side > 0) 0.3f else 0.22f)
    Arm(mix(down, over, k) + V(0f, 0f, 0.22f * swing), V(side, -0.7f, 0.1f), Grip.FIST, V(0f, 0f, 1f))
}

private fun figureAt(t: Float): Body {
    val m = if (t < SLAM) 0f else easeOutBack((t - SLAM) / 0.18f)
    val breath = 0.006f * sin(t * 2.6f)
    return upright(
        V(0f, 0.89f - breath, 0f), arms = if (t < SLAM) hanging(Grip.FIST) else cross(m),
        legs = feet(0.1f, 0f, 0.05f),
    )
}

/** The camera: far and low, closing in on the figure; a small jolt at the snap, then slowly round it. */
private fun shotAt(t: Float): Shot {
    val closing = easeOut(t / SLAM)
    val shake = if (t > SLAM) 0.04f * exp(-(t - SLAM) * 9f) * sin((t - SLAM) * 70f) else 0f
    val roam = ((t - SLAM) / (END - SLAM)).coerceIn(0f, 1f)
    // Round from the side to face it, arriving a moment before the fists cross.
    val turn = ((t - 0.1f) / (SLAM - 0.3f)).coerceIn(0f, 1f)
    val smooth = turn * turn * (3f - 2f * turn)
    val angle = 1.35f * (1f - smooth) - 0.3f * roam
    return Shot(
        V(shake, 1.2f + 0.1f * closing, 0f),
        height = 0.3f + 0.05f * closing,
        zoom = 6.8f + 1.2f * closing,
        angle = angle,
    )
}

internal val encouragementScene: Scene = Scene(emptySet(), 40f, V(0f, 0.85f, 0f), 0.2f, 3.2f, 0f, null, ::shotAt) { x, parts -> parts(figureAt(x * 40f)) }

private val RED_LIGHT = Color(0xFFFF4B3E)
private val RED = Color(0xFFE11D2A)
private val RED_DARK = Color(0xFF9E0F1A)
private val DEEP = Color(0xFF2A0508)

private fun lerpColor(a: Color, b: Color, t: Float) = Color(
    a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, 1f,
)

/**
 * A word cut from a thick slab: a stack of copies, each a little smaller and darker than the one before it, so the
 * sides are seen running away to a point behind the face, and a face that goes from light to deep red.
 */
@Composable
private fun Slab(text: String, size: TextUnit, spacing: TextUnit, modifier: Modifier = Modifier) {
    val density = LocalDensity.current.density
    val style = TextStyle(
        fontSize = size, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, letterSpacing = spacing,
        textAlign = TextAlign.Center, lineHeight = size,
    )
    Box(modifier) {
        val depth = 16
        for (i in depth downTo 1) {
            val d = i / depth.toFloat()
            Text(
                text,
                Modifier.graphicsLayer {
                    val shrink = 1f - d * 0.16f
                    scaleX = shrink
                    scaleY = shrink
                    translationY = d * 9f * density
                },
                style = style,
                color = lerpColor(RED_DARK, DEEP, d),
            )
        }
        Text(text, style = style.copy(brush = Brush.verticalGradient(listOf(RED_LIGHT, RED, RED_DARK))))
    }
}

/** A quiet pill, as on a film's menu: a hairline, a veil, small spaced capitals and an arrow. */
@Composable
private fun SkipPill(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .statusBarsPadding()
            .padding(top = 14.dp, end = 16.dp)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.live_skip).uppercase(),
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp,
        )
        Spacer(Modifier.width(4.dp))
        Text("\u203A", color = RED_LIGHT, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun Encouragement(color: Color, onDone: () -> Unit) {
    val words = stringResource(R.string.live_cheer).uppercase().split(" ").filter { it != "AND" }
    var t by remember { mutableFloatStateOf(0f) }
    remember { introStart = 0L }
    LaunchedEffect(Unit) {
        while (t < END) {
            withFrameNanos { }
            // The clock is the picture's own, which starts a moment after this does.
            val began = introStart
            t = if (began == 0L) 0f else (android.os.SystemClock.elapsedRealtime() - began) / 1000f
        }
        onDone()
    }
    val density = LocalDensity.current.density
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).clickable(onClick = onDone)) {
        ExerciseFigure3D(ENCOURAGEMENT, color, Modifier.fillMaxSize(), turnable = false)

        words.forEachIndexed { i, word ->
            val u = t - startOf(i)
            if (u < 0f) return@forEachIndexed
            val arrive = (u / 0.4f).coerceIn(0f, 1f)
            val leave = ((t - startOf(i + 1) - if (i == words.lastIndex) LAST_HOLD else 0f) / 0.28f).coerceIn(0f, 1f)
            if (leave >= 1f) return@forEachIndexed
            // Out of the depth: small, wide-spaced and tilted, closing in to the size, then on past the camera.
            val grow = (0.35f + 0.65f * easeOutBack(arrive)) * (1f + 1.6f * leave * leave)
            Slab(
                word, 76.sp, (14f * (1f - easeOut(arrive)) + 3f).sp,
                Modifier.align(Alignment.Center).graphicsLayer {
                    scaleX = grow
                    scaleY = grow
                    alpha = (arrive * 3f).coerceAtMost(1f) * (1f - leave)
                    translationY = -120f * density
                    rotationX = (1f - easeOut(arrive)) * -35f
                    cameraDistance = 16f * density
                },
            )
        }

        // How far the opening has gone.
        Box(
            Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(bottom = 10.dp)
                .fillMaxWidth((t / END).coerceIn(0f, 1f)).height(2.dp).background(RED),
        )
        SkipPill(onDone, Modifier.align(Alignment.TopEnd))
    }
}
