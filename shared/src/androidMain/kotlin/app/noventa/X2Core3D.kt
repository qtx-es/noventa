package app.noventa

import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.sin

/*
 * X2 Core in three dimensions, as done in the video. The figure looks towards +z;
 * side +1 is its left.
 */

private val CORE = setOf(Muscle.ABS)
private val CORE_PUSH = setOf(Muscle.ABS, Muscle.CHEST)

private fun floor(
    muscles: Set<Muscle>,
    period: Float,
    keys: List<Pair<Float, Body>>,
    zoom: Float = 5f,
    start: Float = 1f,
    props: Parts.(Float, Body) -> Unit = { _, _ -> },
) = keyed(muscles, period, keys, target = V(0f, 0.32f, 0f), height = 1.2f, zoom = zoom, start = start, props = props)

/** On the forearms, the elbows under the shoulders and the palms flat ahead of them. */
private fun forearms(
    height: Float = 0.37f,
    legs: ((side: Float, joint: V) -> Leg)? = null,
) = plank(
    height,
    arms = { side, shoulder ->
        Arm(V(side * 0.2f, PALM, shoulder.z + 0.31f), V(side * 0.05f, -0.5f, -1f), Grip.FLOOR, V(0f, 0f, 1f))
    },
    legs = legs,
)

/**
 * The legs of the plank, with one knee driven in towards the elbow of its side and the foot lifted
 * behind it. The knee cannot swing down through the floor: it sweeps out to the side first, which
 * is where its bend points while the foot is still back, and ends up ahead, beside the elbow.
 */
private fun kneeIn(lifted: Float): (Float, V) -> Leg = { side, _ ->
    val toe = V(0f, -0.09f, 0.03f)
    if (side == lifted) Leg(V(side * 0.25f, 0.30f, HIP_Z - 0.05f), V(side * 0.3f, 0.1f, 1f), toe)
    else Leg(V(side * 0.09f, 0.13f, TOES), V(side, 0.25f, 0f), toe)
}

private val HIP_Z = forearms().hip.z

/** The plank on the forearms, then a knee in and out, first one and then the other. */
private val sphinxPlankCrunch = run {
    val plain = forearms(legs = kneeIn(0f))
    fun crunch(side: Float) = forearms(legs = kneeIn(side))
    floor(
        CORE, 3.6f,
        listOf(0f to plain, 0.08f to plain, 0.24f to crunch(1f), 0.34f to crunch(1f), 0.5f to plain, 0.58f to plain, 0.74f to crunch(-1f), 0.84f to crunch(-1f)),
        start = 1.2f,
    )
}

private val CORE_LEGS = setOf(Muscle.ABS, Muscle.LEGS)

/** Fists at the chin, the elbows down and together. */
private val GUARD = arms(V(0.12f, -0.9f, 0.45f), V(-0.2f, 0.45f, 0.87f), behind = V(1f, 0f, -0.3f), grip = Grip.FIST)

/**
 * Warrior 3: all the weight on the left foot, the trunk and the right leg level with the floor
 * and the arms out ahead. Then the trunk comes up and the right knee drives in to the elbows,
 * and it goes back out.
 */
private val warrior3CrossCrunch = run {
    val stance = foot(0.1f, 0f)
    fun at(lean: Float, free: Leg, arms: (Float, V) -> Arm) =
        upright(V(0f, 0.89f, 0f), lean = lean, arms = arms, legs = { side, _ -> if (side > 0) stance else free })

    val reach: (Float, V) -> Arm = { side, _ -> Arm(V(side * 0.05f, 0.89f, 1.1f), V(side, 0.3f, 0f), Grip.FIST, V(0f, 0f, 1f)) }
    val warrior = at(90f, Leg(V(-0.1f, 0.89f, -0.815f), V(0f, -0.3f, 1f), V(0f, -0.09f, 0.03f)), reach)
    val crunch = at(14f, Leg(V(-0.05f, 0.6f, 0.25f), V(0f, 0.2f, 1f), V(0f, -0.09f, 0.03f)), GUARD)
    keyed(
        CORE_LEGS, 4.2f,
        listOf(0f to warrior, 0.12f to warrior, 0.42f to crunch, 0.55f to crunch, 0.85f to warrior),
        target = V(0f, 0.75f, 0.1f), height = 0.5f, zoom = 3.4f, start = 1.5f, swing = 0.55f,
    )
}

/** Hands flat on the floor [z] ahead, the elbows out and back. */
private fun handsOn(z: Float, apart: Float = 0.2f): (Float, V) -> Arm = { side, _ ->
    Arm(V(side * apart, PALM, z), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f))
}

/**
 * From standing, down into a crouch with the hands on the floor, the hands walked out ahead with
 * the feet where they were, down on to the forearms, and all the way back to standing tall with
 * the arms up. The feet stay put, so the body is drawn about them.
 */
