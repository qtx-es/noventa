package app.noventa

/* P90X3 Decelerator: landings, slow pulls and push-ups, and holds. The figure looks towards +z; side +1 is its left. */

private val DECEL = setOf(Muscle.LEGS, Muscle.CALVES, Muscle.ABS)
private fun standing(arms: (Float, V) -> Arm = X3_FISTS) = upright(V(0f, 0.89f, 0f), arms = arms, legs = feet(0.12f))
private fun hop() = upright(V(0f, 1.05f, 0.1f), arms = X3_OVERHEAD, legs = { s, _ -> x3Dangle(s * 0.12f, 0.35f, 0.1f) })

/** A bound off one leg, landing on the other and sinking into a squat on it. */
private val boundingSquats = run {
    val air = upright(V(0.1f, 1.05f, 0.1f), lean = 10f, arms = each(arms(V(0.2f, -0.6f, -0.7f), V(0.1f, -0.8f, -0.4f), grip = Grip.FIST), arms(V(0.1f, -0.4f, 0.9f), V(0.05f, 0f, 1f), grip = Grip.FIST)), legs = { s, _ -> if (s > 0) x3Dangle(0.1f, 0.4f, 0.4f, V(0f, 0.5f, 1f)) else x3Dangle(-0.1f, 0.45f, -0.5f, V(0f, 0.1f, 1f)) })
    x3Stand(DECEL, 5f, x3BothSides(listOf(0f to x3OneLeg(0f, -0.3f), 0.15f to air, 0.3f to x3OneLeg(0.7f, -0.4f, arms = X3_FORWARD), 0.7f to x3OneLeg(0.7f, -0.4f, arms = X3_FORWARD), 0.9f to x3OneLeg(0f, -0.3f))), start = 0.7f, swing = 0.9f)
}

/** A push-up with a leg lifted out to the side, like a crane's. */
private val craneCrackerPushUps = run {
    fun at(h: Float, leg: Float): Body = plank(h, legs = { s, _ -> if (s > 0) Leg(V(0.09f + 0.4f * leg, mix(0.13f, 0.6f, leg), TOES + 0.1f * leg), V(0.5f, 0.3f, 0.5f), V(0f, -0.05f, 0.03f)) else Leg(V(-0.09f, 0.13f, TOES), V(0f, -1f, 0f), V(0f, -0.09f, 0.03f)) })
    x3Floor(X3_PUSH + X3_CORE, 4f, x3BothSides(listOf(0f to at(0.62f, 0f), 0.15f to at(0.62f, 1f), 0.4f to at(0.3f, 1f), 0.5f to at(0.3f, 1f), 0.8f to at(0.62f, 1f), 0.95f to at(0.62f, 0f))), start = 0.8f)
}

private val goodGodSquat = x3Stand(DECEL, 8f, listOf(0f to x3Squat(0f, X3_FORWARD), 0.1f to x3Squat(0f, X3_FORWARD), 0.5f to x3Squat(1f, X3_FORWARD), 0.7f to x3Squat(1f, X3_FORWARD), 0.95f to x3Squat(0f, X3_FORWARD)), start = 0.7f)

private val elevatorPullUps = run {
    fun at(rise: Float) = onTheBar(0.24f, Grip.OVER, 0.3f, 0.35f, rise)
    pulling(10f, listOf(0f to at(0f), 0.08f to at(0f), 0.2f to at(0.35f), 0.28f to at(0.35f), 0.4f to at(0.7f), 0.48f to at(0.7f), 0.6f to at(1f), 0.7f to at(1f), 0.95f to at(0f)))
}

private val twoPopHop = run {
    val low = x3Squat(0.8f, X3_BACK, 0.16f, 0.15f)
    x3Stand(DECEL, 3.2f, listOf(0f to low, 0.1f to hop(), 0.25f to low, 0.35f to hop(), 0.5f to low, 0.75f to standing(), 0.95f to low), start = 0.6f)
}

