package app.noventa

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * Ab Ripper X in three dimensions. The body lies along z with the head towards
 * -z, or sits there with the trunk raised: at 0 degrees it is flat on its back,
 * at 90 upright, and past that leaning towards the feet.
 */

private val CORE = setOf(Muscle.ABS)

/** How high the middle of the hips and of the trunk are when resting on the floor. */
private const val LOW = 0.125f


/** A direction in the plane seen from the side, [degrees] up from pointing at the feet. */
private fun towardsFeet(degrees: Float) = V(0f, sin(rad(degrees)), cos(rad(degrees)))

private fun scene(period: Float, zoom: Float = 5f, start: Float = 1.25f, body: (x: Float) -> Body) =
    Scene(CORE, period, V(0f, 0.33f, 0f), 2.5f, zoom, start) { x, parts -> parts(body(x)) }

/** On the back or sitting, the trunk raised [angle] from the floor and turned [twist] to a side. */
private fun supine(
    angle: Float,
    hip: V = V(0f, LOW, 0f),
    twist: Float = 0f,
    arms: (side: Float, shoulder: V) -> Arm,
    legs: (side: Float, joint: V) -> Leg,
): Body {
    val a = rad(angle)
    val up = V(0f, sin(a), -cos(a))
    val face = V(0f, cos(a), sin(a))
    val front = face * cos(twist) + V(sin(twist), 0f, 0f)
    val neck = hip + up * TORSO
    // With the hips higher than the neck, the head stays where it was lying flat.
    val head = if (angle < 0f) neck + V(0f, 0.045f, -0.19f) else neck + up * 0.19f + face * 0.045f
    return Body(neck, hip, front, head, arms, legs)
}

/** The hips that put the neck on the floor while they are [height] off it. */
private fun raisedHips(height: Float): Pair<Float, V> {
    val angle = -kotlin.math.asin(((height - LOW) / TORSO).coerceIn(-1f, 1f))
    val neck = V(0f, LOW, -TORSO)
    val up = V(0f, sin(angle), -cos(angle))
    return angle * 180f / PI.toFloat() to neck - up * TORSO
}

private fun hand(at: V, pole: V, along: V = V(0f, 0f, 1f)) = Arm(at, pole, Grip.FLOOR, along)

/** A straight leg from [joint], [elevation] degrees off the floor and [spread] to the side. */
private fun straight(side: Float, joint: V, elevation: Float, spread: Float = 0f): Leg {
    val e = rad(elevation)
    val s = rad(spread)
    val way = V(side * sin(s) * cos(e), sin(e), cos(s) * cos(e))
    val knee = V(0f, cos(e), -sin(e))
    return Leg(joint + way * (THIGH + SHIN), knee, way * 0.09f + knee * 0.02f)
}

/** A bent leg with the ankle at [ankle] and the knee towards [pole]. */
private fun bent(ankle: V, pole: V = V(0f, 1f, 0f)) = Leg(ankle, pole, V(0f, -0.02f, 0.09f))

/** Sitting back on the hands. */
private fun propped(side: Float) = hand(V(side * 0.27f, 0.04f, -0.52f), V(side * 0.3f, 0.2f, -1f), V(side * 0.3f, 0f, 1f))

/** Lying with the arms along the body. */
private fun atSides(side: Float) = hand(V(side * 0.3f, 0.04f, 0.03f), V(side, 0.1f, 0f))

private val inAndOuts = scene(2f) { x ->
    val tuck = there(x)
    supine(
        mix(42f, 54f, tuck),
        arms = { side, _ -> propped(side) },
        legs = { side, joint ->
            val long = straight(side, joint, 14f).ankle
            bent(mix(V(side * 0.09f, long.y, long.z), V(side * 0.09f, 0.27f, 0.36f), tuck))
        },
    )
}

/** The feet go round one after the other; [way] is -1 pedalling forwards. */
private fun bicycles(way: Float) = scene(1.6f) { x ->
    supine(
        45f,
        arms = { side, _ -> propped(side) },
        legs = { side, _ ->
            val turn = way * x * 2 * PI.toFloat() + if (side < 0) 0f else PI.toFloat()
            bent(V(side * 0.11f, 0.4f + 0.18f * sin(turn), 0.55f + 0.23f * cos(turn)))
        },
    )
}

