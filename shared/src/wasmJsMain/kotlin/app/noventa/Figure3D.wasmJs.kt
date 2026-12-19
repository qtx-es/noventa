package app.noventa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.PI
import kotlin.math.sin
import org.jetbrains.skia.Data
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.RuntimeEffect

/** The shader is compiled once, the first time a figure is drawn. */
private val effect: RuntimeEffect by lazy { RuntimeEffect.makeForShader(FIGURE_SKSL) }

private fun bytesOf(values: FloatArray): ByteArray {
    val out = ByteArray(values.size * 4)
    values.forEachIndexed { i, f ->
        val bits = f.toRawBits()
        for (k in 0..3) out[i * 4 + k] = (bits ushr (8 * k)).toByte()
    }
    return out
}

/** The figures in three dimensions, in the browser: the shader of the app, drawn by Skia. */
@Composable
internal actual fun ExerciseFigure3D(exercise: String, color: Color, modifier: Modifier, turnable: Boolean) {
    val scene = SCENES[exercise] ?: return
    val ground = MaterialTheme.colorScheme.background
    var seconds by remember(exercise) { mutableFloatStateOf(0f) }
    var turned by remember(exercise) { mutableFloatStateOf(0f) }
    LaunchedEffect(exercise) {
        if (scene.shot != null) introStart = elapsedMillis()
        var first = -1L
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                if (first < 0) first = now
                seconds = (now - first) / 1e9f
            }
        }
    }
    Canvas(
        if (!turnable) modifier else modifier.pointerInput(Unit) {
            detectHorizontalDragGestures { change, by ->
                change.consume()
                turned -= by / size.width * 2 * PI.toFloat()
            }
        },
    ) {
        val t = seconds
        val parts = scene.at(t)
        val shot = scene.shot?.invoke(t)
        // 14 s to go round, or to swing there and back.
        val turn = t * (2 * PI.toFloat() / 14f)
        val own = scene.swing?.let { it * sin(turn) } ?: turn
        val angle = shot?.angle ?: (scene.start + own + turned)
        val uniforms = figureUniforms(
            size.width, size.height, angle, parts, color, ground,
            shot?.target ?: scene.target, shot?.height ?: scene.height, shot?.zoom ?: scene.zoom,
        )
        val data = Data.makeFromBytes(bytesOf(uniforms))
        val shader = effect.makeShader(data, null, null)
        val paint = Paint().also { it.shader = shader }
        drawIntoCanvas { it.nativeCanvas.drawRect(Rect.makeWH(size.width, size.height), paint) }
        paint.close(); shader.close(); data.close()
    }
}
