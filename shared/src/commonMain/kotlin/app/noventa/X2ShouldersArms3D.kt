package app.noventa

import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.sin

/*
 * X2 Shoulders + Arms in three dimensions, as done in the video. The figure looks towards +z;
 * side +1 is its left.
 */

private val SA_BALL_COLOR = Color(0xFF2F6FD0)
internal val SA_BOX_COLOR = Color(0xFFB4321F)
private const val SA_BALL = 0.3f

/** The height of the box the front foot rests on: the sole sits on it, the ankle 0.08 above. */
internal const val BOX_TOP = 0.34f

private val SA_HANG = hanging(Grip.DUMBBELL)
private val SA_CURLED = arms(V(0.2f, -1f, 0.12f), V(0.16f, 0.82f, 0.55f), V(1f, 0f, 0f), V(0f, 0f, -1f))
private val SA_RACKED = arms(V(0.6f, -0.78f, 0.25f), V(-0.08f, 1f, 0.06f), V(1f, 0f, 0f), V(1f, 0f, 0f))
private val SA_PRESSED = arms(V(0.2f, 0.98f, 0.04f), V(-0.06f, 1f, 0.02f), V(1f, 0f, 0f), V(1f, 0f, 0f))
private val SA_FRONT = arms(V(0.12f, -0.85f, 0.5f), V(-0.5f, 0.8f, 0.35f), V(1f, 0f, 0f), V(0f, -1f, 0f))

private fun saStanding(muscles: Set<Muscle>, period: Float, keys: List<Pair<Float, Body>>, zoom: Float = 3.7f) =
    keyed(muscles, period, keys, target = V(0f, 0.85f, 0f), height = 0.6f, zoom = zoom, start = 1.2f, swing = 0.8f)

/** Both sides, one after the other: the second half is the first one mirrored. */
private fun saTwoSided(keys: List<Pair<Float, Body>>): List<Pair<Float, Body>> =
    keys.map { it.first / 2f to it.second } + keys.map { 0.5f + it.first / 2f to mirrored(it.second) }

// --- Balance Curl ---

/** On the left foot with the right knee up in front, curling; then on the other. */
private val balanceCurl = run {
    fun on(arms: (Float, V) -> Arm) = upright(
        V(0f, 0.89f, 0f), arms = arms,
        legs = legs(foot(0.1f, 0f), Leg(V(-0.1f, 0.5f, 0.36f), V(0f, 1f, 0.3f), V(0f, -0.09f, 0.05f))),
    )
    val down = on(SA_HANG)
    val up = on(SA_CURLED)
    saStanding(
        setOf(Muscle.BICEPS, Muscle.LEGS), 8f,
        saTwoSided(listOf(0f to down, 0.08f to up, 0.2f to down, 0.28f to up, 0.4f to down, 0.48f to up, 0.6f to down, 0.8f to down)),
    )
}

// --- Arnold Press ---

/** Dumbbells in front of the chest, palms in; one turns out as it presses overhead while the other comes down. */
private val arnoldPress = run {
    fun on(left: (Float, V) -> Arm, right: (Float, V) -> Arm) =
        upright(V(0f, 0.89f, 0f), arms = each(left, right), legs = feet(0.13f))
    val leftUp = on(SA_PRESSED, SA_FRONT)
    val halfway = on(SA_RACKED, SA_RACKED)
    val rightUp = on(SA_FRONT, SA_PRESSED)
    saStanding(
        setOf(Muscle.SHOULDERS, Muscle.TRICEPS), 6f,
        listOf(0f to on(SA_FRONT, SA_FRONT), 0.12f to leftUp, 0.2f to leftUp, 0.3f to halfway, 0.42f to rightUp, 0.5f to rightUp, 0.6f to halfway, 0.72f to leftUp, 0.8f to leftUp, 0.9f to halfway),
    )
}

// --- Overhead Tricep Pull ---