private val singleLegWalkOut = run {
    val feet = feet(0.1f, TOES)
    val stand = upright(V(0f, 0.89f, TOES), arms = hanging(Grip.FIST), legs = feet)
    val crouch = upright(V(0f, 0.5f, TOES - 0.25f), lean = 80f, arms = handsOn(TOES + 0.45f), legs = feet)
    val pike = upright(V(0f, 0.85f, -0.6f), lean = 125f, arms = handsOn(0.15f), legs = feet)
    val hands = plank(0.62f)
    val forearms = forearms()
    val reach = upright(
        V(0f, 0.89f, TOES),
        arms = arms(V(0.2f, 1f, 0.1f), V(0.05f, 1f, 0f), grip = Grip.FIST),
        legs = feet,
    )
    keyed(
        CORE_LEGS, 12f,
        listOf(
            0f to stand, 0.04f to stand, 0.12f to crouch, 0.2f to crouch, 0.3f to pike, 0.4f to hands, 0.48f to forearms,
            0.56f to forearms, 0.64f to hands, 0.73f to pike, 0.82f to crouch, 0.9f to reach, 0.96f to reach,
        ),
        target = V(0f, 0.5f, -0.1f), height = 0.9f, zoom = 3.4f, start = 1.5f, swing = 0.6f,
    )
}

/**
 * Half Angel: a side plank on the bottom hand, the body one straight diagonal from the stacked
 * feet to the shoulder. The top arm and top leg open together like a jumping jack on its side:
 * the arm from the hip, up past the vertical to overhead, the leg lifting off the bottom one.
 */
private val halfAngel = run {
    val side = 1f
    val length = SHIN + THIGH + TORSO
    val sine = (0.78f - 0.1f) / length
    val up = V(0f, sine, kotlin.math.sqrt(1f - sine * sine))
    val front = V(-side, 0f, 0f)
    val neck = V(0f, 0.1f, TOES) + up * length
    val hip = neck - up * TORSO
    val feetWay = V(0f, -up.y, -up.z)
    val above = V(0f, up.z, -up.y)
    fun pose(arm: Float, leg: Float): Body {
        // arm: 0 along the body at the hip, 90 vertical, 180 overhead past the head.
        val a = rad(arm)
        val free = feetWay * (0.7f * cos(a)) + above * (0.7f * sin(a))
        val l = rad(leg)
        val way = feetWay * cos(l) + above * sin(l)
        return Body(
            neck, hip, front, neck + up * 0.2f,
            arms = { s, shoulder ->
                if (s != side) Arm(shoulder + free, V(0f, 0.2f, -1f), Grip.FIST, free)
                else Arm(V(-side * 0.04f, PALM, neck.z), V(0f, 0.2f, -1f), Grip.FLOOR, V(-side, 0f, 0.3f))
            },
            legs = { s, _ ->
                if (s != side) Leg(hip + way * (THIGH + SHIN), front, V(-side * 0.09f, 0.02f, 0f))
                else Leg(V(0f, 0.1f, TOES), front, V(-side * 0.09f, -0.02f, 0f))
            },
        )
    }
    // Sampled along the arc: between two far-apart keys the hand would cut the chord and fold the elbow.
    fun open(t: Float): Float = when {
        t < 0.2f -> 0f
        t < 0.52f -> ease((t - 0.2f) / 0.32f)
        t < 0.62f -> 1f
        t < 0.92f -> 1f - ease((t - 0.62f) / 0.3f)
        else -> 0f
    }
    val keys = (0..25).map { i ->
        val t = i / 25f
        t to pose(8f + 160f * open(t), 52f * open(t))
    }
    keyed(
        setOf(Muscle.ABS, Muscle.LEGS), 4f, keys,
        target = V(0f, 0.45f, 0f), height = 0.5f, zoom = 4.3f, start = 1.57f, swing = 0.45f,
    )
}

/** On the back or sitting, the head towards -z: the trunk [angle] degrees up from the floor (below 0, rolled on to the shoulders). */
private fun reclined(angle: Float, hip: V, hands: (side: Float, shoulder: V) -> Arm, legs: (side: Float, joint: V) -> Leg): Body {
    val a = rad(angle)
    val up = V(0f, sin(a), -cos(a))
    val face = V(0f, cos(a), sin(a))
    val neck = hip + up * TORSO
    val head = if (angle < 0f) neck + V(0f, 0.045f, -0.19f) else neck + up * 0.19f + face * 0.045f
    return Body(neck, hip, face, head, hands, legs)
}

/**
 * Roller Boat: rocking from lying on the back with the knees in and the hands on the shins,
 * up to sitting with the knees bent, then to a V with the legs straight, and back.
 */
