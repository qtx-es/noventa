package app.noventa

/* P90X3 Agility X in three dimensions: footwork and jumps, the figure looking towards +z. */

/** A jump from a squat with the arms thrown up, landing back in the squat and holding it. */
private val explodeAndHold = run {
    val low = x3Squat(1f, X3_BACK)
    val air = x3Tuck(1.2f, X3_OVERHEAD, 0.1f)
    x3Stand(X3_PLYO, 4f, listOf(0f to low, 0.1f to low, 0.28f to air, 0.42f to low, 0.8f to low), start = 0.7f)
}

/** Lunges to three points of a Y: straight ahead and to either diagonal, each stepped back from. */
private val yLunges = run {
    fun diag(side: Float, depth: Float): Body = upright(
        V(side * 0.1f * depth, mix(0.86f, 0.5f, depth), 0f), lean = 12f * depth, arms = X3_FORWARD,
        legs = { s, _ ->
            if (s == side) foot(s * 0.3f * depth + s * 0.1f, 0.38f * depth + 0.02f, 0.9f)
            else x3Rear(s * 0.12f, -0.12f * depth, 0.04f)
        },
    )
    val stand = x3Lunge(1f, 0f, X3_FORWARD, 0.05f)
    val keys = listOf(
        0f to stand, 0.1f to x3Lunge(1f, 1f, X3_FORWARD), 0.22f to stand, 0.32f to diag(1f, 1f), 0.44f to stand,
        0.54f to x3Lunge(-1f, 1f, X3_FORWARD), 0.66f to stand, 0.76f to diag(-1f, 1f), 0.9f to stand,
    )
    x3Stand(X3_LEGS, 7f, keys, start = 0.9f)
}

/** A jump squat from a split stance, the legs changing nothing: the same foot is ahead each time. */
private val joelJumpSquats = run {
    fun air() = upright(V(0f, 1.0f, 0f), arms = X3_OVERHEAD, legs = { side, _ -> x3Dangle(side * 0.1f, 0.35f, if (side > 0) 0.3f else -0.3f) })
    val keys = listOf(0f to x3Lunge(1f, 1f, X3_BACK), 0.12f to x3Lunge(1f, 1f, X3_BACK), 0.3f to air(), 0.46f to x3Lunge(1f, 1f, X3_BACK), 0.6f to x3Lunge(1f, 1f, X3_BACK))
    x3Stand(X3_PLYO, 4f, x3BothSides(keys), start = 0.9f, swing = 0.8f)
}

/** Skating from foot to foot: on one leg, the other crossed behind to tap its toe, the body leaning forward. */
private val toeTapSkater = run {
    fun on(side: Float, x: Float, lean: Float): Body = upright(
        V(x, 0.78f, 0.02f), lean = lean, arms = each(arms(V(0.3f, -0.6f, 0.7f), V(0.2f, -0.7f, 0.65f), grip = Grip.FIST), arms(V(0.3f, -0.4f, -0.8f), V(0.1f, -0.9f, -0.4f), grip = Grip.FIST)).let { if (side > 0) it else each(arms(V(0.3f, -0.4f, -0.8f), V(0.1f, -0.9f, -0.4f), grip = Grip.FIST), arms(V(0.3f, -0.6f, 0.7f), V(0.2f, -0.7f, 0.65f), grip = Grip.FIST)) },
        legs = { s, _ -> if (s == side) foot(x, 0f, 0.05f) else tiptoe(x - side * 0.35f, -0.35f, 0.04f, 0.1f).let { Leg(it.ankle, V(0f, -0.2f, 1f), it.toe) } },
    )
    val left = on(1f, 0.3f, 25f)
    val right = on(-1f, -0.3f, 25f)
    x3Stand(X3_LEGS, 3f, evenly(left, left, right, right), start = 0.5f)
}

/** Shuffling sideways, low and quick, between two lines. */
private val nearAndFarrs = run {
    x3Stand(X3_PLYO, 3f, evenly(x3Ready(0.3f), x3Ready(0.3f, 0.6f), x3Ready(-0.3f), x3Ready(-0.3f, 0.6f)), start = 0.4f)
}

/** Round and round a point on the toes: a quarter turn at a time, in a crouch. */
private val ringAroundThePosey = run {
    fun turned(degrees: Float, depth: Float = 0.5f): Body {
        return upright(
            V(0f, mix(0.89f, 0.45f, depth), -0.3f * depth), lean = 40f * depth, twist = degrees, arms = X3_FORWARD,
            legs = { side, _ -> tiptoe(side * 0.22f, 0f, 0.04f, 0.25f) },
        )
    }
    x3Stand(X3_PLYO, 4f, evenly(turned(0f), turned(45f), turned(0f), turned(-45f)), start = 0.5f)
}

