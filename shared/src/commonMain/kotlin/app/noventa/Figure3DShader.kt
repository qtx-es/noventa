package app.noventa

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/*
 * The shader of the 3D figures in SkSL, the shading language of Skia, which draws
 * everything in the browser. It is the same ray marching as the one the Android app
 * runs in GLSL; what differs is only what SkSL does not allow: loops with a limit
 * that is not constant, and indexing an array with a number that is a parameter.
 */

/** Every uniform is a float4 or an array of them, so that their layout in memory is plain. */
internal val FIGURE_SKSL = """
uniform float4 u0;          // size.xy, angle, count
uniform float4 u1;          // marks, dark, height, zoom
uniform float4 u2;          // work.rgb, -
uniform float4 u3;          // ground.rgb, -
uniform float4 u4;          // target.xyz, -
uniform float4 a[$MAX_PARTS];
uniform float4 b[$MAX_PARTS];
uniform float4 paint[$MAX_PARTS];
uniform float4 markA[$MAX_MARKS];
uniform float4 markB[$MAX_MARKS];

const float3 INK = float3(0.07, 0.08, 0.11);
const float LINE = 0.011;

float part(float3 p, float4 ai, float4 bi, float4 ci) {
    float3 pa = p - ai.xyz, ba = bi.xyz - ai.xyz;
    if (ci.w == 4.0) {
        float thick = length(ba);
        float3 axis = ba / thick;
        float along = dot(pa - ba * 0.5, axis);
        float2 d = float2(length(pa - ba * 0.5 - axis * along) - ai.w, abs(along) - thick * 0.5);
        return min(max(d.x, d.y), 0.0) + length(max(d, 0.0));
    }
    float h = clamp(dot(pa, ba) / max(dot(ba, ba), 1e-6), 0.0, 1.0);
    return length(pa - ba * h) - mix(ai.w, bi.w, h);
}

float3 coat(float3 p, float4 ci) {
    for (int m = 0; m < $MAX_MARKS; m++) {
        if (float(m) >= u1.x) break;
        float group = floor(markB[m].w);
        if (group != ci.w) continue;
        float3 pa = p - markA[m].xyz, ba = markB[m].xyz - markA[m].xyz;
        float h = clamp(dot(pa, ba) / max(dot(ba, ba), 1e-6), 0.0, 1.0);
        if (length(pa - ba * h) < mix(markA[m].w, markB[m].w - group, h)) return u2.rgb;
    }
    return ci.rgb;
}

float scene(float3 p, out float4 na, out float4 nb, out float4 nc) {
    float best = 1e9;
    for (int i = 0; i < $MAX_PARTS; i++) {
        if (float(i) >= u0.w) break;
        if (paint[i].w == 7.0) continue;
        float d = part(p, a[i], b[i], paint[i]);
        if (d < best) { best = d; na = a[i]; nb = b[i]; nc = paint[i]; }
    }
    return best;
}

float4 over(float3 c, float k, float4 below) {
    float al = k + below.w * (1.0 - k);
    return float4((c * k + below.rgb * below.w * (1.0 - k)) / max(al, 1e-4), al);
}

float4 room(float3 eye, float3 ray, float2 frag) {
    float dark = u1.y;
    if (ray.y > -0.001) return float4(u3.rgb, 0.0);
    float3 p = eye + ray * (-eye.y / ray.y);
    float2 tile = abs(fract(p.xz / 0.5 + 0.5) - 0.5) * 0.5;
    float fade = 1.0 - smoothstep(0.9, 2.4, length(p.xz));
    float line = (1.0 - smoothstep(0.004, 0.012, min(tile.x, tile.y))) * fade;
    if (dark < 0.5) line *= 1.0 - smoothstep(0.5, 1.0, length(frag / u0.xy * 2.0 - 1.0));
    float shade = (1.0 - smoothstep(0.1, 0.55, length(p.xz))) * 0.14 * (dark > 0.5 ? 0.35 : 1.0);
    float3 ruling = dark > 0.5 ? float3(0.27, 0.30, 0.39) : float3(0.66, 0.64, 0.63);
    return over(ruling, line, float4(0.0, 0.0, 0.0, shade));
}

float4 pane(float3 eye, float3 ray, float reached, float4 behind) {
    float dark = u1.y;
    for (int i = 0; i < $MAX_PARTS; i++) {
        if (float(i) >= u0.w) break;
        if (paint[i].w != 7.0) continue;
        float3 t0 = (a[i].xyz - b[i].xyz - eye) / ray, t1 = (a[i].xyz + b[i].xyz - eye) / ray;
        float3 lo = min(t0, t1), hi = max(t0, t1);
        float nr = max(lo.x, max(lo.y, lo.z));
        if (nr > min(hi.x, min(hi.y, hi.z)) || nr > reached) continue;
        float3 p = eye + ray * nr;
        float3 inside = step(float3(-0.009), abs(p - a[i].xyz) - b[i].xyz);
        float2 ruled = abs(fract(p.xy / 0.29 + 0.5) - 0.5) * 0.29;
        float4 glass = over(float3(1.0), dark > 0.5 ? 0.09 : 0.45, behind);
        if (min(ruled.x, ruled.y) < 0.004) glass = over(float3(0.62, 0.66, 0.75), dark > 0.5 ? 0.25 : 0.45, glass);
        if (inside.x + inside.y + inside.z > 1.5) glass = over(float3(0.42, 0.46, 0.56), 0.8, behind);
        behind = glass;
    }
    return behind;
}

half4 main(float2 frag) {
    float2 size = u0.xy;
    float angle = u0.z;
    float dark = u1.y;
    float height = u1.z;
    float zoom = u1.w;
    float3 target = u4.xyz;
    float2 f = float2(frag.x, size.y - frag.y);   // Skia's origin is top-left, GL's bottom-left
    float2 uv = (f * 2.0 - size) / size.y;
    float3 eye = target + float3(sin(angle) * 5.0, height, cos(angle) * 5.0);
    float3 ahead = normalize(target - eye);
    float3 side = normalize(cross(ahead, float3(0.0, 1.0, 0.0)));
    float3 up = cross(side, ahead);
    float3 ray = normalize(ahead * zoom + side * uv.x + up * uv.y);
    float4 clear = room(eye, ray, f);
    float3 color = clear.rgb;
    float cover = clear.w;
    float reached = 1e9;
    float3 oc = eye - target;
    float half_b = dot(oc, ray);
    float inside = half_b * half_b - dot(oc, oc) + 2.0 * 2.0;
    if (inside > 0.0) {
        float t = -half_b - sqrt(inside);
        float end = -half_b + sqrt(inside);
        float last = 1e9;
        float4 na = float4(0.0), nb = float4(0.0), nc = float4(0.0);
        for (int i = 0; i < 90; i++) {
            if (t >= end) break;
            float3 p = eye + ray * t;
            float d = scene(p, na, nb, nc);
            if (d < 0.001) {
                float2 e = float2(0.002, 0.0);
                float3 n = normalize(float3(
                    part(p + e.xyy, na, nb, nc) - part(p - e.xyy, na, nb, nc),
                    part(p + e.yxy, na, nb, nc) - part(p - e.yxy, na, nb, nc),
                    part(p + e.yyx, na, nb, nc) - part(p - e.yyx, na, nb, nc)));
                float lit = dot(n, normalize(up * 0.8 + side * 0.5 - ahead * 0.6));
                float3 own = coat(p, nc);
                if (dark > 0.5 && own != u2.rgb) own = mix(own, float3(0.80, 0.83, 0.92), 0.14);
                color = own * mix(0.76, 1.0, smoothstep(0.18, 0.24, lit));
                cover = 1.0;
                reached = t;
                break;
            }
            if (last < LINE && d > last + 0.0001) { color = INK; cover = 1.0; reached = t; break; }
            last = d;
            t += max(d * 0.9, 0.002);
        }
    }
    float4 seen = pane(eye, ray, reached, float4(color, cover));
    return half4(half3(seen.rgb * seen.w), half(seen.w));
}
"""

