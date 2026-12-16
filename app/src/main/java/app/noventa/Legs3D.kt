package app.noventa


/*
 * Legs & Back in three dimensions, as done in the videos. The figure looks
 * towards +z; side +1 is its left.
 */

private val LEG = setOf(Muscle.LEGS)
private val CALF = setOf(Muscle.CALVES)

private val WEIGHTS = hanging()
private val EMPTY = hanging(Grip.FIST)

/** Fists up by the chin, as a boxer holds them. */
private val GUARD = arms(V(0.12f, -0.9f, 0.4f), V(-0.3f, 0.75f, 0.55f), behind = V(1f, 0f, -0.3f), grip = Grip.FIST)

private fun stand(arms: (Float, V) -> Arm = WEIGHTS, apart: Float = 0.13f) =
    upright(V(0f, 0.89f, 0f), arms = arms, legs = feet(apart))

// --- Squats ---

private val calfRaiseSquats = run {
    val top = stand(apart = 0.17f)
    val squat = upright(V(0f, 0.52f, -0.2f), lean = 34f, arms = WEIGHTS, legs = feet(0.18f, out = 0.25f))
    val toes = upright(V(0f, 0.97f, 0.03f), arms = WEIGHTS, legs = { side, _ -> tiptoe(side * 0.17f, 0f, 0.09f, 0.15f) })
    keyed(LEG + CALF, 4f, listOf(0f to top, 0.08f to top, 0.36f to squat, 0.42f to squat, 0.64f to top, 0.76f to toes, 0.86f to toes, 0.96f to top))
}

/** Sat against a wall, as on a chair that is not there; [raised] holds one leg out. */
private fun wallSit(hip: Float, legs: (Float, V) -> Leg) = upright(V(0f, hip, 0f), arms = EMPTY, legs = legs)

// Swung from one side to the other, never behind the wall.
private fun againstWall(period: Float, keys: List<Pair<Float, Body>>) =
    keyed(LEG, period, keys, target = V(0f, 0.75f, 0.1f), zoom = 4f, start = 0f, swing = 1.45f) { _, _ -> wall(-0.135f) }

private val wallSquats = run {
    val planted: (Float, V) -> Leg = { side, _ -> foot(side * 0.15f, 0.42f) }
    val high = wallSit(0.78f, planted)
    val low = wallSit(0.5f, planted)
    againstWall(6f, listOf(0f to high, 0.08f to high, 0.28f to low, 0.8f to low, 0.98f to high))
}

private val singleLegWallSquat = run {
    val planted: (Float, V) -> Leg = { side, _ -> foot(side * 0.12f, 0.42f) }
    val both = wallSit(0.5f, planted)
    val one = wallSit(0.5f) { side, _ ->
        if (side > 0) foot(0.12f, 0.42f) else Leg(V(-0.12f, 0.52f, 0.8f), V(0f, 1f, 0.2f), V(0f, 0.11f, 0.06f))
    }
    againstWall(9f, listOf(0f to both, 0.1f to one, 0.4f to one, 0.5f to both, 0.6f to mirrored(one), 0.9f to mirrored(one)))
}

private val deadliftSquats = run {
    val down = arms(V(0.12f, -1f, 0.12f), V(0.02f, -1f, 0.18f), behind = V(0f, 0f, -1f), grip = Grip.DUMBBELL)
    fun on(hip: V, lean: Float, up: V, arms: (Float, V) -> Arm) =
        upright(hip, lean = lean, arms = arms, legs = legs(foot(0.08f, 0.02f, 0f), Leg(up, V(0f, -0.3f, 1f), V(0f, -0.08f, -0.09f))))
    val tall = on(V(0.04f, 0.87f, 0f), 8f, V(-0.12f, 0.4f, -0.3f), WEIGHTS)
    val low = on(V(0.04f, 0.58f, -0.2f), 50f, V(-0.13f, 0.34f, -0.55f), down)
    keyed(
        LEG, 7f,
        listOf(0f to tall, 0.22f to low, 0.28f to low, 0.44f to tall, 0.5f to mirrored(tall), 0.72f to mirrored(low), 0.78f to mirrored(low), 0.94f to mirrored(tall)),
    )
}

