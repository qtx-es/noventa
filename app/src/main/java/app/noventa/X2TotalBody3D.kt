package app.noventa

import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * X2 Total Body in three dimensions, as done in the video. The figure looks towards +z;
 * side +1 is its left.
 */

private val BIG_BALL_COLOR = Color(0xFF2F6FD0)
private val MED_BALL_COLOR = Color(0xFF3B4252)
private const val BIG = 0.3f
private const val MED = 0.115f

private fun Parts.ball(at: V, radius: Float, color: Color) = add(at, at, radius, radius, color)

// --- 1-Arm Chest Press ---

/**
 * Lying on a stability ball under the upper back, the hips up and the feet wide: one dumbbell is
 * pressed from the chest to the ceiling while the other arm rests out to its side. Then the other arm.
 */
private val oneArmChestPress = run {
    val hipY = 0.58f
    fun bridge(press: Float): Body = Body(
        neck = V(0f, hipY + 0.08f, -0.5f), hip = V(0f, hipY, 0f), front = V(0f, 1f, 0f), head = V(0f, hipY + 0.02f, -0.72f),
        arms = { side, shoulder ->
            if (side > 0f) {
                // The dumbbell goes from beside the chest to straight above the shoulder.
                val hand = shoulder + mix(V(-0.07f, 0.2f, 0.1f), V(-0.07f, 0.62f, 0.02f), press)
                Arm(hand, V(side, -0.2f, 0f), Grip.DUMBBELL, V(0f, 0f, 1f))
            } else {
                Arm(shoulder + V(-0.5f, -0.22f, 0.05f), V(0f, -1f, 0f), Grip.FIST, V(0f, 0f, 1f))
            }
        },
        legs = { side, _ -> Leg(V(side * 0.22f, 0.08f, 0.42f), V(0f, 1f, 0.2f), V(0f, -0.035f, 0.13f)) },
    )
    val down = bridge(0f)
    val up = bridge(1f)
    val other = listOf(down, up).map(::mirrored)
    keyed(
        setOf(Muscle.CHEST, Muscle.TRICEPS, Muscle.SHOULDERS), 8f,
        listOf(
            0f to down, 0.07f to up, 0.16f to down, 0.23f to up, 0.32f to down, 0.4f to down,
            0.5f to other[0], 0.57f to other[1], 0.66f to other[0], 0.73f to other[1], 0.82f to other[0], 0.9f to other[0],
        ),
        target = V(0f, 0.5f, -0.05f), height = 0.5f, zoom = 3.9f, start = 1.0f, swing = 0.7f,
    ) { _, _ -> ball(V(0f, BIG, -0.42f), BIG, BIG_BALL_COLOR) }
}

// --- Pull-ups ---

/**
 * Hanging from the bar by [apart] hands and pulled up [rise] of the way. The knees tuck by [tuck], the legs
 * open by [spread], and [pike] lifts them straight out in front (a V) or, when negative, swings them behind.
 */
internal fun onTheBar(
    apart: Float, grip: Grip, wide: Float, forward: Float, rise: Float,
    tuck: Float = 0f, spread: Float = 0f, pike: Float = 0f,
): Body {
    val drop = sqrt((0.605f * 0.605f - (apart - 0.2f) * (apart - 0.2f)).coerceAtLeast(0f))
    val neck = mix(V(0f, BAR - drop + 0.03f, -0.03f), V(0f, 2.2f, -0.16f), rise)
    val lean = 0.04f + 0.28f * rise
    val up = V(0f, cos(lean), -sin(lean))
    return Body(
        neck, neck - up * TORSO, V(0f, sin(lean), cos(lean)), neck + V(0f, 0.21f, -0.01f),
        arms = { side, _ -> Arm(V(side * apart, BAR, 0f), V(side * wide, -1f, forward), grip) },
        legs = { side, joint ->
            val knee = joint + V(side * (0.01f + 0.6f * spread), -0.96f, 0.28f).unit() * THIGH
            val ankle = knee + V(side * (spread * 1.1f - 0.06f), -0.45f, -0.9f).unit() * SHIN
            val tucked = joint + V(side * 0.03f, -0.28f, 0.12f)
            val level = joint + V(side * 0.04f, 0.1f, 0.8f)
            val behind = joint + V(side * 0.03f, -0.6f, -0.55f)
            val low = mix(ankle, tucked, tuck)
            val ankleNow = if (pike >= 0f) mix(low, level, pike) else mix(low, behind, -pike)
            Leg(ankleNow, V(0f, 0.6f * tuck + 0.5f * pike.coerceAtLeast(0f), 1f), V(0f, -0.1f, -0.04f))
        },
    )
}

