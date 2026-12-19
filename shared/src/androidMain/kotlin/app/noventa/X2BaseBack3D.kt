package app.noventa

import kotlin.math.cos
import kotlin.math.sin

/*
 * X2 Base + Back in three dimensions: pull-ups on the bar and plyometric legs. The figure looks
 * towards +z; side +1 is its left.
 */

private val EMPTY_UP = arms(V(0.2f, 0.98f, 0.04f), V(-0.06f, 1f, 0.02f), V(1f, 0f, 0f), V(1f, 0f, 0f), Grip.FIST)
private val SWUNG_BACK = arms(V(0.1f, -0.5f, -0.85f), V(0.1f, -0.5f, -0.85f), V(0f, 0f, 1f), V(0f, 0f, -1f), Grip.FIST)
private val OUT_WIDE = arms(V(1f, -0.1f, 0.05f), V(1f, -0.1f, 0.05f), V(0f, 0f, 1f), V(0f, 0f, -1f), Grip.FIST)
private val ON_THE_SHINS = arms(V(0.15f, -0.7f, 0.6f), V(0.1f, -0.5f, 0.8f), V(0f, 0f, 1f), V(0f, 0f, -1f), Grip.FIST)

private fun jumping(muscles: Set<Muscle>, period: Float, keys: List<Pair<Float, Body>>, swing: Float = 0.8f) =
    keyed(muscles, period, keys, target = V(0f, 0.75f, 0f), height = 0.8f, zoom = 3.3f, start = 1.0f, swing = swing)

/** Hands to the floor between the feet, as at the bottom of a frog squat. */
private fun handsDown(side: Float, apart: Float) =
    Arm(V(side * apart * 0.5f, PALM, 0.3f), V(side * 0.8f, 0.3f, -0.2f), Grip.FLOOR, V(side * 0.1f, 0f, 1f))

// --- Pulling up ---

/** A strict pull-up on a wide overhand grip: no swing, the chin over the bar, and slowly down. */
private val noKipPullUp = run {
    fun at(rise: Float) = onTheBar(0.4f, Grip.OVER, 0.6f, 0.1f, rise)
    val reps = (0 until 3).flatMap { i ->
        val t = i * 0.3f
        listOf(t to at(0f), t + 0.03f to at(0f), t + 0.15f to at(1f), t + 0.2f to at(1f), t + 0.28f to at(0f))
    }
    pulling(10f, reps)
}

/** A close underhand chin-up with the legs held wide apart. */
private val wideLegCloseGripChinUp = run {
    fun at(rise: Float) = onTheBar(0.1f, Grip.UNDER, 0.2f, 0.5f, rise, spread = 0.6f)
    val reps = (0 until 3).flatMap { i ->
        val t = i * 0.3f
        listOf(t to at(0f), t + 0.03f to at(0f), t + 0.15f to at(1f), t + 0.2f to at(1f), t + 0.28f to at(0f))
    }
    pulling(10f, reps)
}

/** An underhand chin-up where the elbows pull down and back so the chest comes to the bar. */
private val chinPull = run {
    fun at(rise: Float) = onTheBar(0.2f, Grip.UNDER, 0.25f, 0.5f, rise)
    val reps = (0 until 3).flatMap { i ->
        val t = i * 0.3f
        listOf(t to at(0f), t + 0.03f to at(0f), t + 0.15f to at(1.1f), t + 0.2f to at(1.1f), t + 0.28f to at(0f))
    }
    pulling(10f, reps)
}

/** A pull-up with the legs straight out in front, the body folded into a V. */
private val vPullUp = run {
    fun at(rise: Float, pike: Float) = onTheBar(0.4f, Grip.OVER, 0.6f, 0.1f, rise, pike = pike)
    val reps = (0 until 3).flatMap { i ->
        val t = i * 0.3f
        listOf(t to at(0f, 0f), t + 0.03f to at(0f, 0f), t + 0.08f to at(0.2f, 1f), t + 0.16f to at(1f, 1f), t + 0.2f to at(1f, 1f), t + 0.28f to at(0f, 0f))
    }
    pulling(11f, reps)
}

