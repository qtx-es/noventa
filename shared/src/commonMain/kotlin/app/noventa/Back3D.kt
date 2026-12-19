package app.noventa

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Back & Biceps in three dimensions, and the movements sat on a chair. The
 * figure looks towards +z; side +1 is its left.
 */

private val TOWEL = androidx.compose.ui.graphics.Color(0xFFE9E4D8)

// --- Hanging from the bar ---

/**
 * A pull-up with each hand its own grip. [sway] moves the body along the bar and
 * out while at the top; [towel] hangs the left hand from a towel under the bar.
 */
private fun hang(
    apart: Float,
    left: Grip = Grip.OVER,
    right: Grip = Grip.OVER,
    sway: Float = 0f,
    towel: Boolean = false,
    period: Float = 3.2f,
) = Scene(PULL, period, V(0f, 1.33f, 0f), 0.55f, 2.95f, 2.5f) { x, parts ->
    // With a sway, it stays at the top long enough to go from side to side.
    val rise = if (sway == 0f) there(x) else ease((x - 0.04f) / 0.2f) - ease((x - 0.76f) / 0.2f)
    val along = if (sway == 0f) 0f else sway * sin(((x - 0.26f) / 0.48f).coerceIn(0f, 1f) * 2 * PI_F)
    val drop = sqrt((0.605f * 0.605f - (apart - 0.2f) * (apart - 0.2f)).coerceAtLeast(0f))
    val low = if (towel) 0.2f else 0f
    val neck = mix(V(0f, BAR - drop + 0.03f - low * 0.5f, -0.03f), V(along, 2.2f - low * 0.6f, -0.16f), rise)
    val lean = 0.04f + 0.28f * rise
    val up = V(0f, cos(lean), -sin(lean))
    val body = Body(
        neck, neck - up * TORSO, V(0f, sin(lean), cos(lean)), neck + V(0f, 0.21f, -0.01f),
        arms = { side, _ ->
            val grip = if (side > 0) left else right
            val hand = V(side * apart, if (towel && side > 0) BAR - low else BAR, 0f)
            Arm(hand, V(side * 0.6f, -1f, 0.4f), grip)
        },
        legs = { side, joint ->
            val knee = joint + V(side * 0.01f, -0.96f, 0.28f).unit() * THIGH
            val ankle = knee + V(-side * 0.06f, -0.45f, -0.9f).unit() * SHIN
            Leg(ankle, V(0f, 0f, 1f), V(0f, -0.1f, -0.04f))
        },
    )
    parts(body).apply {
        bar(BAR)
        if (towel) add(V(apart, BAR + 0.02f, 0f), V(apart, BAR - low - 0.12f, 0f), 0.028f, 0.034f, TOWEL)
    }
}

internal val switchGripPulls = hang(0.24f, left = Grip.OVER, right = Grip.UNDER)

// --- Curls, standing ---

/**
 * Both arms curling from [from] to [to] degrees, the forearms opened [open]
 * degrees outwards. [hammer] is how much the weight is held as one, from the
 * palms up (0) to the thumbs up (1), on the way up and on the way down.
 */
private fun curls(
    period: Float = 2.6f,
    from: Float = 12f,
    to: Float = 145f,
    open: Float = 0f,
    hammerUp: Float = 0f,
    hammerDown: Float = hammerUp,
) = standing(CURL, period) { x, side, shoulder ->
    val curl = rad(mix(from, to, there(x)))
    val out = rad(open)
    val fore = V(side * (sin(out) * sin(curl) + FLARE), -cos(curl), cos(out) * sin(curl))
    // Turns at the top and at the bottom, not on the way.
    val down = ease((x - 0.43f) / 0.11f) - ease((x - 0.93f) / 0.07f)
    val flat = V(side * cos(out), 0f, -sin(out))
    val line = mix(flat, hammer(fore), mix(hammerUp, hammerDown, down))
    posed(shoulder, V(side * HANG, -1f, 0f), fore, line)
}

