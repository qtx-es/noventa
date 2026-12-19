package app.noventa

import androidx.compose.foundation.background
import app.noventa.res.*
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
import org.jetbrains.compose.resources.stringResource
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
            stringResource(Res.string.live_skip).uppercase(),
            color = Color.White.copy(alpha = 0.92f),
            fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp,
        )
        Spacer(Modifier.width(4.dp))
        Text("\u203A", color = RED_LIGHT, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
internal fun Encouragement(color: Color, onDone: () -> Unit) {
    val words = stringResource(Res.string.live_cheer).uppercase().split(" ").filter { it != "AND" }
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
