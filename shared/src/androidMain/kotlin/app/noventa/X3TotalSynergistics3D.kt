package app.noventa

import kotlin.math.cos
import kotlin.math.sin

/* P90X3 Total Synergistics in three dimensions. The figure looks towards +z; side +1 is its left. */

private val TS_PUSH_CORE = X3_PUSH + Muscle.ABS

/** A push-up, then up on to one hand with the other to the ceiling; again to the other side. */
private val pushUpSideArmBalance = run {
    val top = plank(0.62f)
    val low = plank(0.24f)
    fun turned(side: Float) = sidePlank(side, V(side * 0.03f, 0.6f, 0f))
    x3Floor(TS_PUSH_CORE, 10f, evenly(top, low, top, turned(1f), top, low, top, turned(-1f)), start = 1.4f)
}

/** Arms up in a lunge, then a jump to switch the legs. */
private val crescentChair = run {
    fun air() = upright(
        V(0f, 1.12f, 0f), arms = X3_OVERHEAD,
        legs = { side, _ -> x3Dangle(side * 0.1f, 0.42f, side * 0.3f, V(0f, 0.3f, 1f)) },
    )
    val keys = listOf(
        0f to x3Lunge(1f, 1f, X3_OVERHEAD), 0.2f to x3Lunge(1f, 1f, X3_OVERHEAD), 0.3f to x3Lunge(1f, 0.3f, X3_OVERHEAD), 0.38f to air(),
        0.5f to x3Lunge(-1f, 1f, X3_OVERHEAD), 0.7f to x3Lunge(-1f, 1f, X3_OVERHEAD), 0.8f to x3Lunge(-1f, 0.3f, X3_OVERHEAD), 0.88f to air(),
    )
    x3Stand(X3_LEGS, 4.5f, keys, start = 1.0f, zoom = 3.7f)
}

/** Hanging from the bar, pulled up and the knees brought to the chest. */
private val pullKneePull = run {
    fun at(rise: Float, tuck: Float) = onTheBar(0.3f, Grip.OVER, 0.6f, 0.15f, rise, tuck)
    pulling(
        6f,
        listOf(0f to at(0f, 0f), 0.06f to at(0f, 0f), 0.34f to at(1f, 0f), 0.46f to at(1f, 1f), 0.6f to at(1f, 1f), 0.72f to at(0.9f, 0f), 0.92f to at(0f, 0f)),
    )
}

/** A chin-up, the knees brought up and round in a circle before going down. */
private val chinUpCircleCrunch = run {
    fun at(rise: Float, tuck: Float, spread: Float = 0f) = onTheBar(0.2f, Grip.UNDER, 0.25f, 0.5f, rise, tuck, spread)
    pulling(
        7f,
        listOf(
            0f to at(0f, 0f), 0.05f to at(0f, 0f), 0.3f to at(1f, 0f), 0.4f to at(1f, 1f), 0.5f to at(1f, 0.5f, 0.7f),
            0.6f to at(1f, 1f), 0.7f to at(1f, 0.5f, 0.7f), 0.8f to at(0.9f, 0f), 0.94f to at(0f, 0f),
        ),
    )
}

/**
 * From a forearm plank, up onto one forearm and the side of the foot, the top arm and leg reaching away, then the
 * elbow and the knee brought together in front; and back down through the plank to do the other side.
 * [reach] is 1 with the arm and leg out and 0 with the elbow to the knee.
 */
