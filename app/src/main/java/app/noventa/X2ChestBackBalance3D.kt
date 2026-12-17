package app.noventa

import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * X2 Chest + Back + Balance in three dimensions: pull-ups of every grip on the bar and push-ups on
 * balls and boxes. The figure looks towards +z; side +1 is its left.
 */

private val CB_BIG_COLOR = Color(0xFF2F6FD0)
private val CB_MED_COLOR = Color(0xFF3B4252)
private val CB_TOWEL_COLOR = Color(0xFFD8DCE4)
private const val CB_BIG = 0.3f
private const val CB_MED = 0.115f
private const val CB_LENGTH = SHIN + THIGH + TORSO

private val CB_PUSH = setOf(Muscle.CHEST, Muscle.TRICEPS, Muscle.SHOULDERS)
private val CB_PULL_ABS = setOf(Muscle.BACK, Muscle.BICEPS, Muscle.ABS)

private fun Parts.cbBall(at: V, radius: Float, color: Color) = add(at, at, radius, radius, color)

// --- Pull-ups ---

/** Three reps from hanging to the chin over the bar, held for a moment at the top. */
private fun reps(period: Float, count: Int = 3, hang: Body, top: Body, muscles: Set<Muscle> = PULL): Scene {
    val keys = (0 until count).flatMap { i ->
        val t = i / count.toFloat()
        val step = 1f / count
        listOf(t to hang, t + 0.1f * step to hang, t + 0.5f * step to top, t + 0.7f * step to top, t + 0.95f * step to hang)
    }
    return keyed(muscles, period, keys, target = V(0f, 1.33f, 0f), height = 0.55f, zoom = 2.95f, start = 2.5f, props = { _, _ -> bar(BAR) })
}

/** Wide overhand grip with the legs open: the arms and the legs make an X. */
private val pullUpX = run {
    fun at(rise: Float, spread: Float) = onTheBar(0.44f, Grip.OVER, 0.7f, 0.15f, rise, spread = spread)
    reps(10f, hang = at(0f, 0.6f), top = at(1f, 0.6f))
}

/** An underhand chin-up; at the top the knees crunch up to the chest. */
private val coreCrunchChinUp = run {
    fun at(rise: Float, tuck: Float) = onTheBar(0.2f, Grip.UNDER, 0.25f, 0.5f, rise, tuck)
    val keys = (0 until 2).flatMap { i ->
        val t = i * 0.5f
        listOf(
            t to at(0f, 0f), t + 0.05f to at(0f, 0f), t + 0.2f to at(1f, 0f), t + 0.28f to at(1f, 1f),
            t + 0.36f to at(1f, 1f), t + 0.42f to at(0.9f, 0f), t + 0.48f to at(0f, 0f),
        )
    }
    keyed(CB_PULL_ABS, 7f, keys, target = V(0f, 1.33f, 0f), height = 0.55f, zoom = 2.95f, start = 2.5f, props = { _, _ -> bar(BAR) })
}

/** Hanging, the legs raised straight out in front while the body is pulled up part way, like a lever. */
private val lever = run {
    fun at(rise: Float, pike: Float) = onTheBar(0.3f, Grip.UNDER, 0.3f, 0.4f, rise, pike = pike)
    val keys = (0 until 2).flatMap { i ->
        val t = i * 0.5f
        listOf(
            t to at(0f, 0f), t + 0.05f to at(0f, 0f), t + 0.15f to at(0.3f, 1f), t + 0.3f to at(0.65f, 1f),
            t + 0.38f to at(0.65f, 1f), t + 0.44f to at(0.2f, 0.5f), t + 0.48f to at(0f, 0f),
        )
    }
    keyed(CB_PULL_ABS, 8f, keys, target = V(0f, 1.33f, 0f), height = 0.55f, zoom = 2.95f, start = 2.5f, props = { _, _ -> bar(BAR) })
}

/** An overhand pull-up where the elbows drive down and back so that the chest comes up to the bar. */
private val chinPullPullUp = run {
    fun at(rise: Float) = onTheBar(0.4f, Grip.OVER, 0.6f, 0.1f, rise)
    reps(10f, hang = at(0f), top = at(1.1f))
}

