package app.noventa

import androidx.compose.ui.graphics.Color

/* P90X2 P.A.P. Lower and Upper: plyometric, agility and power stations. The figure looks towards +z; side +1 is its left. */

private val PAP_LEGS = setOf(Muscle.LEGS, Muscle.CALVES)
private val PAP_PUSH = X3_PUSH + X3_CORE
private const val BOX = 0.4f
private const val BOX_Z = 0.45f
private val RACK_ARMS = arms(V(0.6f, -0.78f, 0.25f), V(-0.08f, 1f, 0.06f), V(1f, 0f, 0f), V(1f, 0f, 0f))
private val PRESSED_ARMS = arms(V(0.2f, 0.98f, 0.04f), V(-0.06f, 1f, 0.02f), V(1f, 0f, 0f), V(1f, 0f, 0f))

private fun standing(arms: (Float, V) -> Arm = X3_FISTS) = upright(V(0f, 0.89f, 0f), arms = arms, legs = feet(0.12f))

/** Steps up on to the box with the left foot until the right knee is high on top, and back down. */
private fun stepUpKeys(arms: (Float, V) -> Arm, top: (Float, V) -> Arm = arms): List<Pair<Float, Body>> {
    val floor = standing(arms).let { it }
    val leading = upright(
        V(0.1f, 0.97f, 0.25f), lean = 12f, arms = arms,
        legs = { s, _ -> if (s > 0) foot(0.1f, BOX_Z, 0.05f, y = BOX + 0.08f) else x3Rear(-0.1f, 0f, 0.05f) },
    )
    val up = upright(
        V(0.1f, 0.89f + BOX, BOX_Z), arms = top,
        legs = { s, _ -> if (s > 0) foot(0.1f, BOX_Z, 0.05f, y = BOX + 0.08f) else Leg(V(-0.1f, BOX + 0.55f, BOX_Z + 0.3f), V(0f, 0.8f, 1f), V(0f, -0.1f, 0.07f)) },
    )
    return listOf(0f to floor, 0.2f to leading, 0.45f to up, 0.6f to up, 0.8f to leading, 0.95f to floor)
}

private val BOX_RED = Color(0xFFC23B32)

/** A plyometric box, solid and red, standing in front of the figure. */
private fun Parts.box() = add(V(0f, BOX / 2f, BOX_Z), V(0.26f, BOX / 2f, 0.26f), 0f, 0f, BOX_RED, SLAB)

private val stepUpConvict = x3Stand(PAP_LEGS, 3.5f, x3BothSides(stepUpKeys(X3_DB)), start = 0.7f, swing = 0.9f) { _, _ -> box() }

private val stepUpHammerPress = run {
    val hammers = arms(V(0.05f, -0.99f, 0.1f), V(0.05f, 0.4f, 0.9f))
    x3Stand(PAP_LEGS + X3_PUSH, 4f, x3BothSides(stepUpKeys(X3_HAMMER, PRESSED_ARMS)), start = 0.7f, swing = 0.9f) { _, _ -> box() }
}

/** Hopping from one leg to the other over a line, the free leg held behind. */
private val oneLegLineHop = run {
    fun on(x: Float, air: Boolean): Body = upright(
        V(x, if (air) 1.0f else 0.8f, 0f), lean = 12f, arms = arms(V(0.2f, -0.6f, 0.5f), V(0.1f, 0.5f, 0.8f), grip = Grip.FIST),
        legs = { s, _ -> if (s > 0) (if (air) x3Dangle(x, 0.3f, 0f) else foot(x, 0f, 0.05f)) else x3Dangle(x - 0.05f, 0.4f, -0.5f, V(0f, -0.2f, 1f)) },
    )
    x3Stand(PAP_LEGS, 1.6f, evenly(on(-0.3f, false), on(0f, true), on(0.3f, false), on(0f, true)), start = 0.6f, swing = 0.8f)
}

/**
 * Sitting up on one side, the weight on the straight lower arm and the lower leg bent for balance; the other
 * hand rests on the hip. [leg] is where the ankle of the upper leg is, from the hip.
 */