private val rollerBoat = run {
    val shins = { side: Float, y: Float, z: Float -> Arm(V(side * 0.14f, y, z), V(side, 0.3f, 0f), Grip.FIST, V(0f, 0f, 1f)) }
    val tucked = reclined(
        -20f, V(0f, 0.3f, 0f),
        { side, _ -> shins(side, 0.5f, -0.02f) },
        { side, _ -> Leg(V(side * 0.09f, 0.55f, 0.3f), V(0f, 1f, 0.3f), V(0f, -0.02f, 0.09f)) },
    )
    val sitting = reclined(
        50f, V(0f, 0.125f, 0f),
        { side, _ -> shins(side, 0.45f, 0.3f) },
        { side, _ -> Leg(V(side * 0.09f, 0.3f, 0.6f), V(0f, 1f, 0f), V(0f, -0.02f, 0.09f)) },
    )
    val e = rad(40f)
    val vee = reclined(
        55f, V(0f, 0.125f, 0f),
        { side, _ -> shins(side, 0.62f, 0.3f) },
        { side, joint -> Leg(V(side * 0.09f, joint.y + sin(e) * 0.82f, cos(e) * 0.82f), V(0f, cos(e), -sin(e)), V(0f, 0.02f, 0.09f)) },
    )
    floor(
        CORE, 3.6f,
        listOf(0f to tucked, 0.08f to tucked, 0.28f to sitting, 0.42f to vee, 0.54f to vee, 0.7f to sitting, 0.88f to tucked),
        start = 1.4f,
    )
}

private const val BALL = 0.115f

/** A push-up position with one hand up on the ball [onBall] (-1, 0 or 1 for the side, or none): both on the floor if 0. */
private fun onTheBall(height: Float, onBall: Float) = plank(
    height,
    arms = { side, _ ->
        val lift = if (side == onBall) 2f * BALL else 0f
        Arm(V(side * 0.27f, PALM + lift, 0.47f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f))
    },
)

/**
 * 3 Speed Med Ball Push-Up: a push-up with one hand on the ball, then the ball is rolled across
 * to the other hand and the next one is done from that side; slow, then faster.
 */
private val medBallPushUp = run {
    fun up(side: Float) = onTheBall(0.62f, side)
    fun down(side: Float) = onTheBall(0.33f, side)
    val across = onTheBall(0.62f, 0f)
    val keys = listOf(
        0f to up(1f), 0.1f to down(1f), 0.2f to up(1f), 0.3f to down(1f), 0.4f to up(1f),
        0.5f to across, 0.55f to up(-1f), 0.65f to down(-1f), 0.75f to up(-1f), 0.85f to down(-1f), 0.95f to up(-1f),
    )
    floor(CORE_PUSH, 8f, keys, start = 1.3f, props = { x, _ ->
        val at = when {
            x < 0.42f -> 0.27f
            x < 0.55f -> mix(0.27f, -0.27f, ease((x - 0.42f) / 0.13f))
            else -> -0.27f
        }
        add(V(at, BALL, 0.47f), V(at, BALL, 0.47f), BALL, BALL, Color(0xFF2B2F38))
    })
}

/**
 * One Leg Lateral Leap Squat: from the left foot, a leap to the side on to the right foot, landing
 * in a squat with the left leg trailing behind and the opposite hand reaching down; then back.
 */
private val lateralLeapSquat = run {
    fun land(x: Float, stance: Float, squat: Float) = upright(
        V(x, 0.89f - squat, 0f), lean = 12f + squat * 80f,
        arms = { side, shoulder ->
            val free = if (side == stance) V(-side * 0.05f, -0.05f, -0.5f) else V(-stance * 0.12f, -0.55f + squat * 0.4f, 0.28f)
            Arm(shoulder + free, V(side, 0.2f, -0.5f), Grip.FIST, free)
        },
        legs = { side, _ ->
            if (side == stance) foot(x, 0f)
            else Leg(V(x - stance * 0.28f, 0.22f + squat * 0.1f, -0.32f), V(0f, -0.3f, 1f), V(0f, -0.09f, 0.03f))
        },
    )
    val left = land(0.4f, 1f, 0.2f)
    val right = land(-0.4f, -1f, 0.2f)
    val air = upright(
        V(0f, 0.97f, 0f), lean = 15f,
        arms = hanging(Grip.FIST),
        legs = { side, _ -> Leg(V(side * 0.15f, 0.3f, -0.05f), V(0f, -0.3f, 1f), V(0f, -0.09f, 0.03f)) },
    )
    keyed(
        CORE_LEGS, 3.2f,
        listOf(0f to left, 0.1f to left, 0.25f to air, 0.38f to right, 0.55f to right, 0.7f to air, 0.85f to left),
        target = V(0f, 0.8f, 0f), height = 0.8f, zoom = 3.3f, start = 1.2f,
    )
}