private val groucho = run {
    fun low(hip: Float, left: Float, right: Float, liftLeft: Float = 0f, liftRight: Float = 0f) = upright(
        V(hip, 0.56f, -0.08f), lean = 24f, arms = GUARD,
        legs = legs(foot(left, 0f, 0.55f, 0.08f + liftLeft), foot(right, 0f, 0.55f, 0.08f + liftRight)),
    )
    keyed(
        LEG, 4.8f,
        listOf(
            0f to low(-0.12f, 0.24f, -0.46f), 0.12f to low(-0.08f, 0.38f, -0.46f, liftLeft = 0.1f), 0.24f to low(0.05f, 0.48f, -0.46f),
            0.36f to low(0.13f, 0.48f, -0.32f, liftRight = 0.1f), 0.48f to low(0.12f, 0.46f, -0.24f),
            0.62f to low(0.08f, 0.46f, -0.38f, liftRight = 0.1f), 0.74f to low(-0.05f, 0.46f, -0.48f),
            0.86f to low(-0.13f, 0.32f, -0.48f, liftLeft = 0.1f),
        ),
        target = V(0f, 0.75f, 0f), start = 0.25f,
    )
}

/** Feet one ahead of the other, low, hopping from one side to the other. */
private val speedSquats = run {
    fun low(x: Float) = upright(
        V(x, 0.62f, -0.12f), lean = 28f, arms = clasped,
        legs = legs(foot(x + 0.22f, 0.1f, 0.2f), foot(x - 0.22f, -0.14f, 0.25f)),
    )
    fun air(front: Float) = upright(
        V(0f, 0.8f, -0.06f), lean = 16f, arms = clasped,
        legs = legs(foot(0.2f, front, 0.2f, 0.17f), foot(-0.2f, -front, 0.2f, 0.17f)),
    )
    keyed(
        LEG, 2f,
        listOf(0f to low(0.14f), 0.14f to low(0.14f), 0.27f to air(0.03f), 0.42f to low(-0.14f), 0.64f to low(-0.14f), 0.77f to air(-0.03f), 0.92f to low(0.14f)),
        target = V(0f, 0.75f, 0f),
    )
}

// --- Lunges ---

/** The back foot rests on the seat of a chair behind. */
private val balancedLunges = run {
    fun at(hip: V, lean: Float) = upright(
        hip, lean = lean, arms = WEIGHTS,
        legs = legs(foot(0.12f, 0.24f), Leg(V(-0.1f, 0.58f, -0.56f), V(0f, -1f, 0.35f), V(0f, -0.04f, -0.12f))),
    )
    val tall = at(V(0f, 0.86f, -0.02f), 6f)
    val low = at(V(0f, 0.55f, -0.14f), 14f)
    keyed(LEG, 3.4f, listOf(0f to tall, 0.08f to tall, 0.46f to low, 0.56f to low, 0.94f to tall), target = V(0f, 0.8f, -0.15f), start = 1.2f) { _, _ ->
        chair(-0.06f, -0.6f)
    }
}

/** A foot forward or back far enough for both knees to make right angles. */
private fun lunge(hip: V, lean: Float, front: Float, back: Float, arms: (Float, V) -> Arm, lift: Float = 0.1f) = upright(
    hip, lean = lean, arms = arms,
    legs = legs(foot(0.13f, front, 0.05f), tiptoe(-0.13f, back, lift, 0.05f).let { Leg(it.ankle, V(0f, -0.6f, 1f), it.toe) }),
)

private val stepBackLunges = run {
    val tall = stand()
    // The right foot goes back; the left stays where it was.
    val back = lunge(V(0f, 0.54f, -0.36f), 10f, 0f, -0.82f, WEIGHTS)
    val halfway = upright(V(0f, 0.8f, -0.16f), lean = 8f, arms = WEIGHTS, legs = legs(foot(0.13f, 0f), foot(-0.13f, -0.4f, y = 0.2f)))
    keyed(
        LEG, 5f,
        listOf(
            0f to tall, 0.07f to halfway, 0.19f to back, 0.27f to back, 0.38f to halfway, 0.48f to tall,
            0.57f to mirrored(halfway), 0.69f to mirrored(back), 0.77f to mirrored(back), 0.88f to mirrored(halfway),
        ),
        target = V(0f, 0.75f, -0.2f), start = 1.2f,
    )
}

private fun sideLunge(hip: V, arms: (Float, V) -> Arm) =
    upright(hip, lean = 30f, arms = arms, legs = legs(foot(0.72f, 0.02f, 0.3f), foot(-0.16f, 0f, 0f)))