private fun propped(leg: V): Body {
    val hip = V(0f, 0.2f, 0f)
    val up = V(0f, 0.7f, 0.714f)
    val neck = hip + up * TORSO
    return Body(
        neck, hip, V(1f, 0f, 0f), neck + up * 0.2f,
        arms = { s, sh ->
            if (s < 0) Arm(V(0.22f, PALM, sh.z - 0.3f), V(-0.6f, 0.1f, -0.4f), Grip.FLOOR, V(1f, 0f, 0.3f))
            else Arm(hip + V(0.08f, 0.2f, 0.12f), V(0.3f, 1f, -0.6f), Grip.FIST, V(1f, 0f, 0f))
        },
        legs = { s, _ ->
            if (s > 0) Leg(hip + leg, V(1f, 0.3f, 0.2f), V(0.09f, 0f, 0f))
            else Leg(V(0.12f, 0.1f, -0.73f), V(1f, 0.1f, 0.15f), V(0.09f, 0f, 0f))
        },
    )
}

/** Lying on the back, arms folded on the chest: where the figure passes when it rolls from one side to the other. */
internal val onBack = Body(
    V(0f, 0.24f, TORSO), V(0f, 0.17f, 0f), V(0f, 1f, 0f), V(0f, 0.26f, TORSO + 0.19f),
    arms = { s, _ -> Arm(V(s * 0.04f, 0.3f, 0.34f), V(s * 0.8f, 0.4f, 0f), Grip.FIST, V(s * 0.1f, 0f, 1f)) },
    legs = { s, _ -> Leg(V(s * 0.1f, 0.17f, -0.78f), V(0f, 1f, 0.1f), V(0f, -0.02f, 0.09f)) },
)

/** Propped up on one side, the upper leg kept straight and moved through a triangle: up behind, forward, and back down. */
private val tonysTriangle = run {
    // The leg stays straight: every point lies the same distance from the hip.
    fun on(a: V, b: V, t: Float): V {
        val m = V(mix(a.x, b.x, t), mix(a.y, b.y, t), mix(a.z, b.z, t))
        val k = 0.8f / kotlin.math.sqrt(m.x * m.x + m.y * m.y + m.z * m.z)
        return V(m.x * k, m.y * k, m.z * k)
    }
    val low = V(0.04f, 0.04f, -0.8f)
    val high = V(0.1f, 0.62f, -0.5f)
    val front = V(0.42f, 0.3f, -0.62f)
    val keys = mutableListOf(0f to propped(low))
    for (k in 1..4) keys += (0.1f + 0.025f * k) to propped(on(low, high, k / 4f))
    for (k in 1..4) keys += (0.3f + 0.075f * k) to propped(on(high, front, k / 4f))
    keys += 0.75f to propped(on(front, low, 0.35f))
    keys += 0.85f to propped(on(front, low, 0.7f))
    keys += 0.92f to propped(low)
    // Between the sides the figure rolls over onto its back, rather than flipping.
    // The same roll over the back both ways: A, back, B, back, and round again.
    val half = listOf(0f to onBack) + keys.map { 0.07f + it.first * 0.4f to it.second } + (0.53f to onBack) +
        keys.map { 0.6f + it.first * 0.4f to mirrored(it.second) }
    x3Floor(PAP_LEGS, 6f, half, start = 1.2f)
}

/** A squat that turns to take the ball down to the outside of the opposite foot. */
private val squatCrossReach = run {
    fun at(d: Float, twist: Float): Body = upright(
        V(0f, mix(0.89f, 0.5f, d), mix(0f, -0.3f, d)), lean = 40f * d, twist = twist,
        arms = arms(V(0.15f, mix(-0.99f, -0.8f, d), mix(0.1f, 0.4f, d)), V(0.05f, mix(-0.99f, -0.9f, d), mix(0.1f, 0.3f, d))),
        legs = feet(0.2f, 0f, 0.3f).let { f -> { s: Float, j: V -> f(s, j) } },
    )
    x3Stand(PAP_LEGS, 4f, x3BothSides(listOf(0f to at(0f, 0f), 0.25f to at(1f, 0f), 0.5f to at(1f, 35f), 0.75f to at(0f, 0f))), start = 0.7f)
}