private val crawlyPlyoPushUp = run {
    fun at(h: Float, air: Float = 0f) = plank(h, arms = { s, sh -> Arm(V(s * 0.29f, PALM + air, sh.z + 0.02f), V(s * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(s * 0.15f, 0f, 1f)) })
    x3Floor(X3_PUSH, 3.5f, listOf(0f to at(0.62f), 0.1f to at(0.62f), 0.35f to at(0.3f), 0.5f to at(0.8f, 0.2f), 0.6f to at(0.8f, 0.2f), 0.75f to at(0.62f)), start = 0.5f)
}

private val holmsenScreamerHold = run {
    fun at(d: Float): Body = upright(
        V(0f, mix(0.86f, 0.5f, d), 0f), lean = 8f * d, arms = X3_OVERHEAD,
        legs = { s, _ -> if (s > 0) foot(0.1f, 0.45f, 0.05f) else Leg(V(-0.1f, 0.09f, -0.5f), V(0f, -0.3f, 1f), V(0f, -0.08f, -0.05f)) },
    )
    x3Stand(DECEL, 6f, x3BothSides(listOf(0f to at(0f), 0.25f to at(1f), 0.85f to at(1f), 0.97f to at(0f))), start = 0.7f)
}

private val chinPulls = run {
    fun at(rise: Float) = onTheBar(0.17f, Grip.UNDER, 0.25f, 0.55f, rise)
    pulling(5f, listOf(0f to at(0f), 0.1f to at(0f), 0.4f to at(1f), 0.5f to at(1f), 0.9f to at(0f)))
}

/** A jump, a landing on one leg with the other held out behind, and a freeze. */
private val joelJumpFreeze = run {
    val air = upright(V(0.09f, 1.15f, 0.05f), arms = X3_OVERHEAD, legs = { s, _ -> x3Dangle(s * 0.12f, 0.4f, 0f) })
    x3Stand(DECEL, 4f, x3BothSides(listOf(0f to x3Squat(0.6f, X3_BACK), 0.15f to air, 0.3f to x3OneLeg(0.45f, -0.4f, arms = X3_FORWARD), 0.75f to x3OneLeg(0.45f, -0.4f, arms = X3_FORWARD), 0.92f to x3Squat(0.3f, X3_BACK))), start = 0.7f, swing = 0.9f)
}

private val starfishPushUp = run {
    val top = plank(0.62f)
    fun star(t: Float): Body = sidePlank(1f, V(0.03f, 0.6f * t, 0f), 0.55f).let { b -> b.withLegs { s, j -> val l = b.legs(s, j); if (s > 0) Leg(l.ankle + V(0f, 0.25f * t, 0f), l.pole, l.toe) else l } }
    x3Floor(X3_PUSH + X3_CORE, 6f, x3BothSides(listOf(0f to top, 0.15f to plank(0.26f), 0.3f to top, 0.45f to star(1f), 0.7f to star(1f), 0.9f to top)), start = 1.0f)
}

/** The squat in steps, up on the toes all the time. */
private val elevatorTiptoeSquat = run {
    fun at(d: Float): Body = upright(V(0f, mix(0.93f, 0.55f, d), -0.25f * d), lean = 35f * d, arms = X3_FORWARD, legs = { s, _ -> tiptoe(s * 0.14f, 0f, 0.1f, 0.15f) })
    x3Stand(DECEL, 8f, listOf(0f to at(0f), 0.15f to at(0.35f), 0.25f to at(0.35f), 0.4f to at(0.7f), 0.5f to at(0.7f), 0.65f to at(1f), 0.8f to at(1f), 0.95f to at(0f)), start = 0.7f)
}

/** On the belly: arms and legs lifted into a superman, and then the hands take the ankles into a bow. */
private val supermanBow = run {
    fun superman(t: Float): Body = x3Prone(
        arms = { s, _ -> Arm(V(s * 0.12f, mix(0.1f, 0.4f, t), 0.95f), V(s * 0.3f, 0.2f, -1f), Grip.FIST, V(0f, 0f, 1f)) },
        legs = { s, _ -> Leg(V(s * 0.1f, mix(0.09f, 0.4f, t), -0.8f), V(0f, 1f, 0f), V(0f, 0.02f, -0.08f)) },
        chest = t,
    )
    fun bow(t: Float): Body = x3Prone(
        arms = { s, _ -> Arm(V(s * 0.13f, mix(0.2f, 0.45f, t), mix(0.1f, -0.55f, t)), V(s * 0.5f, 0.2f, -0.7f), Grip.FIST, V(0f, 0f, 1f)) },
        legs = { s, _ -> Leg(V(s * 0.12f, mix(0.2f, 0.5f, t), mix(-0.8f, -0.5f, t)), V(0f, 1f, 0.3f), V(0f, 0.05f, -0.08f)) },
        chest = 1f,
    )
    x3Floor(setOf(Muscle.BACK, Muscle.LEGS), 7f, listOf(0f to superman(0f), 0.2f to superman(1f), 0.4f to superman(1f), 0.55f to bow(0f), 0.8f to bow(1f), 0.95f to superman(0f)), start = 1.2f)
}

private val spinningPlyoSquatLunges = run {
    fun lunge(side: Float): Body = x3Lunge(side, 1f, X3_FORWARD)
    fun air(twist: Float) = upright(V(0f, 1.1f, 0f), twist = twist, arms = X3_FISTS, legs = { s, _ -> x3Dangle(s * 0.12f, 0.3f, 0f) })
    x3Stand(DECEL, 4f, listOf(0f to x3Squat(0.8f, X3_BACK), 0.15f to air(0f), 0.28f to air(90f), 0.4f to lunge(1f), 0.6f to lunge(1f), 0.7f to air(90f), 0.8f to air(0f), 0.92f to lunge(-1f)), start = 0.7f)
}

internal val x3DeceleratorScenes: Map<String, Scene> = mapOf(
    "Bounding Squats" to boundingSquats, "Crane Cracker Push-Ups" to craneCrackerPushUps, "Good God Squat" to goodGodSquat,
    "Elevator Pull-Ups" to elevatorPullUps, "2-Pop Hop" to twoPopHop, "Crawly Plyo Push-Up" to crawlyPlyoPushUp,
    "Holmsen Screamer Hold" to holmsenScreamerHold, "Chin Pulls" to chinPulls, "Joel Jump Freeze" to joelJumpFreeze,
    "Starfish Push-Up" to starfishPushUp, "Elevator Tiptoe Squat" to elevatorTiptoeSquat, "Superman / Bow" to supermanBow,
    "Spinning Plyo Squat Lunges" to spinningPlyoSquatLunges,
)
