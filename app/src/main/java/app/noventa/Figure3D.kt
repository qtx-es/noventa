package app.noventa

import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.GLES30
import android.os.SystemClock
import android.util.Log
import android.view.TextureView
import android.view.View
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin

/*
 * The figures in three dimensions: a fragment shader draws the capsules of
 * Movements3D.kt with flat colours and a dark outline, while the camera goes round.
 */

private class Orbit {
    /** Turned by the finger, in radians, on top of the turning of its own. */
    @Volatile var turned = 0f
}

@Composable
internal fun ExerciseFigure3D(exercise: String, color: Color, modifier: Modifier = Modifier, turnable: Boolean = true) {
    val scene = SCENES[exercise] ?: return
    val orbit = remember(exercise) { Orbit() }
    // The picture is transparent where there is nothing: the air, and the floor between its lines.
    val ground = MaterialTheme.colorScheme.background
    key(exercise, ground) {
        AndroidView(
            factory = { context -> TextureView(context).apply { isOpaque = false; surfaceTextureListener = Painter(this, scene, color, ground, orbit) } },
            modifier = if (!turnable) modifier else modifier.pointerInput(Unit) {
                detectHorizontalDragGestures { change, by ->
                    change.consume()
                    orbit.turned -= by / size.width * 2 * PI.toFloat()
                }
            },
        )
    }
}

/** Draws on a thread of its own for as long as the view has a surface. */
private class Painter(val view: TextureView, val scene: Scene, val work: Color, val ground: Color, val orbit: Orbit) : TextureView.SurfaceTextureListener {
    @Volatile private var running = false
    @Volatile private var width = 0
    @Volatile private var height = 0
    private var painting: Thread? = null

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, w: Int, h: Int) {
        width = w
        height = h
        running = true
        painting = thread(name = "figure3d") { paint(surface) }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, w: Int, h: Int) {
        width = w
        height = h
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        running = false
        painting?.join()
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}

    private fun paint(surface: SurfaceTexture) {
        val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        EGL14.eglInitialize(display, IntArray(2), 0, IntArray(2), 1)
        val configs = arrayOfNulls<EGLConfig>(1)
        val wanted = intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, 0x40, // ES 3
            EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8, EGL14.EGL_NONE,
        )
        EGL14.eglChooseConfig(display, wanted, 0, configs, 0, 1, IntArray(1), 0)
        val context = EGL14.eglCreateContext(
            display, configs[0], EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0,
        )
        val window = EGL14.eglCreateWindowSurface(display, configs[0], surface, intArrayOf(EGL14.EGL_NONE), 0)
        EGL14.eglMakeCurrent(display, window, window, context)
        try {
            val program = program()
            GLES30.glUseProgram(program)
            fun at(name: String) = GLES30.glGetUniformLocation(program, name)
            val size = at("size")
            val angle = at("angle")
            val count = at("count")
            val a = at("a")
            val b = at("b")
            val paint = at("paint")
            val marks = at("marks")
            val markA = at("markA")
            val markB = at("markB")
            GLES30.glUniform3f(at("work"), work.red, work.green, work.blue)
            GLES30.glUniform1f(at("dark"), if (ground.luminance() < 0.5f) 1f else 0f)
            GLES30.glUniform3f(at("ground"), ground.red, ground.green, ground.blue)
            GLES30.glUniform3f(at("target"), scene.target.x, scene.target.y, scene.target.z)
            GLES30.glUniform1f(at("height"), scene.height)
            GLES30.glUniform1f(at("zoom"), scene.zoom)
            val start = SystemClock.elapsedRealtime()
            if (scene.shot != null) introStart = start
            var frames = 0
            var since = start
            while (running) {
                if (view.windowVisibility != View.VISIBLE) {
                    Thread.sleep(100)
                    continue
                }
                val began = SystemClock.elapsedRealtime()
                val seconds = (began - start) / 1000f
                val parts = scene.at(seconds)
                scene.shot?.invoke(seconds)?.let {
                    GLES30.glUniform3f(at("target"), it.target.x, it.target.y, it.target.z)
                    GLES30.glUniform1f(at("height"), it.height)
                    GLES30.glUniform1f(at("zoom"), it.zoom)
                }
                GLES30.glViewport(0, 0, width, height)
                GLES30.glUniform2f(size, width.toFloat(), height.toFloat())
                // 14 s to go round, or to swing there and back.
                val turn = seconds * (2 * PI.toFloat() / 14f)
                val own = scene.swing?.let { it * sin(turn) } ?: turn
                GLES30.glUniform1f(angle, scene.shot?.invoke(seconds)?.angle ?: (scene.start + own + orbit.turned))
                GLES30.glUniform1i(count, parts.count)
                GLES30.glUniform4fv(a, parts.count, parts.a, 0)
                GLES30.glUniform4fv(b, parts.count, parts.b, 0)
                GLES30.glUniform4fv(paint, parts.count, parts.paint, 0)
                GLES30.glUniform1i(marks, parts.marks)
                if (parts.marks > 0) {
                    GLES30.glUniform4fv(markA, parts.marks, parts.markA, 0)
                    GLES30.glUniform4fv(markB, parts.marks, parts.markB, 0)
                }
                GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 3)
                EGL14.eglSwapBuffers(display, window)
                frames++
                val now = SystemClock.elapsedRealtime()
                if (now - since >= 5000) {
                    Log.d("figure3d", "${frames * 1000 / (now - since)} fps at ${width}x$height")
                    frames = 0
                    since = now
                }
                // Swapping does not wait for the screen: no more than some 60 a second.
                Thread.sleep((16 - (now - began)).coerceAtLeast(0))
            }
        } finally {
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(display, window)
            EGL14.eglDestroyContext(display, context)
        }
    }

    private fun program(): Int {
        val program = GLES30.glCreateProgram()
        listOf(GLES30.GL_VERTEX_SHADER to VERTEX, GLES30.GL_FRAGMENT_SHADER to FRAGMENT).forEach { (kind, source) ->
            val shader = GLES30.glCreateShader(kind)
            GLES30.glShaderSource(shader, source)
            GLES30.glCompileShader(shader)
            val done = IntArray(1)
            GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, done, 0)
            check(done[0] != 0) { GLES30.glGetShaderInfoLog(shader) }
            GLES30.glAttachShader(program, shader)
        }
        GLES30.glLinkProgram(program)
        val done = IntArray(1)
        GLES30.glGetProgramiv(program, GLES30.GL_LINK_STATUS, done, 0)
        check(done[0] != 0) { GLES30.glGetProgramInfoLog(program) }
        return program
    }
}