// Arms open wide as the legs go out, then they hug both knees.
private val crunchyFrog = scene(2.4f) { x ->
    val hug = there(x)
    supine(
        mix(38f, 58f, hug),
        arms = { side, shoulder ->
            val open = shoulder + V(side * 0.58f, 0.02f, -0.12f)
            // The hands come round the outside of the knees, not through them.
            val round = V(side * 0.3f * sin(hug * PI.toFloat()), 0f, 0f)
            hand(mix(open, V(side * 0.15f, 0.36f, 0.42f), hug) + round, V(side, 0f, -0.3f), V(-side * hug, 0f, 1f))
        },
        legs = { side, joint ->
            val long = straight(side, joint, 16f).ankle
            bent(mix(V(side * 0.08f, long.y, long.z), V(side * 0.07f, 0.24f, 0.34f), hug))
        },
    )
}

// One sweep each time: both hands up and over and, without stopping, the opposite
// one on to a foot. Back down, and the same to the other foot.
private val wideSitUps = scene(5.6f, zoom = 4.6f, start = 0.5f) { x ->
    // The first half goes to the left foot, which is at +x, the second to the right one.
    val way = if (x < 0.5f) 1f else -1f
    val half = (x * 2f) % 1f
    val done = ease((half - 0.04f) / 0.46f) - ease((half - 0.6f) / 0.38f)
    // The arms are still on their way up when one of them starts for the foot.
    val swing = sin((done / 0.65f).coerceAtMost(1f) * PI.toFloat() / 2f)
    val reach = ease((done - 0.4f) / 0.6f)
    val angle = rad(122f * done)
    // The trunk turns towards the foot it goes to; the hips and the legs stay.
    val turn = 0.7f * way * reach
    fun turned(v: V) = V(v.x * cos(turn) + v.z * sin(turn), v.y, v.z * cos(turn) - v.x * sin(turn))
    val hip = V(0f, LOW, 0f)
    val along = turned(V(0f, sin(angle), -cos(angle)))
    val face = turned(V(0f, cos(angle), sin(angle)))
    val neck = hip + along * TORSO
    Body(
        neck, hip, face, neck + along * 0.19f + face * 0.045f,
        arms = { side, shoulder ->
            // Straight, in an arc from the floor over the head to pointing at the ceiling.
            val arc = rad(94f * swing)
            val both = shoulder + V(side * 0.07f, 0.61f * sin(arc), -0.61f * cos(arc))
            // The hand opposite the foot goes to it; the other one stays back.
            val to = if (side == -way) V(way * 0.52f, 0.17f, 0.63f) else shoulder + V(side * 0.4f, 0.05f, -0.42f)
            hand(mix(both, to, reach), V(side, 0.2f, -0.2f))
        },
        legs = { side, _ -> Leg(V(side * 0.56f, 0.1f, 0.67f), V(0f, 1f, 0f), V(side * 0.05f, 0.075f, 0.05f)) },
        hips = V(1f, 0f, 0f),
    )
}

private val scissors = scene(1.8f) { x ->
    val swing = ease(there(x))
    supine(
        6f,
        arms = { side, _ -> atSides(side) },
        legs = { side, joint -> straight(side, joint, mix(12f, 72f, if (side < 0) swing else 1f - swing)) },
    )
}

// Soles together and knees apart, rocking the hips up and the heels to the ceiling,
// with a last little push of the glutes at the top.
private val hipRock = scene(2.8f) { x ->
    // From the top of the push, down in one go at an even pace.
    val t = ((x - 0.53f) / 0.45f).coerceIn(0f, 1f)
    val down = 1f - (t + ease(t)) / 2f
    val rise = if (x < 0.53f) ease((x - 0.06f) / 0.32f) else down
    val push = if (x < 0.53f) ease((x - 0.43f) / 0.1f) else down
    val (angle, hip) = raisedHips(mix(LOW, 0.37f, rise) + 0.1f * push)
    supine(
        angle, hip,
        arms = { side, _ -> atSides(side) },
        legs = { side, _ ->
            bent(mix(V(side * 0.05f, 0.12f, 0.45f), V(side * 0.05f, 0.92f, 0.06f), rise) + V(0f, 0.1f * push, 0f), V(side, 0.35f, 0f))
        },
    )
}

private val pulseUps = scene(1.4f) { x ->
    val (angle, hip) = raisedHips(mix(LOW, 0.3f, there(x)))
    supine(
        angle, hip,
        arms = { side, _ -> atSides(side) },
        legs = { side, joint -> straight(side, joint, 89f) },
    )
}

