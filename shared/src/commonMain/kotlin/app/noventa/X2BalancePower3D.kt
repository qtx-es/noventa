package app.noventa

import androidx.compose.ui.graphics.Color
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * X2 Balance + Power in three dimensions. The figure looks towards +z.
 * A heel is at z = TOES in a plank, and the hands are ahead of it.
 */

private val BP_BIG_COLOR = Color(0xFF2F6FD0)
private val BP_MED_COLOR = Color(0xFF3B4252)
private const val BP_BIG = 0.3f
private const val BP_MED = 0.115f
private const val BP_LENGTH = SHIN + THIGH + TORSO

private val BP_ABS = setOf(Muscle.ABS)
private val BP_PUSH = setOf(Muscle.CHEST, Muscle.TRICEPS, Muscle.SHOULDERS)
private val BP_LEGS = setOf(Muscle.LEGS)

private val BP_HANG = hanging(Grip.DUMBBELL)
private val BP_FISTS = hanging(Grip.FIST)
private val BP_RACK = arms(V(0.6f, -0.78f, 0.25f), V(-0.08f, 1f, 0.06f), V(1f, 0f, 0f), V(1f, 0f, 0f))
private val BP_OVERHEAD = arms(V(0.2f, 0.98f, 0.04f), V(-0.06f, 1f, 0.02f), V(1f, 0f, 0f), V(1f, 0f, 0f))

private fun Parts.bpBall(at: V, radius: Float, color: Color) = add(at, at, radius, radius, color)

/** A body and, with it, where a prop is at that moment. */
private class Frame(val at: Float, val body: Body, val prop: V = V(0f, 0f, 0f))

private fun follow(x: Float, frames: List<Frame>): V {
    var i = frames.indexOfLast { it.at <= x }
    if (i < 0) i = frames.lastIndex
    val from = frames[i]
    val to = frames[(i + 1) % frames.size]
    val span = (to.at - from.at).mod(1f).let { if (it == 0f) 1f else it }
    return mix(from.prop, to.prop, ease((x - from.at).mod(1f) / span))
}

private fun framed(
    muscles: Set<Muscle>, period: Float, frames: List<Frame>, target: V, height: Float, zoom: Float, start: Float, swing: Float?,
    props: Parts.(prop: V, body: Body) -> Unit = { _, _ -> },
) = keyed(muscles, period, frames.map { it.at to it.body }, target, height, zoom, start, swing) { x, body -> props(follow(x, frames), body) }

private fun neckZ(height: Float, ankle: Float = 0.13f): Float {
    val sine = ((height - ankle) / BP_LENGTH).coerceIn(-1f, 1f)
    return TOES + BP_LENGTH * sqrt(1f - sine * sine)
}

/** On the forearms, the elbows under the shoulders and the hands ahead. */
private val BP_FOREARMS: (Float, V) -> Arm = { side, shoulder ->
    Arm(V(side * 0.2f, PALM, shoulder.z + 0.31f), V(side * 0.05f, -0.5f, -1f), Grip.FLOOR, V(0f, 0f, 1f))
}

private fun handsOn(z: Float, apart: Float = 0.2f, y: Float = PALM, grip: Grip = Grip.FLOOR): (Float, V) -> Arm = { side, _ ->
    Arm(V(side * apart, y, z), V(side * 0.8f, 0.25f, -0.7f), grip, if (grip == Grip.DUMBBELL) V(0f, 0f, 1f) else V(side * 0.15f, 0f, 1f))
}

// --- Sphinx to Plank on a stability ball ---

/**
 * The forearms on the ball, then the arms straight with the hands on top of it. The body turns about the
 * feet, so the shoulders go back over them and the ball rolls with them. [rise] goes from 0 (on the
 * forearms) to 1 (straight arms).
 */
private fun onTheBall(rise: Float): Frame {
    val height = mix(0.89f, 1.22f, rise)
    val z = neckZ(height)
    val ball = V(0f, BP_BIG, z + mix(0.05f, 0f, rise))
    val body = plank(
        height,
        arms = { side, shoulder ->
            val forearm = Arm(V(side * 0.13f, 0.51f, ball.z + 0.2f), V(side * 0.05f, -0.5f, -1f), Grip.FLOOR, V(0f, 0f, 1f))
            val straight = Arm(V(side * 0.15f, 2f * BP_BIG + PALM, shoulder.z), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f))
            val t = ease(rise)
            Arm(mix(forearm.hand, straight.hand, t), mix(forearm.pole, straight.pole, t), Grip.FLOOR, mix(forearm.line, straight.line, t))
        },
    )
    return Frame(0f, body, ball)
}

private fun Frame.timed(time: Float) = Frame(time, body, prop)

private fun onBallScene(period: Float, times: List<Pair<Float, Float>>) = framed(
    BP_PUSH + Muscle.ABS, period, times.map { (t, r) -> onTheBall(r).timed(t) },
    target = V(0f, 0.55f, 0f), height = 0.8f, zoom = 3.4f, start = 1.2f, swing = 0.7f,
) { ball, _ -> bpBall(ball, BP_BIG, BP_BIG_COLOR) }

