package app.noventa

/* P90X3 Incinerator and Decelerator: upper body supersets and the slow, controlled finish. The figure looks towards +z; side +1 is its left. */

private val ARMS_AND_BACK = setOf(Muscle.BACK, Muscle.BICEPS)
private val RACK = arms(V(0.6f, -0.78f, 0.25f), V(-0.08f, 1f, 0.06f), V(1f, 0f, 0f), V(1f, 0f, 0f))
private fun standing(arms: (Float, V) -> Arm, lean: Float = 0f) = upright(V(0f, 0.89f, 0f), lean = lean, arms = arms, legs = feet(0.12f))

private val renegadeRow = run {
    fun at(rowLeft: Float, rowRight: Float): Body = plank(
        0.62f, apart = 0.2f, feetApart = 0.2f,
        arms = { s, sh ->
            val row = if (s > 0) rowLeft else rowRight
            Arm(mix(V(s * 0.2f, 0.08f, sh.z + 0.02f), V(s * 0.2f, 0.42f, sh.z - 0.3f), row), V(s * 0.4f, 0.3f, -1f), if (row > 0.5f) Grip.DUMBBELL else Grip.DUMBBELL, V(0f, 0f, 1f))
        },
    )
    x3Floor(ARMS_AND_BACK + X3_CORE, 4f, evenly(at(0f, 0f), at(1f, 0f), at(0f, 0f), at(0f, 1f)), start = 0.8f)
}

private val aPress = run {
    val aShape = arms(V(0.5f, 0.85f, 0f), V(-0.2f, 1f, 0f), V(1f, 0f, 0f), V(1f, 0f, 0f))
    x3Stand(X3_PUSH, 4f, listOf(0f to standing(RACK), 0.1f to standing(RACK), 0.4f to standing(aShape), 0.5f to standing(aShape), 0.9f to standing(RACK)), start = 0.6f)
}

private val monkeyPump = run {
    fun at(rise: Float) = onTheBar(0.19f, Grip.FIST, 0.35f, 0.3f, rise)
    pulling(4.5f, listOf(0f to at(0f), 0.1f to at(0f), 0.4f to at(1f), 0.5f to at(1f), 0.7f to at(0.5f), 0.8f to at(1f), 0.92f to at(0f)))
}

/** The pike push-up: hips high, the head lowered between the hands and pressed back up. */
private val pikePress = run {
    fun at(dip: Float): Body {
        val hip = V(0f, 0.85f, -0.25f)
        val up = V(0f, mix(-0.6f, -0.85f, dip), mix(0.8f, 0.5f, dip)).unit()
        val neck = hip + up * TORSO
        return Body(
            neck, hip, V(0f, -up.z, up.y), neck + up * 0.2f,
            arms = { s, _ -> Arm(V(s * 0.25f, PALM, 0.5f), V(s * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(s * 0.15f, 0f, 1f)) },
            legs = { s, _ -> Leg(V(s * 0.1f, 0.13f, -0.65f), V(0f, 0.5f, 1f), V(0f, -0.09f, 0.03f)) },
        )
    }
    x3Floor(X3_PUSH, 4f, listOf(0f to at(0f), 0.1f to at(0f), 0.45f to at(1f), 0.55f to at(1f), 0.9f to at(0f)), start = 0.8f)
}

private val flipper = run {
    fun at(h: Float) = plank(h, fingers = { V(it * 0.15f, 0f, -1f) })
    x3Floor(X3_PUSH, 3.5f, listOf(0f to at(0.62f), 0.1f to at(0.62f), 0.45f to at(0.26f), 0.55f to at(0.26f), 0.9f to at(0.62f)), start = 0.5f)
}

private val popeyeHammerCurls = run {
    fun at(left: Float, right: Float) = standing(each(
        arms(V(0.05f, -0.99f, mix(0.1f, 0.1f, left)), V(0.05f, mix(-0.99f, 0.4f, left), mix(0.1f, 0.9f, left))),
        arms(V(0.05f, -0.99f, 0.1f), V(0.05f, mix(-0.99f, 0.4f, right), mix(0.1f, 0.9f, right))),
    ))
    x3Stand(setOf(Muscle.BICEPS), 5f, evenly(at(0f, 0f), at(1f, 0f), at(0f, 0f), at(0f, 1f)), start = 0.6f)
}

private val kneelerCurls = run {
    fun at(curl: Float): Body = upright(
        V(0f, 0.5f, 0f), lean = 5f,
        arms = arms(V(0.1f, -0.99f, 0.1f), V(0.05f, mix(-0.99f, 0.6f, curl), mix(0.1f, 0.8f, curl))),
        legs = { s, _ -> Leg(V(s * 0.1f, 0.09f, -0.4f), V(0f, -0.3f, 1f), V(0f, -0.05f, -0.08f)) },
    )
    x3Stand(setOf(Muscle.BICEPS), 4f, listOf(0f to at(0f), 0.4f to at(1f), 0.55f to at(1f), 0.9f to at(0f)), start = 0.6f)
}

/** The triceps extension over the head: the weight lowered behind the head and pressed back up. */
private val hailToTheChief = run {
    fun at(bend: Float) = standing(arms(V(0.2f, 0.98f, 0f), V(mix(-0.06f, 0.1f, bend), mix(1f, 0.1f, bend), mix(0.02f, -1f, bend)), V(1f, 0f, 0f), V(1f, 0f, 0f)))
    x3Stand(setOf(Muscle.TRICEPS), 4.5f, listOf(0f to at(0f), 0.4f to at(1f), 0.55f to at(1f), 0.9f to at(0f)), start = 0.6f)
}

private val armAndHammer = run {
    fun at(t: Float) = standing(arms(V(mix(0.05f, 0.6f, t), mix(-0.99f, -0.78f, t), mix(0.1f, 0.25f, t)), V(mix(0.05f, -0.08f, t), mix(0.4f, 1f, t), mix(0.9f, 0.06f, t)), V(1f, 0f, 0f), V(1f, 0f, 0f)))
    val pressed = standing(arms(V(0.2f, 0.98f, 0.04f), V(-0.06f, 1f, 0.02f), V(1f, 0f, 0f), V(1f, 0f, 0f)))
    x3Stand(setOf(Muscle.BICEPS, Muscle.SHOULDERS), 6f, listOf(0f to standing(X3_HAMMER.let { arms(V(0.05f, -0.99f, 0.1f), V(0.05f, -0.99f, 0.1f)) }), 0.25f to at(1f), 0.5f to pressed, 0.7f to at(1f), 0.95f to standing(arms(V(0.05f, -0.99f, 0.1f), V(0.05f, -0.99f, 0.1f)))), start = 0.6f)
}

internal val x3IncineratorScenes: Map<String, Scene> = mapOf(
    "Renegade Row" to renegadeRow, "\"A\" Press" to aPress, "Monkey Pump" to monkeyPump, "Pike Press" to pikePress,
    "Flipper" to flipper, "Popeye Hammer Curls" to popeyeHammerCurls, "Kneeler Curls" to kneelerCurls,
    "Hail to the Chief" to hailToTheChief, "Arm and Hammer" to armAndHammer,
)