// Folding in the middle with legs and trunk together, then curling all the way up with the legs down.
private val vUpRollUp = scene(5f, zoom = 4.7f) { x ->
    val v = ease((x - 0.04f) / 0.18f) - ease((x - 0.28f) / 0.18f)
    val roll = ease((x - 0.52f) / 0.24f) - ease((x - 0.78f) / 0.2f)
    supine(
        mix(0f, 52f, v) + 108f * roll,
        arms = { side, shoulder ->
            // Straight all the way, in an arc from behind the head: to the shins in the V, down to the toes rolled up.
            val swing = rad(172f * v + 212f * roll)
            val way = V(side * 0.03f, 0.62f * sin(swing), -0.62f * cos(swing))
            hand(shoulder + way, V(side, -0.2f, 0f), V(0f, sin(swing), -cos(swing)))
        },
        legs = { side, joint -> straight(side, joint, 50f * v) },
    )
}

// Lying on one side: the trunk and both legs come up together, the elbow towards them.
private val obliqueVUps = scene(2.4f, start = 1.9f) { x ->
    val rise = there(x)
    val angle = rad(mix(0f, 36f, rise))
    val elevation = rad(mix(0f, 36f, rise))
    val hip = V(0f, 0.2f, 0f)
    val up = V(0f, sin(angle), -cos(angle))
    val front = V(1f, 0f, 0f)
    val neck = hip + V(0f, 0.1f * (1f - rise), 0f) + up * TORSO
    Body(
        neck, hip, front, neck + up * 0.2f,
        arms = { side, shoulder ->
            // The arm underneath rests on the floor; the top hand is behind the head.
            if (side > 0) hand(V(0.5f, 0.04f, -0.34f), V(0.2f, -0.2f, -1f), V(1f, 0f, 0f))
            else hand(neck + up * 0.2f + V(-0.15f, 0.08f, 0f), mix(V(0f, 0.3f, -1f), V(0.3f, 1f, 0f), rise), -up)
        },
        legs = { side, joint ->
            val way = V(0f, sin(elevation), cos(elevation))
            val long = joint + way * (THIGH + SHIN - 0.01f)
            // The underneath one stays clear of the floor.
            Leg(V(long.x, maxOf(long.y, 0.09f), long.z), front, way * 0.09f)
        },
    )
}

// One leg up and the other foot on the floor; hand over hand towards the foot, and back down.
private val legClimbs = scene(3.2f) { x ->
    val rise = there(x)
    val hipAt = V(0f, LOW, 0f)
    val way = towardsFeet(78f)
    supine(
        mix(8f, 48f, rise),
        arms = { side, _ ->
            val step = 0.08f * sin(x * 10 * PI.toFloat()) * side
            val along = mix(0.34f, 0.68f, rise) + step
            hand(hipAt + way * along + V(-0.1f + side * 0.1f, 0f, -0.08f), V(side, 0f, -0.2f), way)
        },
        legs = { side, joint -> if (side < 0) straight(side, joint, 78f) else bent(V(0.13f, 0.09f, 0.48f)) },
    )
}

// Sitting back with the feet off the floor, both hands going from one hip to the other.
private val masonTwist = scene(2.4f, start = 0.55f) { x ->
    val across = sin(x * 2 * PI.toFloat())
    val far = abs(across)
    val twist = 1.15f * across
    val a = rad(52f)
    val up = V(0f, sin(a), -cos(a))
    val front = V(0f, cos(a), sin(a)) * cos(twist) + V(sin(twist), 0f, 0f)
    // The hands stay out in front of the chest as it turns, coming down at the sides.
    val chest = V(0f, LOW, 0f) + up * 0.24f
    val together = chest + front * 0.46f + V(across * 0.05f, mix(0.12f, -0.18f, far), 0f)
    val right = up.cross(front)
    supine(
        52f,
        twist = twist,
        arms = { side, _ ->
            hand(together + right * (side * 0.035f), right * side + front * 0.15f, front + V(0f, -0.5f, 0f))
        },
        legs = { side, _ -> bent(V(side * 0.07f, 0.34f, 0.72f)) },
    )
}

internal val abRipper: Map<String, Scene> = mapOf(
    "In & Outs" to inAndOuts,
    "Bicycles" to bicycles(-1f),
    "Reverse Bicycles" to bicycles(1f),
    "Crunchy Frog" to crunchyFrog,
    "Wide Leg Sit-Ups" to wideSitUps,
    "Fifer Scissors" to scissors,
    "Hip Rock 'n Raise" to hipRock,
    "Pulse Ups" to pulseUps,
    "V-Up / Roll-Up" to vUpRollUp,
    "Oblique V-Ups" to obliqueVUps,
    "Leg Climbs" to legClimbs,
    "Mason Twist" to masonTwist,
)