/** A kipping pull-up: the legs swing behind, then kick forward to throw the body up to the bar. */
private val kippyCrossFuglyPull = run {
    fun at(rise: Float, pike: Float) = onTheBar(0.4f, Grip.OVER, 0.6f, 0.1f, rise, pike = pike)
    val reps = (0 until 3).flatMap { i ->
        val t = i * 0.3f
        listOf(
            t to at(0f, 0f), t + 0.04f to at(0f, -1f), t + 0.1f to at(0.45f, 0.6f), t + 0.15f to at(1f, 0.2f),
            t + 0.2f to at(1f, 0f), t + 0.28f to at(0f, 0f),
        )
    }
    pulling(9f, reps)
}

// --- Plyometrics ---

/** Wide stance, down until the hands touch the floor between the feet, then jump up with the arms overhead. */
private val plyoFrogSquat = run {
    val wide = 0.3f
    fun feetWide(y: Float, z: Float) = { side: Float, _: V -> Leg(V(side * wide, y, z), V(side * 0.7f, 0f, 1f), V(side * 0.04f, -0.035f, 0.13f)) }
    val stand = upright(V(0f, 0.89f, 0f), arms = hanging(Grip.FIST), legs = feet(wide))
    val squat = upright(V(0f, 0.36f, -0.25f), lean = 60f, arms = { side, _ -> handsDown(side, 0.5f) }, legs = feetWide(0.08f, 0.05f))
    val up = upright(V(0f, 0.7f, -0.1f), lean = 25f, arms = hanging(Grip.FIST), legs = feetWide(0.08f, 0f))
    val air = upright(
        V(0f, 1.2f, 0f), arms = EMPTY_UP,
        legs = { side, _ -> Leg(V(side * 0.14f, 0.42f, -0.05f), V(0f, 0.2f, 1f), V(0f, -0.1f, 0.04f)) },
    )
    val land = upright(V(0f, 0.6f, -0.12f), lean = 30f, arms = hanging(Grip.FIST), legs = feetWide(0.08f, 0f))
    jumping(
        setOf(Muscle.LEGS, Muscle.CALVES), 4f,
        listOf(0f to stand, 0.1f to up, 0.25f to squat, 0.33f to squat, 0.42f to up, 0.5f to air, 0.62f to land, 0.74f to squat, 0.82f to up, 0.9f to stand),
    )
}

/** In a chair pose with the arms behind, then up with a jump and the arms overhead. */
private val chairJump = run {
    fun chair(arms: (Float, V) -> Arm) = upright(
        V(0f, 0.55f, -0.2f), lean = 30f, arms = arms,
        legs = { side, _ -> Leg(V(side * 0.12f, 0.08f, 0.05f), V(0f, 0.15f, 1f), V(0f, -0.035f, 0.13f)) },
    )
    val seated = chair(SWUNG_BACK)
    val rising = upright(V(0f, 0.8f, -0.1f), lean = 12f, arms = EMPTY_UP, legs = feet(0.12f))
    val air = upright(
        V(0f, 1.2f, 0f), arms = EMPTY_UP,
        legs = { side, _ -> Leg(V(side * 0.1f, 0.35f, -0.12f), V(0f, 0.2f, 1f), V(0f, -0.1f, 0.04f)) },
    )
    val landed = chair(EMPTY_UP)
    jumping(
        setOf(Muscle.LEGS, Muscle.CALVES), 4f,
        listOf(0f to seated, 0.2f to seated, 0.3f to rising, 0.38f to air, 0.5f to landed, 0.58f to seated, 0.75f to seated, 0.85f to rising, 0.9f to seated),
    )
}

/** [v], given for a body facing +z, turned by [yaw] degrees round the vertical so that it follows a turned body. */
private fun yawed(v: V, yaw: Float): V {
    val r = rad(yaw)
    return V(v.x * cos(r) + v.z * sin(r), v.y, -v.x * sin(r) + v.z * cos(r))
}

/**
 * A wide, low stance with the torso leaning and turned, one arm leading and the other behind like a surfer on a board;
 * then a jump that turns half way round, so the other arm leads, and again back to the start. The feet, knees and arms
 * all turn with the body, so the left side stays on the figure's left.
 */