/** Seven of the lower half, seven of the upper and seven of the whole way: one of each here. */
private val twentyOnes = standing(CURL, 7.8f) { x, side, shoulder ->
    val part = (x * 3f).toInt().coerceAtMost(2)
    val there = there((x * 3f) % 1f)
    val curl = when (part) {
        0 -> mix(12f, 90f, there)
        1 -> mix(90f, 146f, there)
        else -> mix(12f, 146f, there)
    }
    // From one range to the next the forearm does not jump: the upper one starts half way.
    val t = (x * 3f) % 1f
    val start = if (part == 1) mix(12f, curl, ease(t / 0.08f) * (1f - ease((t - 0.92f) / 0.08f))) else curl
    posed(shoulder, V(side * HANG, -1f, 0f), ahead(start) + V(side * FLARE, 0f, 0f), ACROSS)
}

/** One hammer curl after the other, across to the opposite shoulder. */
private val crossBodyCurls = standing(CURL, 4.4f) { x, side, shoulder ->
    val mine = if (side > 0) x < 0.5f else x >= 0.5f
    val up = if (mine) there((x * 2f) % 1f) else 0f
    // Out ahead on the way, to pass over the thigh.
    val fore = mix(V(side * FLARE, -1f, 0.04f), V(-side * 0.72f, 0.5f, 0.55f), up) + V(0f, 0f, 0.55f * sin(up * PI_F))
    val upper = mix(V(side * HANG, -1f, 0f), V(side * 0.1f, -0.95f, 0.32f), up)
    posed(shoulder, upper, fore, hammer(fore))
}

/** One curl at a time, the palm turning from back to up and on round as it rises. */
private val corkscrewCurls = standing(CURL, 4.6f) { x, side, shoulder ->
    val mine = if (side > 0) x < 0.5f else x >= 0.5f
    val up = if (mine) there((x * 2f) % 1f) else 0f
    val curl = rad(mix(10f, 146f, up))
    val fore = V(side * (FLARE - 0.1f * up), -cos(curl), sin(curl))
    val turn = rad(180f * up)
    val line = ACROSS * (side * cos(turn)) + hammer(fore) * sin(turn)
    posed(shoulder, V(side * HANG, -1f, 0f), fore, line)
}

/** Hammers straight ahead, then out to the sides. */
private val inOutHammers = standing(CURL, 4.4f) { x, side, shoulder ->
    val curl = rad(mix(12f, 145f, there((x * 2f) % 1f)))
    val open = rad(58f * second(x))
    val fore = V(side * (sin(open) * sin(curl) + FLARE), -cos(curl), cos(open) * sin(curl))
    posed(shoulder, V(side * HANG, -1f, 0f), fore, hammer(fore))
}

/** Crouched with one foot far out, the elbow braced inside the near thigh; then the other arm. */
private val oneArmConcentration = run {
    // The left arm works: the elbow inside the left thigh, the right hand on the right knee.
    fun at(curl: Float) = upright(
        V(0f, 0.55f, -0.18f), lean = 52f,
        arms = each(
            left = { side, shoulder -> posed(shoulder, V(-0.1f, -0.93f, 0.34f), mix(V(-0.15f, -1f, 0.3f), V(-0.45f, 0.75f, 0.45f), curl), V(0.6f, 0f, 0.8f)) },
            right = { side, _ -> Arm(V(-0.29f, 0.54f, 0.16f), V(-1f, 0.2f, -0.2f), Grip.FIST, V(0.3f, -1f, 0.3f)) },
        ),
        legs = { side, _ -> Leg(V(side * 0.34f, 0.08f, 0.02f), V(side * 0.7f, 0.2f, 1f), V(side * 0.08f, -0.035f, 0.1f)) },
    )
    val down = at(0f)
    val top = at(1f)
    keyed(
        CURL, 9f,
        listOf(
            0f to down, 0.1f to top, 0.14f to top, 0.23f to down, 0.27f to down, 0.36f to top, 0.4f to top, 0.47f to down,
            0.5f to mirrored(down), 0.6f to mirrored(top), 0.64f to mirrored(top), 0.73f to mirrored(down),
            0.77f to mirrored(down), 0.86f to mirrored(top), 0.9f to mirrored(top), 0.97f to mirrored(down),
        ),
        target = V(0f, 0.65f, 0f), start = 0.35f,
    )
}

// --- Bent over ---

