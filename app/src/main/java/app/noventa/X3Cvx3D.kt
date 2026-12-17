package app.noventa

/* P90X3 CVX in three dimensions: cardio and weights together. The figure looks towards +z. */

private val CVX_ARMS = X3_PUSH + Muscle.ABS

/** Jumping jacks with the weights pressed overhead as the arms go up. */
private val pressJacks = run {
    fun at(open: Boolean): Body = upright(
        V(0f, if (open) 0.88f else 0.9f, 0f), arms = if (open) X3_OVERHEAD else X3_RACK,
        legs = { side, _ -> if (open) x3Dangle(side * 0.32f, 0.12f, 0f, V(side * 0.5f, 0.2f, 1f)) else foot(side * 0.1f, 0f, 0.1f) },
    )
    x3Stand(X3_PLYO + Muscle.SHOULDERS, 1.6f, evenly(at(false), at(true)), start = 0.4f)
}

/** Feet apart, a weight held out in front and swung from one side to the other, the hips turning with it. */
private val atlasTwists = run {
    fun at(twist: Float) = upright(
        V(0f, 0.8f, -0.05f), lean = 10f, twist = twist, arms = clasped,
        legs = { side, _ -> foot(side * 0.25f, 0f, 0.5f) },
    )
    x3Stand(X3_CORE, 3f, evenly(at(0f), at(50f), at(0f), at(-50f)), start = 0.5f)
}

/** Marching on the spot, the opposite arm reaching up to the ceiling with each knee. */
private val marchAndReach = run {
    fun at(left: Boolean) = upright(
        V(0f, 0.9f, 0f), arms = if (left) each(X3_FISTS, X3_OVERHEAD) else each(X3_OVERHEAD, X3_FISTS),
        legs = { side, _ -> if ((side > 0) == left) Leg(V(side * 0.1f, 0.5f, 0.2f), V(0f, 0.5f, 1f), V(0f, -0.11f, 0.07f)) else foot(side * 0.1f, 0f, 0.1f) },
    )
    x3Stand(X3_LEGS + X3_CORE, 2f, evenly(at(true), at(false)), start = 0.5f)
}

/** A wide squat, then across to the other side with the weight swung like a tyre being turned over. */
private val travelingTireTwist = run {
    fun at(x: Float, twist: Float, lean: Float): Body = upright(
        V(x, 0.5f, -0.1f), lean = lean, twist = twist, arms = clasped,
        legs = { side, _ -> foot(x + side * 0.3f, 0f, 0.6f) },
    )
    x3Stand(X3_LEGS + X3_CORE, 4f, evenly(at(0.25f, 40f, 30f), at(0f, 0f, 20f), at(-0.25f, -40f, 30f), at(0f, 0f, 20f)), start = 0.6f)
}

/** A squat with the hands down between the feet, then up with the arms reaching high. */
private val frogSquatReach = run {
    val down = upright(
        V(0f, 0.45f, -0.3f), lean = 55f,
        arms = { side, _ -> Arm(V(side * 0.22f, PALM + 0.02f, 0.05f), V(side * 0.6f, 0.2f, -1f), Grip.FIST, V(0f, 0f, 1f)) },
        legs = feet(0.25f, 0f, 0.9f),
    )
    val up = upright(V(0f, 0.88f, 0f), arms = X3_OVERHEAD, legs = feet(0.22f, 0f, 0.7f))
    x3Stand(X3_LEGS, 4f, listOf(0f to down, 0.15f to down, 0.5f to up, 0.65f to up, 0.9f to down), start = 0.8f)
}

/** A lunge, the weights swung in an arc from the hip up to overhead as the body rises. */
private val arcPressLunge = run {
    val arcLow = arms(V(0.15f, -0.8f, 0.5f), V(0.1f, -0.7f, 0.7f), grip = Grip.FIST)
    val keys = listOf(0f to x3Lunge(1f, 1f, arcLow), 0.12f to x3Lunge(1f, 1f, arcLow), 0.4f to x3Lunge(1f, 0.1f, X3_OVERHEAD), 0.55f to x3Lunge(1f, 0.1f, X3_OVERHEAD), 0.8f to x3Lunge(1f, 1f, arcLow))
    x3Stand(X3_LEGS + Muscle.SHOULDERS, 4f, x3BothSides(keys), start = 0.9f)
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
        arms = if (row) arms(V(0.1f, -0.2f, -0.9f), V(0.1f, -0.9f, 0.2f)) else arms(V(0.02f, -1f, 0.15f), V(0.02f, -1f, 0.1f)),
        legs = legs(foot(0.09f, 0f, 0.05f), Leg(V(-0.09f, 0.86f, -0.8f), V(0f, 1f, 0.2f), V(0f, -0.1f, -0.03f))),
    )
    x3Stand(X3_CORE + Muscle.BACK, 4f, x3BothSides(listOf(0f to at(false), 0.15f to at(false), 0.4f to at(true), 0.55f to at(true), 0.85f to at(false))), start = 1.0f, swing = 0.9f)
}

/** A lunge, the body turned over the front leg, then a pivot on the feet to the other side. */
private val twistAndPivot = run {
    fun at(twist: Float, front: Float) = upright(
        V(0f, 0.55f, 0f), twist = twist, arms = clasped,
        legs = { side, _ -> if (side == front) foot(side * 0.1f, 0.38f, 0.05f) else x3Rear(side * 0.1f, -0.38f, 0.1f) },
    )
    x3Stand(X3_LEGS + X3_CORE, 4f, evenly(at(0f, 1f), at(45f, 1f), at(0f, -1f), at(-45f, -1f)), start = 0.9f)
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

/** A squat holding the globe out in front, the arms going up overhead as the legs straighten. */
private val globeSquatters = run {
    val low = x3Squat(1f, X3_FORWARD, 0.2f, 0.4f)
    val high = x3Squat(0f, X3_OVERHEAD, 0.2f, 0.4f)
    x3Stand(X3_LEGS + Muscle.SHOULDERS, 4f, listOf(0f to low, 0.1f to low, 0.45f to high, 0.55f to high, 0.9f to low), start = 0.7f)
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