private val alternatingSideLunges = run {
    val down = arms(V(-0.03f, -1f, 0.6f), V(-0.1f, -1f, 0.62f))
    val tall = stand()
    val left = sideLunge(V(0.44f, 0.58f, -0.12f), down)
    val step = upright(V(0.14f, 0.86f, -0.03f), lean = 10f, arms = down, legs = legs(foot(0.45f, 0f, 0.2f, 0.18f), foot(-0.14f, 0f)))
    keyed(
        LEG, 5f,
        listOf(
            0f to tall, 0.07f to step, 0.19f to left, 0.27f to left, 0.39f to step, 0.48f to tall,
            0.57f to mirrored(step), 0.69f to mirrored(left), 0.77f to mirrored(left), 0.89f to mirrored(step),
        ),
        target = V(0f, 0.75f, 0f), start = 0.2f,
    )
}

/** Moves one after another: through all the places of each without stopping, which one place alone holds. */
private class Move(val seconds: Float, vararg val through: Body)

private fun flowing(muscles: Set<Muscle>, moves: List<Move>, target: V, zoom: Float, start: Float): Scene {
    val period = moves.sumOf { it.seconds.toDouble() }.toFloat()
    return Scene(muscles, period, target, 0.6f, zoom, start) { x, parts ->
        var left = x * period
        var i = 0
        while (i < moves.lastIndex && left >= moves[i].seconds) left -= moves[i++].seconds
        val through = moves[i].through
        if (through.size == 1) {
            parts(through[0])
        } else {
            val along = ease(left / moves[i].seconds) * (through.size - 1)
            val at = along.toInt().coerceAtMost(through.size - 2)
            parts(between(through[at], through[at + 1], along - at))
        }
    }
}

/**
 * With the same leg, a lunge to its side and a kick to that side; a lunge ahead
 * and a kick ahead; a lunge behind and a kick ahead. Then with the other.
 */
private val threeWayLunges = run {
    fun at(hip: V, left: Leg, right: Leg, lean: Float = 0f, tilt: Float = 0f) =
        upright(hip, lean = lean, tilt = tilt, arms = GUARD, legs = legs(left, right))
    val tall = stand(GUARD)
    val planted = foot(-0.12f, 0f, 0.1f)

    val outStep = at(V(0.2f, 0.84f, -0.04f), foot(0.45f, 0f, 0.2f, 0.18f), foot(-0.15f, 0f, 0f), lean = 12f)
    val aside = sideLunge(V(0.44f, 0.58f, -0.12f), GUARD)
    val cocked = at(V(-0.05f, 0.89f, 0f), Leg(V(0.36f, 0.6f, 0.02f), V(0.5f, 0.6f, 0.6f), V(0.03f, -0.07f, 0.11f)), planted, tilt = -12f)
    val sideKick = at(V(-0.08f, 0.89f, 0f), Leg(V(0.86f, 0.9f, 0f), V(0f, 0.3f, 1f), V(0.02f, 0.02f, 0.13f)), foot(-0.12f, 0f, 0.35f), tilt = -28f)

    val onward = at(V(0f, 0.84f, 0.2f), foot(0.13f, 0.45f, 0.05f, 0.2f), planted, lean = 6f)
    val ahead = lunge(V(0f, 0.54f, 0.45f), 10f, 0.82f, 0f, GUARD)
    val knee = at(V(-0.04f, 0.89f, 0f), Leg(V(0.1f, 0.52f, 0.18f), V(0f, 0.8f, 1f), V(0f, -0.08f, 0.1f)), planted)
    val frontKick = at(V(-0.05f, 0.88f, -0.02f), Leg(V(0.1f, 0.86f, 0.77f), V(0f, 1f, 0.2f), V(0f, 0.12f, 0.06f)), planted, lean = -12f)

    val backStep = at(V(0f, 0.82f, -0.18f), foot(0.13f, -0.42f, 0.1f, 0.2f), planted, lean = 8f)
    val behind = mirrored(lunge(V(0f, 0.54f, -0.36f), 10f, 0f, -0.82f, GUARD))

    val one = listOf(
        Move(0.25f, tall), Move(0.85f, tall, outStep, aside), Move(0.35f, aside),
        Move(0.75f, aside, cocked, sideKick), Move(0.2f, sideKick), Move(0.75f, sideKick, cocked, tall),
        Move(0.15f, tall), Move(0.85f, tall, onward, ahead), Move(0.35f, ahead),
        Move(0.85f, ahead, knee, frontKick), Move(0.2f, frontKick), Move(0.7f, frontKick, knee, tall),
        Move(0.15f, tall), Move(0.85f, tall, backStep, behind), Move(0.35f, behind),
        Move(0.85f, behind, knee, frontKick), Move(0.2f, frontKick), Move(0.7f, frontKick, knee, tall),
    )
    val other = one.map { move -> Move(move.seconds, *move.through.map(::mirrored).toTypedArray()) }
    flowing(LEG, one + other, target = V(0f, 0.75f, 0f), zoom = 3.6f, start = 0.5f)
}

