package app.noventa

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * Core Synergistics in three dimensions, as done in the video. The figure looks
 * towards +z; side +1 is its left.
 */

private val CORE = setOf(Muscle.ABS)
private val PUSH_CORE = setOf(Muscle.CHEST, Muscle.TRICEPS, Muscle.ABS)
private val LEG_CORE = setOf(Muscle.LEGS, Muscle.ABS)
private val TOWEL = androidx.compose.ui.graphics.Color(0xFFE9E4D8)

private fun floor(muscles: Set<Muscle>, period: Float, keys: List<Pair<Float, Body>>, zoom: Float = 5f, start: Float = 1f, props: Parts.(Float, Body) -> Unit = { _, _ -> }) =
    keyed(muscles, period, keys, target = V(0f, 0.32f, 0f), height = 1.2f, zoom = zoom, start = start, props = props)

private fun standingUp(muscles: Set<Muscle>, period: Float, keys: List<Pair<Float, Body>>, start: Float = 0.6f, zoom: Float = 4f, props: Parts.(Float, Body) -> Unit = { _, _ -> }) =
    keyed(muscles, period, keys, target = V(0f, 0.85f, 0f), height = 0.7f, zoom = zoom, start = start, props = props)

private val WEIGHTS = hanging()
private val GUARD_FISTS = arms(V(0.12f, -0.9f, 0.4f), V(-0.2f, 0.45f, 0.87f), behind = V(1f, 0f, -0.3f), grip = Grip.FIST)

private fun tall(arms: (Float, V) -> Arm = WEIGHTS, apart: Float = 0.13f) =
    upright(V(0f, 0.89f, 0f), arms = arms, legs = feet(apart))

/** The back foot of a lunge, the knee under it. */
private fun rear(x: Float, z: Float, lift: Float = 0.1f) = tiptoe(x, z, lift, 0.05f).let { Leg(it.ankle, V(0f, -0.6f, 1f), it.toe) }

// --- Push-ups ---

