package app.noventa

/* P90X3 Eccentric Lower: slow lowering, with weights, on one leg and two. The figure looks towards +z; side +1 is its left. */

private val EL = setOf(Muscle.LEGS, Muscle.CALVES)
private val AT_SIDES = X3_DB
private val AT_SHOULDERS = arms(V(0.6f, -0.78f, 0.25f), V(-0.08f, 1f, 0.06f), V(1f, 0f, 0f), V(1f, 0f, 0f))

private val squats = x3Stand(EL, 7f, listOf(0f to x3Squat(0f, AT_SHOULDERS), 0.1f to x3Squat(0f, AT_SHOULDERS), 0.6f to x3Squat(1f, AT_SHOULDERS), 0.7f to x3Squat(1f, AT_SHOULDERS), 0.92f to x3Squat(0f, AT_SHOULDERS)), start = 0.6f)

private val lunge = x3Stand(EL, 7f, x3BothSides(listOf(0f to x3Lunge(1f, 0f, AT_SIDES), 0.1f to x3Lunge(1f, 0f, AT_SIDES), 0.6f to x3Lunge(1f, 1f, AT_SIDES), 0.7f to x3Lunge(1f, 1f, AT_SIDES), 0.92f to x3Lunge(1f, 0f, AT_SIDES))), start = 0.6f)

private val sumo = run {
    fun at(d: Float): Body = upright(
        V(0f, mix(0.89f, 0.5f, d), mix(0f, -0.1f, d)), lean = 25f * d,
        arms = arms(V(0.1f, -1f, 0.3f), V(-0.05f, -0.8f, 0.4f)),
        legs = feet(0.38f, 0f, 0.9f).let { f -> { s: Float, j: V -> f(s, j) } },
    )
    x3Stand(EL, 7f, listOf(0f to at(0f), 0.6f to at(1f), 0.7f to at(1f), 0.92f to at(0f)), start = 0.6f)
}

private val weightedPistol = x3Stand(EL, 8f, x3BothSides(listOf(0f to x3OneLeg(0f, 0f, arms = X3_FORWARD), 0.1f to x3OneLeg(0f, 1f, arms = X3_FORWARD), 0.55f to x3OneLeg(1f, 1f, arms = X3_FORWARD), 0.65f to x3OneLeg(1f, 1f, arms = X3_FORWARD), 0.92f to x3OneLeg(0f, 1f, arms = X3_FORWARD))), start = 0.7f, swing = 0.9f)

private val sideKick = run {
    fun at(k: Float): Body = upright(
        V(0.09f - 0.03f * k, 0.89f, 0f), tilt = 12f * k, arms = X3_OUT,
        legs = { s, _ -> if (s > 0) foot(0.09f, 0f, 0.05f) else Leg(V(-0.09f - 0.7f * k, 0.08f + 0.5f * k, 0.03f), V(0f, 0.2f, 1f), V(-0.02f, -0.05f, 0.1f)) },
    )
    x3Stand(EL, 5f, x3BothSides(listOf(0f to at(0f), 0.15f to at(1f), 0.4f to at(1f), 0.55f to at(0f), 0.7f to at(1f), 0.85f to at(1f), 0.95f to at(0f))), start = 0.7f, swing = 0.9f)
}

private val frontKick = run {
    fun at(k: Float): Body = upright(
        V(0.09f, 0.89f, 0f), lean = -5f * k, arms = X3_OUT,
        legs = { s, _ -> if (s > 0) foot(0.09f, 0f, 0.05f) else Leg(V(-0.09f, 0.08f + 0.8f * k, 0.05f + 0.7f * k), V(0f, 1f, 0.3f), V(0f, -0.02f + 0.1f * k, 0.09f)) },
    )
    x3Stand(EL, 5f, x3BothSides(listOf(0f to at(0f), 0.15f to at(1f), 0.4f to at(1f), 0.55f to at(0f), 0.7f to at(1f), 0.85f to at(1f), 0.95f to at(0f))), start = 0.7f, swing = 0.9f)
}

/** A one-leg squat with the other foot up behind on a chair. */
private val albanianSquat = run {
    fun at(d: Float): Body = upright(
        V(0.09f, mix(0.89f, 0.55f, d), mix(0f, -0.1f, d)), lean = 20f * d, arms = AT_SIDES,
        legs = { s, _ -> if (s > 0) foot(0.09f, 0.45f, 0.05f) else Leg(V(-0.09f, 0.48f, -0.62f), V(0f, -0.3f, 1f), V(0f, -0.08f, -0.05f)) },
    )
    x3Stand(EL, 8f, x3BothSides(listOf(0f to at(0f), 0.55f to at(1f), 0.65f to at(1f), 0.92f to at(0f))), start = 0.7f) { _, _ -> chair(-0.09f, -0.75f, back = 1f, seat = 0.45f, backrest = false) }
}

