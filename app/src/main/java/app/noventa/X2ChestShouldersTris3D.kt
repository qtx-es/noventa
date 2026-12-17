package app.noventa

import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.sin

/*
 * X2 Chest + Shoulders + Tris in three dimensions. The figure looks towards +z; side +1 is its left.
 * The Push-Up Side Arm Balance is the one drawn for X2 Total Body.
 */

private val CST_BIG_COLOR = Color(0xFF2F6FD0)
private val CST_MED_COLOR = Color(0xFF3B4252)
private const val CST_BIG = 0.3f
private const val CST_MED = 0.115f

private val CST_HANG = hanging(Grip.DUMBBELL)
private val CST_RACK = arms(V(0.6f, -0.78f, 0.25f), V(-0.08f, 1f, 0.06f), V(1f, 0f, 0f), V(1f, 0f, 0f))
private val CST_OVERHEAD = arms(V(0.2f, 0.98f, 0.04f), V(-0.06f, 1f, 0.02f), V(1f, 0f, 0f), V(1f, 0f, 0f))

private fun Parts.cstBall(at: V, radius: Float, color: Color) = add(at, at, radius, radius, color)

// --- Chattarocker Push-Up ---

/** A push-up with the elbows tucked in, then the hips rocked up and back over the feet and forward again. */
private val chattarockerPushUp = run {
    fun planked(height: Float) = plank(height, apart = 0.22f)
    val top = planked(0.62f)
    val low = planked(0.25f)
    val rocked = Body(
        neck = V(0f, 0.55f, 0.15f), hip = V(0f, 0.78f, -0.3f), front = V(0f, -0.89f, -0.46f), head = V(0f, 0.48f, 0.33f),
        arms = { side, _ -> Arm(V(side * 0.22f, PALM, 0.47f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
        legs = { side, _ -> Leg(V(side * 0.09f, 0.13f, TOES), V(0f, 0.5f, 1f), V(0f, -0.09f, 0.03f)) },
    )
    val halfRock = Body(
        neck = V(0f, 0.6f, 0.2f), hip = V(0f, 0.7f, -0.3f), front = V(0f, -0.95f, -0.3f), head = V(0f, 0.55f, 0.38f),
        arms = rocked.arms, legs = rocked.legs,
    )
    keyed(
        setOf(Muscle.CHEST, Muscle.TRICEPS, Muscle.SHOULDERS), 8f,
        listOf(
            0f to top, 0.05f to top, 0.15f to low, 0.22f to low, 0.32f to top, 0.38f to top,
            0.46f to halfRock, 0.56f to rocked, 0.64f to rocked, 0.74f to halfRock, 0.84f to top, 0.92f to top,
        ),
        target = V(0f, 0.4f, -0.05f), height = 0.9f, zoom = 4.6f, start = 1.2f, swing = 0.7f,
    )
}

// --- Strip Press ---

/** One foot up on a box, the dumbbells hanging, then curled to the shoulders and pressed overhead. */
private val stripPress = run {
    fun on(arms: (Float, V) -> Arm) = upright(
        V(0f, 0.88f, -0.04f), arms = arms,
        legs = legs(foot(0.13f, 0.32f, 0.05f, BOX_TOP + 0.08f), foot(-0.13f, 0f, 0.05f)),
    )
    val down = on(CST_HANG)
    val rack = on(CST_RACK)
    val up = on(CST_OVERHEAD)
    keyed(
        setOf(Muscle.SHOULDERS, Muscle.TRICEPS), 7f,
        listOf(
            0f to down, 0.06f to down, 0.14f to rack, 0.24f to up, 0.3f to up, 0.38f to rack, 0.46f to up, 0.52f to up,
            0.6f to rack, 0.68f to up, 0.74f to up, 0.84f to rack, 0.92f to down,
        ),
        target = V(0f, 0.9f, 0.1f), height = 0.9f, zoom = 3.4f, start = 1.0f, swing = 0.7f,
    ) { _, _ -> add(V(0.13f, BOX_TOP / 2f, 0.32f), V(0.25f, BOX_TOP / 2f, 0.3f), 0f, 0f, SA_BOX_COLOR, SLAB) }
}

// --- Tricep Extension on Stability Ball ---

/** The upper back on a stability ball, the hips up: the dumbbells go from beside the head up to straight arms. */
private val tricepExtensionOnStabilityBall = run {
    val hipY = 0.58f
    fun bridge(open: Float): Body = Body(
        neck = V(0f, hipY + 0.08f, -0.5f), hip = V(0f, hipY, 0f), front = V(0f, 1f, 0f), head = V(0f, hipY + 0.02f, -0.72f),
        arms = { side, shoulder ->
            val hand = shoulder + mix(V(side * 0.02f, 0.31f, -0.31f), V(side * 0.02f, 0.62f, 0f), open)
            Arm(hand, V(0f, 1f, 0f), Grip.DUMBBELL, V(1f, 0f, 0f))
        },
        legs = { side, _ -> Leg(V(side * 0.22f, 0.08f, 0.42f), V(0f, 1f, 0.2f), V(0f, -0.035f, 0.13f)) },
    )
    val bent = bridge(0f)
    val straight = bridge(1f)
    keyed(
        setOf(Muscle.TRICEPS), 7f,
        listOf(0f to straight, 0.1f to bent, 0.25f to straight, 0.3f to straight, 0.4f to bent, 0.55f to straight, 0.6f to straight, 0.7f to bent, 0.85f to straight),
        target = V(0f, 0.5f, -0.1f), height = 0.5f, zoom = 3.9f, start = 1.0f, swing = 0.7f,
    ) { _, _ -> cstBall(V(0f, CST_BIG, -0.42f), CST_BIG, CST_BIG_COLOR) }
}

// --- 3-Ball Extravaganza ---

/** Push-ups with each hand on a medicine ball and both feet on a third one. */
private val threeBallExtravaganza = run {
    val lift = 2f * CST_MED
    fun planked(height: Float) = plank(
        height, apart = 0.2f, ankle = 0.13f + lift,
        arms = { side, _ -> Arm(V(side * 0.2f, PALM + lift, 0.47f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
        legs = { side, _ -> Leg(V(side * 0.08f, 0.13f + lift, TOES), V(0f, -0.9f, 0.4f), V(0f, -0.09f, 0.03f)) },
    )
    val top = planked(0.88f)
    val low = planked(0.5f)
    keyed(
        setOf(Muscle.CHEST, Muscle.TRICEPS, Muscle.SHOULDERS), 7f,
        listOf(0f to top, 0.05f to top, 0.17f to low, 0.24f to low, 0.36f to top, 0.45f to top, 0.57f to low, 0.64f to low, 0.76f to top, 0.9f to top),
        target = V(0f, 0.55f, -0.1f), height = 0.7f, zoom = 4.2f, start = 1.2f, swing = 0.7f,
    ) { _, _ ->
        listOf(-0.2f, 0.2f).forEach { cstBall(V(it, CST_MED, 0.47f), CST_MED, CST_MED_COLOR) }
        cstBall(V(0f, CST_MED, TOES - 0.02f), CST_MED, CST_MED_COLOR)
    }
}

// --- Callahan Press ---

/** Standing on one foot on top of a box, the other knee up in front, pressing two dumbbells overhead. */
private fun callahanPress(rightLeg: Boolean): Scene {
    val standing = BOX_TOP + 0.08f
    fun on(arms: (Float, V) -> Arm) = upright(
        V(0f, standing + 0.8f, 0f), arms = arms,
        legs = legs(foot(0.05f, 0f, 0.05f, standing), Leg(V(-0.1f, standing + 0.38f, 0.4f), V(0f, 1f, 0.3f), V(0f, -0.1f, 0.05f))),
    )
    val rack = on(CST_RACK).let { if (rightLeg) mirrored(it) else it }
    val up = on(CST_OVERHEAD).let { if (rightLeg) mirrored(it) else it }
    return keyed(
        setOf(Muscle.SHOULDERS, Muscle.TRICEPS, Muscle.LEGS), 6f,
        listOf(0f to rack, 0.08f to rack, 0.2f to up, 0.28f to up, 0.4f to rack, 0.48f to up, 0.56f to up, 0.68f to rack, 0.76f to up, 0.84f to up, 0.94f to rack),
        target = V(0f, 1.1f, 0f), height = 0.9f, zoom = 3.1f, start = 1.0f, swing = 0.7f,
    ) { _, _ -> add(V(0f, BOX_TOP / 2f, 0f), V(0.3f, BOX_TOP / 2f, 0.3f), 0f, 0f, SA_BOX_COLOR, SLAB) }
}

// --- On a stability ball, face down ---

/** The chest on a stability ball, the legs straight behind and the toes on the floor. */
private fun proneOnBall(arms: (Float, V) -> Arm) = Body(
    neck = V(0f, 0.58f, 0.3f), hip = V(0f, 0.62f, -0.2f), front = V(0f, -1f, 0f), head = V(0f, 0.6f, 0.5f),
    arms = arms,
    legs = { side, _ -> Leg(V(side * 0.1f, 0.1f, -0.88f), V(0f, -1f, 0f), V(0f, -0.09f, -0.03f)) },
)

/** A dumbbell kickback with one hand on the ball: the forearm hangs, then the arm stretches straight back. */
private val ironManKickback = run {
    fun kick(open: Float) = proneOnBall { side, shoulder ->
        if (side > 0f) {
            val hand = shoulder + mix(V(0.02f, -0.31f, -0.31f), V(0.02f, 0f, -0.62f), open)
            Arm(hand, V(0f, 1f, -1f), Grip.DUMBBELL, V(1f, 0f, 0f))
        } else {
            Arm(V(-0.2f, 0.5f, 0.38f), V(-1f, 0.2f, 0f), Grip.FLOOR, V(0f, 0f, 1f))
        }
    }
    val bent = kick(0f)
    val straight = kick(1f)
    val other = listOf(bent, straight).map(::mirrored)
    keyed(
        setOf(Muscle.TRICEPS), 9f,
        listOf(
            0f to bent, 0.06f to straight, 0.14f to bent, 0.2f to straight, 0.28f to bent, 0.34f to straight, 0.42f to bent,
            0.5f to other[0], 0.56f to other[1], 0.64f to other[0], 0.7f to other[1], 0.78f to other[0], 0.84f to other[1], 0.92f to other[0],
        ),
        target = V(0f, 0.4f, -0.1f), height = 0.6f, zoom = 3.6f, start = 1.5f, swing = 0.4f,
    ) { _, _ -> cstBall(V(0f, CST_BIG, 0.15f), CST_BIG, CST_BIG_COLOR) }
}

/** The arms go from reaching ahead, out wide to the sides, down by the ball and forward again. */
private val x2CircleFly = run {
    fun reach(dir: V) = proneOnBall { side, shoulder ->
        Arm(shoulder + V(dir.x * side, dir.y, dir.z), V(side, 0.1f, -0.2f), Grip.DUMBBELL, V(1f, 0f, 0f))
    }
    val r = 0.6f
    val path = buildList {
        for (i in 0..5) { val a = rad(i * 18f); add(V(r * sin(a) + 0.04f, 0f, r * cos(a))) }
        for (i in 1..5) { val a = rad(i * 18f); add(V(r * cos(a), -0.8f * r * sin(a), 0.04f)) }
        for (i in 1..5) { val a = rad(i * 18f); add(V(0.04f, -0.8f * r * cos(a), r * sin(a))) }
    }
    val laps = 2
    val keys = (0 until laps).flatMap { lap ->
        path.mapIndexed { i, dir -> (lap * path.size + i).toFloat() / (laps * path.size) to reach(dir) }
    }
    keyed(
        setOf(Muscle.SHOULDERS, Muscle.BACK), 9f, keys,
        target = V(0f, 0.4f, 0f), height = 0.6f, zoom = 3.3f, start = 1.2f, swing = 0.8f,
    ) { _, _ -> cstBall(V(0f, CST_BIG, 0.15f), CST_BIG, CST_BIG_COLOR) }
}

// --- 3-Ball Dip ---

/** Hands on two medicine balls behind the hips, the heels on a third ball ahead: the elbows bend back and straighten. */
private val threeBallDip = run {
    val lift = 2f * CST_MED
    fun dip(hipY: Float) = upright(
        V(0f, hipY, -0.2f), lean = -11f,
        arms = { side, _ -> Arm(V(side * 0.22f, lift + PALM, -0.3f), V(0f, 0.2f, -1f), Grip.FLOOR, V(side * 0.1f, 0f, 1f)) },
        legs = { side, _ -> Leg(V(side * 0.1f, lift + 0.06f, 0.55f), V(0f, 1f, 0.3f), V(0f, -0.05f, 0.1f)) },
    )
    val top = dip(0.42f)
    val low = dip(0.22f)
    keyed(
        setOf(Muscle.TRICEPS, Muscle.CHEST), 6f,
        listOf(0f to top, 0.05f to top, 0.17f to low, 0.24f to low, 0.36f to top, 0.45f to top, 0.57f to low, 0.64f to low, 0.76f to top, 0.9f to top),
        target = V(0f, 0.5f, 0.1f), height = 0.7f, zoom = 3.8f, start = 1.2f, swing = 0.7f,
    ) { _, _ ->
        listOf(-0.22f, 0.22f).forEach { cstBall(V(it, CST_MED, -0.3f), CST_MED, CST_MED_COLOR) }
        cstBall(V(0f, CST_MED, 0.55f), CST_MED, CST_MED_COLOR)
    }
}

internal val x2ChestShouldersTrisScenes = mapOf(
    "Chattarocker Push-Up" to chattarockerPushUp,
    "Strip Press 1" to stripPress,
    "Strip Press 2" to stripPress,
    "Strip Press 3" to stripPress,
    "Tricep Extension on Stability Ball" to tricepExtensionOnStabilityBall,
    "3-Ball Extravaganza" to threeBallExtravaganza,
    "Callahan Press, Left Leg" to callahanPress(false),
    "Callahan Press, Right Leg" to callahanPress(true),
    "Iron Man Kickback" to ironManKickback,
    "X2 Circle Fly" to x2CircleFly,
    "3-Ball Dip" to threeBallDip,
)
