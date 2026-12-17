package app.noventa

/* P90X3 CVX in three dimensions: cardio and weights together. The figure looks towards +z. */

private val CVX_ARMS = X3_PUSH + Muscle.ABS

/** One dumbbell (or a ball) held crosswise in both hands, [dy] below the shoulders and [dz] in front of them. */
private fun hold(dy: Float, dz: Float): (Float, V) -> Arm =
    { side, shoulder -> Arm(shoulder + V(-side * 0.03f, dy, dz), V(side, -0.5f, 0f), Grip.FIST, V(1f, 0f, 0f)) }

private val holdLow = hold(-0.4f, 0.22f)
private val holdFront = hold(-0.1f, 0.42f)
private val withWeight: Parts.(Float, Body) -> Unit = { _, body -> crossbar(body) }

/** Jumping jacks with the weight held at the chest, then pressed overhead as the legs open. */
private val pressJacks = run {
    fun at(open: Boolean): Body = upright(
        V(0f, if (open) 0.88f else 0.9f, 0f), arms = if (open) holdOverhead else holdAtChest,
        legs = { side, _ -> if (open) x3Dangle(side * 0.32f, 0.12f, 0f, V(side * 0.5f, 0.2f, 1f)) else foot(side * 0.1f, 0f, 0.1f) },
    )
    x3Stand(X3_PLYO + Muscle.SHOULDERS, 1.6f, evenly(at(false), at(true)), start = 0.4f, props = withWeight)
}

/** Feet apart, the weight held out in front and swung from one side to the other, the hips turning with it. */
private val atlasTwists = run {
    fun at(twist: Float) = upright(
        V(0f, 0.8f, -0.05f), lean = 10f, twist = twist, arms = holdFront,
        legs = { side, _ -> foot(side * 0.25f, 0f, 0.5f) },
    )
    x3Stand(X3_CORE, 3f, evenly(at(0f), at(50f), at(0f), at(-50f)), start = 0.5f, props = withWeight)
}

/**
 * Marching on the spot: a straight leg kicked up in front to touch the weight held out ahead, then the weight
 * overhead as the foot comes down, and the other leg.
 */
private val marchAndReach = run {
    fun kick(side: Float) = upright(
        V(0f, 0.89f, 0f), arms = holdFront,
        legs = { s, _ -> if (s == side) Leg(V(s * 0.1f, 1.02f, 0.8f), V(0f, 1f, 0.1f), V(0f, 0.08f, 0.05f)) else foot(s * 0.1f, 0f, 0.05f) },
    )
    val up = upright(V(0f, 0.89f, 0f), arms = holdOverhead, legs = feet(0.1f, 0f, 0.05f))
    x3Stand(X3_LEGS + X3_CORE, 3f, listOf(0f to up, 0.1f to up, 0.25f to kick(1f), 0.4f to up, 0.6f to up, 0.75f to kick(-1f), 0.9f to up), start = 0.5f, flow = true, props = withWeight)
}

/** A wide squat, then across to the other side with the weight held low and swung like a tyre being turned over. */
private val travelingTireTwist = run {
    fun at(x: Float, twist: Float, lean: Float): Body = upright(
        V(x, 0.5f, -0.1f), lean = lean, twist = twist, arms = holdLow,
        legs = { side, _ -> foot(x + side * 0.3f, 0f, 0.6f) },
    )
    x3Stand(X3_LEGS + X3_CORE, 4f, evenly(at(0.25f, 40f, 30f), at(0f, 0f, 20f), at(-0.25f, -40f, 30f), at(0f, 0f, 20f)), start = 0.6f, props = withWeight)
}

/** A wide squat with the weight hanging between the knees, then up with it pressed overhead. */
private val frogSquatReach = run {
    val between: (Float, V) -> Arm = { side, _ -> Arm(V(side * 0.17f, 0.22f, 0.12f), V(side * 0.6f, 0.2f, -1f), Grip.FIST, V(1f, 0f, 0f)) }
    val down = upright(V(0f, 0.45f, -0.3f), lean = 55f, arms = between, legs = feet(0.25f, 0f, 0.9f))
    val up = upright(V(0f, 0.88f, 0f), arms = holdOverhead, legs = feet(0.22f, 0f, 0.7f))
    x3Stand(X3_LEGS, 4f, listOf(0f to down, 0.15f to down, 0.5f to up, 0.65f to up, 0.9f to down), start = 0.8f, props = withWeight)
}