/** The scene's uniforms in the order the shader declares them. */
internal fun figureUniforms(
    width: Float,
    height: Float,
    angle: Float,
    parts: Parts,
    work: Color,
    ground: Color,
    target: V,
    cameraHeight: Float,
    zoom: Float,
): FloatArray {
    val out = FloatArray(5 * 4 + MAX_PARTS * 12 + MAX_MARKS * 8)
    var at = 0
    fun put(vararg values: Float) { for (v in values) out[at++] = v }
    put(width, height, angle, parts.count.toFloat())
    put(parts.marks.toFloat(), if (ground.luminance() < 0.5f) 1f else 0f, cameraHeight, zoom)
    put(work.red, work.green, work.blue, 0f)
    put(ground.red, ground.green, ground.blue, 0f)
    put(target.x, target.y, target.z, 0f)
    parts.a.copyInto(out, at, 0, MAX_PARTS * 4); at += MAX_PARTS * 4
    parts.b.copyInto(out, at, 0, MAX_PARTS * 4); at += MAX_PARTS * 4
    parts.paint.copyInto(out, at, 0, MAX_PARTS * 4); at += MAX_PARTS * 4
    parts.markA.copyInto(out, at, 0, MAX_MARKS * 4); at += MAX_MARKS * 4
    parts.markB.copyInto(out, at, 0, MAX_MARKS * 4)
    return out
}