/** The elbows pointing up beside the head, the hands behind it; the arms stretch up and come back. */
private val overheadTricepPull = run {
    fun on(arms: (Float, V) -> Arm) = upright(V(0f, 0.89f, 0f), arms = arms, legs = feet(0.13f))
    val bent = on(arms(V(0.08f, 1f, -0.05f), V(-0.45f, -0.8f, -0.4f), V(1f, 0f, 0f), V(0f, 0f, 1f), Grip.DUMBBELL))
    val straight = on(arms(V(0.07f, 1f, 0f), V(-0.04f, 1f, 0f), V(1f, 0f, 0f), V(0f, 0f, 1f), Grip.DUMBBELL))
    saStanding(
        setOf(Muscle.TRICEPS), 3.4f,
        listOf(0f to bent, 0.1f to bent, 0.4f to straight, 0.52f to straight, 0.9f to bent),
    )
}

// --- Six Direction Shoulder Fly ---

/** Straight arms raised in turn out to the side, ahead, up and out, and behind. */
private val sixDirectionShoulderFly = run {
    fun on(upper: V) = upright(V(0f, 0.89f, 0f), arms = arms(upper, upper, V(0f, 0f, 1f), V(0f, 0f, -1f)), legs = feet(0.13f))
    val down = on(V(0.1f, -1f, 0.02f))
    val side = on(V(1f, 0.05f, 0f))
    val ahead = on(V(0.08f, 0.05f, 1f))
    val diagonal = on(V(0.6f, 0.8f, 0f))
    val behind = on(V(0.35f, -0.25f, -0.9f))
    saStanding(
        setOf(Muscle.SHOULDERS), 10f,
        listOf(
            0f to down, 0.08f to side, 0.2f to down, 0.28f to ahead, 0.4f to down, 0.48f to diagonal, 0.6f to down, 0.68f to behind, 0.8f to down, 0.9f to down,
        ),
    )
}

// --- Crazy Eight ---

/**
 * On the left foot with the right one up on a stability ball, tracing a figure eight with one dumbbell
 * in the left hand; every eight reps the arm and the foot change.
 */
private val crazyEight = run {
    fun on(i: Int): Body {
        val a = i / 8f * 2f * 3.1416f
        val x = 0.26f * sin(a)
        val y = 1.05f + 0.1f * sin(2f * a)
        return upright(
            V(0f, 0.89f, 0f),
            arms = { side, shoulder ->
                if (side > 0f) Arm(V(x + 0.08f, y, 0.33f), V(side, -0.5f, -0.2f), Grip.DUMBBELL, V(1f, 0f, 0f))
                else Arm(shoulder + V(-0.08f, -0.55f, 0.05f), V(side, -0.3f, -0.3f), Grip.FIST, V(0f, 0f, 1f))
            },
            legs = legs(foot(0.1f, 0f), Leg(V(-0.1f, 0.62f, 0.32f), V(0f, 1f, 0.3f), V(0f, -0.09f, 0.05f))),
        )
    }
    // Two loops on each side.
    val first = (0 until 16).map { it / 16f * 0.5f to on(it) }
    val second = (0 until 16).map { 0.5f + it / 16f * 0.5f to mirrored(on(it)) }
    keyed(
        setOf(Muscle.SHOULDERS, Muscle.LEGS), 10f, first + second,
        target = V(0f, 0.85f, 0.1f), height = 0.6f, zoom = 3.6f, start = 0.6f, swing = 0.8f,
    ) { _, body ->
        val x = if (body.legs(1f, V(0f, 0f, 0f)).ankle.y > 0.3f) 0.1f else -0.1f
        add(V(x, SA_BALL, 0.32f), V(x, SA_BALL, 0.32f), SA_BALL, SA_BALL, SA_BALL_COLOR)
    }
}

// --- Y-T Fly ---