/** A lunge, the weight swung in an arc from the hip up to overhead as the body rises. */
private val arcPressLunge = run {
    val keys = listOf(0f to x3Lunge(1f, 1f, holdLow), 0.12f to x3Lunge(1f, 1f, holdLow), 0.4f to x3Lunge(1f, 0.1f, holdOverhead), 0.55f to x3Lunge(1f, 0.1f, holdOverhead), 0.8f to x3Lunge(1f, 1f, holdLow))
    x3Stand(X3_LEGS + Muscle.SHOULDERS, 4f, x3BothSides(keys), start = 0.9f, props = withWeight)
}

/** Hopping from side to side over a line, both feet together. */
private val hopOvers = run {
    fun at(x: Float, air: Boolean): Body = upright(
        V(x, if (air) 0.78f else 0.62f, if (air) 0f else -0.15f), lean = if (air) 5f else 25f, arms = if (air) X3_FISTS else X3_BACK,
        legs = { side, _ -> if (air) x3Dangle(x + side * 0.1f, 0.3f, 0f) else foot(x + side * 0.12f, 0f, 0.1f) },
    )
    x3Stand(X3_PLYO, 2.4f, evenly(at(-0.3f, false), at(0f, true), at(0.3f, false), at(0f, true)), start = 0.5f)
}

/** On one leg, hinged forward, the other leg out behind, the weight pulled up to the ribs. */
private val balancePull = run {
    fun at(row: Boolean) = upright(
        V(0.09f, 0.86f, 0f), lean = 75f,
        arms = if (row) hold(-0.3f, -0.05f) else hold(-0.5f, 0.05f),
        legs = legs(foot(0.09f, 0f, 0.05f), Leg(V(-0.09f, 0.86f, -0.8f), V(0f, 1f, 0.2f), V(0f, -0.1f, -0.03f))),
    )
    x3Stand(X3_CORE + Muscle.BACK, 4f, x3BothSides(listOf(0f to at(false), 0.15f to at(false), 0.4f to at(true), 0.55f to at(true), 0.85f to at(false))), start = 1.0f, swing = 0.9f, props = withWeight)
}

/** A lunge, the body turned over the front leg with the weight held out, then a pivot on the feet to the other side. */
private val twistAndPivot = run {
    fun at(twist: Float, front: Float) = upright(
        V(0f, 0.55f, 0f), twist = twist, arms = holdFront,
        legs = { side, _ -> if (side == front) foot(side * 0.1f, 0.38f, 0.05f) else x3Rear(side * 0.1f, -0.38f, 0.1f) },
    )
    x3Stand(X3_LEGS + X3_CORE, 4f, evenly(at(0f, 1f), at(45f, 1f), at(0f, -1f), at(-45f, -1f)), start = 0.9f, props = withWeight)
}

/** A jump off both feet and a reach down the side to the floor on landing. */
private val sideReachJumps = run {
    fun reach(side: Float) = upright(
        V(side * 0.12f, 0.6f, -0.1f), lean = 20f, tilt = -side * 20f,
        arms = each(arms(V(side * 0.2f, -1f, 0.1f), V(side * 0.2f, -1f, 0.1f), grip = Grip.FIST), X3_OVERHEAD),
        legs = feet(0.2f, 0f, 0.3f),
    )
    val air = x3Tuck(1.1f, X3_OVERHEAD, 0.1f)
    x3Stand(X3_PLYO, 4f, listOf(0f to reach(1f), 0.15f to reach(1f), 0.28f to air, 0.45f to reach(-1f).let { it }, 0.6f to reach(-1f), 0.75f to air), start = 0.6f)
}

/** A squat holding the globe at the chest, the arms going up overhead as the legs straighten. */
private val globeSquatters = run {
    val low = x3Squat(1f, holdAtChest, 0.2f, 0.4f)
    val high = x3Squat(0f, holdOverhead, 0.2f, 0.4f)
    x3Stand(X3_LEGS + Muscle.SHOULDERS, 4f, listOf(0f to low, 0.1f to low, 0.45f to high, 0.55f to high, 0.9f to low), start = 0.7f, props = withWeight)
}

internal val x3CvxScenes: Map<String, Scene> = mapOf(
    "Press Jacks" to pressJacks,
    "Atlas Twists" to atlasTwists,
    "March and Reach" to marchAndReach,
    "Traveling Tire Twist" to travelingTireTwist,
    "Frog Squat Reach" to frogSquatReach,
    "Arc Press Lunge" to arcPressLunge,
    "Hop Overs" to hopOvers,
    "Balance Pull" to balancePull,
    "Twist and Pivot" to twistAndPivot,
    "Side Reach Jumps" to sideReachJumps,
    "Globe Squatters" to globeSquatters,
)