/** In the air, the legs swung through a scissor: one forward and one back, then the other way. */
private val scissorKickJumps = run {
    fun air(a: Float) = upright(
        V(0f, 1.1f, 0f), arms = X3_FISTS,
        legs = { side, _ -> x3Dangle(side * 0.1f, 0.5f, a * side * 0.35f, V(0f, 0.6f, 1f)) },
    )
    val land = x3Squat(0.4f)
    x3Stand(X3_PLYO, 3f, listOf(0f to land, 0.15f to air(1f), 0.3f to land, 0.5f to land, 0.65f to air(-1f), 0.8f to land), start = 0.8f)
}

/** Running flat out on the spot: the knees driving up, the arms pumping, eight times. */
private val sprints = run {
    x3Stand(X3_PLYO, 1.2f, evenly(x3Stride(true, 0.02f), x3Stride(false, 0.02f)), start = 0.8f)
}

/** A jump from a lunge out to the diagonal: a V on the floor. */
private val plyoVLunge = run {
    fun air() = upright(V(0f, 1.05f, 0f), arms = X3_FISTS, legs = { side, _ -> x3Dangle(side * 0.12f, 0.4f, if (side > 0) 0.25f else -0.25f) })
    val keys = listOf(0f to x3Lunge(1f, 1f), 0.12f to x3Lunge(1f, 1f), 0.26f to air(), 0.4f to x3Lunge(-1f, 1f), 0.52f to x3Lunge(-1f, 1f), 0.66f to air(), 0.8f to x3Lunge(1f, 1f))
    x3Stand(X3_PLYO, 3.5f, keys, start = 0.8f)
}

/** Sideways with the knees driven high at each step. */
private val highStepShuffle = run {
    fun step(x: Float, left: Boolean) = upright(
        V(x, 0.92f, 0f), arms = X3_FISTS,
        legs = { side, _ -> if ((side > 0) == left) Leg(V(x + side * 0.1f, 0.55f, 0.1f), V(0f, 0.5f, 1f), V(0f, -0.11f, 0.07f)) else foot(x + side * 0.1f, 0f, 0.1f) },
    )
    x3Stand(X3_PLYO, 2.5f, evenly(step(-0.25f, true), step(0f, false), step(0.25f, true), step(0f, false)), start = 0.5f)
}

