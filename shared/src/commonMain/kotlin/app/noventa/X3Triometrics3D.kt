package app.noventa

/* P90X3 Triometrics and Eccentric Lower: squats, lunges, kicks and one-leg work. The figure looks towards +z; side +1 is its left. */

private val LOWER = setOf(Muscle.LEGS, Muscle.CALVES)

/** Squatting on the left leg with the right leg held [free] of the floor: [lift] forward (positive) or behind (negative). */
internal fun x3OneLeg(depth: Float, free: Float, lean: Float = 0f, arms: (Float, V) -> Arm = X3_FISTS): Body {
    val d = depth.coerceIn(0f, 1f)
    val y = mix(0.89f, 0.5f, d)
    return upright(
        V(0.09f, y, mix(0f, -0.2f, d)), lean = lean + 30f * d, arms = arms,
        legs = { side, _ ->
            if (side > 0) foot(0.09f, 0f, 0.05f)
            else if (free >= 0f) Leg(V(-0.09f, mix(0.4f, 0.95f, free) - 0.3f * d + 0.1f, mix(0.2f, 0.74f, free)), V(0f, 0.8f, 1f), V(0f, mix(-0.11f, 0.05f, free), 0.07f))
            else Leg(V(-0.09f, 0.5f - 0.2f * d - 0.1f * free, mix(-0.2f, -0.7f, -free)), V(0f, -0.3f, 1f), V(0f, -0.09f, -0.05f))
        },
    )
}

private val calfRaiseSquats = run {
    fun raised(lift: Float) = upright(V(0f, 0.89f + 0.06f * lift, 0f), arms = X3_OVERHEAD, legs = { s, _ -> tiptoe(s * 0.14f, 0f, 0.1f * lift, 0.15f) })
    x3Stand(LOWER, 5f, listOf(0f to x3Squat(0f, X3_FORWARD), 0.25f to x3Squat(1f, X3_FORWARD), 0.45f to x3Squat(1f, X3_FORWARD), 0.65f to raised(0f), 0.78f to raised(1f), 0.92f to x3Squat(0f, X3_FORWARD)), start = 0.6f)
}

/** A skating step: down on one leg, the other crossed behind and the hand reaching to the floor. */
private val duperSkater = run {
    fun at(t: Float): Body = upright(
        V(0.25f, mix(0.89f, 0.55f, t), mix(0f, -0.1f, t)), lean = 45f * t,
        arms = arms(V(0.1f, mix(-1f, -0.9f, t), mix(0f, 0.3f, t)), V(0.05f, -1f, 0.1f)),
        legs = { s, _ -> if (s > 0) foot(0.25f, 0f, 0.1f) else x3Dangle(-0.1f, mix(0.19f, 0.35f, t), mix(0f, -0.4f, t), V(0f, -0.3f, 1f)) },
    )
    x3Stand(LOWER, 4f, x3BothSides(listOf(0f to at(0f), 0.3f to at(1f), 0.55f to at(1f), 0.9f to at(0f))), start = 0.6f, swing = 0.9f)
}

private val frogJumps = run {
    val squat = upright(V(0f, 0.42f, -0.1f), lean = 55f, arms = { s, _ -> Arm(V(s * 0.17f, PALM, 0.3f), V(s, 0.2f, -0.3f), Grip.FLOOR, V(0f, 0f, 1f)) }, legs = feet(0.28f, 0f, 0.7f))
    val air = upright(V(0f, 1.15f, 0.2f), arms = X3_OVERHEAD, legs = { s, _ -> x3Dangle(s * 0.1f, 0.3f, 0f) })
    x3Stand(LOWER, 3.5f, listOf(0f to squat, 0.3f to squat, 0.5f to air, 0.7f to squat, 0.9f to squat), start = 0.6f)
}

private val warrior3Squats = run { x3Stand(LOWER + Muscle.BACK, 6f, x3BothSides(listOf(0f to x3OneLeg(0f, 0f), 0.25f to x3OneLeg(0.8f, -0.3f), 0.45f to x3OneLeg(0f, -1f, 70f, arms = X3_FORWARD), 0.65f to x3OneLeg(0.8f, -0.3f), 0.9f to x3OneLeg(0f, 0f))), start = 0.7f, swing = 0.9f) }

private val supermanLunge = run {
    fun at(depth: Float, back: Float): Body = upright(
        V(0f, mix(0.86f, 0.5f, depth), 0f), lean = 25f * depth + 30f * back, arms = X3_FORWARD,
        legs = { s, _ -> if (s > 0) foot(0.1f, 0.42f, 0.05f) else if (back > 0.5f) x3Dangle(-0.1f, 0.62f, -0.7f, V(0f, -0.2f, 1f)) else x3Rear(-0.1f, -0.42f, mix(0.05f, 0.1f, depth)) },
    )
    x3Stand(LOWER, 5f, x3BothSides(listOf(0f to at(0f, 0f), 0.3f to at(1f, 0f), 0.55f to at(0.4f, 1f), 0.8f to at(1f, 0f), 0.95f to at(0f, 0f))), start = 0.7f)
}