/** A split squat jumped from one leg to the other, the arms swinging as in running. */
private val splitSquatJump = run {
    val forwardArm = arms(V(0.05f, -0.5f, 0.85f), V(0.02f, 0.5f, 0.85f), grip = Grip.FIST)
    val backArm = arms(V(0.05f, -0.6f, -0.8f), V(0.02f, -0.9f, -0.4f), grip = Grip.FIST)
    fun low(front: Float): Body = x3Lunge(front, 1f, if (front > 0) each(backArm, forwardArm) else each(forwardArm, backArm))
    val air = upright(
        V(0f, 1.15f, 0f), arms = arms(V(0.3f, 0.9f, 0.2f), V(0.05f, 1f, 0.1f), V(1f, 0f, 0f), V(1f, 0f, 0f), Grip.FIST),
        legs = { s, _ -> if (s > 0) x3Dangle(0.1f, 0.5f, 0.3f, V(0f, 0.6f, 1f)) else x3Dangle(-0.1f, 0.45f, -0.35f, V(0f, 0f, 1f)) },
    )
    x3Stand(PAP_LEGS, 2.4f, evenly(low(1f), air, low(-1f), air), start = 0.6f)
}

/** Small, quick hops side to side on the balls of the feet, knees soft and the arms bent as in running. */
private val monsterSlalom = run {
    fun at(x: Float, lift: Float, swing: Boolean): Body = upright(
        V(x, 0.8f + 0.1f * lift, 0f), lean = 15f,
        arms = if (swing) each(arms(V(0.05f, -0.5f, 0.85f), V(0.02f, 0.5f, 0.85f), grip = Grip.FIST), arms(V(0.05f, -0.6f, -0.8f), V(0.02f, -0.9f, -0.4f), grip = Grip.FIST))
        else each(arms(V(0.05f, -0.6f, -0.8f), V(0.02f, -0.9f, -0.4f), grip = Grip.FIST), arms(V(0.05f, -0.5f, 0.85f), V(0.02f, 0.5f, 0.85f), grip = Grip.FIST)),
        legs = { s, _ -> tiptoe(x + s * 0.08f, 0f, 0.05f + 0.12f * lift, 0.1f) },
    )
    x3Stand(PAP_LEGS, 1.2f, evenly(at(-0.3f, 0f, true), at(-0.15f, 1f, true), at(0.3f, 0f, false), at(0.15f, 1f, false)), start = 0.6f, swing = 0.8f)
}

/**
 * A side plank on one straight arm: the body is one line from the foot on the floor to the head, the free hand on the hip.
 * The upper leg is raised sideways, towards the ceiling, by [lift] (0 resting on the lower leg, 1 about 50 degrees up).
 */
private fun sideBridge(lift: Float): Body {
    val s = 0.5f
    val c = 0.866f
    val up = V(0f, s, c)
    val right = V(0f, c, -s)
    val hip = V(0f, 0.1f + 0.82f * s, 0f)
    val neck = hip + up * TORSO
    val low = hip - up * 0.82f
    val angle = rad(mix(7f, 50f, lift))
    val way = (up * -kotlin.math.cos(angle) + right * kotlin.math.sin(angle))
    return Body(
        neck, hip, V(1f, 0f, 0f), neck + up * 0.2f,
        arms = { side, sh ->
            if (side < 0) Arm(V(0.04f, PALM, sh.z + 0.02f), V(-1f, 0f, 0f), Grip.FLOOR, V(1f, 0f, 0.3f))
            else Arm(hip + right * 0.1f + V(0.07f, 0.04f, 0.04f), V(0f, 1f, -0.3f), Grip.FIST, V(1f, 0f, 0f))
        },
        legs = { side, _ ->
            if (side > 0) Leg(hip + way * 0.82f, V(1f, 0.1f, 0.15f), V(0.09f, 0f, 0f))
            else Leg(V(0f, low.y, low.z), V(1f, 0f, 0.1f), V(0.09f, -0.02f, 0f))
        },
    )
}

private val sideBridgeLegLift = run {
    val keys = listOf(0f to sideBridge(0f), 0.2f to sideBridge(1f), 0.35f to sideBridge(1f), 0.55f to sideBridge(0f), 0.7f to sideBridge(1f), 0.8f to sideBridge(1f), 0.95f to sideBridge(0f))
    // Between the sides it lowers and rolls over the back, the same way both times.
    val both = listOf(0f to onBack) + keys.map { 0.07f + it.first * 0.4f to it.second } + (0.53f to onBack) +
        keys.map { 0.6f + it.first * 0.4f to mirrored(it.second) }
    x3Floor(PAP_LEGS + X3_CORE, 8f, both, start = 1.4f)
}