// --- X2 Ab Ripper ---

/** On the back, the trunk a little off the floor and turned, the legs up and crossing like scissors. */
private val scissorTwist = scene(2.4f, zoom = 4.8f) { x ->
    val s = sin(x * 2 * PI.toFloat())
    supine(
        24f,
        twist = 0.5f * s,
        arms = { side, _ -> hand(V(side * 0.5f, 0.04f, -0.08f), V(side, 0.1f, 0f), V(side * 0.3f, 0f, 1f)) },
        legs = { side, joint -> straight(side, joint, 74f + 12f * s * side, -6f) },
    )
}

/** Sat with the knees held, then the legs out and the arms pulled back like oars. */
private val rowYourBoat = scene(3.4f, zoom = 4.8f, start = 0.9f) { x ->
    val out = there(x)
    supine(
        mix(80f, 52f, out),
        arms = { side, _ ->
            Arm(mix(V(side * 0.14f, 0.33f, 0.42f), V(side * 0.24f, 0.3f, -0.04f), out), V(side, 0.2f, -0.6f * out), Grip.FIST, V(0f, 0f, 1f))
        },
        legs = { side, joint ->
            val long = straight(side, joint, 18f).ankle
            bent(mix(V(side * 0.1f, 0.2f, 0.42f), V(side * 0.09f, long.y, long.z), out))
        },
    )
}

/** Face down, arms and legs lifted, apart like an X, together, then bent to one side like a banana and to the other. */
private val supermanBananaX = run {
    fun held(lift: Float, wide: Float, bend: Float = 0f): Body {
        val hip = V(0f, 0.13f, 0f)
        val up = V(0f, 0.2f * lift, 1f).unit()
        val neck = hip + up * TORSO + V(0.1f * bend, 0.01f, 0f)
        return Body(
            neck, hip, V(0f, -up.z, up.y), neck + V(0f, 0.05f + 0.07f * lift, 0.19f),
            arms = { side, shoulder ->
                Arm(shoulder + V(side * (0.08f + 0.4f * wide) + 0.34f * bend, mix(-0.08f, 0.2f, lift), 0.64f - 0.12f * wide - 0.08f * abs(bend)), V(side, 0.2f, 0f), Grip.FIST, V(0f, 0f, 1f))
            },
            legs = { side, _ ->
                Leg(V(side * (0.14f + 0.3f * wide) + 0.36f * bend, mix(0.08f, 0.36f, lift), -0.83f + 0.06f * wide + 0.1f * abs(bend)), V(0f, -1f, 0f), V(0f, -0.01f, -0.11f))
            },
        )
    }
    keyed(
        setOf(Muscle.ABS, Muscle.BACK), 8f,
        listOf(
            0f to held(0f, 0f), 0.06f to held(0f, 0f), 0.18f to held(1f, 0f), 0.3f to held(1f, 1f), 0.42f to held(1f, 0f),
            0.54f to held(1f, 0f, 1f), 0.7f to held(1f, 0f, -1f), 0.82f to held(1f, 0f), 0.94f to held(0f, 0f),
        ),
        target = V(0f, 0.25f, 0.05f), height = 1.3f, zoom = 4.2f, start = 1.2f,
    )
}

/** On one side, the legs stacked and the hand behind the head, the elbow and the knees coming together. */
private fun sideCrunch(rise: Float): Body {
    val angle = rad(mix(0f, 40f, rise))
    val elevation = rad(mix(0f, 26f, rise))
    val hip = V(0f, 0.2f, 0f)
    val up = V(0f, sin(angle), -cos(angle))
    val front = V(1f, 0f, 0f)
    val neck = hip + V(0f, 0.1f * (1f - rise), 0f) + up * TORSO
    return Body(
        neck, hip, front, neck + up * 0.2f,
        arms = { side, _ ->
            if (side > 0) hand(V(0.5f, 0.04f, -0.34f), V(0.2f, -0.2f, -1f), V(1f, 0f, 0f))
            else hand(neck + up * 0.2f + V(-0.15f, 0.08f, 0f), mix(V(0f, 0.3f, -1f), V(0.3f, 1f, 0f), rise), -up)
        },
        legs = { _, joint ->
            val way = V(0f, sin(elevation), cos(elevation))
            val long = joint + way * (THIGH + SHIN - 0.01f)
            Leg(V(long.x, maxOf(long.y, 0.09f), long.z), front, way * 0.09f)
        },
    )
}