/** Forearms on the ball up to straight arms and back, quickly, with a little hop of the hands at the top. */
private val sphinxToPlankPlyoBounce = onBallScene(
    3.2f,
    listOf(0f to 0f, 0.12f to 0f, 0.26f to 1f, 0.34f to 1.08f, 0.42f to 1f, 0.5f to 1f, 0.66f to 0f, 0.8f to 0f),
)

/** The same, slowly: the ball rolls back with the shoulders as the arms straighten, and forward as they bend. */
private val sphinxToPlankRollUp = onBallScene(
    5.5f,
    listOf(0f to 0f, 0.1f to 0f, 0.42f to 1f, 0.58f to 1f, 0.9f to 0f),
)

// --- 1-Leg Plyo Squat Reach ---

/** On one leg down into a squat with the hands to the floor, then a jump with the other knee and the arms driving up. */
private val oneLegPlyoSquatReach = run {
    // One hand reaches to the floor beside the standing foot while the other arm trails behind.
    val reach = each(
        { _, _ -> Arm(V(0.2f, 0.2f, 0.12f), V(0.6f, 0.2f, -1f), Grip.FIST, V(0f, 0f, 1f)) },
        arms(V(-0.2f, -0.5f, -0.85f), V(-0.1f, -0.6f, -0.8f), V(0f, 0f, 1f), V(0f, 0f, -1f), Grip.FIST),
    )
    val drive = arms(V(0.2f, 0.98f, 0.04f), V(-0.06f, 1f, 0.02f), V(1f, 0f, 0f), V(1f, 0f, 0f), Grip.FIST)
    fun free(y: Float, z: Float, bent: Float) = Leg(V(-0.1f, y, z), V(0f, 1f, bent), V(0f, -0.08f, 0.06f))
    val stand = upright(V(0f, 0.89f, 0f), arms = BP_FISTS, legs = legs(foot(0.1f, 0f, 0.05f), Leg(V(-0.1f, 0.2f, -0.35f), V(0f, -0.2f, 1f), V(0f, -0.08f, 0.06f))))
    val squat = upright(
        V(0f, 0.62f, -0.3f), lean = 60f, arms = reach,
        legs = legs(foot(0.1f, 0f, 0.05f), Leg(V(-0.1f, 0.5f, -1.0f), V(0f, -1f, 0f), V(0f, -0.08f, 0.06f))),
    )
    val jump = upright(
        V(0f, 1.15f, 0f), arms = drive,
        legs = legs(Leg(V(0.1f, 0.32f, 0f), V(0f, 0.3f, 1f), V(0f, -0.11f, 0.07f)), free(0.62f, 0.3f, 0.8f)),
    )
    val one = listOf(0f to stand, 0.12f to squat, 0.2f to squat, 0.34f to jump, 0.44f to stand)
    val keys = one.map { it.first * 0.5f to it.second } + one.map { 0.5f + it.first * 0.5f to mirrored(it.second) }
    keyed(
        BP_LEGS, 4f, keys,
        target = V(0f, 0.65f, 0f), height = 0.8f, zoom = 3.4f, start = 1.0f, swing = 0.8f,
    )
}

// --- Russian Twist ---

/** Seated, leaning back with the feet up and the knees bent, a medicine ball turned from one side to the other. */
private val russianTwist = run {
    val angle = rad(55f)
    val up = V(0f, sin(angle), -cos(angle))
    val face = V(0f, cos(angle), sin(angle))
    val hip = V(0f, 0.125f, 0f)
    fun twisted(degrees: Float): Body {
        val t = rad(degrees)
        val front = face * cos(t) + V(1f, 0f, 0f) * sin(t)
        val neck = hip + up * TORSO
        return Body(
            neck, hip, front, neck + up * 0.19f + front * 0.045f,
            arms = { side, shoulder -> Arm(shoulder - up * 0.27f + front * 0.3f + V(side * 0.07f, 0f, 0f), V(side, -0.4f, -0.2f), Grip.FIST, V(-side, 0f, 0f)) },
            legs = { side, _ -> Leg(V(side * 0.1f, 0.42f, 0.55f), V(0f, 1f, 0f), V(0f, -0.02f, 0.09f)) },
            hips = V(1f, 0f, 0f),
        )
    }
    keyed(
        BP_ABS, 4f,
        listOf(0f to twisted(0f), 0.12f to twisted(55f), 0.3f to twisted(55f), 0.5f to twisted(0f), 0.62f to twisted(-55f), 0.8f to twisted(-55f)),
        target = V(0f, 0.45f, 0f), height = 0.7f, zoom = 3.6f, start = 0.5f, swing = 1.0f,
    ) { _, body ->
        val v = (body.neck - body.hip).unit()
        val at = body.neck - v * 0.27f + body.front * 0.3f
        bpBall(at, BP_MED + 0.01f, BP_MED_COLOR)
    }
}

// --- 4-Direction 1-Leg Squat Hop ---