/** On the forearms with the feet on a medicine ball. */
private val plankOnMedBall = run {
    fun at(h: Float) = plank(
        h, ankle = 0.3f,
        arms = { s, sh -> Arm(V(s * 0.2f, PALM, sh.z + 0.31f), V(s * 0.05f, -0.5f, -1f), Grip.FLOOR, V(0f, 0f, 1f)) },
        legs = { s, _ -> Leg(V(s * 0.09f, 0.3f, TOES), V(0f, -1f, 0f), V(0f, -0.09f, 0.03f)) },
    )
    x3Floor(X3_CORE, 4f, evenly(at(0.42f), at(0.45f)), start = 1.2f)
}

private val towelPullUp = run {
    fun at(rise: Float) = onTheBar(0.16f, Grip.FIST, 0.25f, 0.4f, rise)
    pulling(4.5f, listOf(0f to at(0f), 0.1f to at(0f), 0.4f to at(1f), 0.5f to at(1f), 0.9f to at(0f)))
}

/** On the back with the ball overhead: the ball and the legs come up together into a pike. */
private val medBallPike = run {
    fun at(t: Float): Body {
        val hip = V(0f, 0.13f, 0.1f * t)
        val up = V(0f, 0.8f * t, -1f).unit()
        val neck = hip + up * TORSO
        return Body(
            neck, hip, V(0f, 1f, 0f), neck + up * 0.2f,
            arms = { s, sh -> Arm(mix(V(s * 0.1f, 0.15f, -1.1f), V(s * 0.1f, 0.62f, 0.7f), t), V(s * 0.3f, 0.1f, 0f), Grip.FIST, V(0f, 0f, 1f)) },
            legs = { s, _ -> Leg(mix(V(s * 0.08f, 0.09f, 0.82f), V(s * 0.08f, 0.7f, 0.5f), t), V(0f, 1f, 0f), V(0f, mix(0.09f, 0.05f, t), 0.08f)) },
        )
    }
    x3Floor(X3_CORE, 3f, listOf(0f to at(0f), 0.15f to at(0f), 0.45f to at(1f), 0.55f to at(1f), 0.9f to at(0f)), start = 1.0f)
}

private val ROLLER = Color(0xFF3A3F4B)

/**
 * Lying along a foam roller with the knees bent and the feet flat: the arms slide over the floor in a half circle
 * around the shoulders, from beside the hips out to the sides and up overhead, like a snow angel.
 */
private val rollerAngel = run {
    fun at(t: Float): Body = x3Supine(
        hipUp = 0.07f,
        arms = { s, sh ->
            val angle = rad(mix(20f, 170f, t))
            Arm(V(s * (0.2f + 0.5f * kotlin.math.sin(angle)), 0.06f, sh.z + 0.5f * kotlin.math.cos(angle)), V(0f, 1f, 0f), Grip.FIST, V(0f, 0f, 1f))
        },
        legs = { s, _ -> Leg(V(s * 0.12f, 0.09f, 0.5f), V(0f, 1f, 0.6f), V(0f, -0.03f, 0.13f)) },
    )
    x3Floor(setOf(Muscle.BACK, Muscle.SHOULDERS), 6f, listOf(0f to at(0f), 0.4f to at(1f), 0.5f to at(1f), 0.9f to at(0f)), start = 1.2f) { _, _ ->
        add(V(0f, 0.075f, -0.95f), V(0f, 0.075f, 0.0f), 0.075f, 0.075f, ROLLER)
    }
}

internal val x2PapScenes: Map<String, Scene> = mapOf(
    "Step-Up Convict" to stepUpConvict, "One Leg Line Hop" to oneLegLineHop, "Tony's Triangle" to tonysTriangle,
    "Squat Cross Reach" to squatCrossReach, "Split Squat Jump" to splitSquatJump, "Monster Slalom" to monsterSlalom,
    "Side Bridge Leg Lift" to sideBridgeLegLift, "Plank on Med Ball" to plankOnMedBall, "Towel Pull-Up" to towelPullUp,
    "Med Ball Pike" to medBallPike, "Step-Up Hammer Press" to stepUpHammerPress, "Roller Angel" to rollerAngel,
)
