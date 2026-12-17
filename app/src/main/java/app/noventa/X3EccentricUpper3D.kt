package app.noventa

/* P90X3 Eccentric Upper: slow lowering with weights, pull-ups and push-ups. The figure looks towards +z; side +1 is its left. */

private val UP_PUSH = X3_PUSH
private val UP_PULL = setOf(Muscle.BACK, Muscle.BICEPS)

private val SHOULDER_HEIGHT = arms(V(0.6f, -0.78f, 0.25f), V(-0.08f, 1f, 0.06f), V(1f, 0f, 0f), V(1f, 0f, 0f))
private val PRESSED = arms(V(0.2f, 0.98f, 0.04f), V(-0.06f, 1f, 0.02f), V(1f, 0f, 0f), V(1f, 0f, 0f))
private val T_ARMS = arms(V(1f, 0.02f, 0f), V(1f, 0.02f, 0f), V(0f, 0f, 1f), V(0f, 0f, -1f))
private val FRONT_ARMS = arms(V(0.05f, 0.05f, 1f), V(0.03f, 0.05f, 1f), V(0f, 1f, 0f), V(0f, -1f, 0f))
private val AT_THIGHS = arms(V(0.1f, -1f, 0.05f), V(0.08f, -1f, 0.1f))
private fun stand(arms: (Float, V) -> Arm, lean: Float = 0f) = upright(V(0f, 0.89f, 0f), lean = lean, arms = arms, legs = feet(0.12f))

private val militaryPress = x3Stand(UP_PUSH, 5f, listOf(0f to stand(SHOULDER_HEIGHT), 0.15f to stand(SHOULDER_HEIGHT), 0.4f to stand(PRESSED), 0.5f to stand(PRESSED), 0.92f to stand(SHOULDER_HEIGHT)), start = 0.6f)

/** The press out wide: up over the head, and lowered slowly out to the sides, as in a swim stroke. */
private val deepSwimmersPress = x3Stand(UP_PUSH, 6f, listOf(0f to stand(SHOULDER_HEIGHT), 0.2f to stand(PRESSED), 0.3f to stand(PRESSED), 0.6f to stand(T_ARMS), 0.75f to stand(arms(V(0.7f, -0.6f, 0.3f), V(0f, 1f, 0.2f), V(1f, 0f, 0f), V(1f, 0f, 0f))), 0.92f to stand(SHOULDER_HEIGHT)), start = 0.6f)