private fun flipFlopSide(reach: Float): Body {
    val s = 0.36f
    val c = 0.933f
    val up = V(0f, s, c)
    val right = V(0f, c, -s)
    val hip = V(0f, 0.1f + 0.82f * s, 0f)
    val neck = hip + up * TORSO
    val top = neck + right * 0.2f
    val low = hip - up * 0.82f
    val way = up * -cos(rad(45f)) + right * sin(rad(45f))
    return Body(
        neck, hip, V(1f, 0f, 0f), neck + up * 0.2f,
        arms = { side, shoulder ->
            if (side < 0) Arm(V(0.02f, PALM, shoulder.z + 0.22f), V(0f, -1f, -0.3f), Grip.FLOOR, V(0f, 0f, 1f))
            else Arm(mix(top + V(0.08f, 0.1f, 0.16f), top + V(0f, 0.35f, 0.5f), reach), mix(V(1f, -0.4f, 0f), V(-0.4f, 0.3f, -0.6f), reach), Grip.FIST, V(0f, 0f, 1f))
        },
        legs = { side, _ ->
            if (side > 0) Leg(mix(hip + V(0.26f, -0.04f, -0.28f), hip + way * 0.82f, reach), V(1f, 0.2f, 0.4f), V(0.09f, 0f, 0f))
            else Leg(V(0f, low.y + 0.04f, low.z), V(1f, 0f, 0.1f), V(0.09f, -0.02f, 0f))
        },
    )
}

private val flipFlopCrunch = run {
    val plank = plank(0.37f, arms = { s, sh -> Arm(V(s * 0.2f, PALM, sh.z + 0.31f), V(s * 0.05f, -0.5f, -1f), Grip.FLOOR, V(0f, 0f, 1f)) })
    val keys = listOf(
        0f to plank, 0.12f to flipFlopSide(1f), 0.24f to flipFlopSide(0f), 0.34f to flipFlopSide(1f),
        0.46f to flipFlopSide(0f), 0.56f to flipFlopSide(1f), 0.72f to flipFlopSide(0f), 0.86f to flipFlopSide(1f), 0.97f to plank,
    )
    x3Floor(TS_PUSH_CORE, 10f, x3BothSides(keys), start = 1.4f)
}