internal fun pulling(period: Float, keys: List<Pair<Float, Body>>) = keyed(
    PULL, period, keys, target = V(0f, 1.33f, 0f), height = 0.55f, zoom = 2.95f, start = 2.5f,
    props = { _, _ -> bar(BAR) },
)

/** A pull-up with each hand position of the bar: wide, closed, reverse and neutral. */
private val fourPositionPullUp = run {
    val grips = listOf(
        listOf(0.44f, Grip.OVER, 0.7f, 0.15f),
        listOf(0.09f, Grip.OVER, 0.6f, 0.45f),
        listOf(0.2f, Grip.UNDER, 0.2f, 0.6f),
        listOf(0.16f, Grip.FIST, 0.3f, 0.35f),
    )
    val keys = grips.flatMapIndexed { i, g ->
        fun at(rise: Float) = onTheBar(g[0] as Float, g[1] as Grip, g[2] as Float, g[3] as Float, rise)
        val t = i * 0.25f
        listOf(t to at(0f), t + 0.02f to at(0f), t + 0.1f to at(1f), t + 0.15f to at(1f), t + 0.23f to at(0f))
    }
    pulling(12f, keys)
}

/** Pulling up, the knees come up to the chest at the top, and go down with the body. */
private val crunchyLeverPullUp = run {
    fun at(rise: Float, tuck: Float) = onTheBar(0.3f, Grip.OVER, 0.6f, 0.1f, rise, tuck)
    pulling(
        3.6f,
        listOf(0f to at(0f, 0f), 0.08f to at(0f, 0f), 0.4f to at(1f, 0f), 0.5f to at(1f, 1f), 0.62f to at(1f, 1f), 0.72f to at(0.85f, 0f), 0.92f to at(0f, 0f)),
    )
}

// --- Push-ups on things ---

