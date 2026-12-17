package app.noventa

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

private fun Parts.box() = chair(0f, BOX_Z, back = 1f, seat = BOX, backrest = false)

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

/** Lying on the side, the top leg drawn through a triangle: up and out, forward, and back to rest. */
private val tonysTriangle = run {
    fun at(ankle: V): Body = onSide(0f).withLegs { s, _ ->
        if (s > 0) Leg(ankle, V(1f, 0.4f, 0.3f), V(0.09f, 0f, 0f)) else Leg(V(0f, 0.1f, -0.8f), V(1f, 0f, 0f), V(0.09f, 0f, 0f))
    }
    val rest = at(V(0.02f, 0.27f, -0.75f))
    val up = at(V(0.05f, 0.62f, -0.62f))
    val front = at(V(0.5f, 0.45f, -0.45f))
    x3Floor(PAP_LEGS, 4f, x3BothSides(listOf(0f to rest, 0.2f to up, 0.5f to front, 0.75f to rest)), start = 1.2f)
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

/** A split squat, jumped to the other leg in the air. */
private val splitSquatJump = run {
    fun low(front: Float): Body = x3Lunge(front, 1f, X3_BACK)
    val air = upright(V(0f, 1.15f, 0f), arms = X3_OVERHEAD, legs = { s, _ -> if (s > 0) x3Dangle(0.1f, 0.5f, 0.3f, V(0f, 0.6f, 1f)) else x3Dangle(-0.1f, 0.45f, -0.35f, V(0f, 0f, 1f)) })
    x3Stand(PAP_LEGS, 2.4f, evenly(low(1f), air, low(-1f), air), start = 0.6f)
}

/** Low and quick from side to side with a hand touching the floor at each end. */
private val monsterSlalom = run {
    fun at(x: Float, touch: Boolean): Body = upright(
        V(x, 0.52f, -0.22f), lean = 45f,
        arms = if (touch) arms(V(0.2f, -0.9f, 0.3f), V(0.1f, -1f, 0.2f), grip = Grip.FIST) else X3_FORWARD,
        legs = { s, _ -> foot(x + s * 0.24f, 0f, 0.4f) },
    )
    x3Stand(PAP_LEGS, 3f, evenly(at(-0.4f, true), at(0f, false), at(0.4f, true), at(0f, false)), start = 0.6f, swing = 0.8f)
}

/** On one hand and the side of the foot, the top leg lifted high and lowered. */
private val sideBridgeLegLift = run {
    fun at(up: Float): Body = sidePlank(1f, V(0.03f, 0.6f, 0f), 0.55f).let { b ->
        b.withLegs { s, j -> val l = b.legs(s, j); if (s > 0) Leg(l.ankle + V(0f, 0.3f * up, 0f), l.pole, l.toe) else l }
    }
    x3Floor(PAP_LEGS + X3_CORE, 4f, x3BothSides(listOf(0f to at(0f), 0.15f to at(1f), 0.3f to at(0f), 0.45f to at(1f), 0.6f to at(0f), 0.75f to at(1f), 0.9f to at(0f))), start = 1.4f)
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

/** Lying along a foam roller, the arms swept along the floor from the hips to overhead, like a snow angel. */
private val rollerAngel = run {
    fun at(t: Float): Body = x3Supine(
        hipUp = 0.1f,
        arms = { s, _ -> Arm(V(s * mix(0.3f, 0.25f, t) + s * 0.4f * kotlin.math.sin(t * PI_F), 0.2f, mix(-0.1f, -1.05f, t)), V(0f, 1f, 0f), Grip.FIST, V(0f, 0f, -1f)) },
        legs = { s, _ -> Leg(V(s * 0.12f, 0.12f, 0.5f), V(0f, 1f, 1f), V(0f, -0.03f, 0.13f)) },
    )
    x3Floor(setOf(Muscle.BACK, Muscle.SHOULDERS), 6f, listOf(0f to at(0f), 0.4f to at(1f), 0.55f to at(1f), 0.95f to at(0f)), start = 1.2f)
}

internal val x2PapScenes: Map<String, Scene> = mapOf(
    "Step-Up Convict" to stepUpConvict, "One Leg Line Hop" to oneLegLineHop, "Tony's Triangle" to tonysTriangle,
    "Squat Cross Reach" to squatCrossReach, "Split Squat Jump" to splitSquatJump, "Monster Slalom" to monsterSlalom,
    "Side Bridge Leg Lift" to sideBridgeLegLift, "Plank on Med Ball" to plankOnMedBall, "Towel Pull-Up" to towelPullUp,
    "Med Ball Pike" to medBallPike, "Step-Up Hammer Press" to stepUpHammerPress, "Roller Angel" to rollerAngel,
)