/** One foot on the other and one hand ahead of the other. */
private val staggered = run {
    fun at(height: Float) = plank(
        height,
        arms = { side, _ -> Arm(V(side * 0.27f, PALM, if (side > 0) 0.62f else 0.32f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
        legs = { side, _ ->
            // The left one rests on the heel of the right.
            if (side > 0) Leg(V(-0.02f, 0.22f, TOES - 0.01f), V(0f, -1f, 0.4f), V(0f, -0.07f, 0.03f))
            else Leg(V(-0.05f, 0.13f, TOES), V(0f, -1f, 0.4f), V(0f, -0.09f, 0.03f))
        },
    )
    val top = at(0.62f)
    val low = at(0.24f)
    floor(PUSH_CORE, 2.8f, listOf(0f to top, 0.08f to top, 0.45f to low, 0.55f to low, 0.92f to top))
}

/** From the forearms up on to the hands and down again, the elbows close in. */
private val sphinx = run {
    fun at(height: Float, elbowsDown: Boolean) = plank(
        height,
        arms = { side, shoulder ->
            val hand = V(side * 0.2f, PALM, 0.62f)
            // On the forearms the elbow is on the floor under the shoulder.
            val pole = if (elbowsDown) V(side * 0.05f, -0.5f, -1f) else V(side * 0.2f, 0.2f, -1f)
            Arm(if (elbowsDown) V(side * 0.2f, PALM, shoulder.z + 0.31f) else hand, pole, Grip.FLOOR, V(0f, 0f, 1f))
        },
    )
    val forearms = at(0.37f, true)
    val hands = at(0.6f, false)
    floor(setOf(Muscle.TRICEPS, Muscle.ABS), 3.6f, listOf(0f to forearms, 0.12f to forearms, 0.45f to hands, 0.6f to hands, 0.93f to forearms), start = 1.2f)
}

/** Down to the floor and, on the way up, a step of each foot in and back. */
private val prisonCell = run {
    val top = plank(0.6f)
    val low = plank(0.23f)
    val stand = upright(V(0f, 0.89f, 0f), arms = hanging(Grip.FIST), legs = feet(0.13f))
    // Sat on the heels, the hands on the floor ahead of the feet.
    val crouch = upright(
        V(0f, 0.45f, -0.3f), lean = 68f,
        arms = { side, _ -> Arm(V(side * 0.24f, PALM, 0.34f), V(side, 0.2f, -0.3f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
        legs = { side, _ -> tiptoe(side * 0.13f, -0.15f, 0.07f) },
    )
    val back = plank(0.6f, along = crouch.arms(1f, crouch.neck).hand.z)
    // The feet hop between the two, with the hips up to make room for the knees.
    val hop = upright(
        V(0f, 0.57f, -0.22f), lean = 76f, arms = crouch.arms,
        legs = { side, _ -> Leg(V(side * 0.13f, 0.22f, -0.48f), V(0f, 0f, 1f), V(0f, -0.09f, 0.03f)) },
    )
    keyed(
        PUSH_CORE + Muscle.LEGS, 7f,
        listOf(0f to stand, 0.12f to crouch, 0.19f to hop, 0.26f to back, 0.36f to low, 0.42f to low, 0.52f to back, 0.6f to low, 0.66f to low, 0.74f to back, 0.8f to hop, 0.86f to crouch),
        target = V(0f, 0.68f, -0.1f), height = 1f, zoom = 3.9f, start = 1.25f,
    )
}

/** The hands walk to one side and back, a push-up at each end. */
private val walkingPushUps = run {
    fun at(height: Float, shift: Float, left: Float = 0f, right: Float = 0f) = plank(
        height, shift = shift,
        arms = { side, _ ->
            val lifted = if (side > 0) left else right
            Arm(V(side * 0.29f + shift, PALM + lifted, 0.47f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f))
        },
        feetApart = 0.14f,
    )
    fun half(from: Float, to: Float): List<Body> {
        val middle = (from + to) / 2f
        return listOf(at(0.6f, from), at(0.24f, from), at(0.6f, from), at(0.6f, middle, left = 0.1f), at(0.6f, middle), at(0.6f, to, right = 0.1f))
    }
    val bodies = half(-0.17f, 0.17f) + half(0.17f, -0.17f)
    floor(PUSH_CORE, 9f, bodies.mapIndexed { i, body -> i / bodies.size.toFloat() to body }, start = 0.35f)
}

/** Lowered half way, then the knees running under the chest, and up again. */
private val chaturangaRun = run {
    val top = plank(0.6f, apart = 0.25f, wide = 0.15f, back = 1f)
    val low = plank(0.3f, apart = 0.25f, wide = 0.15f, back = 1f)
    fun knee(left: Boolean) = Body(
        top.neck, top.hip, top.front, top.head, top.arms,
        legs = { side, joint ->
            if ((side > 0) == left) Leg(V(side * 0.1f, 0.15f, joint.z + 0.08f), V(0f, 0.3f, 1f), V(0f, -0.09f, -0.02f))
            else top.legs(side, joint)
        },
    )
    // Half way there the hips are up, or the knee would have nowhere to pass.
    fun passing(left: Boolean) = Body(
        top.neck, top.neck - V(0f, 0.04f, 0.498f), top.front, top.head, top.arms,
        legs = { side, joint ->
            if ((side > 0) == left) Leg(V(side * 0.1f, 0.28f, joint.z - 0.24f), V(0f, -0.3f, 1f), V(0f, -0.09f, -0.02f))
            else Leg(top.legs(side, joint).ankle, V(0f, -0.3f, 1f), top.legs(side, joint).toe)
        },
    )
    val runs = listOf(true, false, true, false).flatMapIndexed { i, left ->
        val at = 0.4f + i * 0.15f
        listOf(at to top, at + 0.04f to passing(left), at + 0.08f to knee(left), at + 0.11f to passing(left))
    }
    floor(PUSH_CORE, 6f, listOf(0f to top, 0.14f to low, 0.28f to low) + runs)
}

/** Held: the plank on straight arms, then lowered to just off the floor. */
private val chaturangaIso = run {
    val top = plank(0.6f, apart = 0.24f, wide = 0.15f, back = 1f)
    val low = plank(0.29f, apart = 0.24f, wide = 0.15f, back = 1f)
    floor(PUSH_CORE, 8f, listOf(0f to top, 0.3f to top, 0.45f to low, 0.85f to low, 0.97f to top))
}

/** A push-up, then turned on to one hand: the other to the ceiling and threaded under. */
private val reachHighAndUnder = run {
    val top = plank(0.62f, apart = 0.28f)
    val low = plank(0.24f, apart = 0.28f)
    fun high(side: Float) = sidePlank(side, V(side * 0.03f, 0.6f, 0f))
    // Under the trunk and out the far side.
    fun before(side: Float) = sidePlank(side, V(-side * 0.55f, 0.12f, 0f))
    fun under(side: Float) = sidePlank(side, V(-side * 0.3f, -0.42f, -0.06f), height = 0.76f)
    fun half(side: Float) = listOf(top, low, top, high(side), before(side), under(side), before(side), high(side))
    val bodies = half(1f) + half(-1f)
    floor(PUSH_CORE, 13f, bodies.mapIndexed { i, body -> i / bodies.size.toFloat() to body }, start = 1.3f)
}

// --- On the floor ---

/**
 * Stretched out along the floor, rolled [roll] radians from face down, with arms
 * overhead and legs held off the floor.
 */
internal fun stretched(roll: Float, arm: Float = 0.24f, leg: Float = 0.3f, apart: Float = 0.9f, legApart: Float = 1.1f): Body {
    // On its side one shoulder is under the other, so it rides higher.
    val hip = V(0f, 0.185f + 0.09f * kotlin.math.abs(sin(roll)), 0f)
    val neck = hip + V(0f, 0.025f, TORSO)
    val front = V(sin(roll), -cos(roll), 0f)
    return Body(
        neck, hip, front, neck + V(0f, 0.04f, 0.19f),
        arms = { side, shoulder -> Arm(V(shoulder.x * apart, arm, shoulder.z + 0.64f), V(shoulder.x, 0.3f, 0f), Grip.FIST, V(0f, 0f, 1f)) },
        legs = { side, joint -> Leg(V(joint.x * legApart, leg, -0.84f), -front, V(0f, 0f, -0.11f)) },
    )
}

/** Over from the belly to the back and back again, neither arms nor legs touching down. */
private val bananaRolls = run {
    val keys = listOf(0f to stretched(0f), 0.16f to stretched(0f), 0.25f to stretched(PI_F / 2f), 0.34f to stretched(PI_F), 0.5f to stretched(PI_F),
        0.62f to stretched(PI_F / 2f), 0.7f to stretched(0f), 0.84f to stretched(0f), 0.92f to stretched(-PI_F / 2f))
    // The other way round for the second roll, through the other side.
    keyed(CORE + Muscle.BACK, 9f, keys, target = V(0f, 0.25f, 0.05f), height = 1.3f, zoom = 4.2f, start = 1.3f)
}

/** Held face down, then held on the back, rolling between them. */
private val supermanBanana = run {
    // The hands stay together all the way over.
    fun held(roll: Float, arm: Float = 0.24f, leg: Float = 0.3f) = stretched(roll, arm, leg, apart = 0.22f)
    keyed(
        CORE + Muscle.BACK, 8f,
        listOf(0f to held(0f, 0.34f, 0.38f), 0.34f to held(0f, 0.34f, 0.38f), 0.42f to held(PI_F / 2f), 0.5f to held(PI_F), 0.84f to held(PI_F), 0.92f to held(PI_F / 2f)),
        target = V(0f, 0.25f, 0.05f), height = 1.3f, zoom = 4.2f, start = 1.2f,
    )
}

/** From a bow, holding the ankles face down, over to a boat, balanced sat with legs up. */
private val bowToBoat = run {
    fun bow(wide: Float = 0f): Body {
        val hip = V(0f, 0.14f, 0f)
        val up = V(0f, 0.45f, 0.89f)
        val front = V(0f, -0.89f, 0.45f)
        val neck = hip + up * TORSO
        val ankle = V(0.13f, 0.62f, -0.14f)
        return Body(
            neck, hip, front, neck + V(0f, 0.19f, 0.09f),
            arms = { side, _ -> Arm(V(side * (0.15f + wide), ankle.y, ankle.z + wide * 0.4f), V(side, 0.3f, 0f), Grip.FIST, V(0f, -0.3f, -1f)) },
            legs = { side, _ -> Leg(V(side * ankle.x, ankle.y, ankle.z), V(0f, 0.1f, -1f), V(0f, 0.09f, 0.06f)) },
        )
    }
    fun boat(): Body {
        val hip = V(0f, 0.13f, 0f)
        val up = V(0f, 0.72f, -0.69f)
        val neck = hip + up * TORSO
        return Body(
            neck, hip, V(0f, 0.69f, 0.72f), neck + V(0f, 0.2f, -0.05f),
            arms = { side, shoulder -> Arm(shoulder + V(side * 0.07f, -0.04f, 0.6f), V(side, -0.5f, 0f), Grip.FIST, V(0f, 0f, 1f)) },
            legs = { side, _ -> Leg(V(side * 0.09f, 0.6f, 0.62f), V(0f, 1f, -0.6f), V(0f, 0.07f, 0.07f)) },
        )
    }
    fun side(): Body {
        val hip = V(0f, 0.28f, 0f)
        val neck = hip + V(0f, 0f, TORSO)
        return Body(
            neck, hip, V(1f, 0f, 0f), neck + V(0f, 0.02f, 0.19f),
            arms = { _, shoulder -> Arm(shoulder + V(0.45f, 0.06f, 0.35f), V(0f, 0.3f, -1f), Grip.FIST, V(1f, 0f, 0f)) },
            legs = { s, joint -> Leg(V(0.28f, joint.y.coerceAtLeast(0.1f), -0.68f), V(1f, 0f, 0f), V(0.07f, 0f, -0.07f)) },
        )
    }
    val curved = bow()
    val sat = boat()
    keyed(
        CORE + Muscle.BACK, 9f,
        // Letting go of the ankles, the hands open wide before the body rolls.
        listOf(0f to curved, 0.28f to curved, 0.35f to bow(0.7f), 0.43f to side(), 0.54f to sat, 0.84f to sat, 0.91f to side(), 0.95f to bow(1f)),
        target = V(0f, 0.35f, 0f), height = 1.1f, zoom = 4.8f, start = 1.25f,
    )
}

/** On one hand and the sides of the feet, the hip dipping to the floor and lifting. */
private val sideHipRaise = run {
    fun at(hipHeight: Float): Body {
        val heel = V(0f, 0.1f, -0.75f)
        val rise = hipHeight - heel.y
        val length = THIGH + SHIN
        val hip = heel + V(0f, rise, kotlin.math.sqrt(length * length - rise * rise))
        val up = V(0f, 0.36f, 0.93f)
        val neck = hip + up * TORSO
        return Body(
            neck, hip, V(1f, 0f, 0f), neck + up * 0.2f,
            arms = { side, shoulder ->
                if (side < 0) Arm(V(-0.06f, PALM, 0.56f), V(0f, -0.2f, -1f), Grip.FLOOR, V(1f, 0f, 0.3f))
                else Arm(hip + V(0.02f, 0.25f, 0.08f), V(0f, 1f, -0.3f), Grip.FIST, V(0f, -1f, -0.5f))
            },
            legs = { side, _ -> Leg(heel + V(0f, if (side > 0) 0.11f else -0.02f, 0f), V(1f, 0f, 0f), V(0.09f, -0.02f, 0f)) },
            resting = 1f,
        )
    }
    val low = at(0.19f)
    val high = at(0.5f)
    floor(CORE, 3f, listOf(0f to low, 0.08f to low, 0.45f to high, 0.58f to high, 0.93f to low), start = 1.4f)
}

/** Back on to the shoulders with the legs up, and roll forward to the feet and jump. */
private val dreyaRolls = run {
    val stand = upright(V(0f, 0.89f, 0f), arms = hanging(Grip.FIST), legs = feet(0.1f, out = 0f))
    val forward = arms(V(0.08f, -0.15f, 1f), V(0.02f, -0.05f, 1f), behind = V(0f, -1f, 0f), grip = Grip.FIST)
    val squat = upright(V(0f, 0.34f, -0.25f), lean = 40f, arms = forward, legs = feet(0.1f, out = 0f))
    fun rolled(): Body {
        val hip = V(0f, 0.55f, -0.55f)
        val up = V(0f, -0.8f, -0.6f)
        return Body(
            hip + up * TORSO, hip, V(0f, -0.6f, 0.8f), hip + up * TORSO + V(0f, 0.05f, -0.19f),
            arms = { side, shoulder -> Arm(shoulder + V(side * 0.08f, -0.08f, 0.6f), V(side, 0f, 0f), Grip.FIST, V(0f, 0f, 1f)) },
            legs = { side, _ -> Leg(V(side * 0.09f, 1.34f, -0.45f), V(0f, 0f, 1f), V(0f, 0.11f, 0f)) },
        )
    }
    fun sat(): Body {
        val hip = V(0f, 0.14f, -0.42f)
        val up = V(0f, 0.75f, -0.66f)
        return Body(
            hip + up * TORSO, hip, V(0f, 0.66f, 0.75f), hip + up * (TORSO + 0.2f),
            arms = { side, shoulder -> Arm(shoulder + V(side * 0.08f, -0.05f, 0.6f), V(side, -0.5f, 0f), Grip.FIST, V(0f, 0f, 1f)) },
            legs = { side, _ -> Leg(V(side * 0.1f, 0.09f, 0.02f), V(0f, 1f, 0.3f), V(0f, -0.035f, 0.12f)) },
        )
    }
    val overhead = arms(V(0.1f, 1f, 0.08f), V(0.02f, 1f, 0.05f), behind = V(1f, 0f, 0f), grip = Grip.FIST)
    val jump = upright(V(0f, 1.18f, 0f), arms = overhead, legs = { side, _ -> Leg(V(side * 0.1f, 0.38f, 0f), V(0f, 0f, 1f), V(0f, -0.11f, 0.07f)) })
    keyed(
        CORE + Muscle.LEGS, 6f,
        listOf(0f to stand, 0.1f to squat, 0.22f to sat(), 0.36f to rolled(), 0.44f to rolled(), 0.58f to sat(), 0.7f to squat, 0.8f to jump, 0.9f to squat),
        target = V(0f, 0.9f, -0.25f), height = 0.8f, zoom = 3.38f, start = 1.35f,
    )
}

/** Belly up on hands and feet: the hips dip, then rise as one leg kicks. */
private val tableDips = run {
    fun at(hip: V, kick: Float, left: Boolean): Body {
        val neck = V(0f, 0.62f, -0.36f)
        val up = (neck - hip).unit()
        val front = V(0f, -up.z, up.y)
        val at = neck - up * TORSO
        return Body(
            neck, at, front, neck + V(0f, 0.2f, -0.04f),
            arms = { side, _ -> Arm(V(side * 0.26f, PALM, -0.48f), V(side * 0.2f, 0f, -1f), Grip.FLOOR, V(side * 0.3f, 0f, -1f)) },
            legs = { side, joint ->
                val planted = foot(side * 0.14f, 0.5f)
                if (kick > 0f && (side > 0) == left) {
                    Leg(mix(planted.ankle, joint + V(0f, 0.66f, 0.48f), kick), V(0f, 1f, -0.3f), mix(planted.toe, V(0f, 0.09f, 0.07f), kick))
                } else planted
            },
        )
    }
    val dipped = at(V(0f, 0.2f, -0.12f), 0f, true)
    fun kicked(left: Boolean) = at(V(0f, 0.56f, 0.1f), 1f, left)
    floor(
        CORE + Muscle.TRICEPS, 6f,
        listOf(0f to dipped, 0.08f to dipped, 0.24f to kicked(true), 0.34f to kicked(true), 0.5f to dipped, 0.58f to dipped, 0.74f to kicked(false), 0.84f to kicked(false)),
        start = 1.25f, zoom = 4.8f,
    )
}

// --- Lunges and squats ---

/** A lunge leaning forward, the weights going from by the hips to stretched ahead. */
private val crescentLunges = run {
    val back = arms(V(0.2f, -0.7f, -0.7f), V(0.12f, -0.75f, -0.65f), behind = V(0f, 0.5f, -1f))
    val ahead = arms(V(0.14f, 0.68f, 0.73f), V(0.06f, 0.7f, 0.71f), behind = V(1f, 0f, 0f))
    fun long(arms: (Float, V) -> Arm) = upright(
        V(0f, 0.52f, -0.1f), lean = 42f, arms = arms,
        legs = legs(foot(0.13f, 0.34f, 0.05f), rear(-0.13f, -0.91f)),
    )
    val left = long(back)
    val reaching = long(ahead)
    val stand = tall()
    val bodies = listOf(stand, left, reaching, reaching, left, stand)
    val both = bodies + bodies.map(::mirrored)
    standingUp(LEG_CORE, 10f, both.mapIndexed { i, body -> i / both.size.toFloat() to body }, start = 1.2f)
}

/**
 * Held low in a split stance, the trunk forward, while the arms run with the
 * weights; half way the feet change places.
 */
private val squatRuns = Scene(LEG_CORE, 9.6f, V(0f, 0.72f, -0.1f), 0.6f, 3.9f, 1.2f) { x, parts ->
    val seconds = x * 9.6f
    // 1 with the left foot ahead, 0 with the right.
    val change = ease(((x * 2f).mod(1f)) / 0.1f)
    val leftAhead = if (x < 0.5f) change else 1f - change
    val hop = sin(PI_F * change)
    val pump = sin(2f * PI_F * seconds / 0.873f)
    fun leg(side: Float, ahead: Float): Leg {
        val front = foot(side * 0.13f, 0.34f, 0.05f)
        val rear = tiptoe(side * 0.13f, -0.74f, 0.1f, 0.05f)
        return Leg(
            mix(rear.ankle, front.ankle, ahead) + V(0f, 0.14f * hop, 0f),
            mix(V(0f, -0.6f, 1f), front.pole, ahead),
            mix(rear.toe, front.toe, ahead),
        )
    }
    val arm: (Float, V) -> Arm = { side, shoulder ->
        // 1 with the hand up by the face, 0 with the elbow driven back.
        val ahead = 0.5f + 0.5f * pump * side
        fun own(v: V) = V(v.x * side, v.y, v.z)
        val upper = own(mix(V(0.3f, -0.45f, -0.85f), V(0.2f, -0.78f, 0.6f), ahead))
        val fore = own(mix(V(0.05f, -0.9f, 0.42f), V(-0.2f, 0.72f, 0.66f), ahead))
        val posed = posed(shoulder, upper, fore, hammer(fore), V(0f, 0f, -1f))
        Arm(posed.hand, posed.pole, Grip.DUMBBELL, posed.line)
    }
    val hip = V(0f, 0.57f + 0.012f * abs(pump) + 0.14f * hop, -0.16f)
    parts(upright(hip, lean = 40f, arms = arm, legs = { side, _ -> leg(side, if (side > 0) leftAhead else 1f - leftAhead) }))
}

/** Very low and wide, hands to the floor, shifting from one leg to the other. */
private val lateralSkaters = run {
    fun over(x: Float) = upright(
        V(x, 0.42f, -0.22f), lean = 62f,
        arms = { side, _ -> Arm(V(x * 1.1f + side * 0.13f, 0.09f, 0.4f), V(side, 0.3f, -0.3f), Grip.FIST, V(0f, -1f, 0.3f)) },
        legs = legs(foot(0.54f, 0.02f, 0.45f), foot(-0.54f, 0.02f, 0.45f)),
    )
    keyed(
        LEG_CORE, 3.2f, listOf(0f to over(0.24f), 0.14f to over(0.24f), 0.5f to over(-0.24f), 0.64f to over(-0.24f)),
        target = V(0f, 0.5f, 0f), height = 1f, zoom = 4f, start = 0.3f,
    )
}

/** Both hands together from by one foot to high over the other side. */
private val lungeAndReach = run {
    fun together(at: V, pole: V): (Float, V) -> Arm = { side, _ -> Arm(at + V(side * 0.05f, 0f, 0f), V(side * pole.x, pole.y, pole.z), Grip.FIST, V(-side * 0.3f, -0.3f, 1f)) }
    val down = upright(
        V(0.22f, 0.53f, -0.2f), lean = 56f, twist = 18f, arms = together(V(0.42f, 0.27f, 0.3f), V(1f, 0f, -0.4f)),
        legs = legs(foot(0.45f, 0.06f, 0.5f), foot(-0.36f, -0.04f, 0.2f)),
    )
    val high = upright(
        V(-0.04f, 0.85f, -0.02f), twist = -22f, tilt = -10f, arms = together(V(-0.38f, 1.9f, 0.16f), V(1f, 0f, 0.3f)),
        legs = legs(foot(0.45f, 0.06f, 0.5f), foot(-0.36f, -0.04f, 0.2f)),
    )
    standingUp(
        LEG_CORE + Muscle.SHOULDERS, 8f,
        listOf(0f to down, 0.08f to down, 0.2f to high, 0.26f to high, 0.38f to down, 0.5f to mirrored(down), 0.58f to mirrored(down), 0.7f to mirrored(high), 0.76f to mirrored(high), 0.88f to mirrored(down)),
        start = 0.3f,
    )
}

/** Sat wide with the weights at the chest, then up, pressing them into an X. */
private val xPress = run {
    val racked = arms(V(0.3f, -0.95f, 0.2f), V(-0.2f, 0.9f, 0.38f), V(0f, 0f, 1f), behind = V(1f, 0f, 0f))
    val pressed = arms(V(0.55f, 0.83f, 0.06f), V(0.48f, 0.87f, 0.04f), V(0f, 0f, 1f), behind = V(1f, 0f, 0f))
    val wide = legs(foot(0.42f, 0f, 0.45f), foot(-0.42f, 0f, 0.45f))
    val squat = upright(V(0f, 0.55f, -0.18f), lean = 24f, arms = racked, legs = wide)
    val up = upright(V(0f, 0.84f, 0f), arms = pressed, legs = wide)
    standingUp(LEG_CORE + Muscle.SHOULDERS, 3.4f, listOf(0f to squat, 0.1f to squat, 0.45f to up, 0.6f to up, 0.93f to squat), start = 0.25f)
}

/** Step ahead into a lunge: kick back, curl, press, and back up. */
private val kickbackCurlPress = run {
    fun long(upper: V, fore: V, line: V, behind: V, lean: Float) = upright(
        V(0f, 0.53f, -0.08f), lean = lean, arms = arms(upper, fore, line, behind),
        legs = legs(foot(0.13f, 0.34f, 0.05f), rear(-0.13f, -0.68f)),
    )
    val row = long(V(0.16f, -0.36f, -0.92f), V(0.1f, -1f, 0.1f), V(0f, 0f, 1f), V(0f, 1f, 0f), 34f)
    val kicked = long(V(0.16f, -0.36f, -0.92f), V(0.12f, -0.36f, -0.92f), V(0f, 1f, 0f), V(0f, 1f, 0f), 34f)
    val curled = long(V(0.2f, -1f, 0.12f), V(0.16f, 0.82f, 0.55f), V(1f, 0f, 0f), V(0f, 0f, -1f), 8f)
    val rack = long(V(0.6f, -0.78f, 0.25f), V(-0.08f, 1f, 0.06f), V(1f, 0f, 0f), V(1f, 0f, 0f), 6f)
    val press = long(V(0.2f, 0.98f, 0.04f), V(-0.06f, 1f, 0.02f), V(1f, 0f, 0f), V(1f, 0f, 0f), 6f)
    val stand = tall()
    val one = listOf(stand, row, kicked, row, curled, rack, press, rack)
    val both = one + one.map(::mirrored)
    standingUp(setOf(Muscle.LEGS, Muscle.BICEPS, Muscle.TRICEPS, Muscle.SHOULDERS), 16f, both.mapIndexed { i, body -> i / both.size.toFloat() to body }, start = 1.2f)
}

/** Feet together over a rolled towel and back. */
private val towelHoppers = run {
    fun at(x: Float, hip: Float, up: Float, lean: Float) = upright(
        V(x, hip, -0.06f), lean = lean, arms = GUARD_FISTS,
        legs = { side, _ -> foot(x + side * 0.08f, 0f, 0f, 0.08f + up) },
    )
    val left = at(0.3f, 0.76f, 0f, 16f)
    val over = at(0f, 1.02f, 0.26f, 8f)
    standingUp(
        setOf(Muscle.LEGS, Muscle.CALVES), 1.6f,
        listOf(0f to left, 0.12f to left, 0.3f to over, 0.5f to mirrored(left), 0.62f to mirrored(left), 0.8f to over),
        start = 0.25f,
    ) { _, _ -> add(V(0f, 0.05f, -0.25f), V(0f, 0.05f, 0.3f), 0.05f, 0.05f, TOWEL) }
}

/** Hands behind the head, a knee up to the opposite elbow, and the other. */
private val steamEngine = run {
    fun behindHead(knee: Float, twist: Float) = upright(
        V(0f, 0.87f, 0f), lean = 14f * knee, twist = twist,
        arms = { side, shoulder ->
            // Where the head is, turned with the trunk.
            val turn = rad(twist)
            val out = V(cos(turn), 0f, -sin(turn)) * side
            val ahead = V(sin(turn), 0f, cos(turn))
            val at = shoulder - out * 0.065f + V(0f, 0.25f, 0f) - ahead * (0.13f - 0.06f * knee)
            Arm(at, out + ahead * (0.25f + 0.5f * knee), Grip.FIST, -out)
        },
        legs = { side, _ -> foot(side * 0.14f, 0f) },
    )
    fun lifted(body: Body, left: Boolean) = Body(
        body.neck, body.hip, body.front, body.head, body.arms,
        legs = { side, joint ->
            if ((side > 0) == left) Leg(V(side * 0.02f, 0.66f, 0.3f), V(-side * 0.25f, 0.45f, 1f), V(0f, -0.11f, 0.07f))
            else body.legs(side, joint)
        },
    )
    val rest = behindHead(0f, 0f)
    // The left knee meets the right elbow: the trunk turns to the left.
    val one = lifted(behindHead(1f, 34f), true)
    val two = lifted(behindHead(1f, -34f), false)
    standingUp(CORE, 2.8f, listOf(0f to rest, 0.22f to one, 0.3f to one, 0.5f to rest, 0.72f to two, 0.8f to two), start = 0.4f)
}

/** Where the feet and hips are when a cut to one side lands, or between cuts. */
private class Stance(val x: Float, val y: Float, val lean: Float, val left: V, val right: V, val arms: Float)

/**
 * As a running back: on the spot with the knees high, then cutting low from one
 * side to the other, off the outside foot, and running again.
 */
private val halfback = run {
    val running = 1.8f
    val cut = 0.62f
    val period = running + 4 * cut
    val standing = Stance(0f, 0.9f, 10f, V(0.11f, 0.08f, 0f), V(-0.11f, 0.08f, 0f), 0f)
    val toLeft = Stance(0.3f, 0.6f, 38f, V(0.6f, 0.08f, 0.04f), V(0.14f, 0.22f, -0.28f), 0.8f)
    val toRight = Stance(-0.3f, 0.6f, 38f, V(-0.14f, 0.22f, -0.28f), V(-0.6f, 0.08f, 0.04f), -0.8f)
    val stances = listOf(standing, toLeft, toRight, toLeft, standing)
    Scene(setOf(Muscle.LEGS), period, V(0f, 0.75f, 0f), 0.6f, 3.9f, 0.45f) { x, parts ->
        val t = x * period
        val cutting = t >= running
        val k = if (cutting) ((t - running) / cut).toInt().coerceAtMost(3) else 0
        val from = stances[k]
        val to = if (cutting) stances[k + 1] else standing
        // Off the ground for the first part of each cut, then planted.
        val go = if (cutting) ease((t - running - k * cut) / (cut * 0.7f)) else 0f
        val air = sin(PI_F * go)
        val step = if (cutting) 0f else sin(PI_F * t / 0.3f)

        fun leg(side: Float): Leg {
            val a = if (side > 0) from.left else from.right
            val b = if (side > 0) to.left else to.right
            val up = (step * side).coerceAtLeast(0f)
            val ankle = mix(a, b, go) + V(0f, 0.13f * air, 0f) + V(0f, 0.4f, 0.1f) * up
            // A foot off the floor and behind trails with its toes down.
            val trailing = ((-ankle.z - 0.04f) / 0.2f).coerceIn(0f, 1f)
            val flat = V(side * 0.03f, -0.035f, 0.13f)
            return Leg(
                ankle,
                mix(V(side * 0.2f, 0.15f, 1f), V(0f, -0.5f, 1f), trailing),
                mix(mix(flat, V(0f, -0.11f, 0.06f), up), V(0f, -0.12f, 0.02f), trailing),
            )
        }
        val swing = if (cutting) from.arms + (to.arms - from.arms) * go else -step
        val arm: (Float, V) -> Arm = { side, shoulder ->
            val ahead = 0.5f + 0.5f * swing * side
            fun own(v: V) = V(v.x * side, v.y, v.z)
            val upper = own(mix(V(0.35f, -0.6f, -0.72f), V(0.3f, -0.75f, 0.6f), ahead))
            val fore = own(mix(V(0.1f, -0.55f, 0.83f), V(-0.15f, 0.62f, 0.77f), ahead))
            val posed = posed(shoulder, upper, fore, fore, V(0f, 0f, -1f))
            Arm(posed.hand, posed.pole, Grip.FIST, posed.line)
        }
        val hip = V(
            from.x + (to.x - from.x) * go,
            from.y + (to.y - from.y) * go + 0.09f * air + 0.035f * abs(step),
            -0.06f,
        )
        parts(upright(hip, lean = from.lean + (to.lean - from.lean) * go, arms = arm, legs = { side, _ -> leg(side) }))
    }
}

internal val coreSynergisticsScenes: Map<String, Scene> = mapOf(
    "Stacked Foot / Staggered Hands Push-Ups" to staggered,
    "Banana Rolls" to bananaRolls,
    "Leaning Crescent Lunges" to crescentLunges,
    "Squat Runs" to squatRuns,
    "Sphinx Push-Ups" to sphinx,
    "Bow to Boat" to bowToBoat,
    "Low Lateral Skaters" to lateralSkaters,
    "Lunge & Reach" to lungeAndReach,
    "Prison Cell Push-Ups" to prisonCell,
    "Side Hip Raise" to sideHipRaise,
    "Squat X-Press" to xPress,
    "Plank to Chaturanga Run" to chaturangaRun,
    "Walking Push-Ups" to walkingPushUps,
    "Superman Banana" to supermanBanana,
    "Lunge Kickback Curl Press" to kickbackCurlPress,
    "Towel Hoppers" to towelHoppers,
    "Reach High & Under Push-Ups" to reachHighAndUnder,
    "Steam Engine" to steamEngine,
    "Dreya Rolls" to dreyaRolls,
    "Plank to Chaturanga Iso" to chaturangaIso,
    "Halfback" to halfback,
    "Table Dip Leg Raises" to tableDips,
)