/**
 * A long step ahead, the hands by the front knee; both arms reach ahead and up,
 * come back, and the foot with them. Then the other leg.
 */
private val sneakyLunges = run {
    val start = -0.35f
    fun arms(upper: V, fore: V) = arms(upper, fore, behind = V(1f, 0f, -0.3f), grip = Grip.FIST)
    val byKnee = arms(V(0.08f, -0.95f, 0.22f), V(-0.04f, -0.83f, 0.55f))
    val reaching = arms(V(0.12f, 0.5f, 0.86f), V(0.02f, 0.6f, 0.8f))
    val still = foot(-0.13f, start, 0.05f)
    val tall = upright(V(0f, 0.89f, start), arms = EMPTY, legs = legs(foot(0.13f, start, 0.05f), still))
    val stepping = upright(V(0f, 0.82f, start + 0.28f), lean = 20f, arms = byKnee, legs = legs(foot(0.14f, start + 0.55f, 0.05f, 0.2f), still))
    val back = tiptoe(-0.13f, start - 0.02f, 0.1f, 0.05f).let { Leg(it.ankle, V(0f, -0.6f, 1f), it.toe) }
    fun long(lean: Float, arms: (Float, V) -> Arm) =
        upright(V(0f, 0.54f, start + 0.63f), lean = lean, arms = arms, legs = legs(foot(0.14f, start + 1.08f, 0.05f), back))
    val low = long(40f, byKnee)
    val far = long(48f, reaching)
    val one = listOf(
        Move(0.3f, tall), Move(1.2f, tall, stepping, low), Move(0.2f, low),
        Move(0.8f, low, far), Move(0.6f, far), Move(0.7f, far, low),
        Move(1.1f, low, stepping, tall),
    )
    val other = one.map { move -> Move(move.seconds, *move.through.map(::mirrored).toTypedArray()) }
    flowing(LEG, one + other, target = V(0f, 0.7f, 0.05f), zoom = 3.7f, start = 1.25f)
}

private val toeRollLunges = run {
    val hips = onHips(V(0f, 0.59f, -0.12f))
    val higher = onHips(V(0f, 0.64f, -0.08f))
    val flat = upright(V(0f, 0.57f, -0.12f), lean = 6f, arms = hips, legs = legs(foot(0.13f, 0.3f, 0.05f), tiptoe(-0.13f, -0.76f, 0.1f, 0.05f).let { Leg(it.ankle, V(0f, -0.6f, 1f), it.toe) }))
    // Rolled up on to the ball of the front foot.
    val rolled = upright(V(0f, 0.63f, -0.07f), lean = 6f, arms = higher, legs = legs(tiptoe(0.13f, 0.3f, 0.09f, 0.05f), tiptoe(-0.13f, -0.76f, 0.11f, 0.05f).let { Leg(it.ankle, V(0f, -0.6f, 1f), it.toe) }))
    keyed(
        LEG + CALF, 5f,
        listOf(0f to flat, 0.14f to rolled, 0.22f to rolled, 0.36f to flat, 0.5f to mirrored(flat), 0.64f to mirrored(rolled), 0.72f to mirrored(rolled), 0.86f to mirrored(flat)),
        target = V(0f, 0.7f, -0.1f), start = 1.1f,
    )
}

/**
 * Low on one leg with the other swept behind, then up, both feet down, and across
 * to the other: a step, never a jump. The arms swing as a skater's, the one across
 * from the standing leg coming up by the face.
 */