private val surferSpin = run {
    fun surfing(yaw: Float): (Float, V) -> Arm = { side, shoulder ->
        // The leading arm is the left one; its bones are given in the body's own frame and then turned.
        val out = V(side, -0.1f, 0.6f * side)
        arms(yawed(out, yaw), yawed(out, yaw), yawed(V(0f, 0f, 1f), yaw), yawed(V(0f, 0f, -1f), yaw), Grip.FIST)(1f, shoulder)
    }
    fun stance(yaw: Float, hip: V, lean: Float, apart: Float, off: Float, ankleY: Float, toe: V) = upright(
        hip, lean = lean, twist = yaw + 35f, arms = surfing(yaw),
        legs = { side, _ ->
            Leg(
                yawed(V(side * apart, ankleY, 0f), yaw),
                yawed(V(side * off, 0f, 1f), yaw),
                yawed(V(toe.x * side, toe.y, toe.z), yaw),
            )
        },
    )
    fun crouch(yaw: Float) = stance(yaw, V(0f, 0.5f, 0f), 22f, 0.34f, 0.6f, 0.08f, V(0.04f, -0.035f, 0.13f))
    fun air(yaw: Float) = stance(yaw, V(0f, 1.0f, 0f), 0f, 0.26f, 0.4f, 0.3f, V(0f, -0.1f, 0.04f))
    keyed(
        setOf(Muscle.LEGS, Muscle.CALVES), 5f,
        listOf(
            0f to crouch(0f), 0.15f to crouch(0f), 0.3f to air(90f), 0.45f to crouch(180f),
            0.6f to crouch(180f), 0.75f to air(270f), 0.9f to crouch(360f),
        ),
        target = V(0f, 0.7f, 0f), height = 0.8f, zoom = 3.1f, start = 0.3f, swing = 0.3f,
    )
}

/** Hands near the floor in a deep squat, then a pop up with the knees pulled to the chest, and straight back down. */
private val jackInTheBoxKneeTuck = run {
    fun squat() = upright(
        V(0f, 0.36f, -0.2f), lean = 55f, arms = { side, _ -> handsDown(side, 0.34f) },
        legs = { side, _ -> Leg(V(side * 0.17f, 0.08f, 0.05f), V(side * 0.3f, 0f, 1f), V(0f, -0.035f, 0.13f)) },
    )
    val launch = upright(
        V(0f, 0.9f, -0.05f), arms = EMPTY_UP,
        legs = { side, _ -> Leg(V(side * 0.12f, 0.22f, 0f), V(0f, 0.2f, 1f), V(0f, -0.1f, 0.04f)) },
    )
    val tuck = upright(
        V(0f, 1.15f, -0.05f), lean = 10f, arms = ON_THE_SHINS,
        legs = { side, _ -> Leg(V(side * 0.13f, 0.72f, 0.2f), V(0f, 1f, 0.4f), V(0f, -0.1f, 0.05f)) },
    )
    val reps = (0 until 3).flatMap { i ->
        val t = i * 0.33f
        listOf(t to squat(), t + 0.1f to squat(), t + 0.15f to launch, t + 0.2f to tuck, t + 0.26f to launch, t + 0.3f to squat())
    }
    jumping(setOf(Muscle.LEGS, Muscle.ABS), 6f, reps)
}

internal val x2BaseBackScenes = mapOf(
    "No Kip Pull-Up" to noKipPullUp,
    "Plyo Frog Squat" to plyoFrogSquat,
    "Wide Leg Close Grip Chin-Up" to wideLegCloseGripChinUp,
    "Chair Jump" to chairJump,
    "Chin Pull" to chinPull,
    "Plyo Lunge Press" to x2TotalBodyScenes.getValue("Switch Lunge Press"),
    "V Pull-Up" to vPullUp,
    "Surfer Spin" to surferSpin,
    "Kippy Cross Fugly Pull" to kippyCrossFuglyPull,
    "Jack-in-the-Box Knee Tuck" to jackInTheBoxKneeTuck,
)