/** A push-up that ends in a jump of the hands off the floor. */
private val crawlyPlyoPushUps = run {
    fun at(height: Float, lift: Float) = plank(
        height,
        arms = { side, _ -> Arm(V(side * 0.29f, PALM + lift, 0.47f), V(side * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
    )
    x3Floor(TS_PUSH_CORE, 3.2f, listOf(0f to at(0.62f, 0f), 0.08f to at(0.62f, 0f), 0.4f to at(0.24f, 0f), 0.52f to at(0.24f, 0f), 0.66f to at(0.8f, 0.18f), 0.8f to at(0.62f, 0f)), start = 0.5f)
}

/** Feet wide and turned out: up on the toes, then down into a plié and up again. */
private val releveWeighted = run {
    fun at(hip: Float, heel: Float) = upright(
        V(0f, hip, 0f), arms = clasped,
        legs = { side, _ -> if (heel > 0f) tiptoe(side * 0.26f, 0f, heel, 0.7f) else foot(side * 0.26f, 0f, 0.7f) },
    )
    val stand = at(0.88f, 0f)
    x3Stand(X3_LEGS + Muscle.CALVES, 5f, listOf(0f to stand, 0.12f to at(1f, 0.1f), 0.3f to at(1f, 0.1f), 0.42f to stand, 0.55f to at(0.62f, 0f), 0.75f to at(0.62f, 0f), 0.9f to stand), start = 0.5f)
}

/**
 * Lying back with the hips lifted off the floor: the neck stays down, the torso turns up through [lift] degrees
 * (0 lying flat, about 80 with the hips over the shoulders) and the straight legs are at [legs] degrees from pointing
 * ahead along the floor, over 90 meaning past vertical, towards the head.
 */
private fun boatPlowRoll(lift: Float, legs: Float): Body {
    val t = rad(lift)
    val neck = V(0f, 0.12f, -0.5f + 0.18f * sin(t))
    val up = V(0f, -sin(t), -cos(t))
    val hip = neck - up * TORSO
    val f = rad(legs)
    val way = V(0f, sin(f), cos(f))
    val knee = V(0f, cos(f), -sin(f))
    val curl = ((legs - 100f) / 117f).coerceIn(0f, 1f)
    return Body(
        neck, hip, V(0f, cos(t), -sin(t)), neck + V(0f, 0.04f, -0.19f),
        arms = { side, _ -> Arm(V(side * 0.2f, PALM, neck.z + 0.55f), V(side, 0f, 0f), Grip.FLOOR, V(0f, 0f, 1f)) },
        legs = { side, _ -> Leg(hip + way * 0.82f + V(side * 0.09f, 0f, 0f), knee, V(0f, mix(0.07f, -0.07f, curl), mix(0.07f, -0.05f, curl))) },
    )
}

/** From the boat, down onto the back and the legs over the head into the plow, and back up to the boat. */
private val boatPlow = run {
    val boat = run {
        val hip = V(0f, 0.13f, 0f)
        val up = V(0f, 0.72f, -0.69f)
        val neck = hip + up * TORSO
        Body(
            neck, hip, V(0f, 0.69f, 0.72f), neck + V(0f, 0.2f, -0.05f),
            arms = { side, shoulder -> Arm(shoulder + V(side * 0.07f, -0.04f, 0.6f), V(side, -0.5f, 0f), Grip.FIST, V(0f, 0f, 1f)) },
            legs = { side, _ -> Leg(V(side * 0.09f, 0.6f, 0.62f), V(0f, 1f, -0.6f), V(0f, 0.07f, 0.07f)) },
        )
    }
    val lying = boatPlowRoll(0f, 40f)
    val rising = boatPlowRoll(35f, 100f)
    val high = boatPlowRoll(60f, 125f)
    val over = boatPlowRoll(70f, 160f)
    val lowering = boatPlowRoll(76f, 190f)
    val plow = boatPlowRoll(80f, 217f)
    keyed(X3_CORE, 8f, listOf(0f to boat, 0.06f to boat, 0.16f to lying, 0.28f to rising, 0.4f to high, 0.46f to over, 0.52f to lowering, 0.58f to plow, 0.64f to plow, 0.7f to lowering, 0.76f to over, 0.82f to high, 0.88f to rising, 0.93f to lying, 0.98f to boat), target = V(0f, 0.4f, -0.2f), height = 1.1f, zoom = 4.4f, start = 1.3f)
}

/**
 * On one leg, the other knee lifted in front, a weight held at the chest and pressed overhead. Between the two
 * sides both feet go down, so the standing leg never changes in mid-air.
 */
private val balanceArchPress = run {
    fun at(up: Boolean, kneeUp: Float) = upright(
        V(0.09f * kneeUp, 0.89f, 0f), arms = if (up) X3_OVERHEAD else clasped,
        legs = legs(
            foot(0.09f, 0f, 0.05f),
            Leg(
                V(mix(-0.09f, -0.1f, kneeUp), mix(0.08f, 0.5f, kneeUp), mix(0.05f, 0.22f, kneeUp)),
                V(0f, 0.3f * kneeUp, 1f), V(0f, mix(-0.035f, -0.09f, kneeUp), 0.07f),
            ),
        ),
    )
    val both = at(false, 0f)
    val keys = listOf(0f to both, 0.1f to at(false, 1f), 0.16f to at(false, 1f), 0.34f to at(true, 1f), 0.46f to at(true, 1f), 0.64f to at(false, 1f), 0.76f to at(false, 1f), 0.88f to both)
    x3Stand(X3_LEGS + Muscle.SHOULDERS, 6f, x3BothSides(keys), start = 1.0f, swing = 0.8f)
}

/** A dumbbell held crosswise in both hands: always the same length, however the hands move. */
internal fun Parts.crossbar(body: Body) {
    val up = (body.neck - body.hip).unit()
    val right = up.cross(body.front.across(up))
    fun hand(side: Float) = body.arms(side, body.neck + right * side * 0.2f - up * 0.03f).hand
    val a = hand(1f)
    val b = hand(-1f)
    val middle = mix(a, b, 0.5f)
    val along = (a - b).unit()
    add(middle + along * 0.2f, middle - along * 0.2f, 0.028f, 0.028f, IRON)
    add(middle + along * 0.2f, middle + along * 0.26f, 0.07f, 0.07f, IRON)
    add(middle - along * 0.2f, middle - along * 0.26f, 0.07f, 0.07f, IRON)
}

/** Both hands on the dumbbell, about 34 cm apart: at the chest, and overhead. */
internal val holdAtChest: (Float, V) -> Arm = { side, shoulder -> Arm(shoulder + V(-side * 0.03f, -0.13f, 0.34f), V(side, -0.5f, 0f), Grip.FIST, V(1f, 0f, 0f)) }
internal val holdOverhead: (Float, V) -> Arm = { side, shoulder -> Arm(shoulder + V(-side * 0.03f, 0.56f, 0.08f), V(side, 0.2f, -0.5f), Grip.FIST, V(1f, 0f, 0f)) }

/**
 * A dumbbell held crosswise at the chest through three hops in a wide squat, then on one leg with the other knee
 * driven up and the weight pressed overhead.
 */
private val threeHopPress = run {
    fun low() = x3Squat(1f, holdAtChest, apart = 0.2f, out = 0.3f)
    fun air() = upright(V(0f, 1.0f, 0f), arms = holdAtChest, legs = { side, _ -> x3Dangle(side * 0.2f, 0.3f, 0f) })
    fun knee(arms: (Float, V) -> Arm) = upright(
        V(0.09f, 0.89f, 0f), arms = arms,
        legs = legs(foot(0.09f, 0f, 0.05f), Leg(V(-0.1f, 0.5f, 0.22f), V(0f, 0.3f, 1f), V(0f, -0.09f, 0.07f))),
    )
    val keys = listOf(
        0f to low(), 0.06f to low(), 0.14f to air(), 0.22f to low(), 0.3f to air(), 0.38f to low(), 0.46f to air(), 0.54f to low(),
        0.64f to knee(holdAtChest), 0.76f to knee(holdOverhead), 0.86f to knee(holdAtChest), 0.94f to x3Squat(0f, holdAtChest, 0.2f, 0.3f),
    )
    x3Stand(X3_LEGS + Muscle.SHOULDERS, 7f, keys, start = 0.6f, props = { _, body -> crossbar(body) })
}

/**
 * On one leg, the other knee driven up in front while both dumbbells are curled up as hammers; the knee and the
 * weights go back down together. Between the two sides both feet are down, so the standing leg never changes in the air.
 */
private val glamourHammer = run {
    // Neutral grip: the forearm up to the shoulder and the dumbbell crosswise to it, pointing ahead.
    val hammerUp = arms(V(0.05f, -0.99f, 0.1f), V(0.12f, 1f, 0.4f))
    fun at(curled: Boolean, knee: Float) = upright(
        V(0.09f * knee, 0.89f, 0f), arms = if (curled) hammerUp else X3_DB,
        legs = legs(
            foot(0.09f, 0f, 0.05f),
            Leg(
                V(mix(-0.09f, -0.1f, knee), mix(0.08f, 0.45f, knee), mix(0.05f, 0.27f, knee)),
                V(0f, 0.3f * knee, 1f), V(0f, mix(-0.035f, -0.09f, knee), 0.07f),
            ),
        ),
    )
    val keys = listOf(0f to at(false, 0f), 0.1f to at(false, 0.4f), 0.2f to at(false, 0.4f), 0.38f to at(true, 1f), 0.5f to at(true, 1f), 0.68f to at(false, 0.4f), 0.8f to at(false, 0.4f), 0.9f to at(false, 0f))
    x3Stand(setOf(Muscle.BICEPS, Muscle.LEGS), 6f, x3BothSides(keys), start = 0.9f, swing = 0.8f)
}

/** Sat back with the legs straight up and the arms forward, then folded in to the knees. */
private val brannonBoat = run {
    fun at(tuck: Float): Body {
        val lean = mix(0.72f, 0.45f, tuck)
        val hip = V(0f, 0.13f, 0f)
        val up = V(0f, lean, -kotlin.math.sqrt(1f - lean * lean))
        val neck = hip + up * TORSO
        return Body(
            neck, hip, V(0f, -up.z, up.y), neck + V(0f, 0.2f, -0.05f),
            arms = { side, shoulder -> Arm(shoulder + V(side * 0.07f, -0.04f, 0.6f), V(side, -0.5f, 0f), Grip.FIST, V(0f, 0f, 1f)) },
            legs = { side, _ -> Leg(V(side * 0.09f, mix(0.6f, 0.36f, tuck), mix(0.62f, 0.28f, tuck)), V(0f, 1f, -0.6f), V(0f, 0.07f, 0.07f)) },
        )
    }
    keyed(X3_CORE, 4.5f, listOf(0f to at(0f), 0.15f to at(0f), 0.4f to at(1f), 0.55f to at(1f), 0.85f to at(0f)), target = V(0f, 0.4f, 0f), height = 1.0f, zoom = 4.4f, start = 1.2f, swing = 0.9f)
}

/**
 * On one leg, the other knee up in front; then the trunk tips forward as that leg swings back, kept straight, to the
 * level of the trunk, with the arms out to the sides like wings. [swing] is the angle of the free leg from hanging
 * straight down, negative towards the back; null is the knee up in front.
 */
private val flyingWarrior = run {
    fun at(tip: Float, fly: Float, swing: Float?): Body {
        val hip = V(0.09f, 0.89f, 0f)
        val free = if (swing == null) {
            Leg(V(-0.08f, 0.62f, 0.3f), V(0f, 0.6f, 1f), V(0f, -0.1f, 0.06f))
        } else {
            val a = rad(swing)
            val k = (-swing / 70f).coerceIn(0f, 1f)
            Leg(V(-0.09f, maxOf(hip.y - 0.8f * cos(a), 0.13f), 0.8f * sin(a)), V(0f, sin(a), cos(a)), V(0f, mix(-0.09f, -0.1f, k), mix(0.05f, -0.03f, k)))
        }
        val reach: (Float, V) -> Arm = if (fly > 0.5f) arms(V(1f, -0.15f, 0.1f), V(1f, -0.1f, 0.05f), grip = Grip.FIST) else arms(V(0.05f, -1f, 0.1f), V(0.05f, -1f, 0.1f), grip = Grip.FIST)
        return upright(hip, lean = 88f * tip, arms = reach, legs = legs(foot(0.09f, 0f, 0.05f), free))
    }
    val both = upright(V(0f, 0.89f, 0f), arms = arms(V(0.05f, -1f, 0.1f), V(0.05f, -1f, 0.1f), grip = Grip.FIST), legs = legs(foot(0.09f, 0f, 0.05f), foot(-0.09f, 0f, 0.05f)))
    val stand = at(0f, 0f, null)
    val wings = at(1f, 1f, -85f)
    val keys = listOf(
        0f to both, 0.06f to stand, 0.12f to stand, 0.18f to at(0.1f, 0f, -4f), 0.28f to at(0.5f, 0f, -40f), 0.38f to at(1f, 0f, -85f),
        0.47f to wings, 0.6f to wings, 0.68f to at(1f, 0f, -85f), 0.76f to at(0.5f, 0f, -40f), 0.84f to at(0.1f, 0f, -4f), 0.9f to stand, 0.96f to both,
    )
    x3Stand(X3_LEGS + Muscle.BACK, 8f, x3BothSides(keys), start = 1.2f, swing = 0.9f, flow = true)
}

/** Down into a squat, then a jump with the arms thrown up, again and again. */
private val squatRockers = run {
    fun air() = upright(V(0f, 1.12f, 0f), arms = X3_OVERHEAD, legs = { side, _ -> x3Dangle(side * 0.14f, 0.3f, 0f) })
    x3Stand(X3_PLYO, 3.2f, listOf(0f to x3Squat(0f), 0.1f to x3Squat(1f, X3_BACK), 0.3f to x3Squat(1f, X3_BACK), 0.45f to air(), 0.62f to x3Squat(1f, X3_BACK), 0.8f to x3Squat(0.4f, X3_FISTS)), start = 0.8f)
}

/**
 * Propped on the straight lower arm, the hips on the floor and the trunk up, the lower leg straight and the upper one
 * stepped forward on the floor. The upper hand holds a dumbbell: [out] 0 has it at the hip, with the elbow back,
 * 0.5 at the chest, and 1 has the arm stretched out ahead, towards the head.
 */
private fun propped(out: Float): Body {
    val a = rad(52f)
    val up = V(0f, sin(a), cos(a))
    val hip = V(0f, 0.2f, 0f)
    val neck = hip + up * TORSO
    return Body(
        neck, hip, V(1f, 0f, 0f), neck + up * 0.2f,
        arms = { side, sh ->
            if (side < 0) Arm(V(0.42f, PALM, sh.z + 0.05f), V(-1f, 0.2f, -0.3f), Grip.FLOOR, V(1f, 0f, 0.3f))
            else {
                val hipSide = V(0.14f, 0.4f, 0.1f)
                val chest = sh + V(0.2f, -0.2f, 0.1f)
                val ahead = sh + V(0.25f, 0f, 0.55f)
                val hand = if (out < 0.5f) mix(hipSide, chest, out * 2f) else mix(chest, ahead, (out - 0.5f) * 2f)
                Arm(hand, mix(V(-0.3f, -0.4f, -0.8f), V(0.2f, -1f, -0.2f), out), Grip.DUMBBELL, V(0f, 1f, 0.2f))
            }
        },
        legs = { side, _ ->
            if (side > 0) Leg(V(0.3f, 0.06f, -0.66f), V(1f, 0.4f, 0.3f), V(0.09f, -0.03f, 0.03f))
            else Leg(V(0f, 0.1f, -0.83f), V(1f, 0f, 0.1f), V(0.09f, -0.02f, 0f))
        },
    )
}

/** The height of the line the body turns about when it rolls over: the spine, on the floor. */
private const val ROLL_AXIS = 0.28f

private fun turned(v: V, phi: Float): V {
    val c = cos(phi)
    val s = sin(phi)
    val y = v.y - ROLL_AXIS
    return V(v.x * c - y * s, ROLL_AXIS + v.x * s + y * c, v.z)
}

/** A direction, not a point: it turns about the origin. */
private fun turnedAway(v: V, phi: Float): V = V(v.x * cos(phi) - v.y * sin(phi), v.x * sin(phi) + v.y * cos(phi), v.z)

/** The whole [body] turned rigidly by [phi] about the line along the floor under its spine: every limb goes round with it. */
private fun rolled(body: Body, phi: Float): Body {
    fun dir(v: V) = turnedAway(v, phi)
    fun back(v: V) = turned(v, -phi)
    return Body(
        turned(body.neck, phi), turned(body.hip, phi), dir(body.front), turned(body.head, phi),
        arms = { side, shoulder -> body.arms(side, back(shoulder)).let { Arm(turned(it.hand, phi), dir(it.pole), it.grip, dir(it.line)) } },
        legs = { side, joint -> body.legs(side, back(joint)).let { Leg(turned(it.ankle, phi), dir(it.pole), dir(it.toe)) } },
    )
}

/** Lying on the left side, flat on the floor, the arms folded on the chest and the legs one on the other: the pose to roll over in. */
private val onTheSide = Body(
    V(0f, ROLL_AXIS, TORSO), V(0f, ROLL_AXIS, 0f), V(1f, 0f, 0f), V(0f, ROLL_AXIS, TORSO + 0.2f),
    arms = { side, _ -> Arm(V(0.14f, ROLL_AXIS, 0.36f), V(0.8f, if (side > 0) -0.6f else 0.6f, -0.2f), if (side > 0) Grip.DUMBBELL else Grip.FIST, V(0f, 1f, 0.2f)) },
    legs = { side, _ -> Leg(V(0f, ROLL_AXIS + side * 0.11f, -0.83f), V(1f, 0f, 0.1f), V(0.09f, -0.02f, 0f)) },
)

private val sideRisePunch = run {
    val low = propped(0f)
    val chest = propped(0.5f)
    val far = propped(1f)
    val steps = 8
    val spread = 0.06f
    fun hold(at: Float, body: Body) = listOf(at to body, at + 0.015f to body)
    // One side: up on the hand, the dumbbell from the hip out ahead and back twice, and down again.
    val first = hold(0f, onTheSide) + hold(0.08f, low) + hold(0.16f, far) + (0.205f to chest) + hold(0.24f, low) + hold(0.32f, far) + (0.365f to chest) + hold(0.39f, low) + hold(0.425f, onTheSide)
    val other = mirrored(onTheSide)
    val mirror = java.util.IdentityHashMap<Body, Body>().also { it[onTheSide] = other }
    val second = first.map { 0.5f + it.first to mirror.getOrPut(it.second) { mirrored(it.second) } }
    // Between the sides the whole body rolls over, as one piece, the same way going and coming back.
    val over = (1 until steps).map { 0.44f + spread * it / steps to rolled(onTheSide, PI_F * it / steps) }
    val back = (1 until steps).map { 0.94f + spread * it / steps to rolled(onTheSide, PI_F * (steps - it) / steps) }
    x3Floor(X3_CORE + Muscle.SHOULDERS, 12f, first + over + second + back, start = 0.8f, flow = true, straight = true)
}

/** A wide squat with the arms out, then onto the left leg with the other lifted sideways and the body tipped over it. */
private val warriorSquatMoon = run {
    val warrior = upright(
        V(0.15f, 0.62f, 0f), arms = X3_OUT,
        legs = { side, _ -> if (side > 0) foot(0.45f, 0f, 1.6f) else foot(-0.45f, 0f, 1.6f) },
    )
    val moon = upright(
        V(0.09f, 0.82f, 0f), tilt = 80f,
        arms = each(arms(V(0f, -1f, 0f), V(0f, -1f, 0f), grip = Grip.FIST), arms(V(0f, 1f, 0f), V(0f, 1f, 0f), grip = Grip.FIST)),
        legs = legs(foot(0.09f, 0f, 0.05f), Leg(V(-0.76f, 0.75f, 0f), V(0f, 0f, 1f), V(0f, -0.05f, 0.1f))),
    )
    x3Stand(X3_LEGS + X3_CORE, 6f, x3BothSides(listOf(0f to warrior, 0.2f to warrior, 0.4f to moon, 0.6f to moon, 0.8f to warrior)), start = 0.5f, swing = 0.9f)
}

internal val x3TotalSynergisticsScenes: Map<String, Scene> = mapOf(
    "Push-Up / Side Arm Balance" to pushUpSideArmBalance,
    "Crescent Chair" to crescentChair,
    "Pull Knee Pull" to pullKneePull,
    "Flip Flop Crunch" to flipFlopCrunch,
    "Crawly Plyo Push-Ups" to crawlyPlyoPushUps,
    "Relevé-Plié, Weighted" to releveWeighted,
    "Chin-Up Circle Crunch" to chinUpCircleCrunch,
    "Boat Plow" to boatPlow,
    "Balance Arch Press" to balanceArchPress,
    "3 Hop Press" to threeHopPress,
    "Glamour Hammer" to glamourHammer,
    "Brannon Boat" to brannonBoat,
    "Flying Warrior" to flyingWarrior,
    "Squat Rockers" to squatRockers,
    "Side Rise Punch" to sideRisePunch,
    "Warrior Squat Moon" to warriorSquatMoon,
)