/** Hopping on one foot to the front, the side, the back and the other side, squatting at each landing with a hand to the floor. */
private val fourDirectionSquatHop = run {
    fun landed(x: Float, z: Float, squat: Float, air: Float): Body {
        val hip = V(x - 0.1f, mix(0.89f, 0.5f, squat) + 0.2f * air, z - 0.22f * squat)
        val reach: (Float, V) -> Arm = { side, _ -> Arm(V(x - 0.01f + side * 0.08f, 0.04f, z + 0.3f), V(side * 0.4f, 0.2f, -1f), Grip.FLOOR, V(0f, 0f, 1f)) }
        return upright(
            hip, lean = 50f * squat, arms = if (squat > 0.5f) reach else BP_FISTS,
            legs = legs(
                if (air > 0f) Leg(V(x, 0.3f, z), V(0f, 0.3f, 1f), V(0f, -0.11f, 0.07f)) else foot(x, z, 0.05f),
                Leg(V(x - 0.2f, mix(0.2f, 0.5f, squat) + 0.2f * air, z - mix(0.4f, 0.95f, squat)), V(0f, mix(-0.2f, -1f, squat), mix(1f, 0f, squat)), V(0f, -0.08f, 0.06f)),
            ),
        )
    }
    val spots = listOf(V(0f, 0f, 0.75f), V(0.75f, 0f, 0f), V(0f, 0f, -0.75f), V(-0.75f, 0f, 0f))
    val keys = spots.flatMapIndexed { i, s ->
        val next = spots[(i + 1) % 4]
        val t = i * 0.25f
        val mid = V((s.x + next.x) / 2f, 0f, (s.z + next.z) / 2f)
        listOf(
            t to landed(s.x, s.z, 1f, 0f),
            t + 0.15f to landed(s.x, s.z, 1f, 0f),
            t + 0.18f to landed(s.x, s.z, 0.3f, 1f),
            t + 0.215f to landed(mid.x, mid.z, 0.2f, 1.6f),
        )
    }
    keyed(
        BP_LEGS, 8f, keys,
        target = V(0f, 0.55f, 0f), height = 1.6f, zoom = 2.6f, start = 0.6f, swing = 0.5f,
    )
}

// --- Forearm Alt Side Plank ---

/** Forearms on the ball, then the body turned on to one forearm, the other arm to the ceiling, and the same on the other side. */
private val forearmAltSidePlank = run {
    val height = 0.89f
    val z = neckZ(height)
    val ball = V(0f, BP_BIG, z + 0.05f)
    val forearms = plank(
        height,
        arms = { side, _ -> Arm(V(side * 0.13f, 0.51f, ball.z + 0.2f), V(side * 0.05f, -0.5f, -1f), Grip.FLOOR, V(0f, 0f, 1f)) },
    )
    fun onSide(side: Float): Body {
        val h = 1.03f
        val sine = (h - 0.1f) / BP_LENGTH
        val up = V(0f, sine, sqrt(1f - sine * sine))
        val neck = V(0f, 0.1f, TOES) + up * BP_LENGTH
        val front = V(-side, 0f, 0f)
        return Body(
            neck, neck - up * TORSO, front, neck + up * 0.2f,
            arms = { s, shoulder ->
                if (s != side) Arm(shoulder + V(0f, 0.62f, 0f), V(0f, 0.2f, -1f), Grip.FIST, V(0f, 1f, 0f))
                else Arm(V(-side * 0.25f, 0.48f, neck.z + 0.04f), V(0f, 0.2f, -1f), Grip.FLOOR, V(-side, 0f, 0.3f))
            },
            legs = { s, _ -> Leg(V(0f, if (s == side) 0.1f else 0.19f, TOES), front, V(-side * 0.09f, -0.02f, 0f)) },
        )
    }
    val frames = listOf(
        Frame(0f, forearms, ball), Frame(0.05f, forearms, ball), Frame(0.16f, onSide(1f), ball), Frame(0.3f, onSide(1f), ball),
        Frame(0.41f, forearms, ball), Frame(0.5f, forearms, ball), Frame(0.58f, onSide(-1f), ball), Frame(0.72f, onSide(-1f), ball), Frame(0.85f, forearms, ball),
    )
    framed(
        BP_ABS, 8f, frames,
        target = V(0f, 0.55f, 0f), height = 0.8f, zoom = 3.4f, start = 1.0f, swing = 0.8f,
    ) { at, _ -> bpBall(at, BP_BIG, BP_BIG_COLOR) }
}

// --- Decline Sphinx Plank Press ---