/** The chest and shoulders going down between two medicine balls and up again, then round into a side plank. */
private val pushUpSideArmBalance = run {
    val lift = 2f * MED
    fun planked(height: Float) = plank(
        height, apart = 0.27f,
        arms = { side, _ -> Arm(V(side * 0.27f, PALM + lift, 0.47f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
    )
    // On the ball under the support hand, the body in a straight diagonal; the top arm and leg go up.
    fun balanced(side: Float, open: Float): Body {
        val length = SHIN + THIGH + TORSO
        val sine = (1.0f - 0.1f) / length
        val up = V(0f, sine, sqrt(1f - sine * sine))
        val front = V(-side, 0f, 0f)
        val neck = V(0f, 0.1f, TOES) + up * length
        val hip = neck - up * TORSO
        val back = V(0f, -up.y, -up.z)
        val leg = rad(38f * open)
        val way = back * cos(leg) + V(0f, up.z, -up.y) * sin(leg)
        return Body(
            neck, hip, front, neck + up * 0.2f,
            arms = { s, shoulder ->
                if (s != side) Arm(shoulder + mix(V(0f, -0.1f, -0.6f), V(0f, 0.7f, 0f), open), V(0f, 0.2f, -1f), Grip.FIST, V(0f, 1f, 0f))
                else Arm(V(-side * 0.25f, PALM + lift, 0.47f), V(0f, 0.2f, -1f), Grip.FLOOR, V(-side, 0f, 0.3f))
            },
            legs = { s, _ ->
                if (s != side) Leg(hip + way * (THIGH + SHIN), front, V(-side * 0.09f, 0.02f, 0f))
                else Leg(V(0f, 0.1f, TOES), front, V(-side * 0.09f, -0.02f, 0f))
            },
        )
    }
    val top = planked(0.8f)
    val low = planked(0.5f)
    keyed(
        setOf(Muscle.CHEST, Muscle.SHOULDERS, Muscle.ABS), 9f,
        listOf(
            0f to top, 0.06f to low, 0.12f to top, 0.22f to balanced(1f, 0f), 0.3f to balanced(1f, 1f), 0.38f to balanced(1f, 1f), 0.46f to top,
            0.5f to top, 0.56f to low, 0.62f to top, 0.72f to balanced(-1f, 0f), 0.8f to balanced(-1f, 1f), 0.88f to balanced(-1f, 1f), 0.96f to top,
        ),
        target = V(0f, 0.5f, 0f), height = 0.7f, zoom = 3.9f, start = 1.0f, swing = 0.7f,
    ) { _, _ ->
        listOf(-0.27f, 0.27f).forEach { ball(V(it, MED, 0.47f), MED, MED_BALL_COLOR) }
    }
}

/** A push-up with the hands on a stability ball; at the top the hands leave it. */
private val boingPushUp = run {
    val ballTop = 2f * BIG
    fun on(height: Float, hands: Float = 0f) = plank(
        height, apart = 0.15f,
        arms = { side, _ -> Arm(V(side * 0.14f, ballTop + PALM + hands, 0.47f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
    )
    val low = on(0.82f)
    val top = on(1.03f)
    val air = on(1.16f, 0.1f)
    keyed(
        setOf(Muscle.CHEST, Muscle.TRICEPS), 2.4f,
        listOf(0f to top, 0.25f to low, 0.4f to low, 0.55f to air, 0.7f to top, 0.9f to top),
        target = V(0f, 0.5f, 0.1f), height = 0.8f, zoom = 3.6f, start = 1.3f, swing = 0.7f,
    ) { _, _ -> ball(V(0f, BIG, 0.47f), BIG, BIG_BALL_COLOR) }
}

// --- Standing with weights ---

private val WEIGHTS = hanging(Grip.DUMBBELL)
private val RACK = arms(V(0.6f, -0.78f, 0.25f), V(-0.08f, 1f, 0.06f), V(1f, 0f, 0f), V(1f, 0f, 0f))
private val OVERHEAD = arms(V(0.2f, 0.98f, 0.04f), V(-0.06f, 1f, 0.02f), V(1f, 0f, 0f), V(1f, 0f, 0f))

private fun rear(x: Float, z: Float, lift: Float = 0.1f) = tiptoe(x, z, lift, 0.05f).let { Leg(it.ankle, V(0f, -0.6f, 1f), it.toe) }

/** The lunge: the left foot ahead and the right far behind, the knees at right angles. */
private fun lunging(arms: (Float, V) -> Arm, hip: Float = 0.53f): Body =
    upright(V(0f, hip, -0.08f), lean = 6f, arms = arms, legs = legs(foot(0.13f, 0.34f, 0.05f), rear(-0.13f, -0.68f)))

/** Dumbbells at the shoulders, down into a lunge, press at the bottom, and jump to switch legs. */
private val switchLungePress = run {
    val stand = upright(V(0f, 0.89f, 0f), arms = RACK, legs = feet(0.13f))
    val rack = lunging(RACK)
    val press = lunging(OVERHEAD)
    val jump = upright(
        V(0f, 1.05f, 0f), arms = RACK,
        legs = legs(Leg(V(0.13f, 0.5f, 0.3f), V(0f, 0.4f, 1f), V(0f, -0.1f, 0.05f)), Leg(V(-0.13f, 0.45f, -0.3f), V(0f, -0.4f, 1f), V(0f, -0.1f, 0.05f))),
    )
    keyed(
        setOf(Muscle.LEGS, Muscle.SHOULDERS), 6f,
        listOf(
            0f to stand, 0.07f to rack, 0.16f to press, 0.26f to press, 0.33f to rack, 0.4f to jump,
            0.5f to mirrored(rack), 0.58f to mirrored(press), 0.68f to mirrored(press), 0.75f to mirrored(rack), 0.82f to mirrored(jump), 0.92f to stand,
        ),
        target = V(0f, 0.8f, 0f), height = 0.6f, zoom = 3.6f, start = 1.3f, swing = 0.7f,
    )
}

/** All the weight on the left foot, the trunk and the right leg level with the floor. */
private fun warrior3(arms: (Float, V) -> Arm): Body = upright(
    V(0f, 0.89f, 0f), lean = 90f, arms = arms,
    legs = { side, _ ->
        if (side > 0) foot(0.1f, 0f)
        else Leg(V(-0.1f, 0.89f, -0.815f), V(0f, -0.3f, 1f), V(0f, -0.09f, 0.03f))
    },
)

private fun bothSides(muscles: Set<Muscle>, period: Float, stand: Body, bent: Body, worked: Body, target: V, height: Float, zoom: Float, start: Float, props: Parts.(Float, Body) -> Unit = { _, _ -> }) =
    keyed(
        muscles, period,
        listOf(
            0f to stand, 0.08f to bent, 0.17f to worked, 0.26f to bent, 0.35f to worked, 0.43f to bent,
            0.5f to stand, 0.58f to mirrored(bent), 0.67f to mirrored(worked), 0.76f to mirrored(bent), 0.85f to mirrored(worked), 0.93f to mirrored(bent),
        ),
        target = target, height = height, zoom = zoom, start = start, swing = 0.6f, props = props,
    )

/** Elbows tucked along the trunk, then the forearms swung back until the arms are straight. */
private val warrior3Kickback = run {
    val bent = warrior3(arms(V(0.1f, -0.25f, -1f), V(0.05f, -1f, -0.1f), behind = V(0f, 1f, 0f)))
    val kicked = warrior3(arms(V(0.1f, -0.25f, -1f), V(0.08f, -0.2f, -1f), behind = V(0f, 1f, 0f)))
    val stand = upright(V(0f, 0.89f, 0f), arms = WEIGHTS, legs = feet(0.1f))
    bothSides(setOf(Muscle.TRICEPS, Muscle.LEGS), 7f, stand, bent, kicked, V(0f, 0.7f, 0.1f), 0.5f, 4.0f, 1.5f)
}

/** The same position, the elbows still, curling the weights up to the shoulders. */
private val warrior3Curl = run {
    val down = warrior3(arms(V(0.12f, -1f, 0f), V(0.08f, -1f, 0.05f)))
    val curled = warrior3(arms(V(0.12f, -1f, 0f), V(0.05f, 0.96f, 0.2f)))
    val stand = upright(V(0f, 0.89f, 0f), arms = WEIGHTS, legs = feet(0.1f))
    bothSides(setOf(Muscle.BICEPS, Muscle.LEGS), 7f, stand, down, curled, V(0f, 0.7f, 0.1f), 0.5f, 4.0f, 1.5f)
}

/** In a half chair: curl, press overhead, and swim the arms out and down to the sides. */
private val swimmersCurlPress = run {
    fun chair(arms: (Float, V) -> Arm) = upright(V(0f, 0.58f, -0.22f), lean = 20f, arms = arms, legs = feet(0.15f, 0f, out = 0.1f))
    val hang = chair(WEIGHTS)
    val curl = chair(arms(V(0.2f, -1f, 0.12f), V(0.16f, 0.82f, 0.55f), V(1f, 0f, 0f), V(0f, 0f, -1f)))
    val rack = chair(RACK)
    val press = chair(OVERHEAD)
    val out = chair(arms(V(1f, 0.25f, 0f), V(1f, -0.2f, 0.05f), V(0f, 0f, 1f), V(0f, 0f, -1f)))
    keyed(
        setOf(Muscle.BICEPS, Muscle.SHOULDERS, Muscle.LEGS), 5f,
        listOf(0f to hang, 0.12f to curl, 0.25f to rack, 0.4f to press, 0.52f to press, 0.68f to out, 0.85f to hang),
        target = V(0f, 0.8f, -0.1f), height = 0.5f, zoom = 3.6f, start = 1.2f, swing = 0.7f,
    )
}

// --- Leaning on the ball ---

/**
 * On the left foot, bent forward with the left hand on a stability ball, the right leg out behind;
 * the right forearm hangs and swings back until the arm is straight along the trunk.
 */
private val balanceKickback = run {
    fun leaning(fore: V): Body = upright(
        V(0f, 0.84f, -0.05f), lean = 55f,
        arms = { side, shoulder ->
            if (side > 0f) Arm(V(0.12f, 2f * BIG + PALM, 0.6f), V(1f, 0.2f, -0.3f), Grip.FLOOR, V(0f, 0f, 1f))
            else arms(V(0.1f, -0.5f, -0.85f), fore, behind = V(0f, 1f, 0f))(side, shoulder)
        },
        legs = { side, _ ->
            if (side > 0f) foot(0.1f, 0f)
            else Leg(V(-0.12f, 0.82f, -0.85f), V(0f, -0.3f, 1f), V(0f, -0.09f, 0.03f))
        },
    )
    val bent = leaning(V(0.05f, -1f, 0f))
    val kicked = leaning(V(0.1f, -0.5f, -0.85f))
    keyed(
        setOf(Muscle.TRICEPS, Muscle.LEGS), 6f,
        listOf(0f to bent, 0.1f to kicked, 0.2f to bent, 0.3f to kicked, 0.4f to bent, 0.5f to mirrored(bent), 0.6f to mirrored(kicked), 0.7f to mirrored(bent), 0.8f to mirrored(kicked), 0.9f to mirrored(bent)),
        target = V(0f, 0.7f, 0.25f), height = 0.5f, zoom = 3.3f, start = 1.4f, swing = 0.6f,
    ) { _, body ->
        val x = if (body.legs(1f, V(0f, 0f, 0f)).ankle.y < 0.2f) 0.12f else -0.12f
        ball(V(x, BIG, 0.6f), BIG, BIG_BALL_COLOR)
    }
}

/** A deep lunge, the left elbow braced on the front thigh, curling the dumbbell up to the shoulder. */
private val rocketLauncherPreacherCurl = run {
    fun lunge(hand: V, pole: V) = upright(
        V(0f, 0.47f, 0.05f), lean = 40f,
        arms = { side, shoulder ->
            if (side > 0f) Arm(shoulder + hand, pole, Grip.DUMBBELL, V(1f, 0f, 0f))
            else Arm(V(-0.13f, 0.62f, 0.28f), V(-1f, 0f, 0f), Grip.FIST, V(0f, 0f, 1f))
        },
        legs = legs(foot(0.13f, 0.5f, 0.05f), rear(-0.13f, -0.72f)),
    )
    val down = lunge(V(0f, -0.5f, 0.3f), V(0f, -1f, -0.2f))
    val curled = lunge(V(-0.02f, -0.08f, 0.3f), V(0f, -0.6f, -0.2f))
    keyed(
        setOf(Muscle.BICEPS, Muscle.LEGS), 6f,
        listOf(0f to down, 0.1f to curled, 0.2f to down, 0.3f to curled, 0.4f to down, 0.5f to mirrored(down), 0.6f to mirrored(curled), 0.7f to mirrored(down), 0.8f to mirrored(curled), 0.9f to mirrored(down)),
        target = V(0f, 0.55f, 0.1f), height = 0.5f, zoom = 3.4f, start = 1.2f, swing = 0.7f,
    )
}

// --- Burpee ---

private fun handsAt(z: Float): (Float, V) -> Arm = { side, _ ->
    Arm(V(side * 0.2f, PALM, z), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f))
}

/** Down with the hands, kick both feet up and back like a mule, land in the plank, and jump back up. */
private val muleKickBurpee = run {
    val standing = upright(V(0f, 0.89f, 0.02f), arms = hanging(Grip.FIST), legs = feet(0.1f, 0.02f, out = 0f))
    val crouch = upright(V(0f, 0.5f, -0.12f), lean = 78f, arms = handsAt(0.47f), legs = feet(0.1f, 0.02f, out = 0f))
    val kick = upright(
        V(0f, 0.95f, 0.05f), lean = 160f, arms = handsAt(0.47f),
        legs = { side, _ -> Leg(V(side * 0.1f, 1.0f, -0.7f), V(0f, 1f, 0.5f), V(0f, -0.09f, -0.03f)) },
    )
    val planked = plank(0.62f)
    val jump = upright(
        V(0f, 1.15f, 0.02f), arms = arms(V(0.2f, 0.98f, 0.04f), V(-0.06f, 1f, 0.02f), V(1f, 0f, 0f), V(1f, 0f, 0f), Grip.FIST),
        legs = { side, _ -> Leg(V(side * 0.1f, 0.4f, 0.02f), V(0f, 0.2f, 1f), V(0f, -0.1f, 0.05f)) },
    )
    keyed(
        setOf(Muscle.LEGS, Muscle.CHEST, Muscle.ABS), 5f,
        listOf(0f to standing, 0.1f to crouch, 0.2f to crouch, 0.3f to kick, 0.4f to planked, 0.5f to planked, 0.6f to crouch, 0.72f to jump, 0.84f to standing),
        target = V(0f, 0.7f, -0.1f), height = 0.7f, zoom = 2.7f, start = 1.2f, swing = 0.7f,
    )
}

internal val x2TotalBodyScenes = mapOf(
    "1-Arm Chest Press" to oneArmChestPress,
    "4-Position Pull-Up" to fourPositionPullUp,
    "Push-Up Side Arm Balance" to pushUpSideArmBalance,
    "Switch Lunge Press" to switchLungePress,
    "Warrior 3 Kickback" to warrior3Kickback,
    "Warrior 3 Curl" to warrior3Curl,
    "Boing Push-Up" to boingPushUp,
    "Crunchy Lever Pull-Up" to crunchyLeverPullUp,
    "Mule Kick Burpee" to muleKickBurpee,
    "Swimmer's Curl Press in Half Chair" to swimmersCurlPress,
    "Balance Kickback on Stability Ball" to balanceKickback,
    "Rocket Launcher Preacher Curl" to rocketLauncherPreacherCurl,
)
