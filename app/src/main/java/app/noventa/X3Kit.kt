package app.noventa

/*
 * What the P90X3 sessions share: the usual arms, floor and standing views, and a few bodies to start from.
 * The figure looks towards +z; side +1 is its left.
 */

internal val X3_FISTS = hanging(Grip.FIST)
internal val X3_DB = hanging(Grip.DUMBBELL)
internal val X3_LEGS = setOf(Muscle.LEGS)
internal val X3_CORE = setOf(Muscle.ABS)
internal val X3_PUSH = setOf(Muscle.CHEST, Muscle.TRICEPS, Muscle.SHOULDERS)
internal val X3_PLYO = setOf(Muscle.LEGS, Muscle.CALVES)
internal val X3_OVERHEAD = arms(V(0.2f, 0.98f, 0.04f), V(-0.06f, 1f, 0.02f), V(1f, 0f, 0f), V(1f, 0f, 0f), Grip.FIST)
internal val X3_FORWARD = arms(V(0.08f, -0.15f, 1f), V(0.02f, -0.05f, 1f), behind = V(0f, -1f, 0f), grip = Grip.FIST)
internal val X3_OUT = arms(V(1f, 0f, 0f), V(1f, 0f, 0f), V(0f, 0f, 1f), V(0f, 0f, -1f), Grip.FIST)
/** Fists up at the shoulders, as in a rack or a guard. */
internal val X3_RACK = arms(V(0.6f, -0.78f, 0.25f), V(-0.08f, 1f, 0.06f), V(1f, 0f, 0f), V(1f, 0f, 0f), Grip.FIST)
/** Behind the hips, as when sitting back to jump. */
internal val X3_BACK = arms(V(0.15f, -0.5f, -0.85f), V(0.1f, -0.6f, -0.8f), grip = Grip.FIST)
/** Dumbbells curled up to the shoulders, held as hammers. */
internal val X3_HAMMER = arms(V(0.05f, -0.99f, 0.1f), V(0.05f, 0.4f, 0.9f))

internal fun x3Floor(muscles: Set<Muscle>, period: Float, keys: List<Pair<Float, Body>>, zoom: Float = 5f, start: Float = 1f, swing: Float? = null, flow: Boolean = false, straight: Boolean = false, props: Parts.(Float, Body) -> Unit = { _, _ -> }) =
    keyed(muscles, period, keys, target = V(0f, 0.32f, 0f), height = 1.2f, zoom = zoom, start = start, swing = swing, props = props, flow = flow, straight = straight)

internal fun x3Stand(muscles: Set<Muscle>, period: Float, keys: List<Pair<Float, Body>>, start: Float = 0.6f, zoom: Float = 3.9f, swing: Float? = null, flow: Boolean = false, props: Parts.(Float, Body) -> Unit = { _, _ -> }) =
    keyed(muscles, period, keys, target = V(0f, 0.8f, 0f), height = 0.75f, zoom = zoom, start = start, swing = swing, props = props, flow = flow)

/** The first half done on the left and the second on the right. */
internal fun x3BothSides(bodies: List<Pair<Float, Body>>): List<Pair<Float, Body>> {
    // A body given twice stays the same body when mirrored, so that a rest is still a rest.
    val flipped = java.util.IdentityHashMap<Body, Body>()
    return bodies.map { it.first * 0.5f to it.second } + bodies.map { 0.5f + it.first * 0.5f to flipped.getOrPut(it.second) { mirrored(it.second) } }
}

internal fun Body.withLegs(legs: (Float, V) -> Leg) = Body(neck, hip, front, head, arms, legs, hips, resting)
internal fun Body.withArms(arms: (Float, V) -> Arm) = Body(neck, hip, front, head, arms, legs, hips, resting)

/** A foot in the air, hanging from its ankle. */
internal fun x3Dangle(x: Float, y: Float, z: Float, pole: V = V(0f, 0.3f, 1f)) = Leg(V(x, y, z), pole, V(0f, -0.11f, 0.07f))

/** The back foot of a lunge, the knee under it. */
internal fun x3Rear(x: Float, z: Float, lift: Float = 0.1f) = tiptoe(x, z, lift, 0.05f).let { Leg(it.ankle, V(0f, -0.6f, 1f), it.toe) }

/** A split stance with the left leg [frontSide] ahead; [depth] 0 is standing tall and 1 is down in the lunge. */
internal fun x3Lunge(frontSide: Float, depth: Float, arms: (Float, V) -> Arm = X3_FISTS, stride: Float = 0.42f): Body {
    val y = mix(0.86f, 0.5f, depth)
    return upright(
        V(0f, y, 0f), arms = arms,
        legs = { side, _ ->
            if (side == frontSide) foot(side * 0.1f, stride, 0.05f)
            else x3Rear(side * 0.1f, -stride, mix(0.05f, 0.1f, depth))
        },
    )
}

/** Feet flat and apart, sat back [depth] of the way down. */
internal fun x3Squat(depth: Float, arms: (Float, V) -> Arm = X3_FISTS, apart: Float = 0.15f, out: Float = 0.15f): Body {
    val d = depth.coerceIn(0f, 1f)
    return upright(V(0f, mix(0.89f, 0.45f, d), -0.3f * d), lean = 42f * d, arms = arms, legs = feet(apart, 0f, out))
}