private fun pushUp(height: Float, apart: Float = 0.29f, air: Float = 0f) = plank(
    height, apart = apart,
    arms = { s, sh -> Arm(V(s * apart, PALM + air, sh.z + 0.02f), V(s * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(s * 0.15f, 0f, 1f)) },
)

private val flyPushUps = x3Floor(UP_PUSH, 4f, listOf(0f to pushUp(0.62f, 0.29f), 0.15f to pushUp(0.62f, 0.29f), 0.4f to pushUp(0.3f, 0.44f), 0.5f to pushUp(0.3f, 0.44f), 0.8f to pushUp(0.62f, 0.29f)), start = 0.5f)
private val plyoPushUps = x3Floor(UP_PUSH, 3f, listOf(0f to pushUp(0.62f), 0.1f to pushUp(0.62f), 0.35f to pushUp(0.3f), 0.5f to pushUp(0.8f, air = 0.2f), 0.6f to pushUp(0.8f, air = 0.2f), 0.75f to pushUp(0.62f)), start = 0.5f)

private val vPullUps = run {
    fun at(rise: Float) = onTheBar(0.24f, Grip.OVER, 0.3f, 0.35f, rise, pike = 0.6f * rise)
    pulling(5f, listOf(0f to at(0f), 0.08f to at(0f), 0.4f to at(1f), 0.5f to at(1f), 0.9f to at(0f)))
}

private val uprightHammerPull = run {
    fun at(t: Float) = stand(arms(V(mix(0.1f, 0.85f, t), mix(-1f, 0.35f, t), mix(0.05f, 0f, t)), V(mix(0.08f, -0.5f, t), mix(-1f, -0.35f, t), mix(0.1f, 0.75f, t)), V(0f, 0f, 1f), V(0f, 0f, -1f)))
    x3Stand(UP_PULL + Muscle.SHOULDERS, 5f, listOf(0f to at(0f), 0.15f to at(0f), 0.4f to at(1f), 0.5f to at(1f), 0.9f to at(0f)), start = 0.6f)
}

private val rocketLauncherRow = run {
    fun at(pull: Float): Body = upright(
        V(0f, 0.7f, -0.05f), lean = 40f,
        arms = arms(V(mix(0.1f, 0.3f, pull), mix(-1f, -0.2f, pull), mix(0.3f, -0.9f, pull)), V(0.05f, -1f, mix(0.2f, 0.3f, pull))),
        legs = { side, _ -> if (side > 0) foot(0.1f, 0.4f, 0.05f) else x3Rear(-0.1f, -0.4f, 0.08f) },
    )
    x3Stand(UP_PULL, 6f, x3BothSides(listOf(0f to at(0f), 0.15f to at(0f), 0.4f to at(1f), 0.5f to at(1f), 0.9f to at(0f))), start = 0.6f)
}

private val raises = run {
    fun at(open: Float, front: Float) = stand(arms(V(mix(0.1f, 1f, open) * (1 - front), mix(-1f, 0.05f, open), mix(0.05f, 1f, front) * open), V(mix(0.08f, 1f, open) * (1 - front), mix(-1f, 0.02f, open), mix(0.1f, 1f, front) * open)))
    x3Stand(setOf(Muscle.SHOULDERS), 8f, listOf(0f to at(0f, 0f), 0.1f to at(0f, 0f), 0.25f to at(1f, 0f), 0.3f to at(1f, 0f), 0.45f to at(0f, 0f), 0.55f to at(0f, 1f), 0.7f to at(1f, 1f), 0.75f to at(1f, 1f), 0.92f to at(0f, 1f)), start = 0.6f)
}

private val pterodactylFlys = run {
    fun at(open: Float): Body = upright(
        V(0f, 0.7f, -0.2f), lean = 65f,
        arms = arms(V(mix(0.1f, 1f, open), mix(-1f, 0f, open), mix(0.1f, -0.1f, open)), V(mix(0.08f, 1f, open), mix(-1f, 0f, open), mix(0.1f, -0.1f, open))),
        legs = feet(0.14f, 0f, 0.1f).let { f -> { s: Float, j: V -> f(s, j) } },
    )
    x3Stand(UP_PULL + Muscle.SHOULDERS, 5f, listOf(0f to at(0f), 0.1f to at(0f), 0.4f to at(1f), 0.5f to at(1f), 0.9f to at(0f)), start = 0.6f)
}

private val rocketLauncherKickbacks = run {
    fun at(ext: Float): Body = upright(
        V(0f, 0.7f, -0.05f), lean = 45f,
        arms = arms(V(0.1f, -0.3f, -0.95f), V(0.05f, mix(-1f, -0.05f, ext), mix(0.2f, -1f, ext))),
        legs = { side, _ -> if (side > 0) foot(0.1f, 0.4f, 0.05f) else x3Rear(-0.1f, -0.4f, 0.08f) },
    )
    x3Stand(setOf(Muscle.TRICEPS), 5f, x3BothSides(listOf(0f to at(0f), 0.15f to at(0f), 0.4f to at(1f), 0.5f to at(1f), 0.9f to at(0f))), start = 0.6f)
}

private val flipFlopCombo = run {
    val curl = stand(X3_HAMMER)
    x3Stand(UP_PUSH + Muscle.BICEPS, 7f, listOf(0f to stand(AT_THIGHS), 0.2f to curl, 0.4f to stand(SHOULDER_HEIGHT), 0.6f to stand(PRESSED), 0.8f to stand(T_ARMS), 0.95f to stand(AT_THIGHS)), start = 0.6f)
}

/** On the back, the arms straight up, bending at the elbow to lower the weights towards the head. */
private val tricepSkyfers = run {
    fun at(bend: Float): Body = x3Supine(
        legs = { s, _ -> Leg(V(s * 0.12f, 0.09f, 0.5f), V(0f, 1f, 1f), V(0f, -0.03f, 0.13f)) },
        arms = { s, sh -> arms(V(0.05f, 1f, 0f), V(0.03f, mix(1f, 0.1f, bend), mix(0f, -1f, bend)), grip = Grip.DUMBBELL)(s, sh) },
    ).let { b -> Body(b.neck, b.hip, b.front, b.head, b.arms, { s, _ -> Leg(V(s * 0.12f, 0.12f, 0.45f), V(0f, 1f, 0.2f), V(0f, -0.03f, 0.13f)) }) }
    x3Floor(setOf(Muscle.TRICEPS), 5f, listOf(0f to at(0f), 0.15f to at(0f), 0.45f to at(1f), 0.55f to at(1f), 0.9f to at(0f)), start = 1.0f)
}

private val kneelingPreacherCurl = run {
    fun at(curl: Float): Body = upright(
        V(0f, 0.5f, 0f), lean = 10f,
        arms = arms(V(0.1f, -0.7f, 0.7f), V(0.05f, mix(-0.5f, 0.9f, curl), mix(0.8f, 0.3f, curl))),
        legs = { s, _ -> Leg(V(s * 0.1f, 0.09f, -0.4f), V(0f, -0.3f, 1f), V(0f, -0.05f, -0.08f)) },
    )
    x3Stand(setOf(Muscle.BICEPS), 5f, listOf(0f to at(0f), 0.15f to at(0f), 0.4f to at(1f), 0.5f to at(1f), 0.9f to at(0f)), start = 0.6f)
}

internal val x3EccentricUpperScenes: Map<String, Scene> = mapOf(
    "Military Press" to militaryPress, "Deep Swimmer's Press" to deepSwimmersPress, "Fly Push-Ups" to flyPushUps,
    "V Pull-Ups" to vPullUps, "Upright Hammer Pull" to uprightHammerPull, "Rocket Launcher Row" to rocketLauncherRow,
    "Lateral / Anterior Raise" to raises, "Plyo Push-Ups" to plyoPushUps, "Pterodactyl Flys" to pterodactylFlys,
    "Rocket Launcher Kickbacks" to rocketLauncherKickbacks, "Flip Flop Combo" to flipFlopCombo,
    "Tricep Skyfers" to tricepSkyfers, "Kneeling Preacher Curl" to kneelingPreacherCurl,
)
