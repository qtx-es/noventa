package app.noventa

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Chest, Shoulders & Triceps in three dimensions, as done in the videos, and the
 * push-up positions that Core Synergistics also goes through. The figure looks
 * towards +z; side +1 is its left.
 */

private val PUSH = setOf(Muscle.CHEST, Muscle.TRICEPS)
private val PRESS = setOf(Muscle.SHOULDERS, Muscle.TRICEPS)

internal const val PALM = 0.035f
internal const val TOES = -0.75f

// --- Positions on the floor ---

/**
 * Straight from the ankles to a neck [height] off the floor, on the hands, which
 * are [apart] from the middle and [along] the floor. [shift] moves the shoulders
 * to a side, [feetApart] the feet, and [up] raises them.
 */
internal fun plank(
    height: Float,
    apart: Float = 0.29f,
    along: Float = 0.47f,
    wide: Float = 0.8f,
    back: Float = 0.7f,
    shift: Float = 0f,
    feetApart: Float = 0.09f,
    fingers: (Float) -> V = { V(it * 0.15f, 0f, 1f) },
    arms: ((side: Float, shoulder: V) -> Arm)? = null,
    legs: ((side: Float, joint: V) -> Leg)? = null,
    ankle: Float = 0.13f,
): Body {
    val length = SHIN + THIGH + TORSO
    val sine = ((height - ankle) / length).coerceIn(-1f, 1f)
    val up = V(0f, sine, sqrt(1f - sine * sine))
    val front = V(0f, -up.z, up.y)
    val heel = V(0f, ankle, TOES)
    val neck = heel + up * length + V(shift, 0f, 0f)
    return Body(
        neck, neck - up * TORSO, front, neck + up * 0.2f - front * 0.05f,
        arms = arms ?: { side, _ -> Arm(V(side * apart, PALM, along), V(side * wide, 0.25f, -back), Grip.FLOOR, fingers(side)) },
        legs = legs ?: { side, _ -> Leg(heel + V(side * feetApart, 0f, 0f), front, V(0f, -0.09f, 0.03f)) },
    )
}

private fun floorScene(period: Float, keys: List<Pair<Float, Body>>, muscles: Set<Muscle> = PUSH, start: Float = 1f, props: Parts.(Float, Body) -> Unit = { _, _ -> }) =
    keyed(muscles, period, keys, target = V(0f, 0.32f, 0.02f), height = 1.1f, zoom = 5.4f, start = start, props = props)

/** Down slowly in two stages, held, and up the same way. */
private val threeInOne = run {
    val top = plank(0.62f, apart = 0.3f)
    val half = plank(0.42f, apart = 0.3f)
    val low = plank(0.23f, apart = 0.3f)
    floorScene(
        9f,
        listOf(0f to top, 0.06f to top, 0.18f to half, 0.28f to half, 0.4f to low, 0.56f to low, 0.66f to half, 0.76f to half, 0.88f to top),
    )
}

/** The hands back by the ribs, so that the shoulders hang well ahead of them. */
private val plange = run {
    fun at(height: Float) = plank(height, apart = 0.27f, along = 0.2f, wide = 0.35f, back = 1f, fingers = { V(it * 0.8f, 0f, 0.45f) })
    floorScene(3f, listOf(0f to at(0.58f), 0.1f to at(0.58f), 0.45f to at(0.25f), 0.55f to at(0.25f), 0.9f to at(0.58f)))
}

/** Down in a blink and up again, twice. */
private val twoTwitch = run {
    fun at(height: Float) = plank(height, apart = 0.3f)
    floorScene(1.6f, listOf(0f to at(0.62f), 0.1f to at(0.42f), 0.2f to at(0.46f), 0.36f to at(0.23f), 0.46f to at(0.23f), 0.66f to at(0.62f)))
}