private fun bent(muscles: Set<Muscle>, period: Float, arms: (x: Float, side: Float, shoulder: V) -> Arm) =
    Scene(muscles, period, V(0f, 0.7f, 0.02f), 0.7f, 4.7f, 0.8f) { x, parts ->
        val hip = V(0f, 0.82f, -0.2f)
        val up = V(0f, 0.55f, 0.835f)
        val neck = hip + up * TORSO
        parts(
            Body(
                neck, hip, V(0f, -up.z, up.y), neck + V(0f, 0.14f, 0.16f),
                arms = { side, shoulder -> arms(x, side, shoulder) },
                legs = legs(foot(0.15f, 0.12f), foot(-0.15f, -0.12f)),
            ),
        )
    }

private fun rowing(rise: Float, side: Float, shoulder: V, line: V) = Arm(
    mix(shoulder + V(side * 0.05f, -0.6f, 0.02f), V(side * 0.27f, 0.88f, 0.06f), rise),
    V(side * 0.25f, 0.5f, -1f), Grip.DUMBBELL, line,
)

private val reverseRows = bent(PULL, 2.6f) { x, side, shoulder -> rowing(there(x), side, shoulder, ACROSS) }

/** One rows up while the other goes down, like the rods of an engine. */
private val locomotives = bent(PULL, 1.8f) { x, side, shoulder ->
    val rise = 0.5f - side * 0.5f * cos(x * 2 * PI_F)
    rowing(rise, side, shoulder, AHEAD_Z)
}

// --- On the floor ---

/** Face down, raising arms and legs together and holding them. */
private val superman = run {
    fun at(lift: Float): Body {
        val hip = V(0f, 0.13f, 0f)
        val up = V(0f, 0.2f * lift, 1f).unit()
        val neck = hip + up * TORSO + V(0f, 0.01f, 0f)
        return Body(
            neck, hip, V(0f, -up.z, up.y), neck + V(0f, 0.05f + 0.07f * lift, 0.19f),
            arms = { side, shoulder ->
                Arm(shoulder + V(side * 0.08f, mix(-0.08f, 0.2f, lift), 0.64f), V(side, 0.2f, 0f), Grip.FIST, AHEAD_Z)
            },
            legs = { side, _ -> Leg(V(side * 0.14f, mix(0.08f, 0.36f, lift), -0.83f), V(0f, -1f, 0f), V(0f, -0.01f, -0.11f)) },
        )
    }
    keyed(
        setOf(Muscle.BACK), 4.4f, listOf(0f to at(0f), 0.08f to at(0f), 0.3f to at(1f), 0.75f to at(1f), 0.96f to at(0f)),
        target = V(0f, 0.25f, 0.05f), height = 1.3f, zoom = 4.2f, start = 1.2f,
    )
}

internal val backAndBiceps: Map<String, Scene> = mapOf(
    "Twenty-Ones" to twentyOnes,
    "One-Arm Cross-Body Curls" to crossBodyCurls,
    "Elbows-Out Lawnmowers" to lawnmower(out = true),
    "Standing Bicep Curls" to curls(),
    "One-Arm Concentration Curls" to oneArmConcentration,
    // At the top, from one side of the bar to the other.
    "Corn Cob Pull-Ups" to hang(0.4f, sway = 0.2f, period = 4.4f),
    "Reverse Grip Bent-Over Rows" to reverseRows,
    "Open Arm Curls" to curls(open = 48f),
    "Towel Pull-Ups" to hang(0.2f, towel = true),
    "Congdon Locomotives" to locomotives,
    "One-Arm Corkscrew Curls" to corkscrewCurls,
    "Chin-Ups" to pullUp(0.17f, Grip.UNDER, wide = 0.25f, forward = 0.55f),
    "Seated Bent-Over Back Flys" to seatedBackFlys(),
    "Curl-Up/Hammer Downs" to curls(period = 3.2f, hammerUp = 0f, hammerDown = 1f),
    "Hammer Curls" to curls(hammerUp = 1f),
    "Max Rep Pull-Ups" to pullUp(0.4f, Grip.OVER, wide = 0.7f, forward = 0.2f),
    "Superman" to superman,
    "In-Out Hammer Curls" to inOutHammers,
    "Strip-Set Curls" to curls(period = 2.4f),
)