/** Down to one side with the leg straight and the other bent, the weight in the hands. */
private val adductorLunge = run {
    fun at(d: Float): Body = upright(
        V(mix(0f, 0.38f, d), mix(0.89f, 0.55f, d), 0f), lean = 15f * d, arms = arms(V(0.1f, -0.9f, 0.4f), V(0.05f, -0.4f, 0.9f)),
        legs = { s, _ -> if (s > 0) foot(mix(0.12f, 0.72f, d), 0f, 1.5f) else foot(mix(-0.12f, -0.14f + 0.0f, d), 0f, 0.1f) },
    )
    x3Stand(EL, 7f, x3BothSides(listOf(0f to at(0f), 0.5f to at(1f), 0.6f to at(1f), 0.9f to at(0f))), start = 0.6f)
}

private val crossReach = run {
    fun at(t: Float): Body = upright(
        V(0.09f, mix(0.89f, 0.7f, t), mix(0f, -0.1f, t)), lean = 55f * t, twist = 25f * t,
        arms = arms(V(0.1f, mix(-1f, -0.8f, t), mix(0f, 0.4f, t)), V(0.05f, -1f, 0.2f), grip = Grip.FIST),
        legs = { s, _ -> if (s > 0) foot(0.09f, 0f, 0.05f) else x3Dangle(-0.09f, mix(0.19f, 0.6f, t), mix(0f, -0.6f, t), V(0f, -0.3f, 1f)) },
    )
    x3Stand(EL, 6f, x3BothSides(listOf(0f to at(0f), 0.35f to at(1f), 0.55f to at(1f), 0.9f to at(0f))), start = 0.7f, swing = 0.9f)
}

private val ttPlus = run {
    fun at(t: Float): Body = x3OneLeg(0f, -t, 70f * t, arms = arms(V(0.1f, -1f, 0.2f), V(0.05f, -1f, 0.2f), grip = Grip.FIST))
    x3Stand(EL + Muscle.BACK, 6f, x3BothSides(listOf(0f to at(0f), 0.35f to at(1f), 0.6f to at(1f), 0.9f to at(0f))), start = 0.7f, swing = 0.9f)
}

private val bridgeKicks = run { x3Floor(EL, 4f, x3BothSides(listOf(0f to bridge(0f, 0f), 0.15f to bridge(1f, 0f), 0.3f to bridge(0.5f, 0f), 0.45f to bridge(1f, 0f), 0.6f to bridge(0.5f, 0f), 0.75f to bridge(1f, 0f), 0.92f to bridge(0f, 0f))), start = 1.0f) }

private val hipFlexorSplits = run {
    fun at(t: Float): Body = upright(
        V(0f, mix(0.86f, 0.5f, t), mix(0f, 0.1f * t, t)), arms = X3_OVERHEAD,
        legs = { s, _ -> if (s > 0) foot(0.1f, 0.5f, 0.05f) else Leg(V(-0.1f, 0.09f, mix(-0.42f, -0.75f, t)), V(0f, -0.3f, 1f), V(0f, -0.08f, -0.05f)) },
    )
    x3Stand(EL, 6f, x3BothSides(listOf(0f to at(0f), 0.3f to at(1f), 0.7f to at(1f), 0.92f to at(0f))), start = 0.7f)
}

private val calfDog = run {
    val dog = downDog(0f, true)
    fun at(t: Float): Body = dog.withLegs { s, _ ->
        if (s > 0) Leg(V(0.1f, mix(0.13f, 0.3f, t), -0.5f), V(0f, 0.5f, 1f), V(0f, -0.05f, 0.03f)) else Leg(V(-0.1f, 0.13f, -0.55f), V(0f, 0.5f, 1f), V(0f, -0.09f, 0.03f))
    }
    x3Floor(EL + X3_PUSH, 6f, x3BothSides(listOf(0f to at(0f), 0.3f to at(1f), 0.75f to at(1f), 0.92f to at(0f))), start = 1.2f)
}

internal val x3EccentricLowerScenes: Map<String, Scene> = mapOf(
    "Squats" to squats, "Lunge" to lunge, "Sumo" to sumo, "Weighted Pistol" to weightedPistol, "Side Kick" to sideKick,
    "Front Kick" to frontKick, "Albanian Squat" to albanianSquat, "Adductor Lunge" to adductorLunge, "Cross Reach" to crossReach,
    "TT Plus" to ttPlus, "Bridge Kicks" to bridgeKicks, "Hip Flexor Splits" to hipFlexorSplits, "Calf Dog" to calfDog,
)