private val sideToSide = run {
    fun at(height: Float, shift: Float) = plank(height, apart = 0.44f, wide = 1f, back = 0.3f, shift = shift)
    floorScene(
        5f,
        listOf(0f to at(0.55f, 0f), 0.16f to at(0.26f, 0f), 0.34f to at(0.28f, 0.2f), 0.52f to at(0.28f, -0.2f), 0.7f to at(0.26f, 0f), 0.86f to at(0.55f, 0f)),
        start = 0.3f,
    )
}

/** One hand slides out to the side on a plate while the other arm bends; then the other. */
private val floorFlys = run {
    fun at(height: Float, left: Float, right: Float) = plank(height, feetApart = 0.16f, arms = { side, _ ->
        val out = if (side > 0) left else right
        Arm(V(side * mix(0.27f, 0.74f, out), PALM, 0.47f), V(side * (1f - 0.7f * out), 0.35f + 0.4f * out, -0.7f * (1f - out)), Grip.FLOOR, V(side * 0.15f, 0f, 1f))
    })
    val top = at(0.6f, 0f, 0f)
    floorScene(
        6f,
        listOf(0f to top, 0.08f to top, 0.24f to at(0.32f, 1f, 0f), 0.34f to at(0.32f, 1f, 0f), 0.5f to top, 0.58f to top, 0.74f to at(0.32f, 0f, 1f), 0.84f to at(0.32f, 0f, 1f)),
        start = 0.25f,
    ) { _, body ->
        listOf(-1f, 1f).forEach { side ->
            val hand = body.arms(side, body.neck).hand
            add(V(hand.x, 0.003f, hand.z + 0.02f), V(hand.x, 0.016f, hand.z + 0.02f), 0.1f, 0.1f, STEEL, 4)
        }
    }
}

/** Wide hands; the chest goes from over one to over the other at the bottom, and up it pushes off to clap. */
private val clapPushUps = run {
    val top = plank(0.62f, apart = 0.3f)
    val low = plank(0.24f, apart = 0.3f)
    val flying = plank(0.74f, arms = { side, shoulder -> Arm(V(side * 0.025f, shoulder.y - 0.3f, shoulder.z + 0.36f), V(side, -0.2f, -0.3f), Grip.FLOOR, V(-side * 0.2f, -0.2f, 1f)) })
    floorScene(2.6f, listOf(0f to top, 0.1f to top, 0.38f to low, 0.46f to low, 0.64f to flying, 0.7f to flying, 0.84f to top), start = 0.9f)
}

/** One hand on the floor under the chest and the other behind the back, the feet wide apart. */
private val oneArm = run {
    fun at(height: Float) = plank(height, feetApart = 0.34f, arms = { side, shoulder ->
        if (side > 0) Arm(V(0.12f, PALM, 0.45f), V(0.6f, 0.3f, -0.9f), Grip.FLOOR, V(0f, 0f, 1f))
        else Arm(shoulder + V(0.14f, 0.15f, -0.36f), V(-1f, 0.6f, -0.2f), Grip.FIST, V(1f, 0f, -0.2f))
    })
    floorScene(3f, listOf(0f to at(0.6f), 0.1f to at(0.6f), 0.45f to at(0.26f), 0.55f to at(0.26f), 0.9f to at(0.6f)), start = 0.5f)
}

/**
 * The plank turned on to one hand, [side] being the arm that goes up: the other
 * stays under its shoulder. [free] is where the top hand is, from its shoulder.
 */
internal fun sidePlank(side: Float, free: V, height: Float = 0.68f): Body {
    val length = SHIN + THIGH + TORSO
    val sine = (height - 0.1f) / length
    val up = V(0f, sine, sqrt(1f - sine * sine))
    val front = V(-side, 0f, 0f)
    val heel = V(0f, 0.1f, TOES)
    val neck = heel + up * length
    return Body(
        neck, neck - up * TORSO, front, neck + up * 0.2f,
        arms = { s, shoulder ->
            if (s == side) Arm(shoulder + free, V(0f, 0.2f, -1f), Grip.FIST, free)
            else Arm(V(-side * 0.04f, PALM, 0.5f), V(0f, 0.2f, -1f), Grip.FLOOR, V(-side, 0f, 0.3f))
        },
        legs = { s, _ -> Leg(heel + V(0f, if (s == side) 0.11f else -0.02f, 0f), front, V(-side * 0.09f, -0.02f, 0f)) },
    )
}