/** A push-up, then the feet jump up to the hands and the body jumps tall. */
private val gumpJumpPushUps = run {
    val top = plank(0.62f)
    val low = plank(0.24f)
    val crouch = upright(
        V(0f, 0.5f, -0.28f), lean = 70f,
        arms = { side, _ -> Arm(V(side * 0.22f, PALM, 0.34f), V(side, 0.2f, -0.3f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
        legs = { side, _ -> tiptoe(side * 0.12f, -0.1f, 0.06f) },
    )
    val jump = upright(V(0f, 1.15f, 0f), arms = X3_OVERHEAD, legs = { side, _ -> x3Dangle(side * 0.1f, 0.3f, 0f) })
    keyed(
        X3_PUSH + Muscle.LEGS, 7f, listOf(0f to top, 0.1f to low, 0.2f to top, 0.32f to crouch, 0.42f to jump, 0.52f to crouch, 0.66f to top, 0.8f to top),
        target = V(0f, 0.6f, -0.1f), height = 1f, zoom = 3.9f, start = 1.2f,
    )
}

/** Quick small steps, a foot at a time, tapping a line on the floor. */
private val tapThatLine = run {
    fun tap(left: Boolean) = upright(
        V(0f, 0.8f, -0.05f), lean = 15f, arms = X3_FORWARD,
        legs = { side, _ -> if ((side > 0) == left) tiptoe(side * 0.1f, 0.3f, 0.08f, 0.05f) else foot(side * 0.1f, -0.05f, 0.05f) },
    )
    x3Stand(X3_PLYO, 1.2f, evenly(tap(true), tap(false)), start = 0.8f)
}

/** Jump, a knee to the chest in the air, and jump again. */
private val jumpKneeJump = run {
    val land = x3Squat(0.5f, X3_BACK)
    x3Stand(X3_PLYO, 3.5f, listOf(0f to land, 0.1f to land, 0.24f to x3Tuck(1.25f, X3_OVERHEAD, 0f), 0.36f to land, 0.46f to x3Tuck(1.25f, X3_FISTS, 1f), 0.58f to land, 0.7f to x3Tuck(1.25f, X3_OVERHEAD, 0f), 0.82f to land), start = 0.8f)
}

/** Lunges to the corners of a triangle. */
private val triangleLunges = run {
    fun lungeTo(side: Float, forward: Float, across: Float): Body = upright(
        V(across * 0.35f, 0.5f, forward * 0.1f), lean = 8f, arms = X3_FORWARD,
        legs = { s, _ -> if (s == side) foot(s * 0.1f + across * 0.55f, 0.35f * forward + 0.02f, 0.4f) else x3Rear(s * 0.1f - across * 0.1f, -0.3f * forward - 0.1f, 0.1f) },
    )
    val stand = x3Lunge(1f, 0f, X3_FORWARD, 0.05f)
    x3Stand(X3_LEGS, 7f, listOf(0f to stand, 0.12f to lungeTo(1f, 1f, 0f), 0.26f to stand, 0.38f to lungeTo(1f, 1f, 1f), 0.5f to stand, 0.62f to lungeTo(-1f, 1f, -1f), 0.76f to stand, 0.88f to lungeTo(-1f, 1f, 0f)), start = 0.9f)
}

/** A squat jump, landing in a lunge, and up again. */
private val squatJumpLunge = run {
    val air = x3Tuck(1.2f, X3_OVERHEAD, 0.1f)
    x3Stand(X3_PLYO, 4f, listOf(0f to x3Squat(1f, X3_BACK), 0.12f to x3Squat(1f, X3_BACK), 0.26f to air, 0.38f to x3Squat(1f, X3_BACK), 0.52f to x3Lunge(1f, 1f), 0.66f to x3Lunge(1f, 0.2f), 0.8f to x3Squat(0.3f)), start = 0.8f)
}

/** The same sprint on the spot, a stride per beat. */
private val threeFourRun = run {
    x3Stand(X3_PLYO, 1.4f, evenly(x3Stride(true, 0.03f, 0.55f, 15f), x3Stride(false, 0.03f, 0.55f, 15f)), start = 0.8f)
}

/** A big jump forward from a squat, then into a sprint. */
private val longJumpSprint = run {
    fun air(z: Float) = upright(V(0f, 1.0f, z), lean = 20f, arms = X3_OVERHEAD, legs = { side, _ -> x3Dangle(side * 0.12f, 0.45f, z + 0.35f, V(0f, 0.6f, 1f)) })
    val keys = listOf(0f to x3Squat(1f, X3_BACK), 0.15f to x3Squat(1f, X3_BACK), 0.3f to air(0.2f), 0.42f to air(0.5f), 0.55f to x3Squat(0.7f, X3_FISTS), 0.7f to x3Stride(true, 0.02f), 0.85f to x3Stride(false, 0.02f))
    x3Stand(X3_PLYO, 4.5f, keys, start = 0.9f, swing = 0.9f)
}

/** A push-up with the hands jumping across a line to the other side. */
private val plyoLinePushUps = run {
    fun at(height: Float, over: Float, lift: Float = 0f) = plank(
        height, shift = over * 0.15f,
        arms = { side, _ -> Arm(V(over * 0.15f + side * 0.2f, PALM + lift, 0.47f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
    )
    val keys = listOf(0f to at(0.62f, 1f), 0.1f to at(0.24f, 1f), 0.24f to at(0.8f, 0f, 0.15f), 0.34f to at(0.62f, -1f), 0.44f to at(0.24f, -1f), 0.58f to at(0.8f, 0f, 0.15f), 0.68f to at(0.62f, 1f))
    x3Floor(X3_PUSH + X3_CORE, 5f, keys, start = 1.1f)
}

internal val x3AgilityScenes: Map<String, Scene> = mapOf(
    "Explode and Hold" to explodeAndHold,
    "Y Lunges" to yLunges,
    "Joel Jump Squats" to joelJumpSquats,
    "Toe Tap Skater" to toeTapSkater,
    "Near and Farrs" to nearAndFarrs,
    "Ring Around the Posey" to ringAroundThePosey,
    "Scissor Kick Jumps" to scissorKickJumps,
    "8 Sprint 3" to sprints,
    "Plyo V Lunge" to plyoVLunge,
    "High Step Shuffle" to highStepShuffle,
    "Gump Jump Push-Ups" to gumpJumpPushUps,
    "Tap That Line" to tapThatLine,
    "Jump Knee Jump" to jumpKneeJump,
    "Triangle Lunges" to triangleLunges,
    "Squat Jump Lunge" to squatJumpLunge,
    "3.4 Run" to threeFourRun,
    "Long Jump Sprint" to longJumpSprint,
    "Plyo Line Push-Ups" to plyoLinePushUps,
)