/** The feet on the ball behind, from the forearms on the floor up to straight arms, and down again. */
private val declineSphinxPlankPress = run {
    val ankle = 0.66f
    val straightHands: (Float, V) -> Arm = { side, shoulder -> Arm(V(side * 0.25f, PALM, shoulder.z + 0.02f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) }
    fun planked(height: Float, forearms: Boolean) = plank(
        height, ankle = ankle,
        arms = if (forearms) BP_FOREARMS else straightHands,
        legs = { side, _ -> Leg(V(side * 0.09f, ankle, TOES), V(0f, -1f, 0.1f), V(0f, -0.09f, 0.03f)) },
    )
    val low = planked(0.4f, true)
    val high = planked(0.69f, false)
    keyed(
        BP_PUSH + Muscle.ABS, 6f,
        listOf(0f to low, 0.12f to low, 0.34f to high, 0.5f to high, 0.72f to low),
        target = V(0f, 0.4f, 0f), height = 0.8f, zoom = 3.5f, start = 1.2f, swing = 0.7f,
    ) { _, _ -> bpBall(V(0f, BP_BIG, TOES + 0.05f), BP_BIG, BP_BIG_COLOR) }
}

// --- Weighted Katherine ---

/** Dumbbells hanging, down into a lunge and a jump to change legs. */
private val weightedKatherine = run {
    fun rear(x: Float, z: Float) = tiptoe(x, z, 0.1f, 0.05f).let { Leg(it.ankle, V(0f, -0.6f, 1f), it.toe) }
    val a = upright(
        V(0f, 0.55f, -0.08f), lean = 8f, arms = BP_HANG,
        legs = legs(foot(0.13f, 0.38f, 0.05f), rear(-0.13f, -0.7f)),
    )
    val b = mirrored(a)
    val jump = upright(
        V(0f, 1.05f, 0f), arms = BP_HANG,
        legs = legs(Leg(V(0.13f, 0.5f, 0.3f), V(0f, 0.4f, 1f), V(0f, -0.1f, 0.05f)), Leg(V(-0.13f, 0.45f, -0.3f), V(0f, -0.4f, 1f), V(0f, -0.1f, 0.05f))),
    )
    keyed(
        BP_LEGS, 4f,
        listOf(0f to a, 0.1f to a, 0.2f to jump, 0.3f to b, 0.5f to b, 0.6f to mirrored(jump), 0.7f to a, 0.9f to a),
        target = V(0f, 0.7f, 0f), height = 0.7f, zoom = 3.3f, start = 1.2f, swing = 0.7f,
    )
}

// --- Plank X Crunch ---

/** In a plank, the opposite arm and leg reach out to make an X, then the knee goes under the body to the elbow. */
private val plankXCrunch = run {
    val base = plank(0.62f, apart = 0.29f)
    val spine = (base.neck - base.hip).unit()
    val back = V(0f, -spine.y, -spine.z)
    val above = V(0f, spine.z, -spine.y)
    val reaching = rad(15f)
    val way = back * cos(reaching) + above * sin(reaching)
    fun x(armSide: Float, crunch: Float): Body = Body(
        base.neck, base.hip, base.front, base.head,
        arms = { side, shoulder ->
            if (side == armSide) Arm(mix(shoulder + V(0f, -0.05f, 0.6f), shoulder + V(0f, -0.28f, 0.1f), crunch), V(side * 0.2f, 0.3f, -1f), Grip.FIST, V(0f, 0f, 1f))
            else base.arms(side, shoulder)
        },
        legs = { side, joint ->
            if (side != armSide) {
                val straight = joint + way * (THIGH + SHIN) * 0.98f
                Leg(mix(straight, V(armSide * 0.1f, 0.3f, 0.2f), crunch), V(-side * 0.3f, -0.4f, 1f), V(0f, -0.09f, 0.03f))
            } else base.legs(side, joint)
        },
    )
    val frames = listOf(0f to x(1f, 0f), 0.14f to x(1f, 0f), 0.26f to x(1f, 1f), 0.36f to x(1f, 0f)).map { Frame(it.first * 0.5f, it.second) } +
        listOf(0f to x(-1f, 0f), 0.14f to x(-1f, 0f), 0.26f to x(-1f, 1f), 0.36f to x(-1f, 0f)).map { Frame(0.5f + it.first * 0.5f, it.second) }
    framed(
        BP_ABS, 7f, frames,
        target = V(0f, 0.45f, 0f), height = 0.9f, zoom = 3.8f, start = 1.2f, swing = 0.8f,
    )
}

// --- Renegade Row ½ Lolasana ---

/** A plank on two dumbbells, a row with each arm, then both knees tucked up under the chest. */
private val renegadeRowLolasana = run {
    val base = plank(0.62f, apart = 0.2f, arms = handsOn(0.47f, 0.2f, 0.08f, Grip.DUMBBELL))
    fun rowing(armSide: Float): Body = Body(
        base.neck, base.hip, base.front, base.head,
        arms = { side, shoulder ->
            if (side == armSide) Arm(V(side * 0.2f, 0.4f, 0.08f), V(side * 0.3f, 1f, -1f), Grip.DUMBBELL, V(0f, 0f, 1f))
            else base.arms(side, shoulder)
        },
        legs = base.legs,
    )
    val tucked = Body(
        base.neck, V(0f, 0.88f, 0.08f), V(0f, -0.85f, -0.53f), base.head,
        arms = base.arms,
        legs = { side, _ -> Leg(V(side * 0.12f, 0.5f, 0f), V(0f, 0.5f, 1f), V(0f, -0.09f, 0.03f)) },
    )
    keyed(
        BP_PUSH + Muscle.BACK + Muscle.ABS, 9f,
        listOf(
            0f to base, 0.05f to base, 0.12f to rowing(1f), 0.2f to rowing(1f), 0.27f to base, 0.34f to rowing(-1f), 0.42f to rowing(-1f), 0.49f to base,
            0.58f to tucked, 0.68f to tucked, 0.78f to base,
        ),
        target = V(0f, 0.4f, 0f), height = 0.8f, zoom = 3.8f, start = 1.2f, swing = 0.7f,
    )
}

// --- Glute Bridge Roll Out ---

/** Lying on the back with the heels on a stability ball and the hips up: the ball rolls away until the legs are straight, and back. */
private val gluteBridgeRollOut = run {
    fun bridge(hipY: Float, ballZ: Float): Frame {
        val up = ((0.1f - hipY) / TORSO).coerceIn(-1f, 1f)
        val lean = -acos(up) * 180f / PI_F
        val ball = V(0f, BP_BIG, ballZ)
        val body = upright(
            V(0f, hipY, 0f), lean = lean, head = V(0f, 0.12f, -sqrt(0.25f - (0.1f - hipY) * (0.1f - hipY)) - 0.2f),
            arms = { side, _ -> Arm(V(side * 0.27f, 0.035f, -0.12f), V(0f, 1f, 0f), Grip.FLOOR, V(0f, 0f, 1f)) },
            legs = { side, _ -> Leg(V(side * 0.09f, 2f * BP_BIG + 0.05f, ballZ), V(0f, 1f, 0.2f), V(0f, 0.05f, 0.1f)) },
        )
        return Frame(0f, body, ball)
    }
    val times = listOf(0f to bridge(0.5f, 0.62f), 0.1f to bridge(0.5f, 0.62f), 0.4f to bridge(0.42f, 0.8f), 0.55f to bridge(0.42f, 0.8f), 0.85f to bridge(0.5f, 0.62f))
    framed(
        setOf(Muscle.LEGS, Muscle.ABS), 6f, times.map { Frame(it.first, it.second.body, it.second.prop) },
        target = V(0f, 0.4f, 0.1f), height = 0.7f, zoom = 3.4f, start = 1.5f, swing = 0.6f,
    ) { at, _ -> bpBall(at, BP_BIG, BP_BIG_COLOR) }
}

// --- Over/Under Boat ---

private fun reclined(angle: Float, hip: V, hands: (side: Float, shoulder: V) -> Arm, legs: (side: Float, joint: V) -> Leg): Body {
    val a = rad(angle)
    val up = V(0f, sin(a), -cos(a))
    val face = V(0f, cos(a), sin(a))
    val neck = hip + up * TORSO
    return Body(neck, hip, face, neck + up * 0.19f + face * 0.045f, hands, legs)
}

/** Sitting in a boat: the knees tucked in with the hands on the shins, the legs straight out to a V, and the hands reaching along them. */
private val overUnderBoat = run {
    val shins = { side: Float, y: Float, z: Float -> Arm(V(side * 0.14f, y, z), V(side, 0.3f, 0f), Grip.FIST, V(0f, 0f, 1f)) }
    val tucked = reclined(
        45f, V(0f, 0.125f, 0f), { side, _ -> shins(side, 0.5f, 0.3f) },
        { side, _ -> Leg(V(side * 0.09f, 0.42f, 0.42f), V(0f, 1f, 0.2f), V(0f, -0.02f, 0.09f)) },
    )
    val e = rad(40f)
    val vee = reclined(
        55f, V(0f, 0.125f, 0f),
        { side, _ -> Arm(V(side * 0.2f, 0.5f, 0.25f), V(side, 0.2f, -0.5f), Grip.FIST, V(0f, 0f, 1f)) },
        { side, joint -> Leg(V(side * 0.09f, joint.y + sin(e) * 0.82f, cos(e) * 0.82f), V(0f, cos(e), -sin(e)), V(0f, 0.02f, 0.09f)) },
    )
    keyed(
        BP_ABS, 5f,
        listOf(0f to tucked, 0.08f to tucked, 0.3f to vee, 0.5f to vee, 0.72f to tucked, 0.85f to tucked),
        target = V(0f, 0.4f, 0.1f), height = 0.7f, zoom = 3.5f, start = 1.4f, swing = 0.8f,
    )
}

// --- Warrior Row Press ---

/** On one leg with the trunk level, a row with the dumbbells; then up on that leg with the knee high and the dumbbells pressed overhead. */
private val warriorRowPress = run {
    fun warrior(arms: (Float, V) -> Arm) = upright(
        V(0f, 0.89f, 0f), lean = 90f, arms = arms,
        legs = { side, _ -> if (side > 0) foot(0.1f, 0f) else Leg(V(-0.1f, 0.89f, -0.815f), V(0f, -0.3f, 1f), V(0f, -0.09f, 0.03f)) },
    )
    val hang = warrior(BP_HANG)
    val row = warrior(arms(V(0.1f, -0.25f, -1f), V(0.05f, -1f, -0.1f), behind = V(0f, 1f, 0f)))
    fun standing(arms: (Float, V) -> Arm) = upright(
        V(0f, 0.89f, 0f), arms = arms,
        legs = legs(foot(0.1f, 0f), Leg(V(-0.1f, 0.5f, 0.4f), V(0f, 1f, 0.3f), V(0f, -0.1f, 0.05f))),
    )
    val rack = standing(BP_RACK)
    val press = standing(BP_OVERHEAD)
    val one = listOf(0f to hang, 0.08f to row, 0.14f to hang, 0.22f to row, 0.28f to hang, 0.4f to rack, 0.5f to press, 0.58f to press, 0.7f to rack, 0.84f to hang)
    val keys = one.map { it.first * 0.5f to it.second } + one.map { 0.5f + it.first * 0.5f to mirrored(it.second) }
    keyed(
        setOf(Muscle.BACK, Muscle.SHOULDERS, Muscle.LEGS), 12f, keys,
        target = V(0f, 0.85f, 0f), height = 0.7f, zoom = 3.2f, start = 1.2f, swing = 0.8f,
    )
}

// --- Split Lunge ---

/** The back foot up on a stability ball, down and up on the front leg; then the other leg. */
private val splitLunge = run {
    val ballZ = -0.72f
    fun split(hipY: Float) = upright(
        V(0f, hipY, -0.05f), lean = 6f, arms = clasped,
        legs = legs(foot(0.13f, 0.45f, 0.05f), Leg(V(-0.13f, 2f * BP_BIG + 0.05f, ballZ + 0.05f), V(0f, -0.4f, 1f), V(0f, -0.06f, -0.1f))),
    )
    val high = split(0.86f)
    val low = split(0.52f)
    val one = listOf(0f to high, 0.12f to low, 0.2f to low, 0.34f to high, 0.42f to low, 0.5f to low, 0.64f to high, 0.72f to low, 0.8f to low, 0.94f to high)
    val keys = one.map { it.first * 0.5f to it.second } + one.map { 0.5f + it.first * 0.5f to mirrored(it.second) }
    keyed(
        BP_LEGS, 9f, keys,
        target = V(0f, 0.55f, -0.1f), height = 0.7f, zoom = 3.3f, start = 1.2f, swing = 0.8f,
    ) { _, _ -> bpBall(V(0f, BP_BIG, ballZ), BP_BIG, BP_BIG_COLOR) }
}

// --- Crawly Crab Press ---

/** On the ball with the upper back and the hips up, one dumbbell pressed from the chest to the ceiling, then the other. */
private val crawlyCrabPress = run {
    val hipY = 0.58f
    fun crab(open: Float): Body = Body(
        neck = V(0f, hipY + 0.08f, -0.5f), hip = V(0f, hipY, 0f), front = V(0f, 1f, 0f), head = V(0f, hipY + 0.02f, -0.72f),
        arms = { side, shoulder ->
            if (side > 0f) {
                val hand = shoulder + mix(V(0.02f, 0.28f, -0.05f), V(0.02f, 0.62f, 0f), open)
                Arm(hand, V(0f, 1f, 0f), Grip.DUMBBELL, V(1f, 0f, 0f))
            } else Arm(shoulder + V(0.05f, 0.18f, 0.12f), V(-1f, 0f, 0f), Grip.FIST, V(1f, 0f, 0f))
        },
        legs = { side, _ -> Leg(V(side * 0.22f, 0.08f, 0.42f), V(0f, 1f, 0.2f), V(0f, -0.035f, 0.13f)) },
    )
    val chest = crab(0f)
    val press = crab(1f)
    val one = listOf(0f to chest, 0.1f to press, 0.3f to press, 0.42f to chest, 0.5f to press, 0.7f to press, 0.86f to chest)
    val keys = one.map { it.first * 0.5f to it.second } + one.map { 0.5f + it.first * 0.5f to mirrored(it.second) }
    keyed(
        setOf(Muscle.CHEST, Muscle.SHOULDERS, Muscle.TRICEPS), 8f, keys,
        target = V(0f, 0.5f, -0.1f), height = 0.5f, zoom = 3.9f, start = 1.0f, swing = 0.7f,
    ) { _, _ -> bpBall(V(0f, BP_BIG, -0.42f), BP_BIG, BP_BIG_COLOR) }
}

// --- Lateral Plyo Push-Up ---

/** A push-up with one hand on a medicine ball, then an explosive push that lands with the other hand on the ball. */
private val lateralPlyoPushUp = run {
    val lift = 2f * BP_MED
    fun planked(height: Float, shift: Float): Body {
        val onBall = if (shift < 0f) 1f else -1f
        return plank(
            height, shift = shift,
            arms = { side, shoulder -> Arm(V(shoulder.x, if (side == onBall) PALM + lift else PALM, 0.47f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
            legs = { side, _ -> Leg(V(shift * 0.5f + side * 0.09f, 0.13f, TOES), V(0f, -0.2f, 1f), V(0f, -0.09f, 0.03f)) },
        )
    }
    val a = planked(0.66f, -0.22f)
    val aLow = planked(0.35f, -0.22f)
    val b = planked(0.66f, 0.22f)
    val bLow = planked(0.35f, 0.22f)
    val air = plank(0.85f, shift = 0f, arms = { side, shoulder -> Arm(V(shoulder.x, 0.3f, 0.47f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) })
    keyed(
        BP_PUSH, 6f,
        listOf(0f to a, 0.08f to aLow, 0.16f to aLow, 0.26f to air, 0.34f to b, 0.5f to bLow, 0.58f to bLow, 0.68f to air, 0.76f to a, 0.92f to a),
        target = V(0f, 0.4f, 0f), height = 0.8f, zoom = 3.6f, start = 0.8f, swing = 0.8f,
    ) { _, _ -> bpBall(V(0f, BP_MED, 0.47f), BP_MED, BP_MED_COLOR) }
}

// --- Lunge Kneel Knee Raise ---

/** A lunge with the back knee almost on the floor and the dumbbells at the shoulders, up on the front leg with the back knee raised and the dumbbells overhead. */
private val lungeKneelKneeRaise = run {
    fun rear(x: Float, z: Float) = tiptoe(x, z, 0.1f, 0.05f).let { Leg(it.ankle, V(0f, -0.6f, 1f), it.toe) }
    val kneel = upright(V(0f, 0.46f, -0.08f), lean = 6f, arms = BP_RACK, legs = legs(foot(0.13f, 0.34f, 0.05f), rear(-0.13f, -0.7f)))
    val raised = upright(
        V(0f, 0.89f, 0.34f), arms = BP_OVERHEAD,
        legs = legs(foot(0.13f, 0.34f, 0.05f), Leg(V(-0.1f, 0.55f, 0.74f), V(0f, 1f, 0.3f), V(0f, -0.1f, 0.05f))),
    )
    val half = upright(
        V(0f, 0.7f, 0.2f), lean = 4f, arms = BP_RACK,
        legs = legs(foot(0.13f, 0.34f, 0.05f), Leg(V(-0.1f, 0.3f, 0.2f), V(0f, 1f, 0.2f), V(0f, -0.1f, 0.05f))),
    )
    val one = listOf(0f to kneel, 0.1f to kneel, 0.2f to half, 0.3f to raised, 0.4f to raised, 0.5f to half, 0.6f to kneel, 0.7f to kneel, 0.8f to half, 0.9f to raised, 0.96f to raised)
    val keys = one.map { it.first * 0.5f to it.second } + one.map { 0.5f + it.first * 0.5f to mirrored(it.second) }
    keyed(
        setOf(Muscle.LEGS, Muscle.SHOULDERS), 10f, keys,
        target = V(0f, 0.85f, 0.1f), height = 0.7f, zoom = 3.0f, start = 1.2f, swing = 0.8f,
    )
}

// --- X Plank Spider Twist ---

/** In a wide plank, a knee out to the elbow of its side with the trunk turned the other way, on each side. */
private val xPlankSpiderTwist = run {
    val base = plank(0.55f, apart = 0.33f)
    val across = V(1f, 0f, 0f)
    fun spider(kneeSide: Float, amount: Float): Body {
        val t = rad(22f * amount)
        val front = base.front * cos(t) + across * (-kneeSide * sin(t))
        return Body(
            base.neck, base.hip, front, base.neck + (base.neck - base.hip).unit() * 0.2f - front * 0.05f,
            arms = base.arms,
            legs = { side, joint ->
                if (side == kneeSide) Leg(mix(base.legs(side, joint).ankle, V(side * 0.38f, 0.24f, -0.1f), amount), V(side, 0.3f, 0.5f), V(0f, -0.09f, 0.03f))
                else base.legs(side, joint)
            },
            hips = if (amount > 0f) across else null,
        )
    }
    keyed(
        BP_ABS + Muscle.CHEST, 6f,
        listOf(0f to spider(1f, 0f), 0.1f to spider(1f, 1f), 0.2f to spider(1f, 1f), 0.3f to spider(1f, 0f), 0.5f to spider(-1f, 0f), 0.6f to spider(-1f, 1f), 0.7f to spider(-1f, 1f), 0.8f to spider(-1f, 0f)),
        target = V(0f, 0.4f, 0f), height = 0.9f, zoom = 3.8f, start = 1.2f, swing = 0.8f,
    )
}

// --- Dumbbell Row to Side Plank ---

/** A plank on two dumbbells, a row with one arm, then the body turned to a side plank with that dumbbell overhead; and the other side. */
private val dumbbellRowToSidePlank = run {
    val base = plank(0.62f, apart = 0.2f, arms = handsOn(0.47f, 0.2f, 0.08f, Grip.DUMBBELL))
    fun row(armSide: Float): Body = Body(
        base.neck, base.hip, base.front, base.head,
        arms = { side, shoulder ->
            if (side == armSide) Arm(V(side * 0.2f, 0.4f, 0.08f), V(side * 0.3f, 1f, -1f), Grip.DUMBBELL, V(0f, 0f, 1f)) else base.arms(side, shoulder)
        },
        legs = base.legs,
    )
    fun balanced(side: Float, open: Float): Body {
        val sine = (0.95f - 0.1f) / BP_LENGTH
        val up = V(0f, sine, sqrt(1f - sine * sine))
        val front = V(-side, 0f, 0f)
        val neck = V(0f, 0.1f, TOES) + up * BP_LENGTH
        return Body(
            neck, neck - up * TORSO, front, neck + up * 0.2f,
            arms = { s, shoulder ->
                if (s != side) Arm(shoulder + mix(V(0f, -0.1f, -0.6f), V(0f, 0.62f, 0f), open), V(0f, 0.2f, -1f), Grip.DUMBBELL, V(0f, 1f, 0f))
                else Arm(V(-side * 0.25f, 0.08f, 0.38f), V(0f, 0.2f, -1f), Grip.DUMBBELL, V(0f, 0f, 1f))
            },
            legs = { s, _ -> Leg(V(0f, if (s == side) 0.1f else 0.19f, TOES), front, V(-side * 0.09f, -0.02f, 0f)) },
        )
    }
    // Left row, then the turn; and the same with the right.
    val left = listOf(0f to base, 0.06f to row(1f), 0.14f to row(1f), 0.2f to base, 0.3f to balanced(1f, 0f), 0.4f to balanced(1f, 1f), 0.54f to balanced(1f, 1f), 0.66f to base)
    val right = listOf(0f to base, 0.06f to row(-1f), 0.14f to row(-1f), 0.2f to base, 0.3f to balanced(-1f, 0f), 0.4f to balanced(-1f, 1f), 0.54f to balanced(-1f, 1f), 0.66f to base)
    keyed(
        setOf(Muscle.BACK, Muscle.SHOULDERS, Muscle.ABS), 12f,
        left.map { it.first * 0.5f to it.second } + right.map { 0.5f + it.first * 0.5f to it.second },
        target = V(0f, 0.5f, 0f), height = 0.8f, zoom = 3.6f, start = 1.0f, swing = 0.8f,
    )
}

// --- Dumbbell Super Burpee ---

/** Down to the dumbbells, the feet jumped back, a push-up on them, the feet in and a jump up with the dumbbells overhead. */
private val dumbbellSuperBurpee = run {
    val standing = upright(V(0f, 0.89f, 0.02f), arms = BP_HANG, legs = feet(0.1f, 0.02f, out = 0f))
    val crouch = upright(V(0f, 0.5f, -0.12f), lean = 78f, arms = handsOn(0.47f, 0.2f, 0.08f, Grip.DUMBBELL), legs = feet(0.1f, 0.02f, out = 0f))
    val top = plank(0.62f, apart = 0.2f, arms = handsOn(0.47f, 0.2f, 0.08f, Grip.DUMBBELL))
    val low = plank(0.28f, apart = 0.2f, arms = handsOn(0.47f, 0.2f, 0.08f, Grip.DUMBBELL))
    val jump = upright(
        V(0f, 1.15f, 0.02f), arms = BP_OVERHEAD,
        legs = { side, _ -> Leg(V(side * 0.1f, 0.4f, 0.02f), V(0f, 0.2f, 1f), V(0f, -0.1f, 0.05f)) },
    )
    keyed(
        setOf(Muscle.LEGS, Muscle.CHEST, Muscle.SHOULDERS), 7f,
        listOf(0f to standing, 0.1f to crouch, 0.18f to crouch, 0.26f to top, 0.34f to low, 0.42f to top, 0.5f to top, 0.6f to crouch, 0.72f to jump, 0.84f to standing),
        target = V(0f, 0.7f, -0.1f), height = 0.7f, zoom = 2.8f, start = 1.2f, swing = 0.7f,
    )
}

// --- Plank Ball Crunch ---

/** In a plank with the feet on a stability ball, the knees pulled in to the chest and the ball rolled with them, and out again. */
private val plankBallCrunch = run {
    val ankle = 0.66f
    val height = 0.7f
    val long = plank(
        height, ankle = ankle, arms = { side, shoulder -> Arm(V(side * 0.25f, PALM, shoulder.z + 0.02f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
        legs = { side, _ -> Leg(V(side * 0.09f, ankle, TOES), V(0f, -1f, 0.1f), V(0f, -0.09f, 0.03f)) },
    )
    val tucked = Body(
        neck = long.neck, hip = V(0f, 0.84f, 0.1f), front = V(0f, -0.99f, -0.12f), head = long.head,
        arms = long.arms,
        legs = { side, _ -> Leg(V(side * 0.09f, ankle, -0.4f), V(0f, 1f, 0.5f), V(0f, -0.09f, 0.03f)) },
    )
    val frames = listOf(
        Frame(0f, long, V(0f, BP_BIG, TOES + 0.05f)), Frame(0.1f, long, V(0f, BP_BIG, TOES + 0.05f)),
        Frame(0.3f, tucked, V(0f, BP_BIG, -0.35f)), Frame(0.42f, tucked, V(0f, BP_BIG, -0.35f)), Frame(0.62f, long, V(0f, BP_BIG, TOES + 0.05f)),
    )
    framed(
        BP_ABS, 5f, frames,
        target = V(0f, 0.45f, -0.1f), height = 0.8f, zoom = 3.4f, start = 1.2f, swing = 0.8f,
    ) { at, _ -> bpBall(at, BP_BIG, BP_BIG_COLOR) }
}

internal val x2BalancePowerScenes: Map<String, Scene> = mapOf(
    "Sphinx to Plank Plyo Bounce" to sphinxToPlankPlyoBounce,
    "1-Leg Plyo Squat Reach" to oneLegPlyoSquatReach,
    "Russian Twist" to russianTwist,
    "Sphinx to Plank Roll Up" to sphinxToPlankRollUp,
    "4-Direction 1-Leg Squat Hop" to fourDirectionSquatHop,
    "Forearm Alt Side Plank" to forearmAltSidePlank,
    "Decline Sphinx Plank Press" to declineSphinxPlankPress,
    "Weighted Katherine" to weightedKatherine,
    "Plank X Crunch" to plankXCrunch,
    "Renegade Row Half Lolasana" to renegadeRowLolasana,
    "Glute Bridge Roll Out" to gluteBridgeRollOut,
    "Over/Under Boat" to overUnderBoat,
    "Warrior Row Press" to warriorRowPress,
    "Split Lunge" to splitLunge,
    "Crawly Crab Press" to crawlyCrabPress,
    "Lateral Plyo Push-Up" to lateralPlyoPushUp,
    "Lunge Kneel Knee Raise" to lungeKneelKneeRaise,
    "X Plank Spider Twist" to xPlankSpiderTwist,
    "Dumbbell Row to Side Plank" to dumbbellRowToSidePlank,
    "Dumbbell Super Burpee" to dumbbellSuperBurpee,
    "Plank Ball Crunch" to plankBallCrunch,
)