private val sumoKick = run {
    fun at(sq: Float, kick: Float): Body = upright(
        V(mix(0f, 0.12f, kick), mix(0.89f, 0.55f, sq), 0f), tilt = -10f * kick, arms = arms(V(0.5f, -0.6f, 0.5f), V(-0.3f, 0.2f, 0.9f), grip = Grip.FIST),
        legs = { s, _ -> if (s < 0 && kick > 0f) Leg(V(-0.1f - 0.7f * kick, 0.1f + 0.5f * kick, 0.05f), V(0f, 0.3f, 1f), V(0f, -0.05f, 0.08f)) else foot(if (s < 0 && kick > 0f) 0.12f else s * 0.38f + (if (kick > 0f) 0.12f - 0.0f else 0f) * 0f, 0f, 0.9f) },
    )
    x3Stand(LOWER, 4f, x3BothSides(listOf(0f to at(0f, 0f), 0.2f to at(1f, 0f), 0.45f to at(0.6f, 1f), 0.7f to at(1f, 0f), 0.9f to at(0f, 0f))), start = 0.6f)
}

private val runStanceSquats = run {
    fun at(d: Float): Body = upright(V(0f, mix(0.86f, 0.55f, d), 0f), lean = 15f * d, arms = each(arms(V(0.2f, -0.8f, 0.5f), V(0.1f, 0.6f, 0.8f), grip = Grip.FIST), arms(V(0.15f, -0.6f, -0.7f), V(0.05f, -0.7f, -0.7f), grip = Grip.FIST)), legs = { s, _ -> if (s > 0) foot(0.1f, 0.3f, 0.05f) else x3Rear(-0.1f, -0.3f, 0.12f) })
    x3Stand(LOWER, 4f, x3BothSides(listOf(0f to at(0f), 0.3f to at(1f), 0.55f to at(1f), 0.9f to at(0f))), start = 0.6f)
}

private val isoSquat = run { x3Stand(LOWER, 6f, x3BothSides(listOf(0f to x3OneLeg(0f, 0f), 0.2f to x3OneLeg(0.7f, 1f, arms = X3_FORWARD), 0.8f to x3OneLeg(0.7f, 1f, arms = X3_FORWARD), 0.95f to x3OneLeg(0f, 0f))), start = 0.7f, swing = 0.9f) }

private val slaterSquats = run {
    fun at(t: Float): Body = upright(
        V(0.12f, mix(0.89f, 0.5f, t), mix(0f, -0.25f, t)), lean = 40f * t, arms = if (t > 0.5f) X3_FORWARD else X3_FISTS,
        legs = { s, _ -> if (s > 0) foot(0.12f, 0f, 0.1f) else x3Dangle(-0.12f, mix(0.19f, 0.25f, t), mix(0f, -0.55f, t), V(0f, -0.3f, 1f)) },
    )
    x3Stand(LOWER, 5f, x3BothSides(listOf(0f to at(0f), 0.3f to at(1f), 0.5f to at(1f), 0.85f to at(0f))), start = 0.7f)
}

private val duper2 = run {
    fun at(side: Float, air: Boolean): Body = upright(
        V(side * 0.3f, if (air) 0.9f else 0.6f, 0f), lean = if (air) 5f else 25f, arms = X3_BACK,
        legs = { s, _ -> if (air) x3Dangle(side * 0.3f + s * 0.1f, 0.3f, 0f) else if (s == side) foot(side * 0.3f, 0f, 0.1f) else x3Dangle(side * 0.3f - side * 0.3f, 0.2f, -0.5f, V(0f, -0.3f, 1f)) },
    )
    x3Stand(LOWER, 3f, evenly(at(1f, false), at(0f, true), at(-1f, false), at(0f, true)), start = 0.6f, swing = 0.9f)
}

private val jackSquats = run {
    fun air(open: Float) = upright(V(0f, 1.0f, 0f), arms = if (open > 0f) X3_OVERHEAD else X3_FISTS, legs = { s, _ -> x3Dangle(s * mix(0.14f, 0.4f, open), 0.25f, 0f, V(s * 0.3f * open, 0.2f, 1f)) })
    x3Stand(LOWER, 3f, listOf(0f to x3Squat(1f, X3_FISTS, 0.28f, 0.6f), 0.2f to air(1f), 0.4f to air(0f), 0.55f to x3Squat(1f, X3_FISTS, 0.14f, 0.15f), 0.75f to air(1f), 0.9f to x3Squat(1f, X3_FISTS, 0.28f, 0.6f)), start = 0.6f)
}

private val hellsChair = x3Stand(LOWER, 6f, listOf(0f to x3Squat(0f, X3_OVERHEAD), 0.2f to x3Squat(1f, X3_OVERHEAD), 0.85f to x3Squat(1f, X3_OVERHEAD), 0.97f to x3Squat(0f, X3_OVERHEAD)), start = 0.7f)

private val kablam = run {
    val air = upright(V(0f, 1.15f, 0f), arms = X3_OVERHEAD, legs = { s, _ -> x3Dangle(s * 0.12f, 0.35f, 0f) })
    x3Stand(LOWER, 2.8f, listOf(0f to x3Squat(1f, X3_BACK), 0.15f to x3Squat(1f, X3_BACK), 0.4f to air, 0.6f to x3Squat(0.6f, X3_BACK), 0.8f to x3Squat(1f, X3_BACK)), start = 0.6f)
}

internal val x3TriometricsScenes: Map<String, Scene> = mapOf(
    "Calf Raise Squats" to calfRaiseSquats, "The Duper Skater" to duperSkater, "Frog Jumps" to frogJumps,
    "Warrior 3 Squats" to warrior3Squats, "Superman Lunge" to supermanLunge, "Sumo Kick" to sumoKick,
    "Run Stance Squats" to runStanceSquats, "Iso Squat" to isoSquat, "Slater Squats" to slaterSquats,
    "Duper 2" to duper2, "Jack Squats" to jackSquats, "Hell's Chair" to hellsChair, "Kablam" to kablam,
)