private val ballColor = Color(0xFF2F58B5)

/**
 * Core Circle: a forearm plank with the forearms on a stability ball, stirring it round in small
 * circles. The feet stay on the floor, so the trunk slopes steeply up to the ball.
 */
private val coreCircles = run {
    val neckZ = plank(0.9f).neck.z
    val ballZ = neckZ + 0.12f
    fun at(angle: Float): Body {
        val cx = 0.09f * cos(angle)
        val cz = 0.09f * sin(angle)
        return plank(
            0.9f,
            arms = { side, shoulder ->
                Arm(V(side * 0.1f + cx, 0.6f, shoulder.z + 0.3f + cz), V(side * 0.05f, -0.5f, -1f), Grip.FLOOR, V(0f, 0f, 1f))
            },
        )
    }
    val turns = 8
    val keys = (0..turns).map { it / turns.toFloat() to at(it * 2f * 3.14159f / turns) }
    floor(CORE, 5f, keys, zoom = 4.4f, start = 1.2f, props = { _, _ ->
        add(V(0f, 0.325f, ballZ), V(0f, 0.325f, ballZ), 0.325f, 0.325f, ballColor)
    })
}

/**
 * Holmsen Screamer Lunge: down into a lunge, then a jump driving the back knee up and through
 * with the arms flung overhead, landing in the lunge with the other leg in front.
 */
private val holmsenScreamerLunge = run {
    fun lunge(front: Float) = upright(
        V(0f, 0.6f, 0.05f), lean = 14f,
        arms = { side, shoulder ->
            // The arm opposite the front leg reaches ahead and up; the other goes back.
            val free = if (side == front) V(0f, -0.1f, -0.5f) else V(0f, 0.2f, 0.55f)
            Arm(shoulder + free, V(side, 0.2f, -0.5f), Grip.FIST, free)
        },
        legs = { side, _ ->
            if (side == front) Leg(V(side * 0.1f, 0.08f, 0.62f), V(0f, 0.3f, 1f), V(0f, -0.04f, 0.13f))
            else Leg(V(side * 0.1f, 0.14f, -0.66f), V(0f, 0.2f, 1f), V(0f, -0.09f, -0.04f))
        },
    )
    fun jump(knee: Float) = upright(
        V(0f, 1.0f, 0.05f), lean = 4f,
        arms = { side, shoulder ->
            val free = V(side * 0.12f, 0.58f, 0.2f)
            Arm(shoulder + free, V(side, 0.2f, -0.5f), Grip.FIST, free)
        },
        legs = { side, _ ->
            if (side == knee) Leg(V(side * 0.1f, 0.62f, 0.38f), V(0f, 0.2f, 1f), V(0f, -0.09f, 0.03f))
            else Leg(V(side * 0.1f, 0.2f, 0f), V(0f, 0.2f, 1f), V(0f, -0.09f, 0.03f))
        },
    )
    keyed(
        CORE_LEGS, 4.4f,
        listOf(0f to lunge(1f), 0.1f to lunge(1f), 0.22f to jump(-1f), 0.36f to lunge(-1f), 0.58f to lunge(-1f), 0.72f to jump(1f), 0.86f to lunge(1f)),
        target = V(0f, 0.65f, 0f), height = 0.7f, zoom = 3.4f, start = 1.4f, swing = 0.55f,
    )
}

private val medBallColor = Color(0xFF4F78C8)

/** The ball held against the chest, the elbows bent round it. */
private fun hugging(up: V, front: V): (Float, V) -> Arm = { side, shoulder ->
    Arm(shoulder - up * 0.27f + front * 0.3f + V(side * 0.07f, 0f, 0f), V(side, -0.4f, -0.2f), Grip.FIST, V(-side, 0f, 0f))
}

/**
 * Med Ball Dreya Roll: from a deep squat, down to sit and roll back, tucked, on to the upper back
 * with the knees to the chest, and forward again to the squat and up in a jump; the ball is hugged
 * to the chest all the way. The trunk is leaned back with a negative lean.
 */