/** One triangle that covers the whole picture. */
private val VERTEX = """#version 300 es
void main() {
    vec2 corner = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
    gl_Position = vec4(corner * 2.0 - 1.0, 0.0, 1.0);
}
"""

private val FRAGMENT = """#version 300 es
precision highp float;
uniform vec2 size;
uniform float angle;
uniform int count;
uniform vec4 a[$MAX_PARTS];
uniform vec4 b[$MAX_PARTS];
uniform vec4 paint[$MAX_PARTS];
uniform int marks;
uniform vec4 markA[$MAX_MARKS];
uniform vec4 markB[$MAX_MARKS];
uniform vec3 work;
uniform float dark;
uniform vec3 ground;
uniform vec3 target;
uniform float height;
uniform float zoom;
out vec4 result;

const vec3 INK = vec3(0.07, 0.08, 0.11);
const float LINE = 0.011;

float part(vec3 p, int i) {
    vec3 pa = p - a[i].xyz, ba = b[i].xyz - a[i].xyz;
    if (paint[i].w == 4.0) {
        // A disc: flat at both ends.
        float thick = length(ba);
        vec3 axis = ba / thick;
        float along = dot(pa - ba * 0.5, axis);
        vec2 d = vec2(length(pa - ba * 0.5 - axis * along) - a[i].w, abs(along) - thick * 0.5);
        return min(max(d.x, d.y), 0.0) + length(max(d, 0.0));
    }
    float h = clamp(dot(pa, ba) / max(dot(ba, ba), 1e-6), 0.0, 1.0);
    return length(pa - ba * h) - mix(a[i].w, b[i].w, h);
}

/* The colour of a part at a point of it: its own, or that of a muscle painted there. */
vec3 coat(vec3 p, int i) {
    for (int m = 0; m < marks; m++) {
        float group = floor(markB[m].w);
        if (group != paint[i].w) continue;
        vec3 pa = p - markA[m].xyz, ba = markB[m].xyz - markA[m].xyz;
        float h = clamp(dot(pa, ba) / max(dot(ba, ba), 1e-6), 0.0, 1.0);
        if (length(pa - ba * h) < mix(markA[m].w, markB[m].w - group, h)) return work;
    }
    return paint[i].rgb;
}

float scene(vec3 p, out int nearest) {
    float best = 1e9;
    for (int i = 0; i < count; i++) {
        // A wall is not solid to look at: pane() draws it.
        if (paint[i].w == 7.0) continue;
        float d = part(p, i);
        if (d < best) { best = d; nearest = i; }
    }
    return best;
}

/* [c] at coverage [k] laid over [below], which carries its own coverage in w. */
vec4 over(vec3 c, float k, vec4 below) {
    float a = k + below.w * (1.0 - k);
    return vec4((c * k + below.rgb * below.w * (1.0 - k)) / max(a, 1e-4), a);
}

/* The tiled floor, with a soft shadow under the body. The air, and the floor between its lines, are clear. */
vec4 room(vec3 eye, vec3 ray) {
    if (ray.y > -0.001) return vec4(ground, 0.0);
    vec3 p = eye + ray * (-eye.y / ray.y);
    vec2 tile = abs(fract(p.xz / 0.5 + 0.5) - 0.5) * 0.5;
    float fade = 1.0 - smoothstep(0.9, 2.4, length(p.xz));
    float line = (1.0 - smoothstep(0.004, 0.012, min(tile.x, tile.y))) * fade;
    // On a light screen the floor dies away before it reaches the sides.
    if (dark < 0.5) line *= 1.0 - smoothstep(0.5, 1.0, length(gl_FragCoord.xy / size * 2.0 - 1.0));
    float shade = (1.0 - smoothstep(0.1, 0.55, length(p.xz))) * 0.14 * (dark > 0.5 ? 0.35 : 1.0);
    vec3 ruling = dark > 0.5 ? vec3(0.27, 0.30, 0.39) : vec3(0.66, 0.64, 0.63);
    // The shadow is black at a low coverage, the lines the ruling colour.
    return over(ruling, line, vec4(0.0, 0.0, 0.0, shade));
}

/* A wall as a pane of frosted glass, ruled like the floor: whatever is behind shows through. */
vec4 pane(vec3 eye, vec3 ray, float reached, vec4 behind) {
    for (int i = 0; i < count; i++) {
        if (paint[i].w != 7.0) continue;
        vec3 t0 = (a[i].xyz - b[i].xyz - eye) / ray, t1 = (a[i].xyz + b[i].xyz - eye) / ray;
        vec3 lo = min(t0, t1), hi = max(t0, t1);
        float near = max(lo.x, max(lo.y, lo.z));
        if (near > min(hi.x, min(hi.y, hi.z)) || near > reached) continue;
        vec3 p = eye + ray * near;
        // On an edge two of the three distances to the faces are nothing.
        vec3 inside = step(vec3(-0.009), abs(p - a[i].xyz) - b[i].xyz);
        vec2 ruled = abs(fract(p.xy / 0.29 + 0.5) - 0.5) * 0.29;
        vec4 glass = over(vec3(1.0), dark > 0.5 ? 0.09 : 0.45, behind);
        if (min(ruled.x, ruled.y) < 0.004) glass = over(vec3(0.62, 0.66, 0.75), dark > 0.5 ? 0.25 : 0.45, glass);
        if (inside.x + inside.y + inside.z > 1.5) glass = over(vec3(0.42, 0.46, 0.56), 0.8, behind);
        behind = glass;
    }
    return behind;
}

void main() {
    vec2 uv = (gl_FragCoord.xy * 2.0 - size) / size.y;
    vec3 eye = target + vec3(sin(angle) * 5.0, height, cos(angle) * 5.0);
    vec3 ahead = normalize(target - eye);
    vec3 side = normalize(cross(ahead, vec3(0.0, 1.0, 0.0)));
    vec3 up = cross(side, ahead);
    vec3 ray = normalize(ahead * zoom + side * uv.x + up * uv.y);
    vec4 clear = room(eye, ray);
    vec3 color = clear.rgb;
    float cover = clear.w;

    float reached = 1e9;
    // Only rays that pass near the body are worth following.
    vec3 oc = eye - target;
    float half_b = dot(oc, ray);
    float inside = half_b * half_b - dot(oc, oc) + 2.0 * 2.0;
    if (inside > 0.0) {
        float t = -half_b - sqrt(inside);
        float end = -half_b + sqrt(inside);
        float last = 1e9;
        int nearest = 0;
        for (int i = 0; i < 90 && t < end; i++) {
            vec3 p = eye + ray * t;
            float d = scene(p, nearest);
            if (d < 0.001) {
                vec2 e = vec2(0.002, 0.0);
                vec3 n = normalize(vec3(
                    part(p + e.xyy, nearest) - part(p - e.xyy, nearest),
                    part(p + e.yxy, nearest) - part(p - e.yxy, nearest),
                    part(p + e.yyx, nearest) - part(p - e.yyx, nearest)));
                // Two flat tones, lit from over the shoulder of whoever looks.
                float lit = dot(n, normalize(up * 0.8 + side * 0.5 - ahead * 0.6));
                vec3 own = coat(p, nearest);
                // The darker side of the body would be lost against the night.
                if (dark > 0.5 && own != work) own = mix(own, vec3(0.80, 0.83, 0.92), 0.14);
                color = own * mix(0.76, 1.0, smoothstep(0.18, 0.24, lit));
                cover = 1.0;
                reached = t;
                break;
            }
            // Passed close by an edge and going away again: that is the outline.
            if (last < LINE && d > last + 0.0001) { color = INK; cover = 1.0; reached = t; break; }
            last = d;
            t += max(d * 0.9, 0.002);
        }
    }
    vec4 seen = pane(eye, ray, reached, vec4(color, cover));
    // Premultiplied, as the screen mixes it.
    result = vec4(seen.rgb * seen.w, seen.w);
}
"""

/** When the picture of a scene that moves its own camera began, so that whatever goes over it keeps time with it. */
@Volatile
internal var introStart = 0L
