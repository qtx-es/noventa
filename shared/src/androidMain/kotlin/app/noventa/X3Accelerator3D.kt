package app.noventa

/* P90X3 Accelerator: quick cardio on the floor and on the feet. The figure looks towards +z; side +1 is its left. */

private val ACCEL = X3_PLYO + X3_CORE
private val ACCEL_PUSH = X3_PUSH + X3_CORE + Muscle.LEGS

private fun crouchHands(z: Float = 0.34f): Body = upright(
    V(0f, 0.5f, -0.28f), lean = 70f,
    arms = { side, _ -> Arm(V(side * 0.22f, PALM, z), V(side, 0.2f, -0.3f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
    legs = { side, _ -> tiptoe(side * 0.12f, -0.1f, 0.06f) },
)

private fun standing(arms: (Float, V) -> Arm = X3_FISTS) = upright(V(0f, 0.89f, 0f), arms = arms, legs = feet(0.12f))

private val speedSalutation = run {
    val fold = upright(
        V(0f, 0.8f, -0.2f), lean = 100f,
        arms = { side, _ -> Arm(V(side * 0.15f, PALM, 0.15f), V(side * 0.6f, 0.2f, -1f), Grip.FLOOR, V(0f, 0f, 1f)) },
        legs = feet(0.12f, 0f, 0.1f),
    )
    x3Stand(ACCEL, 5f, listOf(0f to standing(X3_OVERHEAD), 0.2f to fold, 0.35f to crouchHands(), 0.5f to plank(0.62f), 0.65f to crouchHands(), 0.8f to standing(X3_OVERHEAD)), start = 0.8f)
}

private val footPursuit = run {
    x3Stand(ACCEL, 1.2f, evenly(x3Stride(true, 0.02f, 0.45f), x3Stride(false, 0.02f, 0.45f)), start = 0.8f)
}

private val getUpGetDown = run {
    val keys = listOf(0f to standing(), 0.15f to crouchHands(), 0.22f to plank(0.62f), 0.3f to lowPlank(), 0.45f to lowPlank(), 0.53f to plank(0.62f), 0.6f to crouchHands(), 0.75f to x3Tuck(1.2f, X3_OVERHEAD, 0.1f), 0.9f to standing())
    keyed(ACCEL_PUSH, 6f, keys, target = V(0f, 0.6f, -0.1f), height = 1f, zoom = 3.9f, start = 1.2f)
}

private val xJacks = run {
    fun at(open: Boolean, cross: Boolean): Body = upright(
        V(0f, if (open) 0.88f else 0.9f, 0f),
        arms = if (open) X3_OVERHEAD else if (cross) arms(V(-0.3f, -0.4f, 0.8f), V(-0.8f, -0.2f, 0.5f), grip = Grip.FIST) else X3_FISTS,
        legs = { side, _ -> if (open) x3Dangle(side * 0.34f, 0.12f, 0f, V(side * 0.5f, 0.2f, 1f)) else if (cross) x3Dangle(-side * 0.04f, 0.2f, 0f) else foot(side * 0.1f, 0f, 0.1f) },
    )
    x3Stand(ACCEL, 2f, evenly(at(false, false), at(true, false), at(false, true)), start = 0.5f)
}

private val balanceBurpees = run {
    val onLeg = upright(V(0.09f, 0.89f, 0f), arms = X3_OVERHEAD, legs = legs(foot(0.09f, 0f, 0.05f), Leg(V(-0.1f, 0.55f, 0.25f), V(0f, 0.6f, 1f), V(0f, -0.11f, 0.07f))))
    val keys = listOf(0f to standing(), 0.12f to crouchHands(), 0.25f to plank(0.62f), 0.38f to crouchHands(), 0.55f to onLeg, 0.7f to onLeg, 0.85f to standing())
    keyed(ACCEL_PUSH, 7f, keys, target = V(0f, 0.6f, -0.1f), height = 1f, zoom = 3.9f, start = 1.2f)
}

private val slalomHops = run {
    fun at(x: Float, z: Float, air: Boolean): Body = upright(
        V(x, if (air) 0.85f else 0.66f, z - (if (air) 0f else 0.1f)), lean = if (air) 5f else 20f, arms = if (air) X3_FISTS else X3_BACK,
        legs = { side, _ -> if (air) x3Dangle(x + side * 0.1f, 0.3f, z) else foot(x + side * 0.1f, z, 0.1f) },
    )
    x3Stand(X3_PLYO, 3f, evenly(at(-0.3f, -0.2f, false), at(0f, 0f, true), at(0.3f, 0.2f, false), at(0f, 0.4f, true), at(-0.3f, 0.6f, false)), start = 0.5f)
}

/** The plank with a knee driven in under the chest. */
private fun climber(left: Float, right: Float): Body = plank(
    0.62f,
    legs = { side, _ ->
        val k = if (side > 0) left else right
        Leg(mix(V(side * 0.09f, 0.13f, TOES), V(side * 0.1f, 0.25f, TOES + 0.72f), k), V(0f, 1.2f * k, 1f), V(0f, mix(-0.09f, -0.03f, k), 0.03f))
    },
)

private val mountainClimbers = run { x3Floor(ACCEL_PUSH, 1.6f, evenly(climber(1f, 0f), climber(0f, 1f)), start = 0.7f) }
private val doubleTroubleClimbers = run { x3Floor(ACCEL_PUSH, 2.2f, evenly(climber(1f, 0f), climber(0f, 0f), climber(1f, 0f), climber(0f, 1f), climber(0f, 0f), climber(0f, 1f)), start = 0.7f) }

private val spinStops = run {
    fun at(twist: Float, air: Boolean) = upright(
        V(0f, if (air) 1.1f else 0.55f, if (air) 0f else -0.15f), lean = if (air) 0f else 25f, twist = twist, arms = if (air) X3_FISTS else X3_BACK,
        legs = { side, _ -> if (air) x3Dangle(side * 0.12f, 0.3f, 0f) else foot(side * 0.18f, 0f, 0.3f) },
    )
    x3Stand(ACCEL, 3f, listOf(0f to at(0f, false), 0.2f to at(0f, true), 0.4f to at(90f, true), 0.55f to at(179f, false), 0.7f to at(179f, false), 0.8f to at(90f, true), 0.9f to at(0f, false)), start = 0.5f)
}

private val plankCircles = run {
    fun at(angle: Float): Body {
        val dx = 0.1f * kotlin.math.sin(angle)
        val dz = 0.1f * kotlin.math.cos(angle)
        return plank(0.37f, shift = dx, arms = { s, sh -> Arm(V(s * 0.2f + dx * 0.3f, PALM, sh.z + 0.31f + dz), V(s * 0.05f, -0.5f, -1f), Grip.FLOOR, V(0f, 0f, 1f)) })
    }
    x3Floor(X3_CORE, 6f, (0 until 6).map { it / 6f to at(it * PI_F / 3f) }, start = 1.2f)
}

private val roadrunner = run {
    fun jack(open: Float): Body = plank(0.62f, legs = { side, _ -> Leg(V(side * mix(0.09f, 0.4f, open), 0.13f, TOES), V(0f, -1f, 0f), V(0f, -0.09f, 0.03f)) })
    x3Floor(ACCEL_PUSH, 1.6f, evenly(jack(0f), jack(1f)), start = 0.8f)
}

private val diamondHops = run {
    fun at(x: Float, z: Float, air: Boolean): Body = upright(
        V(x, if (air) 0.85f else 0.66f, z - (if (air) 0f else 0.1f)), lean = if (air) 5f else 20f, arms = if (air) X3_FISTS else X3_BACK,
        legs = { side, _ -> if (air) x3Dangle(x + side * 0.1f, 0.3f, z) else foot(x + side * 0.1f, z, 0.1f) },
    )
    x3Stand(X3_PLYO, 5f, evenly(at(0f, 0.35f, false), at(0f, 0.17f, true), at(0.35f, 0f, false), at(0.17f, 0f, true), at(0f, -0.35f, false), at(0f, -0.17f, true), at(-0.35f, 0f, false), at(-0.17f, 0f, true)), start = 0.7f, swing = 1.0f)
}

private val swimmersPlanks = run {
    fun at(leftArm: Boolean): Body = plank(
        0.62f,
        arms = { s, _ -> if ((s > 0) == leftArm) Arm(V(s * 0.1f, 0.62f, 1.0f), V(s * 0.3f, 0.2f, -1f), Grip.FIST, V(0f, 0f, 1f)) else Arm(V(s * 0.29f, PALM, 0.47f), V(s * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(s * 0.15f, 0f, 1f)) },
        legs = { s, _ -> if ((s > 0) != leftArm) Leg(V(s * 0.09f, 0.35f, TOES - 0.12f), V(0f, 1f, 0f), V(0f, -0.09f, -0.03f)) else Leg(V(s * 0.09f, 0.13f, TOES), V(0f, -1f, 0f), V(0f, -0.09f, 0.03f)) },
    )
    x3Floor(ACCEL_PUSH, 2.4f, evenly(at(true), at(false)), start = 1.2f)
}

private val threeSquatHops = run {
    fun air() = upright(V(0f, 1.0f, 0f), arms = X3_FISTS, legs = { side, _ -> x3Dangle(side * 0.15f, 0.3f, 0f) })
    val low = x3Squat(0.7f, X3_BACK, 0.2f, 0.3f)
    x3Stand(X3_PLYO, 3.5f, listOf(0f to low, 0.08f to air(), 0.2f to low, 0.3f to air(), 0.42f to low, 0.52f to air(), 0.64f to low, 0.8f to standing()), start = 0.7f)
}

private val donkeyKicks = run {
    fun at(t: Float): Body = quadruped().let { q ->
        Body(
            q.neck, q.hip, q.front, q.head, q.arms,
            legs = { s, joint -> if (s > 0) Leg(mix(V(0.1f, 0.09f, -0.62f), V(0.1f, 0.92f, -0.62f), t), V(0f, -1f, mix(0.6f, -0.6f, t)), V(0f, 0.05f, 0.08f)) else q.legs(s, joint) },
        )
    }
    x3Floor(X3_LEGS, 4f, x3BothSides(listOf(0f to at(0f), 0.15f to at(1f), 0.3f to at(0f), 0.45f to at(1f), 0.6f to at(0f), 0.75f to at(1f), 0.9f to at(0f))), start = 1.2f)
}

internal val x3AcceleratorScenes: Map<String, Scene> = mapOf(
    "Speed Salutation" to speedSalutation,
    "Foot Pursuit" to footPursuit,
    "Get Up / Get Down" to getUpGetDown,
    "X Jacks" to xJacks,
    "Balance Burpees" to balanceBurpees,
    "Slalom Hops" to slalomHops,
    "Mountain Climbers" to mountainClimbers,
    "Spin Stops" to spinStops,
    "Plank Circles" to plankCircles,
    "Roadrunner" to roadrunner,
    "Double Trouble Climbers" to doubleTroubleClimbers,
    "Diamond Hops" to diamondHops,
    "Swimmer's Planks" to swimmersPlanks,
    "3 Squat Hops" to threeSquatHops,
    "Donkey Kicks" to donkeyKicks,
)