private val medBallDreyaRoll = run {
    fun hugged(lean: Float): (Float, V) -> Arm {
        val a = rad(lean)
        val up = V(0f, cos(a), sin(a))
        val front = V(0f, -sin(a), cos(a))
        return hugging(up, front)
    }
    val flat = feet(0.1f, 0.05f, out = 0f)
    val stand = upright(V(0f, 0.89f, 0f), arms = hugged(0f), legs = feet(0.1f, 0f, out = 0f))
    val squat = upright(V(0f, 0.3f, -0.17f), lean = 36f, arms = hugged(36f), legs = flat)
    val sit = upright(V(0f, 0.13f, -0.42f), lean = -38f, arms = hugged(-38f), legs = flat)
    // Lying and rolled: the upper back is on the floor (neck at the height of a shoulder resting on it).
    val lying = upright(
        V(0f, 0.17f, -0.5f), lean = -98f, head = V(0f, 0.15f, -1.15f), arms = hugged(-98f),
        legs = { side, _ -> Leg(V(side * 0.1f, 0.62f, -0.22f), V(0f, 0.5f, -1f), V(0f, 0.1f, 0.05f)) },
    )
    val rolled = upright(
        V(0f, 0.52f, -0.55f), lean = -140f, head = V(0f, 0.15f, -0.98f), arms = hugged(-140f),
        legs = { side, _ -> Leg(V(side * 0.1f, 1.0f, -0.28f), V(0f, 0.5f, -1f), V(0f, 0.1f, 0.05f)) },
    )
    val jump = upright(
        V(0f, 1.18f, 0f), arms = hugged(0f),
        legs = { side, _ -> Leg(V(side * 0.1f, 0.38f, 0f), V(0f, 0f, 1f), V(0f, -0.11f, 0.07f)) },
    )
    keyed(
        CORE_LEGS, 6f,
        listOf(0f to stand, 0.1f to squat, 0.18f to sit, 0.26f to lying, 0.36f to rolled, 0.44f to rolled, 0.52f to lying, 0.6f to sit, 0.68f to squat, 0.8f to jump, 0.92f to stand),
        target = V(0f, 0.7f, -0.3f), height = 0.5f, zoom = 3.3f, start = 1.57f, swing = 0.5f,
        props = { _, body ->
            val up = (body.neck - body.hip).unit()
            val at = body.neck - up * 0.27f + body.front * 0.3f
            add(at, at, 0.12f, 0.12f, medBallColor)
        },
    )
}

/** A stability ball, the big one, on the floor or in the hands: [at] is its middle. */
private const val BIG_BALL = 0.3f

/**
 * Plank Burpee on Stability Ball: hands on the ball in a plank, the feet jumped in, up to standing
 * with the ball lifted overhead, and the same way back down to the plank.
 */
private val plankBurpeeOnBall = run {
    val ballZ = plank(0.88f).neck.z + 0.05f
    val onFloor = V(0f, BIG_BALL, ballZ)
    val chest = V(0f, 1.12f, ballZ - 0.2f)
    val over = V(0f, 2.0f, ballZ - 0.5f)
    fun hands(at: V, top: Boolean): (Float, V) -> Arm = { side, _ ->
        if (top) Arm(at + V(side * 0.12f, BIG_BALL, 0f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f))
        else Arm(at + V(side * BIG_BALL, 0f, 0f), V(side, 0f, -0.3f), Grip.FIST, V(0f, 0f, 1f))
    }
    val plankPose = plank(0.88f, arms = hands(onFloor, true))
    val squatPose = upright(V(0f, 0.45f, ballZ - 0.42f), lean = 62f, arms = hands(onFloor, true), legs = feet(0.1f, ballZ - 0.42f, out = 0f))
    val chestPose = upright(V(0f, 0.89f, ballZ - 0.55f), lean = 8f, arms = hands(chest, false), legs = feet(0.1f, ballZ - 0.55f, out = 0f))
    val overPose = upright(
        V(0f, 0.89f, ballZ - 0.55f), arms = hands(over, false),
        legs = { side, _ -> tiptoe(side * 0.1f, ballZ - 0.55f, 0.07f, 0f) },
    )
    val at = listOf(0f, 0.1f, 0.22f, 0.36f, 0.5f, 0.62f, 0.76f, 0.9f)
    val bodies = listOf(plankPose, squatPose, chestPose, overPose, overPose, chestPose, squatPose, plankPose)
    val balls = listOf(onFloor, onFloor, chest, over, over, chest, onFloor, onFloor)
    keyed(
        CORE_PUSH, 7f, at.zip(bodies),
        target = V(0f, 0.9f, ballZ - 0.3f), height = 1.5f, zoom = 3.2f, start = 1.3f, swing = 0.6f,
        props = { x, _ ->
            var i = 0
            while (i < at.size - 2 && x >= at[i + 1]) i++
            val t = ((x - at[i]) / (at[i + 1] - at[i])).coerceIn(0f, 1f)
            val c = mix(balls[i], balls[i + 1], ease(t))
            add(c, c, BIG_BALL, BIG_BALL, ballColor)
        },
    )
}

/**
 * Banana Ball Switch Crunch: lying in a banana with the ball in the hands overhead, up into a V
 * to pass it to the feet, then back down with the ball between the ankles; and the same again to
 * pass it back.
 */