/** A pull-up with the legs held straight out in front the whole time, the body in an L. */
private val lPullUp = run {
    fun at(rise: Float) = onTheBar(0.3f, Grip.OVER, 0.5f, 0.1f, rise, pike = 1f)
    val keys = (0 until 3).flatMap { i ->
        val t = i / 3f
        listOf(t to at(0f), t + 0.04f to at(0f), t + 0.17f to at(1f), t + 0.24f to at(1f), t + 0.31f to at(0f))
    }
    keyed(CB_PULL_ABS, 11f, keys, target = V(0f, 1.33f, 0f), height = 0.55f, zoom = 2.95f, start = 2.5f, props = { _, _ -> bar(BAR) })
}

/** The same body with the leg on [side] driven up with the knee bent, the other left hanging, as in a pole vault. */
private fun kneeDrive(base: Body, side: Float): Body = Body(
    base.neck, base.hip, base.front, base.head, base.arms,
    legs = { s, joint ->
        if (s == side) Leg(joint + V(s * 0.03f, -0.22f, 0.3f), V(0f, 1f, 0.4f), V(0f, -0.1f, -0.04f)) else base.legs(s, joint)
    },
    hips = base.hips, resting = base.resting,
)

/** A pull-up with one knee driven up to the chest like a vaulter, and the other leg hanging; then the other knee. */
private val vaulterPullUp = run {
    fun at(rise: Float) = onTheBar(0.4f, Grip.OVER, 0.6f, 0.1f, rise)
    val keys = (0 until 4).flatMap { i ->
        val side = if (i % 2 == 0) 1f else -1f
        val t = i / 4f
        listOf(
            t to at(0f), t + 0.03f to at(0f), t + 0.1f to kneeDrive(at(0.4f), side), t + 0.16f to kneeDrive(at(1f), side),
            t + 0.2f to kneeDrive(at(1f), side), t + 0.24f to at(0f),
        )
    }
    keyed(PULL, 12f, keys, target = V(0f, 1.33f, 0f), height = 0.55f, zoom = 2.95f, start = 2.5f, props = { _, _ -> bar(BAR) })
}

/** A pull-up; at the top the legs swing out wide and come back in before the body goes down. */
private val inAndOutPullUp = run {
    fun at(rise: Float, spread: Float) = onTheBar(0.4f, Grip.OVER, 0.6f, 0.1f, rise, spread = spread)
    val keys = (0 until 2).flatMap { i ->
        val t = i * 0.5f
        listOf(
            t to at(0f, 0f), t + 0.05f to at(0f, 0f), t + 0.2f to at(1f, 0f), t + 0.27f to at(1f, 0.7f),
            t + 0.34f to at(1f, 0f), t + 0.46f to at(0f, 0f),
        )
    }
    keyed(PULL, 8f, keys, target = V(0f, 1.33f, 0f), height = 0.55f, zoom = 2.95f, start = 2.5f, props = { _, _ -> bar(BAR) })
}

private fun gripPull(apart: Float, grip: Grip, wide: Float, forward: Float): Scene {
    fun at(rise: Float) = onTheBar(apart, grip, wide, forward, rise)
    return reps(10f, hang = at(0f), top = at(1f))
}

private val wideHandGrip = gripPull(0.44f, Grip.OVER, 0.7f, 0.15f)
private val palmToPalmGrip = gripPull(0.1f, Grip.FIST, 0.25f, 0.4f)
private val overhandClose = gripPull(0.09f, Grip.OVER, 0.2f, 0.3f)
private val chinUpGrip = gripPull(0.18f, Grip.UNDER, 0.25f, 0.5f)

/** A pull-up wider than the usual wide grip. */
private val doubleWidePullUp = gripPull(0.64f, Grip.OVER, 0.85f, 0.1f)