internal val SWING_FORWARD = arms(V(0.05f, -0.5f, 0.85f), V(0.02f, 0.5f, 0.85f), grip = Grip.FIST)
internal val SWING_BACK = arms(V(0.05f, -0.6f, -0.8f), V(0.02f, -0.9f, -0.4f), grip = Grip.FIST)

/** A running stride: the knee of one leg up and the other pushing off behind, the opposite arm forward. */
internal fun x3Stride(leftUp: Boolean, lift: Float = 0f, knee: Float = 0.5f, lean: Float = 10f): Body {
    val up = if (leftUp) 1f else -1f
    return upright(
        V(0f, 0.92f + lift, 0f), lean = lean,
        arms = if (leftUp) each(SWING_BACK, SWING_FORWARD) else each(SWING_FORWARD, SWING_BACK),
        legs = { side, _ ->
            if (side == up) Leg(V(side * 0.1f, knee, 0.2f), V(0f, 0.5f, 1f), V(0f, -0.11f, 0.07f))
            else x3Rear(side * 0.1f, -0.3f, 0.12f)
        },
    )
}

/** In the air with both knees tucked part way. */
internal fun x3Tuck(height: Float = 1.15f, arms: (Float, V) -> Arm = X3_FISTS, tuck: Float = 0.5f): Body =
    upright(V(0f, height, 0f), arms = arms, legs = { side, _ -> x3Dangle(side * 0.12f, mix(0.35f, 0.7f, tuck), mix(0f, 0.3f, tuck), V(0f, 0.8f, 1f)) })

/** Low and ready on the balls of the feet, the hands out in front. */
internal fun x3Ready(shift: Float = 0f, depth: Float = 0.5f): Body {
    val y = mix(0.89f, 0.45f, depth)
    return upright(
        V(shift, y, -0.3f * depth), lean = 40f * depth, arms = X3_FORWARD,
        legs = { side, _ -> tiptoe(shift + side * 0.22f, 0f, 0.04f, 0.25f) },
    )
}

/** On the back, the head towards -z: the legs given by their ankles and the arms where they are. */
internal fun x3Supine(
    hipUp: Float = 0f,
    arms: (Float, V) -> Arm = { side, shoulder -> Arm(V(side * 0.3f, PALM, shoulder.z - 0.1f), V(side * 0.5f, -0.2f, 0.3f), Grip.FLOOR, V(side * 0.2f, 0f, -1f)) },
    legs: (Float, V) -> Leg,
): Body {
    val hip = V(0f, 0.13f + hipUp, 0f)
    val up = V(0f, -hipUp * 0.6f, -1f).unit()
    val neck = hip + up * TORSO
    return Body(neck, hip, V(0f, 1f, 0f), neck + V(0f, 0.04f, -0.19f), arms, legs)
}

/** On the belly, the head towards +z. */
internal fun x3Prone(
    arms: (Float, V) -> Arm = { side, shoulder -> Arm(V(side * 0.3f, PALM, shoulder.z + 0.2f), V(side * 0.6f, 0.2f, -1f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
    legs: (Float, V) -> Leg,
    chest: Float = 0f,
): Body {
    val hip = V(0f, 0.12f, 0f)
    val up = V(0f, 0.3f * chest, 1f).unit()
    val neck = hip + up * TORSO
    return Body(neck, hip, V(0f, -1f, 0f), neck + V(0f, 0.04f + 0.08f * chest, 0.19f), arms, legs)
}

/** A leg lying straight along the floor behind the hips. */
internal fun x3Flat(side: Float, apart: Float = 0.1f) = Leg(V(side * apart, 0.09f, 0.8f), V(0f, 1f, 0f), V(0f, 0.09f, 0.03f))

/** Arms as in running: bent, one forward and the other back. [leftForward] says which. */
internal fun x3Pump(leftForward: Boolean): (Float, V) -> Arm = if (leftForward) each(SWING_FORWARD, SWING_BACK) else each(SWING_BACK, SWING_FORWARD)

/** The whole [body] turned [yaw] radians about the vertical, then moved to [x], [z] on the floor, limbs and all. */
internal fun x3Placed(body: Body, x: Float, z: Float, yaw: Float): Body {
    val c = kotlin.math.cos(yaw)
    val s = kotlin.math.sin(yaw)
    fun dir(v: V) = V(v.x * c + v.z * s, v.y, -v.x * s + v.z * c)
    fun point(v: V) = dir(v) + V(x, 0f, z)
    fun back(v: V): V {
        val p = v - V(x, 0f, z)
        return V(p.x * c - p.z * s, p.y, p.x * s + p.z * c)
    }
    return Body(
        point(body.neck), point(body.hip), dir(body.front), point(body.head),
        arms = { side, shoulder -> body.arms(side, back(shoulder)).let { Arm(point(it.hand), dir(it.pole), it.grip, dir(it.line)) } },
        legs = { side, joint -> body.legs(side, back(joint)).let { Leg(point(it.ankle), dir(it.pole), dir(it.toe)) } },
        hips = body.hips?.let { dir(it) },
        resting = body.resting,
    )
}

private val FLOOR_LINE = androidx.compose.ui.graphics.Color(0xFFFFB74D)

/** A line marked on the floor, from one point to another. */
internal fun Parts.floorLine(from: V, to: V) = add(V(from.x, 0.012f, from.z), V(to.x, 0.012f, to.z), 0.014f, 0.014f, FLOOR_LINE)