private val bananaBallSwitchCrunch = run {
    val radius = 0.2f
    fun straightLegs(elevation: Float): (Float, V) -> Leg = { side, joint ->
        val e = rad(elevation)
        Leg(V(side * 0.09f, joint.y + sin(e) * 0.82f, joint.z + cos(e) * 0.82f), V(0f, cos(e), -sin(e)), V(0f, 0.02f, 0.09f))
    }
    val hip = V(0f, 0.125f, 0f)
    val overhead = { side: Float, shoulder: V -> Arm(shoulder + V(side * 0.12f, 0.06f, -0.6f), V(side, 0.3f, 0f), Grip.FIST, V(0f, 0f, -1f)) }
    val reach = { side: Float, _: V -> Arm(V(side * 0.12f, 0.64f, 0.38f), V(side, 0.3f, 0f), Grip.FIST, V(0f, 0f, 1f)) }
    val banana = reclined(10f, hip, overhead, straightLegs(20f))
    val vee = reclined(55f, hip, reach, straightLegs(45f))
    val aboveHead = banana.neck + V(0f, 0.12f, -0.78f)
    val betweenFeet = V(0f, 0.125f + sin(rad(20f)) * 0.82f + 0.04f, cos(rad(20f)) * 0.82f + 0.15f)
    val inTheVee = V(0f, 0.74f, 0.55f)
    val at = listOf(0f, 0.1f, 0.26f, 0.4f, 0.5f, 0.6f, 0.76f, 0.9f)
    val bodies = listOf(banana, banana, vee, banana, banana, banana, vee, banana)
    val balls = listOf(aboveHead, aboveHead, inTheVee, betweenFeet, betweenFeet, betweenFeet, inTheVee, aboveHead)
    keyed(
        CORE, 7f, at.zip(bodies),
        target = V(0f, 0.32f, 0f), height = 1.2f, zoom = 5f, start = 1.3f, swing = 0.6f,
        props = { x, _ ->
            var i = 0
            while (i < at.size - 2 && x >= at[i + 1]) i++
            val t = ((x - at[i]) / (at[i + 1] - at[i])).coerceIn(0f, 1f)
            val c = mix(balls[i], balls[i + 1], ease(t))
            add(c, c, radius, radius, ballColor)
        },
    )
}

/**
 * 3-Point Squat Press with Med Ball: the ball at the chest, down into a squat, and up on the feet
 * pressing it overhead; the feet change between rounds, here the wide stance.
 */
private val threePointSquatPress = run {
    val chestBall = V(0f, 1.1f, 0.2f)
    val squatBall = V(0f, 0.8f, 0.32f)
    val overBall = V(0f, 1.95f, 0.02f)
    val r = 0.12f
    fun hold(at: V) = { side: Float, _: V -> Arm(at + V(side * 0.11f, 0f, 0f), V(side, -0.3f, -0.4f), Grip.FIST, V(-side, 0f, 0f)) }
    val up = { side: Float, _: V -> Arm(overBall + V(side * 0.11f, -0.1f, 0f), V(side, 0.2f, -0.5f), Grip.FIST, V(-side, 0f, 0f)) }
    val stand = upright(V(0f, 0.89f, 0f), arms = hold(chestBall), legs = feet(0.2f, 0f, out = 0.3f))
    val squat = upright(V(0f, 0.5f, -0.2f), lean = 28f, arms = hold(squatBall), legs = feet(0.2f, 0f, out = 0.3f))
    val press = upright(V(0f, 0.89f, 0f), arms = up, legs = feet(0.2f, 0f, out = 0.3f))
    val at = listOf(0f, 0.1f, 0.32f, 0.5f, 0.7f, 0.9f)
    val bodies = listOf(stand, stand, squat, press, press, stand)
    val balls = listOf(chestBall, chestBall, squatBall, overBall, overBall, chestBall)
    keyed(
        CORE_LEGS, 4.6f, at.zip(bodies),
        target = V(0f, 1f, 0f), height = 1.1f, zoom = 3.3f, start = 1.3f, swing = 0.6f,
        props = { x, _ ->
            var i = 0
            while (i < at.size - 2 && x >= at[i + 1]) i++
            val t = ((x - at[i]) / (at[i + 1] - at[i])).coerceIn(0f, 1f)
            val c = mix(balls[i], balls[i + 1], ease(t))
            add(c, c, r, r, medBallColor)
        },
    )
}