private val superSkaters = Scene(LEG, 3.8f, V(0f, 0.75f, -0.1f), 0.6f, 3.8f, 0.25f) { x, parts ->
    // On the left leg in the first half, on the right in the second.
    val on = if (x < 0.5f) 1f else -1f
    val u = (x * 2f).mod(1f)
    // 0 standing on both feet, 1 right down on one.
    val down = if (u < 0.6f) ease(u / 0.42f) else 1f - ease((u - 0.6f) / 0.38f)

    fun planted(side: Float) = V(side * 0.2f, 0.08f, 0.02f)
    fun leg(side: Float): Leg {
        val flat = V(0f, -0.035f, 0.13f)
        if (side == on) return Leg(planted(side), V(0f, 0.15f, 1f), flat)
        return Leg(
            mix(planted(side), V(-on * 0.02f, 0.3f, -0.52f), down),
            mix(V(0f, 0.15f, 1f), V(0f, -0.6f, 1f), down),
            mix(flat, V(0f, -0.11f, -0.05f), down),
        )
    }
    val arm: (Float, V) -> Arm = { side, shoulder ->
        // 1 up in front, 0 hanging, -1 out behind.
        val w = (if (side == on) -1f else 1f) * down
        fun own(v: V) = V(v.x * side, v.y, v.z)
        fun swing(behind: V, hanging: V, front: V) = own(if (w < 0f) mix(hanging, behind, -w) else mix(hanging, front, w))
        val upper = swing(V(0.28f, -0.1f, -0.95f), V(0.3f, -1f, 0f), V(0.12f, -0.75f, 0.65f))
        val fore = swing(V(0.2f, 0.25f, -0.95f), V(0.15f, -0.85f, 0.5f), V(-0.55f, 0.75f, 0.35f))
        val posed = posed(shoulder, upper, fore, fore, own(swing(V(0f, 0.3f, -1f), V(0.3f, 0f, -1f), V(1f, 0f, -0.3f))))
        Arm(posed.hand, posed.pole, Grip.FIST, posed.line)
    }
    val hip = V(on * 0.18f * down, 0.86f - 0.3f * down, -0.1f * down)
    parts(upright(hip, lean = 12f + 32f * down, twist = on * 12f * down, arms = arm, legs = { side, _ -> leg(side) }))
}

private val chairSalutations = run {
    val tall = upright(V(0f, 0.89f, 0f), arms = arms(V(0.1f, 1f, 0.06f), V(0.02f, 1f, 0.04f), behind = V(1f, 0f, 0f), grip = Grip.FIST), legs = feet(0.09f, out = 0f))
    val sat = upright(V(0f, 0.55f, -0.24f), lean = 32f, arms = arms(V(0.1f, 0.83f, 0.56f), V(0.02f, 0.85f, 0.52f), behind = V(1f, 0f, 0f), grip = Grip.FIST), legs = feet(0.09f, out = 0f))
    keyed(LEG + Muscle.SHOULDERS, 6f, listOf(0f to tall, 0.1f to tall, 0.3f to sat, 0.75f to sat, 0.95f to tall), start = 1f)
}

/** Up on to the toes and down, the feet turned [out] or in. */
private fun calfRaise(out: Float) = run {
    val apart = if (out > 0f) 0.11f else 0.15f
    val flat = upright(V(0f, 0.89f, 0f), arms = WEIGHTS, legs = { side, _ -> foot(side * apart, 0f, out) })
    val high = upright(V(0f, 0.975f, 0.06f), arms = WEIGHTS, legs = { side, _ -> tiptoe(side * apart, 0f, 0.09f, out) })
    keyed(CALF, 1.8f, listOf(0f to flat, 0.08f to flat, 0.42f to high, 0.58f to high, 0.92f to flat), target = V(0f, 0.75f, 0f), start = 0.35f)
}

internal val legsAndBack: Map<String, Scene> = mapOf(
    "Balanced Lunges" to balancedLunges,
    "Calf-Raise Squats" to calfRaiseSquats,
    "Super Skaters" to superSkaters,
    "Wall Squats" to wallSquats,
    "Step Back Lunges" to stepBackLunges,
    "Alternating Side Lunges" to alternatingSideLunges,
    "Single-Leg Wall Squat" to singleLegWallSquat,
    "Deadlift Squats" to deadliftSquats,
    "Switch Grip Pull-Ups" to switchGripPulls,
    "Three-Way Lunges" to threeWayLunges,
    "Sneaky Lunges" to sneakyLunges,
    "Chair Salutations" to chairSalutations,
    "Toe-Roll Iso Lunges" to toeRollLunges,
    "Groucho Walk" to groucho,
    "Calf Raises, Toes Out" to calfRaise(0.6f),
    "Calf Raises, Feet Parallel" to calfRaise(0f),
    "Calf Raises, Toes In" to calfRaise(-0.45f),
    "80/20 Siebers Speed Squats" to speedSquats,
)