/** A pull-up on two towels thrown over the bar, held with the palms facing each other. */
private val towelPullUp = run {
    fun at(rise: Float) = onTheBar(0.12f, Grip.FIST, 0.25f, 0.3f, rise)
    val hang = at(0f)
    val top = at(1f)
    val keys = (0 until 3).flatMap { i ->
        val t = i / 3f
        listOf(t to hang, t + 0.03f to hang, t + 0.17f to top, t + 0.23f to top, t + 0.31f to hang)
    }
    keyed(PULL, 11f, keys, target = V(0f, 1.33f, 0f), height = 0.55f, zoom = 2.95f, start = 2.5f) { _, _ ->
        bar(BAR)
        listOf(-0.12f, 0.12f).forEach { x ->
            add(V(x, BAR - 0.35f, 0.0f), V(0.05f, 0.35f, 0.008f), 0f, 0f, CB_TOWEL_COLOR, SLAB)
        }
    }
}

// --- Push-ups ---

/** Hands on two medicine balls and each foot on another one, down and up. */
private val fourBallPushUp = run {
    val lift = 2f * CB_MED
    fun planked(height: Float) = plank(
        height, apart = 0.2f, ankle = 0.13f + lift,
        arms = { side, _ -> Arm(V(side * 0.2f, PALM + lift, 0.47f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
        legs = { side, _ -> Leg(V(side * 0.12f, 0.13f + lift, TOES), V(0f, -0.9f, 0.4f), V(0f, -0.09f, 0.03f)) },
    )
    val top = planked(0.88f)
    val low = planked(0.5f)
    keyed(
        CB_PUSH, 7f,
        listOf(0f to top, 0.05f to top, 0.17f to low, 0.24f to low, 0.36f to top, 0.45f to top, 0.57f to low, 0.64f to low, 0.76f to top, 0.9f to top),
        target = V(0f, 0.55f, -0.1f), height = 0.7f, zoom = 4.2f, start = 1.2f, swing = 0.7f,
    ) { _, _ ->
        listOf(-0.2f, 0.2f).forEach { cbBall(V(it, CB_MED, 0.47f), CB_MED, CB_MED_COLOR) }
        listOf(-0.12f, 0.12f).forEach { cbBall(V(it, CB_MED, TOES - 0.02f), CB_MED, CB_MED_COLOR) }
    }
}

/** The hands on two medicine balls and the feet on a third: the body goes down, and at the top the hands leave the balls. */
private val threeBallPlyoPushUp = run {
    val lift = 2f * CB_MED
    fun planked(height: Float, hands: Float = 0f) = plank(
        height, apart = 0.2f, ankle = 0.13f + lift,
        arms = { side, _ -> Arm(V(side * 0.2f, PALM + lift + hands, 0.47f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
        legs = { side, _ -> Leg(V(side * 0.08f, 0.13f + lift, TOES), V(0f, -0.9f, 0.4f), V(0f, -0.09f, 0.03f)) },
    )
    val top = planked(0.88f)
    val low = planked(0.5f)
    val air = planked(1.0f, 0.1f)
    keyed(
        CB_PUSH, 4f,
        listOf(0f to top, 0.1f to low, 0.2f to low, 0.32f to air, 0.42f to top, 0.55f to low, 0.65f to low, 0.77f to air, 0.87f to top),
        target = V(0f, 0.55f, -0.1f), height = 0.7f, zoom = 4.2f, start = 1.2f, swing = 0.7f,
    ) { _, _ ->
        listOf(-0.2f, 0.2f).forEach { cbBall(V(it, CB_MED, 0.47f), CB_MED, CB_MED_COLOR) }
        cbBall(V(0f, CB_MED, TOES - 0.02f), CB_MED, CB_MED_COLOR)
    }
}

/**
 * A push-up with the hands on two medicine balls and one foot on top of a stability ball, the other leg
 * held out straight behind; halfway through, the legs change.
 */
private val impossiblePossible = run {
    val lift = 2f * CB_MED
    val ankle = 2f * CB_BIG + 0.06f
    fun planked(height: Float, raised: Float): Body {
        val sine = ((height - ankle) / CB_LENGTH).coerceIn(-1f, 1f)
        val up = V(0f, sine, sqrt(1f - sine * sine))
        val back = V(0f, -up.y, -up.z)
        val front = V(0f, -up.z, up.y)
        val heel = V(0f, ankle, TOES)
        val neck = heel + up * CB_LENGTH
        val hip = neck - up * TORSO
        val rise = rad(22f)
        val way = back * cos(rise) + V(0f, 1f, 0f) * sin(rise)
        return Body(
            neck, hip, front, neck + up * 0.2f - front * 0.05f,
            arms = { side, _ -> Arm(V(side * 0.25f, PALM + lift, 0.47f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
            legs = { side, _ ->
                if (side == raised) Leg(hip + way * (THIGH + SHIN), front, V(0f, -0.09f, 0.03f))
                else Leg(V(0f, ankle, TOES), front, V(0f, -0.09f, 0.03f))
            },
        )
    }
    val topA = planked(0.9f, 1f)
    val lowA = planked(0.62f, 1f)
    val topB = planked(0.9f, -1f)
    val lowB = planked(0.62f, -1f)
    keyed(
        CB_PUSH, 8f,
        listOf(0f to topA, 0.05f to topA, 0.16f to lowA, 0.22f to lowA, 0.34f to topA, 0.45f to topA, 0.5f to topB, 0.55f to topB, 0.66f to lowB, 0.72f to lowB, 0.84f to topB, 0.94f to topB),
        target = V(0f, 0.6f, -0.1f), height = 0.8f, zoom = 3.6f, start = 1.2f, swing = 0.7f,
    ) { _, _ ->
        listOf(-0.25f, 0.25f).forEach { cbBall(V(it, CB_MED, 0.47f), CB_MED, CB_MED_COLOR) }
        cbBall(V(0f, CB_BIG, TOES), CB_BIG, CB_BIG_COLOR)
    }
}

/** The hands on a stability ball and the feet on a box, down and up; then the same with one foot lifted off the box. */
private val elevatedStabilityBallPushUp = run {
    val ballTop = 2f * CB_BIG
    val ankle = 0.13f + BOX_TOP
    fun on(height: Float, lifted: Float = 0f) = plank(
        height, apart = 0.15f, ankle = ankle,
        arms = { side, _ -> Arm(V(side * 0.14f, ballTop + PALM, 0.47f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
        legs = { side, _ -> Leg(V(side * 0.09f, ankle + (if (side == 1f) lifted else 0f), TOES), V(0f, -0.9f, 0.4f), V(0f, -0.09f, 0.03f)) },
    )
    val top = on(1.0f)
    val low = on(0.8f)
    val topL = on(1.0f, 0.22f)
    val lowL = on(0.8f, 0.22f)
    keyed(
        CB_PUSH, 7f,
        listOf(0f to top, 0.05f to top, 0.15f to low, 0.22f to low, 0.32f to top, 0.45f to top, 0.52f to topL, 0.6f to lowL, 0.68f to lowL, 0.8f to topL, 0.9f to topL),
        target = V(0f, 0.6f, 0f), height = 0.8f, zoom = 3.4f, start = 1.3f, swing = 0.7f,
    ) { _, _ ->
        cbBall(V(0f, CB_BIG, 0.47f), CB_BIG, CB_BIG_COLOR)
        add(V(0f, BOX_TOP / 2f, TOES + 0.02f), V(0.22f, BOX_TOP / 2f, 0.22f), 0f, 0f, SA_BOX_COLOR, SLAB)
    }
}

/** Down to the floor, the arms slide forward one at a time as in a swimming stroke, then back and up. */
private val swimmersPushUp = run {
    val low = 0.23f
    fun at(height: Float, reachSide: Float = 0f, reach: Float = 0f): Body = plank(
        height,
        arms = { side, _ ->
            val z = if (side == reachSide) 0.47f + 0.53f * reach else 0.47f
            Arm(V(side * 0.29f, PALM + (if (side == reachSide) 0.03f * reach else 0f), z), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f))
        },
    )
    val top = at(0.62f)
    val down = at(low)
    keyed(
        CB_PUSH, 9f,
        listOf(
            0f to top, 0.05f to top, 0.15f to down, 0.2f to down,
            0.3f to at(low, 1f, 1f), 0.4f to down,
            0.5f to at(low, -1f, 1f), 0.6f to down, 0.66f to down,
            0.78f to top, 0.9f to top,
        ),
        target = V(0f, 0.32f, 0.2f), height = 1.1f, zoom = 5f, start = 1.2f, swing = 0.7f,
    )
}

/** A push-up with the hands twice as wide as the shoulders. */
private val doubleWidePushUp = run {
    fun at(height: Float) = plank(height, apart = 0.58f)
    val top = at(0.62f)
    val low = at(0.25f)
    keyed(
        CB_PUSH, 6f,
        listOf(0f to top, 0.05f to top, 0.2f to low, 0.3f to low, 0.45f to top, 0.55f to top, 0.7f to low, 0.8f to low, 0.95f to top),
        target = V(0f, 0.32f, 0.02f), height = 1.1f, zoom = 5.4f, start = 1f,
    )
}

/** A push-up with each hand on a medicine ball; at the top the hands leave the balls. */
private val medBallPlyoPushUp = run {
    val lift = 2f * CB_MED
    fun planked(height: Float, hands: Float = 0f) = plank(
        height, apart = 0.27f,
        arms = { side, _ -> Arm(V(side * 0.27f, PALM + lift + hands, 0.47f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
    )
    val top = planked(0.8f)
    val low = planked(0.5f)
    val air = planked(0.95f, 0.1f)
    keyed(
        CB_PUSH, 4f,
        listOf(0f to top, 0.1f to low, 0.2f to low, 0.32f to air, 0.42f to top, 0.55f to low, 0.65f to low, 0.77f to air, 0.87f to top),
        target = V(0f, 0.5f, 0f), height = 0.7f, zoom = 3.9f, start = 1.0f, swing = 0.7f,
    ) { _, _ ->
        listOf(-0.27f, 0.27f).forEach { cbBall(V(it, CB_MED, 0.47f), CB_MED, CB_MED_COLOR) }
    }
}

internal val x2ChestBackBalanceScenes = mapOf(
    "Pull-Up X" to pullUpX,
    "Plyo Stability Ball Push-Up" to x2TotalBodyScenes.getValue("Boing Push-Up"),
    "Core Crunch Chin-Up" to coreCrunchChinUp,
    "Push-Up Side Arm Balance" to x2TotalBodyScenes.getValue("Push-Up Side Arm Balance"),
    "Lever" to lever,
    "4-Ball Push-Up" to fourBallPushUp,
    "Chin Pull, Chin-Up" to x2BaseBackScenes.getValue("Chin Pull"),
    "Chin Pull, Pull-Up" to chinPullPullUp,
    "The Impossible/Possible" to impossiblePossible,
    "\"L\" Pull-Up" to lPullUp,
    "3-Ball Plyo Push-Up" to threeBallPlyoPushUp,
    "Vaulter Pull-Up" to vaulterPullUp,
    "Elevated Stability Ball Push-Up" to elevatedStabilityBallPushUp,
    "In & Out Pull-Up" to inAndOutPullUp,
    "Swimmer's Push-Up" to swimmersPushUp,
    "4-Grip Pull-Up, Wide Hand Grip" to wideHandGrip,
    "4-Grip Pull-Up, Palm to Palm Grip" to palmToPalmGrip,
    "4-Grip Pull-Up, Overhand Close Pull-Up" to overhandClose,
    "4-Grip Pull-Up, Chin-Up" to chinUpGrip,
    "Double Wide Push-Up" to doubleWidePushUp,
    "Double Wide Pull-Up" to doubleWidePullUp,
    "Chattarocker" to x2ChestShouldersTrisScenes.getValue("Chattarocker Push-Up"),
    "Towel Pull-Up" to towelPullUp,
    "Med Ball Plyo Push-Up" to medBallPlyoPushUp,
)
