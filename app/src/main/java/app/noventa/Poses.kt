package app.noventa

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Building blocks for movements that go through several positions: whole bodies
 * to move between, the usual places for hands and feet, and the things around.
 */

internal val PI_F = PI.toFloat()
internal fun rad(degrees: Float) = degrees * PI_F / 180f

private fun between(a: Arm, b: Arm, t: Float) =
    Arm(mix(a.hand, b.hand, t), mix(a.pole, b.pole, t), if (t < 0.5f) a.grip else b.grip, mix(a.line, b.line, t))

/**
 * A leg [t] of the way from [a] to [b]. When the leg is straight at both ends it stays straight on the way, instead of
 * folding at the knee because the hip has moved while the foot went in a straight line.
 */
private fun between(a: Leg, b: Leg, t: Float, joint: V, straight: Boolean): Leg {
    var ankle = mix(a.ankle, b.ankle, t)
    val from = (a.ankle - joint).length()
    val to = (b.ankle - joint).length()
    if (straight && minOf(from, to) >= 0.76f) {
        val way = ankle - joint
        if (way.length() > 1e-4f) ankle = joint + way.unit() * minOf(mix(from, to, t), 0.82f)
    }
    return Leg(ankle, mix(a.pole, b.pole, t), mix(a.toe, b.toe, t))
}

/** The body [t] of the way from [a] to [b], with the trunk and neck as long as ever. */
internal fun between(a: Body, b: Body, t: Float, straight: Boolean = false): Body {
    if (t <= 0f) return a
    if (t >= 1f) return b
    val hip = mix(a.hip, b.hip, t)
    val up = mix((a.neck - a.hip).unit(), (b.neck - b.hip).unit(), t).unit()
    val neck = hip + up * TORSO
    val crown = mix(a.head - a.neck, b.head - b.neck, t)
    val hips = if (a.hips == null && b.hips == null) null else mix(a.hips ?: V(1f, 0f, 0f), b.hips ?: V(1f, 0f, 0f), t).unit()
    return Body(
        neck, hip, mix(a.front, b.front, t), neck + crown.unit() * mix((a.head - a.neck).length(), (b.head - b.neck).length(), t),
        arms = { side, shoulder -> between(a.arms(side, shoulder), b.arms(side, shoulder), t) },
        legs = { side, joint -> between(a.legs(side, joint), b.legs(side, joint), t, joint, straight) },
        hips = hips,
        resting = a.resting,
    )
}

/** The same position done with the other side: left and right change places. */
internal fun mirrored(body: Body): Body {
    fun flip(v: V) = V(-v.x, v.y, v.z)
    return Body(
        flip(body.neck), flip(body.hip), flip(body.front), flip(body.head),
        arms = { side, shoulder -> body.arms(-side, flip(shoulder)).let { Arm(flip(it.hand), flip(it.pole), it.grip, flip(it.line)) } },
        legs = { side, joint -> body.legs(-side, flip(joint)).let { Leg(flip(it.ankle), flip(it.pole), flip(it.toe)) } },
        hips = body.hips?.let { V(it.x, -it.y, -it.z) },
        resting = body.resting?.let { -it },
    )
}

/**
 * A movement through [keys]: at each time, from 0 to 1 of the period, the body to
 * be in. It eases from one to the next and from the last back to the first; a
 * position given twice running is held.
 */
internal fun keyed(
    muscles: Set<Muscle>,
    period: Float,
    keys: List<Pair<Float, Body>>,
    target: V = V(0f, 0.9f, 0f),
    height: Float = 0.6f,
    zoom: Float = 4f,
    start: Float = 0.6f,
    swing: Float? = null,
    flow: Boolean = false,
    straight: Boolean = false,
    props: Parts.(x: Float, body: Body) -> Unit = { _, _ -> },
) = Scene(muscles, period, target, height, zoom, start, swing) { x, parts ->
    var i = keys.indexOfLast { it.first <= x }
    if (i < 0) i = keys.lastIndex
    val from = keys[i]
    val to = keys[(i + 1) % keys.size]
    val span = (to.first - from.first).mod(1f).let { if (it == 0f) 1f else it }
    val t = ((x - from.first).mod(1f) / span).coerceIn(0f, 1f)
    val body = if (!flow) between(from.second, to.second, ease(t), straight) else {
        // Flowing: the body only slows down at a rest, a key given twice running (the very same body), and keeps its pace through the others.
        val rest = from.second === keys[(i - 1 + keys.size) % keys.size].second
        val stops = to.second === keys[(i + 2) % keys.size].second
        between(from.second, to.second, when {
            rest && stops -> ease(t)
            rest -> t * t
            stops -> 1f - (1f - t) * (1f - t)
            else -> t
        }, straight)
    }
    parts(body).apply { props(x, body) }
}

/** Keys spread evenly over the period. */
internal fun evenly(vararg bodies: Body) = bodies.mapIndexed { i, body -> i / bodies.size.toFloat() to body }

// --- Trunks ---

/**
 * On the feet, or sat: the hips at [hip], the trunk leaning [lean] degrees forward
 * and [tilt] to the figure's left, and turned [twist] towards its left.
 */
internal fun upright(
    hip: V,
    lean: Float = 0f,
    twist: Float = 0f,
    tilt: Float = 0f,
    head: V? = null,
    arms: (side: Float, shoulder: V) -> Arm,
    legs: (side: Float, joint: V) -> Leg,
): Body {
    val a = rad(lean)
    val s = rad(tilt)
    val up = V(sin(s), cos(a) * cos(s), sin(a) * cos(s))
    val front = V(sin(rad(twist)), -sin(a) * cos(rad(twist)), cos(a) * cos(rad(twist)))
    val neck = hip + up * TORSO
    return Body(neck, hip, front, head ?: (neck + mix(up, V(0f, 1f, 0f), 0.4f).unit() * 0.21f), arms, legs)
}