/** A push-up, and at the top one hand goes to the ceiling; then the other. */
private val balancePushUps = run {
    val top = plank(0.62f, apart = 0.28f)
    val low = plank(0.24f, apart = 0.28f)
    floorScene(
        8f,
        listOf(
            0f to top, 0.1f to low, 0.14f to low, 0.23f to top, 0.34f to sidePlank(1f, V(0.03f, 0.6f, 0f)), 0.42f to sidePlank(1f, V(0.03f, 0.6f, 0f)),
            0.5f to top, 0.6f to low, 0.64f to low, 0.73f to top, 0.84f to sidePlank(-1f, V(-0.03f, 0.6f, 0f)), 0.92f to sidePlank(-1f, V(-0.03f, 0.6f, 0f)),
        ),
        start = 1.3f,
    )
}

/** Feet on a chair, hips high: the head goes down between the hands. */
private val pikePresses = run {
    fun at(hip: V, degrees: Float): Body {
        val up = V(0f, -sin(rad(degrees)), cos(rad(degrees)))
        val front = V(0f, -up.z, up.y)
        return Body(
            hip + up * TORSO, hip, front, hip + up * (TORSO + 0.18f) - front * 0.07f,
            arms = { side, _ -> Arm(V(side * 0.3f, PALM, 0.17f), V(side, 0.2f, 0.2f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
            legs = { side, _ -> Leg(V(side * 0.1f, 0.6f, -0.87f), V(0f, -1f, 0.5f), V(0f, -0.09f, 0.05f)) },
        )
    }
    val top = at(V(0f, 1.04f, -0.22f), 52f)
    val low = at(V(0f, 0.82f, -0.14f), 66f)
    keyed(PRESS, 3f, listOf(0f to top, 0.1f to top, 0.45f to low, 0.55f to low, 0.9f to top), target = V(0f, 0.6f, -0.2f), height = 0.8f, zoom = 4.3f, start = 1.2f) { _, _ ->
        chair(0f, -0.95f, seat = 0.5f, backrest = false)
    }
}

// --- Standing ---

private fun upTo(rise: Float, low: V, high: V) = mix(low, high, rise)

/** Elbows at shoulder height: the forearms turn from hanging to pointing up, and back. */
private val scarecrows = standing(setOf(Muscle.SHOULDERS, Muscle.BACK), 4f) { x, side, shoulder ->
    val raised = ease((x - 0.04f) / 0.2f) - ease((x - 0.74f) / 0.22f)
    val turned = ease((x - 0.3f) / 0.16f) - ease((x - 0.54f) / 0.16f)
    val upper = mix(V(side * HANG, -1f, 0f), V(side, 0.02f, 0.1f), raised)
    // Round the upper arm: down, forward and up, never through the body.
    val angle = rad(180f * turned)
    val bent = V(side * 0.02f, -cos(angle), sin(angle))
    val fore = mix(V(side * FLARE, -1f, 0.05f), bent, raised)
    posed(shoulder, upper, fore, V(side, 0f, 0f), V(0f, 0f, -1f))
}

/** Both arms with the elbows by the ears: the weights go down behind the head and up. */
private val overheadExtensions = standing(KICK, 2.8f) { x, side, shoulder ->
    val bend = there(x)
    val fore = mix(V(-side * 0.08f, 1f, 0.03f), V(-side * 0.42f, -0.5f, -0.75f), bend)
    posed(shoulder, V(side * 0.22f, 1f, 0.12f), fore, hammer(fore), V(0f, 0f, 1f))
}

private fun splitStance(muscles: Set<Muscle>, period: Float, arms: (x: Float, side: Float, shoulder: V) -> Arm) =
    Scene(muscles, period, V(0f, 1.02f, 0f), 0.55f, 4.1f, 0.3f) { x, parts ->
        parts(
            upright(
                V(0f, 0.87f, 0f), arms = { side, shoulder -> arms(x, side, shoulder) },
                legs = { side, _ -> foot(side * 0.13f, side * 0.19f) },
            ),
        )
    }

/** From the shoulders up and out, into the shape of a Y. */
private val yPresses = splitStance(PRESS, 3f) { x, side, shoulder ->
    val up = there(x)
    val upper = upTo(up, V(side * 0.45f, -0.78f, 0.42f), V(side * 0.5f, 0.87f, 0.06f))
    val fore = upTo(up, V(-side * 0.04f, 1f, 0f), V(side * 0.46f, 0.89f, 0.02f))
    posed(shoulder, upper, fore, V(side * cos(rad(25f * up)), -sin(rad(25f * up)), 0f), V(side, 0f, -0.3f))
}

/** To the sides and a little ahead, tipping the weight as if pouring at the top. */
private val pourFlys = standing(RAISE, 3f) { x, side, shoulder ->
    val rise = there(x)
    val angle = mix(13f, 90f, rise)
    val way = out(side, angle) + V(0f, 0f, 0.22f * rise)
    val tip = rad(40f * ease((rise - 0.6f) / 0.4f))
    posed(shoulder, way, way, V(0f, -sin(tip), cos(tip)))
}

/** Arms straight out to the sides, drawing small circles. */
private val weightedCircles = standing(RAISE, 1.6f) { x, side, shoulder ->
    val turn = x * 2 * PI_F
    val way = V(side, 0.02f + 0.24f * sin(turn), 0.05f + 0.24f * cos(turn))
    posed(shoulder, way, way, AHEAD_Z)
}

/** One arm points ahead while the other winds up behind the head and throws; then they change. */
private val throwTheBomb = run {
    val aim = V(0.04f, -0.02f, 1f)
    fun at(upper: V, fore: V): Body {
        val throwing: (Float, V) -> Arm = arms(upper, fore, V(1f, 0f, 0f), behind = V(0.4f, 0f, 1f))
        val pointing: (Float, V) -> Arm = arms(aim, aim, V(1f, 0f, 0f), behind = V(0f, -1f, 0f), grip = Grip.FIST)
        return upright(
            V(0f, 0.87f, 0f), arms = each(pointing, throwing),
            legs = legs(foot(0.13f, 0.2f), foot(-0.13f, -0.2f)),
        )
    }
    val cocked = at(V(0.55f, 0.75f, -0.15f), V(-0.55f, 0.1f, -0.8f))
    val thrown = at(V(0.12f, 0.9f, 0.45f), V(-0.02f, 0.75f, 0.66f))
    keyed(
        PRESS, 6f,
        listOf(
            0f to cocked, 0.1f to thrown, 0.16f to thrown, 0.26f to cocked, 0.32f to cocked, 0.4f to thrown,
            0.5f to mirrored(cocked), 0.6f to mirrored(thrown), 0.66f to mirrored(thrown), 0.76f to mirrored(cocked), 0.82f to mirrored(cocked), 0.9f to mirrored(thrown),
        ),
        target = V(0f, 1.02f, 0f), height = 0.55f, zoom = 4f, start = 0.8f,
    )
}

/** The right arm overhead: the weight goes down behind the head, and then in front of it. */
private val frontToBack = run {
    fun at(fore: V, line: V = V(1f, 0f, 0f)): Body {
        val working: (Float, V) -> Arm = arms(V(-0.13f, 1f, 0.18f), fore, line, behind = V(0f, 0f, 1f))
        val resting: (Float, V) -> Arm = onHips(V(0f, 0.89f, 0f))
        return upright(V(0f, 0.89f, 0f), arms = each(resting, working), legs = feet(0.16f))
    }
    // For the right arm, -x of `arms` is towards the middle.
    val straight = at(V(0f, 1f, 0f), V(0f, 0f, 1f))
    val behind = at(V(-0.45f, -0.1f, -0.89f))
    val front = at(V(-0.7f, -0.15f, 0.7f))
    // The weight changes hands in front of the chest.
    val together: (Float, V) -> Arm = { side, shoulder -> Arm(V(side * 0.07f, shoulder.y - 0.1f, 0.42f), V(side, -0.6f, -0.2f), Grip.DUMBBELL, V(1f, 0f, 0f)) }
    val swap = upright(V(0f, 0.89f, 0f), arms = together, legs = feet(0.16f))
    val keys = listOf(0f to straight, 0.1f to behind, 0.13f to behind, 0.22f to straight, 0.32f to front, 0.35f to front, 0.43f to straight)
    val both = keys + (0.48f to swap) + keys.map { 0.52f + it.first to mirrored(it.second) } + (0.99f to swap)
    keyed(KICK, 9f, both, target = V(0f, 1.02f, 0f), height = 0.55f, zoom = 4f, start = 0.5f)
}

/** Raise to the sides; then row to the chest, turn the weights up and press. */
private val flyRowPresses = run {
    fun at(upper: V, fore: V, line: V) =
        upright(V(0f, 0.89f, 0f), arms = arms(upper, fore, line, behind = V(1f, 0f, -0.3f)), legs = feet(0.15f))
    val hang = upright(V(0f, 0.89f, 0f), arms = hanging(), legs = feet(0.15f))
    val fly = at(V(1f, 0.02f, 0.12f), V(1f, 0f, 0.14f), V(0f, 0f, 1f))
    val row = at(V(1f, 0f, 0.25f), V(-0.8f, -0.4f, 0.35f), V(1f, 0f, 0f))
    val rack = at(V(0.95f, -0.2f, 0.25f), V(-0.12f, 1f, 0.1f), V(1f, 0f, 0f))
    val press = at(V(0.35f, 0.94f, 0.05f), V(-0.22f, 1f, 0f), V(1f, 0f, 0f))
    keyed(
        PRESS, 8f,
        listOf(0f to hang, 0.14f to fly, 0.18f to fly, 0.3f to hang, 0.42f to row, 0.52f to rack, 0.64f to press, 0.7f to press, 0.82f to rack, 0.9f to row),
        target = V(0f, 1.02f, 0f), height = 0.55f, zoom = 4f, start = 0.25f,
    )
}

// --- Sat ---

/** From behind the head to straight ahead, slowly, sat on a chair. */
private val sloMoThrows = Scene(PRESS, 6f, V(0f, 0.78f, 0f), 0.7f, 4.3f, 0.9f) { x, parts ->
    val out = ease((x - 0.08f) / 0.36f) - ease((x - 0.56f) / 0.36f)
    // The upper arms swing forward first and the elbows open last.
    val body = upright(
        V(0f, 0.59f, -0.04f), lean = -10f,
        arms = { side, shoulder ->
            // Round through overhead: never down through the head.
            val upper = ahead(mix(158f, 92f, out)) + V(side * mix(0.28f, 0.14f, out), 0f, 0f)
            val fore = ahead(mix(292f, 92f, out * out)) + V(-side * mix(0.25f, 0.1f, out), 0f, 0f)
            posed(shoulder, upper, fore, ACROSS, V(side * 0.3f, 1f, 0f))
        },
        legs = { side, _ -> Leg(V(side * 0.16f, 0.08f, 0.4f), V(side * 0.2f, 1f, 0.6f), V(side * 0.03f, -0.035f, 0.13f)) },
    )
    parts(body).apply { chair(0f, -0.14f) }
}

/** Leaning to one side on that elbow, the other arm stretches up and over. */
private val sideLeaning = run {
    fun at(bend: Float): Body {
        val upper = V(0.3f, 0.95f, 0.05f)
        val fore = mix(V(0.34f, 0.94f, 0f), V(0.55f, -0.45f, -0.7f), bend)
        return upright(
            V(0f, 0.59f, 0f), tilt = 26f,
            arms = { side, shoulder ->
                // The left elbow rests on the left thigh.
                if (side > 0) Arm(V(0.3f, 0.66f, 0.27f), V(1f, -0.6f, -0.5f), Grip.FIST, V(0f, 0f, 1f))
                else posed(shoulder, upper, fore, mix(hammer(fore), V(1f, 0f, 0f), bend), V(0f, 0f, 1f))
            },
            legs = { side, _ -> Leg(V(side * 0.26f, 0.08f, 0.38f), V(side * 0.6f, 1f, 0.5f), V(side * 0.07f, -0.035f, 0.11f)) },
        ).let { Body(it.neck, it.hip, it.front, it.head, it.arms, it.legs, resting = 1f) }
    }
    keyed(
        KICK, 3f, listOf(0f to at(0f), 0.08f to at(0f), 0.45f to at(1f), 0.56f to at(1f), 0.93f to at(0f)),
        target = V(0f, 0.8f, 0f), height = 0.6f, zoom = 4.2f, start = 0.2f,
    ) { _, _ -> chair(0f, -0.1f) }
}

/** On the back, the arms punching up across the body in turn. */
private val crossBodyBlows = run {
    val hip = V(0f, 0.125f, 0f)
    val neck = hip + V(0f, 0f, -TORSO)
    fun at(left: Float, right: Float) = Body(
        neck, hip, V(0f, 1f, 0f), neck + V(0f, 0.045f, -0.19f),
        arms = { side, shoulder ->
            val punch = if (side > 0) left else right
            val upper = mix(V(side * 0.75f, -0.3f, 0.45f), V(-side * 0.35f, 0.93f, 0.12f), punch)
            val fore = mix(V(-side * 0.15f, 1f, -0.05f), V(-side * 0.38f, 0.92f, 0.05f), punch)
            posed(shoulder, upper, fore, V(1f, 0f, 0f), V(side, 0f, 0f))
        },
        legs = { side, _ -> Leg(V(side * 0.15f, 0.09f, 0.55f), V(0f, 1f, 0f), V(0f, -0.035f, 0.11f)) },
    )
    val down = at(0f, 0f)
    keyed(
        PUSH, 3f, listOf(0f to down, 0.06f to down, 0.24f to at(1f, 0f), 0.3f to at(1f, 0f), 0.48f to down, 0.56f to down, 0.74f to at(0f, 1f), 0.8f to at(0f, 1f), 0.98f to down),
        target = V(0f, 0.32f, -0.15f), height = 1.5f, zoom = 5f, start = 1.25f,
    )
}

internal val chestShouldersTriceps: Map<String, Scene> = mapOf(
    "Slow-Motion 3-in-1 Push-Ups" to threeInOne,
    "In & Out Shoulder Flys" to raises(converge = 0.02f),
    "Plange Push-Ups" to plange,
    "Pike Presses" to pikePresses,
    "Floor Flys" to floorFlys,
    "Scarecrows" to scarecrows,
    "Overhead Tricep Extensions" to overheadExtensions,
    "Two-Twitch Speed Push-Ups" to twoTwitch,
    "Y-Presses" to yPresses,
    "Lying Tricep Extensions" to lyingExtensions,
    "Side-to-Side Push-Ups" to sideToSide,
    "Pour Flys" to pourFlys,
    "Side-Leaning Tricep Extensions" to sideLeaning,
    "One-Arm Push-Ups" to oneArm,
    "Weighted Circles" to weightedCircles,
    "Throw the Bomb" to throwTheBomb,
    "Clap or Plyo Push-Ups" to clapPushUps,
    "Slo-Mo Throws" to sloMoThrows,
    "Front-to-Back Tricep Extensions" to frontToBack,
    "One-Arm Balance Push-Ups" to balancePushUps,
    "Fly-Row Presses" to flyRowPresses,
    "Dumbbell Cross-Body Blows" to crossBodyBlows,
)
