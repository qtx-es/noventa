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
internal const val WORDS = 0.05f
internal const val EACH = 0.45f
internal const val WORD_COUNT = 6
// A breath between BEST and FORGET.
internal const val PAUSE = 0.45f
internal fun startOf(word: Int) = WORDS + word * EACH + if (word >= 3) PAUSE else 0f
// REST stays on a second longer than the others before it goes.
internal const val LAST_HOLD = 1f
internal const val END_AFTER = 0.2f + LAST_HOLD
internal val END = startOf(WORD_COUNT) + END_AFTER

// The fists cross as FORGET lands.
internal val SLAM = startOf(3)

internal fun easeOut(u: Float) = 1f - (1f - u.coerceIn(0f, 1f)).pow(2)

internal fun easeOutBack(u: Float): Float {
    val p = u.coerceIn(0f, 1f) - 1f
    return 1f + 2.70158f * p * p * p + 1.70158f * p * p
}

/** The fists, from hanging at the sides ([m] = 0) to crossed in front of the face ([m] = 1, a little more on the snap). */
internal fun cross(m: Float): (Float, V) -> Arm = { side, shoulder ->
    val k = m.coerceIn(0f, 1.2f)
    val swing = sin(k.coerceIn(0f, 1f) * PI.toFloat())
    val down = shoulder + V(side * 0.06f, -0.6f, 0.04f)
    val over = shoulder + V(-side * 0.3f, 0.15f, if (side > 0) 0.3f else 0.22f)
    Arm(mix(down, over, k) + V(0f, 0f, 0.22f * swing), V(side, -0.7f, 0.1f), Grip.FIST, V(0f, 0f, 1f))
}

internal fun figureAt(t: Float): Body {
    val m = if (t < SLAM) 0f else easeOutBack((t - SLAM) / 0.18f)
    val breath = 0.006f * sin(t * 2.6f)
    return upright(
        V(0f, 0.89f - breath, 0f), arms = if (t < SLAM) hanging(Grip.FIST) else cross(m),
        legs = feet(0.1f, 0f, 0.05f),
    )
}

/** The camera: far and low, closing in on the figure; a small jolt at the snap, then slowly round it. */
internal fun shotAt(t: Float): Shot {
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

internal val RED_LIGHT = Color(0xFFFF4B3E)
internal val RED = Color(0xFFE11D2A)
internal val RED_DARK = Color(0xFF9E0F1A)
internal val DEEP = Color(0xFF2A0508)

internal fun lerpColor(a: Color, b: Color, t: Float) = Color(
    a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, 1f,
)