// --- Arms ---

private val AHEAD = V(0f, 0f, 1f)

/** Down by the sides, with a weight or without. */
internal fun hanging(grip: Grip = Grip.DUMBBELL): (Float, V) -> Arm = { side, shoulder ->
    val arm = posed(shoulder, V(side * HANG, -1f, 0f), V(side * FLARE, -1f, 0.04f), AHEAD)
    Arm(arm.hand, arm.pole, grip, if (grip == Grip.DUMBBELL) arm.line else V(0f, -1f, 0f))
}

/** Arms posed by the direction of their bones, given for the left and mirrored for the right. */
internal fun arms(upper: V, fore: V, line: V = V(0f, 0f, 1f), behind: V = V(0f, 0f, -1f), grip: Grip = Grip.DUMBBELL): (Float, V) -> Arm =
    { side, shoulder ->
        fun own(v: V) = V(v.x * side, v.y, v.z)
        val arm = posed(shoulder, own(upper), own(fore), own(line), own(behind))
        Arm(arm.hand, arm.pole, grip, arm.line)
    }

/** One arm posed one way and the other another. */
internal fun each(left: (Float, V) -> Arm, right: (Float, V) -> Arm): (Float, V) -> Arm =
    { side, shoulder -> if (side > 0) left(side, shoulder) else right(side, shoulder) }

/** Both hands out in front of the chest. */
internal val clasped: (Float, V) -> Arm = { side, shoulder ->
    Arm(shoulder + V(-side * 0.15f, -0.13f, 0.36f), V(side, -0.5f, -0.2f), Grip.FIST, V(-side * 0.5f, 0.3f, 1f))
}

/** Hands on the hips. */
internal fun onHips(hip: V): (Float, V) -> Arm = { side, _ ->
    Arm(hip + V(side * 0.17f, 0.1f, 0f), V(side, 0f, -0.3f), Grip.FIST, V(-side * 0.3f, -1f, 0.3f))
}

// --- Legs ---

/** A foot flat on the floor, the knee going where the toes do, turned [out] to its side. */
internal fun foot(x: Float, z: Float, out: Float = 0.1f, y: Float = 0.08f): Leg {
    val side = if (x < 0) -1f else 1f
    val way = V(side * out, 0f, 1f).unit()
    return Leg(V(x, y, z), way + V(0f, 0.15f, 0f), way * 0.13f + V(0f, -0.035f, 0f))
}

/** Up on the ball of the foot, [lift] high at the heel; the toes stay where they were. */
internal fun tiptoe(x: Float, z: Float, lift: Float, out: Float = 0.1f): Leg {
    val side = if (x < 0) -1f else 1f
    val way = V(side * out, 0f, 1f).unit()
    val ball = V(x, 0.045f, z) + way * 0.13f
    val drop = (0.035f + lift).coerceAtMost(0.125f)
    val back = kotlin.math.sqrt(0.0182f - drop * drop)
    val ankle = ball - way * back + V(0f, drop, 0f)
    return Leg(ankle, way + V(0f, 0.15f, 0f), ball - ankle)
}

internal fun feet(apart: Float = 0.14f, z: Float = 0f, out: Float = 0.15f): (Float, V) -> Leg = { side, _ -> foot(side * apart, z, out) }

internal fun legs(left: Leg, right: Leg): (Float, V) -> Leg = { side, _ -> if (side > 0) left else right }

// --- Around ---

/** A chair with the middle of its seat at [x], [z] and its back towards [back] along z. */
internal fun Parts.chair(x: Float = 0f, z: Float = 0f, back: Float = -1f, seat: Float = 0.47f, backrest: Boolean = true) {
    val w = 0.21f
    val near = z - back * 0.18f
    val far = z + back * 0.18f
    // A flat seat, not two rails: a slab 4 cm thick whose top is at [seat].
    add(V(x, seat - 0.02f, z), V(w, 0.02f, 0.19f), 0f, 0f, IRON, SLAB)
    listOf(x - w + 0.02f, x + w - 0.02f).forEach {
        add(V(it, seat - 0.04f, near), V(it, 0f, near), 0.022f, 0.022f, IRON)
        add(V(it, if (backrest) seat + 0.42f else seat - 0.04f, far), V(it, 0f, far), 0.022f, 0.022f, IRON)
    }
    if (backrest) add(V(x, seat + 0.3f, far), V(w, 0.1f, 0.012f), 0f, 0f, IRON, SLAB)
}

/** A wall behind the figure, its face at [z]. */
internal fun Parts.wall(z: Float) {
    val halfDeep = 0.04f
    add(V(0f, WALL_HIGH / 2f, z - halfDeep), V(WALL_WIDE / 2f, WALL_HIGH / 2f, halfDeep), 0f, 0f, Color.White, SLAB)
}

private const val WALL_WIDE = 1.1f
private const val WALL_HIGH = 1.45f

internal fun Parts.bar(y: Float) {
    add(V(-0.85f, y, 0f), V(0.85f, y, 0f), 0.022f, 0.022f, STEEL)
    listOf(-0.85f, 0.85f).forEach { add(V(it, y, 0f), V(it, 0f, 0f), 0.03f, 0.03f, STEEL) }
}