/** Rolled onto one side and crunched, then rolled back and over to the other side. */
private val obliqueRollCrunch = scene(5f, start = 1.9f) { x ->
    val body = sideCrunch(there((x * 2f) % 1f))
    if (x < 0.5f) body else mirrored(body)
}

private class Tuck(val angle: Float, val ankle: V, val hand: V)

/** Rolling back with the knees held, and up again into a V with the legs out and the arms along them. */
private val rollVHold = run {
    val tucked = Tuck(78f, V(0.1f, 0.2f, 0.42f), V(0.15f, 0.34f, 0.42f))
    val back = Tuck(10f, V(0.1f, 0.5f, 0.22f), V(0.15f, 0.42f, 0.3f))
    val vee = Tuck(54f, V(0.1f, 0.74f, 0.55f), V(0.12f, 0.52f, 0.35f))
    fun pose(x: Float): Triple<Tuck, Tuck, Float> = when {
        x < 0.1f -> Triple(tucked, tucked, 0f)
        x < 0.3f -> Triple(tucked, back, ease((x - 0.1f) / 0.2f))
        x < 0.38f -> Triple(back, back, 0f)
        x < 0.58f -> Triple(back, vee, ease((x - 0.38f) / 0.2f))
        x < 0.82f -> Triple(vee, vee, 0f)
        x < 0.95f -> Triple(vee, tucked, ease((x - 0.82f) / 0.13f))
        else -> Triple(tucked, tucked, 0f)
    }
    scene(6f, zoom = 4.8f, start = 0.9f) { x ->
        val (a, b, t) = pose(x)
        supine(
            mix(a.angle, b.angle, t),
            arms = { side, _ ->
                val h = mix(a.hand, b.hand, t)
                Arm(V(side * h.x, h.y, h.z), V(side, 0.2f, 0f), Grip.FIST, V(0f, 0f, 1f))
            },
            legs = { side, joint ->
                val k = mix(a.ankle, b.ankle, t)
                val at = V(side * k.x, k.y, k.z)
                // Flat on the floor while sat with the knees up; square to the leg, the toes towards the head, once off it.
                val along = (at - joint).unit()
                val flat = (1f - (k.y - 0.2f) / 0.25f).coerceIn(0f, 1f)
                Leg(at, V(0f, 1f, 0f), mix(V(0f, along.z, -along.y) * 0.09f, V(0f, -0.02f, 0.09f), flat))
            },
        )
    }
}

/** On the back with the arms out, the legs straight up and lowered together to one side, then the other. */
private val abrinome = scene(5f, zoom = 4.8f, start = 0.8f) { x ->
    val s = sin(x * 2 * PI.toFloat())
    val lean = rad(66f * abs(s))
    val dir = if (s < 0f) -1f else 1f
    supine(
        0f,
        twist = 0f,
        arms = { side, _ -> hand(V(side * 0.62f, 0.04f, -0.12f), V(side, 0.1f, 0f), V(side * 0.3f, 0f, 1f)) },
        legs = { side, joint ->
            val way = V(dir * sin(lean), cos(lean), 0f)
            Leg(joint + way * (THIGH + SHIN - 0.01f), V(0f, 0f, 1f), V(0f, 0f, -0.09f) + way * 0.02f)
        },
    )
}

/** On the back, the knees bent, the legs out low and up, the hips lifted at the top and down again. */
private val gateBridgeLift = scene(5f, zoom = 4.8f, start = 0.9f) { x ->
    val flat = (1f - ease((x - 0.1f) / 0.18f)) + ease((x - 0.8f) / 0.14f)
    val lift = ease((x - 0.3f) / 0.2f) - ease((x - 0.62f) / 0.18f)
    val hips = ease((x - 0.5f) / 0.1f) - ease((x - 0.62f) / 0.12f)
    val (angle, hip) = raisedHips(mix(LOW, 0.3f, hips))
    supine(
        angle, hip,
        arms = { side, _ -> atSides(side) },
        legs = { side, joint ->
            val long = straight(side, joint, mix(12f, 89f, lift)).ankle
            val bendBy = flat.coerceIn(0f, 1f)
            val at = mix(long, V(side * 0.12f, 0.09f, 0.45f), bendBy)
            // The foot is square to the leg, the toes towards the head, until the foot is flat on the floor.
            val along = (at - joint).unit()
            val square = V(0f, along.z, -along.y) * 0.09f
            Leg(at, V(0f, 1f, 0f), mix(square, V(0f, -0.02f, 0.09f), bendBy))
        },
    )
}