/** Slo-Mo Balance Climber: forearms on the ball, the knees brought in one at a time, slowly. */
private val sloMoBalanceClimber = run {
    val neckZ = plank(0.9f).neck.z
    val ballZ = neckZ + 0.12f
    fun climb(lifted: Float, drive: Float) = plank(
        0.9f,
        arms = { side, shoulder -> Arm(V(side * 0.1f, 0.6f, shoulder.z + 0.3f), V(side * 0.05f, -0.5f, -1f), Grip.FLOOR, V(0f, 0f, 1f)) },
        legs = { side, _ ->
            val heel = V(side * 0.09f, 0.13f, TOES)
            if (side == lifted) {
                val knee = V(side * 0.2f, 0.62f, TOES + 0.62f)
                Leg(mix(heel, V(knee.x, 0.5f, knee.z - 0.05f), drive), mix(V(0f, -0.3f, 1f), V(side * 0.3f, 0.3f, 1f), drive), V(0f, -0.09f, 0.03f))
            } else Leg(heel, V(0f, -0.3f, 1f), V(0f, -0.09f, 0.03f))
        },
    )
    floor(
        CORE_LEGS, 6f,
        listOf(0f to climb(1f, 0f), 0.08f to climb(1f, 0f), 0.22f to climb(1f, 1f), 0.34f to climb(1f, 1f), 0.5f to climb(1f, 0f),
            0.58f to climb(-1f, 0f), 0.72f to climb(-1f, 1f), 0.84f to climb(-1f, 1f), 0.97f to climb(-1f, 0f)),
        zoom = 4.4f, start = 1.3f,
        props = { _, _ -> add(V(0f, 0.325f, ballZ), V(0f, 0.325f, ballZ), 0.325f, 0.325f, ballColor) },
    )
}

/**
 * X2 Diver: feet wide, down to a pike with the hands on the floor, the chest dived through low
 * between the arms and up into a high plank, and back through the pike to a jump, arms overhead.
 */
private val x2Diver = run {
    val wide = feet(0.3f, TOES, out = 0.3f)
    val stand = upright(V(0f, 0.8f, TOES), arms = hanging(Grip.FIST), legs = wide)
    val pike = upright(V(0f, 0.85f, -0.6f), lean = 125f, arms = handsOn(0.3f, 0.25f), legs = wide)
    val dive = plank(0.3f, feetApart = 0.3f)
    val high = plank(0.64f, feetApart = 0.3f, back = 1f)
    val jump = upright(
        V(0f, 1.0f, TOES),
        arms = { side, shoulder -> val free = V(side * 0.12f, 0.58f, 0.15f); Arm(shoulder + free, V(side, 0.2f, -0.5f), Grip.FIST, free) },
        legs = { side, _ -> Leg(V(side * 0.3f, 0.22f, TOES), V(side * 0.3f, 0f, 1f), V(side * 0.05f, -0.09f, 0.1f)) },
    )
    keyed(
        CORE_PUSH, 6.5f,
        listOf(0f to stand, 0.08f to stand, 0.2f to pike, 0.34f to dive, 0.48f to high, 0.6f to pike, 0.74f to stand, 0.84f to jump, 0.94f to stand),
        target = V(0f, 0.55f, -0.1f), height = 1.1f, zoom = 3.4f, start = 1.3f, swing = 0.6f,
    )
}

/**
 * Ryan Sphinx Twist Crunch: in the plank on the hands, the trunk turns about its own length with
 * the hips square, one hand staying planted and the other arm going to the ceiling; then the
 * trunk comes round and down, the elbow and the same-side knee drawn in together; then the other side.
 */
private val ryanSphinxTwistCrunch = run {
    val base = plank(0.7f, apart = 0.28f)
    val spine = (base.neck - base.hip).unit()
    val across = V(1f, 0f, 0f)
    // [top] is the side of the free arm, +1 or -1; [turn] how far the chest has opened, in degrees.
    fun twisted(top: Float, turn: Float, free: V?, knee: Float): Body {
        val t = rad(turn)
        val front = base.front * cos(t) + across * (top * sin(t))
        return Body(
            base.neck, base.hip, front, base.neck + spine * 0.2f - front * 0.05f,
            arms = { side, shoulder ->
                if (side == top && free != null) Arm(shoulder + free, V(side * 0.2f, 0.1f, -1f), Grip.FIST, V(0f, 1f, 0f))
                else Arm(V(side * 0.29f, PALM, base.neck.z + 0.02f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f))
            },
            legs = { side, joint ->
                if (side == top && knee > 0f) {
                    val foot = base.legs(side, joint)
                    Leg(mix(foot.ankle, V(side * 0.17f, 0.3f, TOES + 0.48f), knee), V(side, 0.3f, 1f), foot.toe)
                } else base.legs(side, joint)
            },
            hips = if (turn > 0f) across else null,
        )
    }
    fun half(top: Float): List<Body> = listOf(
        twisted(top, 0f, null, 0f),
        twisted(top, 105f, V(top * 0.02f, 0.62f, 0f), 0f),
        twisted(top, 105f, V(top * 0.02f, 0.62f, 0f), 0f),
        twisted(top, 35f, V(-top * 0.2f, -0.5f, 0.12f), 1f),
        twisted(top, 35f, V(-top * 0.2f, -0.5f, 0.12f), 1f),
        twisted(top, 0f, null, 0f),
    )
    val bodies = half(1f) + half(-1f)
    val times = listOf(0f, 0.14f, 0.3f, 0.52f, 0.66f, 0.92f)
    val keys = times.map { it * 0.5f }.zip(half(1f)) + times.map { 0.5f + it * 0.5f }.zip(half(-1f))
    keyed(
        CORE_PUSH, 12f, keys,
        target = V(0f, 0.55f, 0.05f), height = 0.9f, zoom = 3.7f, start = 0.7f, swing = 0.6f,
    )
}