/** Face down over a stability ball, the toes on the floor: the arms go from hanging to a Y and to a T. */
private val yTFly = run {
    fun over(hand: (Float) -> V): Body = Body(
        neck = V(0f, 0.58f, 0.3f), hip = V(0f, 0.62f, -0.2f), front = V(0f, -1f, 0f), head = V(0f, 0.6f, 0.5f),
        arms = { side, shoulder -> Arm(shoulder + hand(side), V(side, 0.2f, -0.2f), Grip.DUMBBELL, V(1f, 0f, 0f)) },
        legs = { side, _ -> Leg(V(side * 0.1f, 0.1f, -0.88f), V(0f, -1f, 0f), V(0f, -0.09f, -0.03f)) },
    )
    val hang = over { side -> V(side * 0.02f, -0.5f, 0.06f) }
    val y = over { side -> V(side * 0.38f, 0.05f, 0.5f) }
    val t = over { side -> V(side * 0.62f, 0f, 0.04f) }
    keyed(
        setOf(Muscle.SHOULDERS, Muscle.BACK), 9f,
        listOf(0f to hang, 0.1f to y, 0.22f to hang, 0.3f to y, 0.42f to hang, 0.5f to t, 0.62f to hang, 0.7f to t, 0.82f to hang, 0.9f to hang),
        target = V(0f, 0.4f, 0f), height = 0.6f, zoom = 3.3f, start = 1.2f, swing = 0.8f,
    ) { _, _ -> add(V(0f, SA_BALL, 0.15f), V(0f, SA_BALL, 0.15f), SA_BALL, SA_BALL, SA_BALL_COLOR) }
}

// --- Rocket Launcher Tricep Kickback ---

/** The left foot up on a box, the right leg straight behind, one hand on the knee and the other arm kicking back. */
private val rocketLauncherTricepKickback = run {
    fun lunge(fore: V): Body = upright(
        V(0f, 0.72f, -0.1f), lean = 50f,
        arms = { side, shoulder ->
            if (side > 0f) Arm(V(0.13f, 0.72f, 0.3f), V(1f, 0f, -0.3f), Grip.FIST, V(0f, 0f, 1f))
            else arms(V(0.1f, -0.35f, -0.93f), fore, behind = V(0f, 1f, 0f))(side, shoulder)
        },
        legs = legs(
            foot(0.13f, 0.5f, 0.05f, BOX_TOP + 0.08f),
            tiptoe(-0.13f, -0.7f, 0.1f, 0.05f).let { Leg(it.ankle, V(0f, -0.6f, 1f), it.toe) },
        ),
    )
    val bent = lunge(V(0.05f, -1f, 0f))
    val kicked = lunge(V(0.1f, -0.35f, -0.93f))
    keyed(
        setOf(Muscle.TRICEPS, Muscle.LEGS), 7f,
        listOf(0f to bent, 0.08f to kicked, 0.18f to bent, 0.26f to kicked, 0.36f to bent, 0.5f to bent, 0.58f to kicked, 0.68f to bent, 0.76f to kicked, 0.86f to bent),
        target = V(0f, 0.55f, 0f), height = 0.5f, zoom = 3.5f, start = 1.2f, swing = 0.8f,
    ) { _, _ ->
        add(V(0.13f, BOX_TOP / 2f, 0.5f), V(0.25f, BOX_TOP / 2f, 0.3f), 0f, 0f, SA_BOX_COLOR, SLAB)
    }
}

internal val x2ShouldersArmsScenes = mapOf(
    "Balance Curl" to balanceCurl,
    "Arnold Press" to arnoldPress,
    "Overhead Tricep Pull" to overheadTricepPull,
    "Six Direction Shoulder Fly" to sixDirectionShoulderFly,
    "Crazy Eight" to crazyEight,
    "Y-T Fly" to yTFly,
    "Rocket Launcher Tricep Kickback" to rocketLauncherTricepKickback,
)