/** Sat back with the arms crossed over the chest, turning the shoulders from side to side. */
private val phelonTwist = scene(3f, zoom = 4.8f, start = 0.7f) { x ->
    val twist = 0.95f * sin(x * 2 * PI.toFloat())
    val a = rad(50f)
    val up = V(0f, sin(a), -cos(a))
    val front = V(0f, cos(a), sin(a)) * cos(twist) + V(sin(twist), 0f, 0f)
    val right = up.cross(front)
    supine(
        50f,
        twist = twist,
        arms = { side, shoulder ->
            Arm(shoulder + front * 0.14f - right * (side * 0.13f) - up * 0.1f, V(side * 0.3f, 0.2f, 0.4f) + front * 0.3f, Grip.FIST, right * (-side))
        },
        legs = { side, joint -> straight(side, joint, 8f) },
    )
}

/** Leaning back with the legs scissoring, the hands clapping against the shin of the one that is up. */
private val scissorClapper = scene(2f, zoom = 4.8f, start = 0.9f) { x ->
    val s = sin(x * 2 * PI.toFloat())
    val hip = V(0f, LOW, 0f)
    fun mid(elevation: Float) = hip + towardsFeet(elevation) * 0.55f
    val clap = 0.04f + 0.04f * abs(cos(x * 4 * PI.toFloat()))
    supine(
        50f,
        arms = { side, _ ->
            val at = mix(mid(40f - 22f * s), mid(40f + 22f * s), (s + 1f) / 2f)
            Arm(V(side * clap, at.y + 0.03f, at.z), V(side, 0.2f, 0.2f), Grip.FIST, V(0f, 0f, 1f))
        },
        legs = { side, joint -> straight(side, joint, 40f + 22f * s * side) },
    )
}

/** On the back with the knees over the hips, swinging both legs from one side to the other like a tornado. */
private val tornado = scene(4f, zoom = 4.8f, start = 0.8f) { x ->
    val swing = 0.85f * sin(x * 2 * PI.toFloat())
    supine(
        6f,
        arms = { side, _ -> atSides(side) },
        legs = { side, _ ->
            val rel = V(side * 0.1f, 0.42f, 0.38f)
            fun turn(v: V) = V(v.x * cos(swing) - v.y * sin(swing), v.x * sin(swing) + v.y * cos(swing), v.z)
            val at = turn(rel)
            bent(V(at.x, LOW + at.y, at.z), V(-sin(swing), cos(swing), 0f))
        },
    )
}

/** Balanced on the tailbone with the hands behind the head, a knee driven to the opposite elbow, switching. */
private val balanceBikeCrunch = scene(2.6f, zoom = 4.8f, start = 0.9f) { x ->
    val turn = x * 2 * PI.toFloat()
    val twist = 0.55f * sin(turn)
    val a = rad(52f)
    val up = V(0f, sin(a), -cos(a))
    val face = V(0f, cos(a), sin(a))
    val front = face * cos(twist) + V(sin(twist), 0f, 0f)
    val right = up.cross(front)
    supine(
        52f,
        twist = twist,
        arms = { side, shoulder ->
            Arm(shoulder + up * 0.17f + right * (side * 0.09f) - front * 0.03f, right * side + V(0f, 0.1f, -0.2f), Grip.FIST, V(0f, 0f, 1f))
        },
        legs = { side, _ ->
            val phase = turn + if (side < 0) 0f else PI.toFloat()
            bent(V(side * 0.1f, 0.38f + 0.18f * sin(phase), 0.5f + 0.22f * cos(phase)))
        },
    )
}

internal val x2AbRipperScenes: Map<String, Scene> = mapOf(
    "Scissor Twist" to scissorTwist,
    "Row Your Boat" to rowYourBoat,
    "Superman Banana X" to supermanBananaX,
    "Oblique Roll Crunch" to obliqueRollCrunch,
    "Roll V Hold" to rollVHold,
    "Abrinome" to abrinome,
    "Gate Bridge Lift" to gateBridgeLift,
    "Phelon Twist" to phelonTwist,
    "Scissor Clapper" to scissorClapper,
    "Tornado" to tornado,
    "Balance Bike Crunch" to balanceBikeCrunch,
)