/**
 * One Leg Med Ball Burpee: the ball down to the floor, the feet jumped back to a plank with one
 * leg lifted, a push-up on the ball, and the feet in and up with the ball overhead.
 */
private val oneLegMedBallBurpee = run {
    val r = 0.12f
    val ballZ = plank(0.62f).neck.z + 0.05f
    val onFloor = V(0f, r, ballZ)
    val chest = V(0f, 1.12f, ballZ - 0.35f)
    val over = V(0f, 2.0f, ballZ - 0.55f)
    fun hands(at: V, top: Boolean): (Float, V) -> Arm = { side, _ ->
        if (top) Arm(at + V(side * 0.1f, r, 0f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f))
        else Arm(at + V(side * r, 0f, 0f), V(side, -0.3f, -0.3f), Grip.FIST, V(-side, 0f, 0f))
    }
    fun oneLeg(height: Float) = plank(
        height, arms = hands(onFloor, true),
        legs = { side, _ ->
            if (side == 1f) Leg(V(0.12f, 0.5f, TOES + 0.1f), V(0.2f, 0.2f, 1f), V(0f, -0.09f, 0.03f))
            else Leg(V(-0.09f, 0.13f, TOES), V(0f, -0.3f, 1f), V(0f, -0.09f, 0.03f))
        },
    )
    val stand = upright(V(0f, 0.89f, ballZ - 0.55f), lean = 8f, arms = hands(chest, false), legs = feet(0.1f, ballZ - 0.55f, out = 0f))
    val crouch = upright(V(0f, 0.45f, ballZ - 0.42f), lean = 62f, arms = hands(onFloor, true), legs = feet(0.1f, ballZ - 0.42f, out = 0f))
    val overhead = upright(
        V(0f, 0.89f, ballZ - 0.55f), arms = hands(over, false),
        legs = { side, _ -> tiptoe(side * 0.1f, ballZ - 0.55f, 0.07f, 0f) },
    )
    val at = listOf(0f, 0.08f, 0.2f, 0.32f, 0.44f, 0.56f, 0.68f, 0.8f, 0.92f)
    val bodies = listOf(stand, stand, crouch, oneLeg(0.64f), oneLeg(0.44f), oneLeg(0.64f), crouch, overhead, stand)
    val balls = listOf(chest, chest, onFloor, onFloor, onFloor, onFloor, onFloor, over, chest)
    keyed(
        CORE_PUSH, 7f, at.zip(bodies),
        target = V(0f, 0.9f, ballZ - 0.3f), height = 1.5f, zoom = 3.2f, start = 1.3f, swing = 0.6f,
        props = { x, _ ->
            var i = 0
            while (i < at.size - 2 && x >= at[i + 1]) i++
            val t = ((x - at[i]) / (at[i + 1] - at[i])).coerceIn(0f, 1f)
            val c = mix(balls[i], balls[i + 1], ease(t))
            add(c, c, r, r, medBallColor)
        },
    )
}

internal val x2CoreScenes: Map<String, Scene> = mapOf(
    "Sphinx Plank Crunch" to sphinxPlankCrunch,
    "Warrior 3 Cross Crunch" to warrior3CrossCrunch,
    "Single Leg Walk Out to Sphinx" to singleLegWalkOut,
    "Half Angel" to halfAngel,
    "Roller Boat" to rollerBoat,
    "3 Speed Med Ball Push-Up" to medBallPushUp,
    "One Leg Lateral Leap Squat" to lateralLeapSquat,
    "Core Circle" to coreCircles,
    "Holmsen Screamer Lunge" to holmsenScreamerLunge,
    "Med Ball Dreya Roll" to medBallDreyaRoll,
    "Plank Burpee on Stability Ball" to plankBurpeeOnBall,
    "Banana Ball Switch Crunch" to bananaBallSwitchCrunch,
    "3-Point Squat Press with Med Ball" to threePointSquatPress,
    "Slo-Mo Balance Climber" to sloMoBalanceClimber,
    "X2 Diver" to x2Diver,
    "Ryan Sphinx Twist Crunch" to ryanSphinxTwistCrunch,
    "One Leg Med Ball Burpee" to oneLegMedBallBurpee,
)
