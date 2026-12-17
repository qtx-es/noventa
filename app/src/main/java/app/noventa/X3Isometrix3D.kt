package app.noventa

import kotlin.math.cos
import kotlin.math.sin

/* P90X3 Isometrix: balance and strength holds, drawn as the move into the hold and out. The figure looks towards +z. */

private val ISO = X3_CORE + X3_LEGS

private fun reachArm(z: Float, y: Float = 0.2f): (Float, V) -> Arm = { side, shoulder -> Arm(V(side * 0.05f, shoulder.y + y, z), V(side * 0.3f, 0.2f, -1f), Grip.FIST, V(0f, 0f, 1f)) }

/**
 * The free hand of a plank: off the floor and forward, the arm nearly straight all the way, the elbow out to the side
 * while it lifts, and the hand open and flat, as in the video. [lift] is 0 on the floor and 1 at full reach.
 */
private fun freeHand(lift: Float, side: Float = 1f): Arm {
    val floor = V(0.29f, PALM, 0.47f)
    val mid = V(0.33f, 0.34f, 0.86f)
    val far = V(0.17f, 0.66f, 1.07f)
    val hand = if (lift < 0.5f) mix(floor, mid, lift * 2f) else mix(mid, far, (lift - 0.5f) * 2f)
    return Arm(V(hand.x * side, hand.y, hand.z), V(side, -0.1f + 0.5f * lift, -0.5f), Grip.FLOOR, V(0f, 0.12f * lift, 1f))
}

/** A plank with one hand reaching out in front. */
private val plankArmReach = run {
    val top = plank(0.62f)
    fun reach(lift: Float) = plank(
        0.62f,
        arms = { side, _ -> if (side > 0) freeHand(lift) else Arm(V(-0.29f, PALM, 0.47f), V(-0.8f, 0.25f, -0.7f), Grip.FLOOR, V(-0.15f, 0f, 1f)) },
        feetApart = 0.22f,
    )
    val lifting = reach(0.5f)
    val far = reach(1f)
    x3Floor(ISO + X3_PUSH, 6f, x3BothSides(listOf(0f to top, 0.14f to lifting, 0.26f to far, 0.7f to far, 0.8f to lifting, 0.9f to top)), start = 1.2f)
}

/** On one leg with the other lifted out in front, straight, and held. */
private val standingLegExtension = run {
    fun at(up: Float) = upright(
        V(0.09f, 0.89f, 0f), arms = X3_OUT,
        legs = legs(foot(0.09f, 0f, 0.05f), Leg(V(-0.09f, mix(0.08f, 0.88f, up), mix(0f, 0.78f, up)), V(0f, 1f, 0f), V(0f, mix(-0.03f, 0.1f, up), 0.07f))),
    )
    x3Stand(X3_LEGS, 6f, x3BothSides(listOf(0f to at(0f), 0.2f to at(1f), 0.7f to at(1f), 0.9f to at(0f))), start = 1.0f, swing = 0.9f)
}

/** The opposite arm reaching forward and leg back, a straight line, from a plank. */
private val plankArmLegLift = run {
    val top = plank(0.62f)
    // The arm goes forward nearly straight and the leg rises straight, so neither sweeps through the body.
    fun lifted(reach: Float, leg: Float) = plank(
        0.62f,
        arms = { side, _ -> if (side > 0) freeHand(reach) else Arm(V(-0.29f, PALM, 0.47f), V(-0.8f, 0.25f, -0.7f), Grip.FLOOR, V(-0.15f, 0f, 1f)) },
        legs = { side, _ -> if (side > 0) Leg(V(0.09f, 0.13f, TOES), V(0f, -1f, 0f), V(0f, -0.09f, 0.03f)) else Leg(V(-0.09f, mix(0.13f, 0.85f, leg), TOES - 0.15f * leg), V(0f, 1f, 0f), V(0f, mix(-0.09f, -0.05f, leg), -0.03f * leg)) },
    )
    val out = lifted(0.5f, 0.4f)
    val full = lifted(1f, 1f)
    x3Floor(ISO + X3_PUSH, 6f, x3BothSides(listOf(0f to top, 0.12f to out, 0.25f to full, 0.7f to full, 0.8f to out, 0.9f to top)), start = 1.2f, straight = true)
}

/** A chair pose, the weight on the heels and the arms up, one foot then taken off the floor. */
private val chairLegLift = run {
    fun at(lift: Float) = upright(
        V(0.04f, 0.5f, -0.3f), lean = 35f, arms = X3_OVERHEAD,
        legs = { side, _ -> if (side > 0) foot(0.12f, 0f, 0.05f) else Leg(V(-0.12f, mix(0.08f, 0.55f, lift), mix(0f, 0.35f, lift)), V(0f, 0.6f, 1f), V(0f, mix(-0.03f, 0.05f, lift), 0.07f)) },
    )
    x3Stand(ISO, 6f, x3BothSides(listOf(0f to at(0f), 0.25f to at(1f), 0.7f to at(1f), 0.9f to at(0f))), start = 0.8f, swing = 0.9f)
}

/**
 * A side plank on the forearm: the elbow on the floor right under the lower shoulder, the forearm lying out in front
 * of the chest, the body straight from the outer edge of the lower foot to the head, the top foot a little ahead of the
 * lower one and also on the floor, and the top arm going to the ceiling. (A figure lying on its side has the lower
 * shoulder a body's width under the upper, so the neck sits well above the floor.)
 */
private val forearmSideBalance = run {
    val neck = V(0f, 0.58f, 0.46f)
    val hip = V(0f, 0.33f, 0.03f)
    val way = (neck - hip).unit()
    fun side(up: Float): Body = Body(
        neck, hip, V(-1f, 0f, 0f), neck + way * 0.2f + V(0f, 0.02f, 0f),
        arms = { s, shoulder ->
            // The side that is down (+1 for a body facing -x) is propped; the other swings, nearly straight, from lying
            // along the body to the ceiling, in the plane of the body, so it never goes behind the back.
            if (s > 0) Arm(V(-0.3f, PALM + 0.03f, 0.54f), V(1f, -1f, 0f), Grip.FLOOR, V(-1f, 0f, 0f))
            else {
                val angle = rad(mix(-18f, 90f, up))
                Arm(shoulder + V(0f, sin(angle), -cos(angle)) * 0.59f, V(0.6f, 1f, 0f), Grip.FIST, V(0f, 1f, 0f))
            }
        },
        legs = { s, _ ->
            val floor = TOES + 0.05f
            if (s > 0) Leg(V(0f, 0.09f, TOES), V(-1f, 0f, 0f), V(-0.09f, -0.02f, 0f))
            else Leg(V(-0.2f, 0.09f, floor), V(-1f, 0.5f, 0.3f), V(-0.09f, -0.02f, 0f))
        },
    )
    x3Floor(ISO, 6f, x3BothSides(listOf(0f to side(0f), 0.13f to side(0.5f), 0.26f to side(1f), 0.7f to side(1f), 0.8f to side(0.5f), 0.9f to side(0f))), zoom = 3.7f, start = 1.4f)
}

/** Standing on one leg, the other foot held behind in the hand, the body tipped forward and the other arm reaching ahead. */
private val royalDancer = run {
    fun at(t: Float): Body = upright(
        V(0.09f, 0.88f, 0f), lean = 40f * t,
        arms = each(arms(V(0.1f, mix(-1f, 0.2f, t), mix(0.1f, 1f, t)), V(0.05f, mix(-1f, 0.3f, t), mix(0.1f, 1f, t)), grip = Grip.FIST), arms(V(-0.1f, -0.5f, -0.8f), V(-0.1f, -0.2f, -0.9f), grip = Grip.FIST)),
        legs = legs(foot(0.09f, 0f, 0.05f), Leg(V(-0.1f, mix(0.08f, 0.88f, t), mix(0f, -0.5f, t)), V(0f, mix(0.2f, -0.3f, t), 1f), V(0f, mix(-0.035f, -0.08f, t), -0.05f))),
    )
    x3Stand(ISO, 7f, x3BothSides(listOf(0f to at(0f), 0.3f to at(1f), 0.7f to at(1f), 0.92f to at(0f))), start = 1.0f, swing = 1.0f)
}

/** On the forearms, with one arm reaching out ahead. */
private val oneArmSphinx = run {
    fun at(reach: Float) = plank(
        0.37f,
        arms = { side, shoulder ->
            if (side > 0) Arm(mix(V(0.2f, PALM, shoulder.z + 0.31f), V(0.05f, 0.4f, shoulder.z + 0.7f), reach), V(0.05f, -0.2f, -1f), Grip.FIST, V(0f, 0f, 1f))
            else Arm(V(-0.2f, PALM, shoulder.z + 0.31f), V(-0.05f, -0.5f, -1f), Grip.FLOOR, V(0f, 0f, 1f))
        },
    )
    x3Floor(ISO, 6f, x3BothSides(listOf(0f to at(0f), 0.25f to at(1f), 0.7f to at(1f), 0.9f to at(0f))), start = 1.2f)
}

/** The tree: on one leg, the other foot on the inner thigh, the knee out to the side, the hands together overhead. */
private val treePose = run {
    fun at(t: Float): Body = upright(
        V(0.04f, 0.89f, 0f), arms = arms(V(mix(0.1f, 0.05f, t), mix(-1f, 1f, t), 0f), V(mix(0.05f, -0.1f, t), mix(-1f, 1f, t), 0f), grip = Grip.FIST),
        legs = legs(foot(0.04f, 0f, 0.05f), Leg(V(mix(-0.1f, 0.0f, t), mix(0.08f, 0.5f, t), mix(0f, 0.05f, t)), V(-1f, 0.1f, 0.3f), V(0.07f, -0.03f, 0.05f))),
    )
    x3Stand(ISO, 7f, x3BothSides(listOf(0f to at(0f), 0.3f to at(1f), 0.75f to at(1f), 0.92f to at(0f))), start = 0.7f, swing = 1.0f)
}

/**
 * A side plank on a straight arm: the hand flat on the floor right under the lower shoulder, the body straight from the
 * outer edge of the lower foot, the top foot a little ahead of the lower one on the floor, the top arm to the ceiling.
 * It is reached by turning over from a plank, the free arm going out to the side and then up.
 */
private val sideArmBalance = run {
    val top = plank(0.62f)
    // Still a plank, the free hand held out to the side at shoulder height.
    val out = plank(
        0.62f,
        arms = { side, _ -> if (side > 0) Arm(V(0.29f, PALM, 0.47f), V(0.8f, 0.25f, -0.7f), Grip.FLOOR, V(0.15f, 0f, 1f)) else Arm(V(-0.85f, 0.62f, 0.45f), V(0f, -1f, -0.3f), Grip.FIST, V(-1f, 0f, 0f)) },
    )
    val neck = V(0f, 0.8f, 0.384f)
    val hip = V(0f, 0.48f, 0f)
    val way = (neck - hip).unit()
    val side = Body(
        neck, hip, V(-1f, 0f, 0f), neck + way * 0.2f + V(0f, 0.02f, 0f),
        arms = { s, shoulder ->
            // The side that is down (+1 for a body facing -x) holds the body up on a straight arm.
            if (s > 0) Arm(V(-0.04f, PALM, 0.49f), V(1f, 0f, 0f), Grip.FLOOR, V(-1f, 0f, 0f))
            else Arm(shoulder + V(0f, 0.6f, 0.03f), V(0.5f, 0.3f, -1f), Grip.FIST, V(0f, 1f, 0f))
        },
        legs = { s, _ ->
            if (s > 0) Leg(V(0f, 0.09f, TOES), V(-1f, 0f, 0f), V(-0.09f, -0.02f, 0f))
            else Leg(V(-0.2f, 0.09f, TOES + 0.05f), V(-1f, 0.5f, 0.3f), V(-0.09f, -0.02f, 0f))
        },
    )
    x3Floor(ISO, 7f, x3BothSides(listOf(0f to top, 0.1f to out, 0.26f to side, 0.72f to side, 0.86f to out, 0.96f to top)), zoom = 3.7f, start = 1.4f)
}

/** On one leg, the body tipped forward level with the floor, the other leg out behind and the arms ahead. */
private val warrior3 = run {
    fun at(t: Float): Body = upright(
        V(0.09f, 0.88f, 0f), lean = 88f * t,
        arms = arms(V(0.05f, mix(-1f, 0.05f, t), mix(0.1f, 1f, t)), V(0.03f, mix(-1f, 0.05f, t), mix(0.1f, 1f, t)), grip = Grip.FIST),
        legs = legs(foot(0.09f, 0f, 0.05f), Leg(V(-0.09f, mix(0.08f, 0.88f, t), mix(0f, -0.8f, t)), V(0f, -1f, 0.2f), V(0f, mix(-0.03f, -0.1f, t), -0.03f))),
    )
    x3Stand(ISO + Muscle.BACK, 7f, x3BothSides(listOf(0f to at(0f), 0.3f to at(1f), 0.75f to at(1f), 0.92f to at(0f))), start = 1.0f, swing = 1.0f)
}

/** On hands and knees. */
internal fun quadruped(armLift: Float = 0f, legLift: Float = 0f, side: Float = 1f): Body {
    val hip = V(0f, 0.52f, -0.2f)
    val neck = hip + V(0f, 0.02f, TORSO)
    return Body(
        neck, hip, V(0f, -1f, 0f), neck + V(0f, 0.04f, 0.19f),
        arms = { s, shoulder ->
            if (s == side && armLift > 0f) Arm(mix(V(s * 0.18f, PALM, 0.32f), V(s * 0.05f, 0.58f, 0.95f), armLift), V(s * 0.3f, 0.2f, -1f), Grip.FIST, V(0f, 0f, 1f))
            else Arm(V(s * 0.18f, PALM, 0.32f), V(s * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(s * 0.1f, 0f, 1f))
        },
        legs = { s, _ ->
            if (s == -side && legLift > 0f) Leg(mix(V(s * 0.1f, 0.07f, -0.6f), V(s * 0.1f, 0.55f, -0.97f), legLift), V(0f, -1f, 0.3f), V(0f, -0.05f, -0.03f))
            else Leg(V(s * 0.1f, 0.09f, -0.62f), V(0f, -0.05f, 1f), V(0f, -0.06f, -0.08f))
        },
        resting = null,
    )
}

/** On hands and knees with one hand taking the foot of the lifted leg: the knee bent. */
private val boundDog = run {
    fun at(t: Float): Body = quadruped().let { q ->
        Body(
            q.neck, q.hip, q.front, q.head, q.arms,
            legs = { s, joint -> if (s < 0) Leg(mix(V(-0.1f, 0.09f, -0.62f), V(-0.12f, 0.72f, -0.4f), t), V(0f, mix(-0.05f, -1f, t), 0.3f), V(0f, -0.05f, -0.03f)) else q.legs(s, joint) },
        )
    }
    x3Floor(ISO, 7f, x3BothSides(listOf(0f to at(0f), 0.3f to at(1f), 0.75f to at(1f), 0.92f to at(0f))), start = 1.2f)
}

/** Standing on one leg, the other raised in front and held by the hand, then straightened. */
private val innerBalance = run {
    fun at(t: Float, ext: Float): Body = upright(
        V(0.09f, 0.88f, 0f),
        arms = each(arms(V(0.1f, -0.6f, 0.7f), V(0.05f, -0.5f, 0.8f), grip = Grip.FIST), arms(V(0.2f, -0.2f, 0.9f), V(0.1f, -0.1f, 1f), grip = Grip.FIST)),
        legs = legs(foot(0.09f, 0f, 0.05f), Leg(V(-0.09f, mix(0.08f, mix(0.55f, 0.85f, ext), t), mix(0f, mix(0.3f, 0.8f, ext), t)), V(0f, 0.8f, 1f), V(0f, mix(-0.03f, 0.05f, t), 0.07f))),
    )
    x3Stand(ISO, 7f, x3BothSides(listOf(0f to at(0f, 0f), 0.2f to at(1f, 0f), 0.45f to at(1f, 1f), 0.75f to at(1f, 1f), 0.92f to at(0f, 0f))), start = 1.0f, swing = 1.0f)
}

/** On hands and knees, the opposite arm and leg reaching out and held level. */
private val boundDogLegLift = run {
    x3Floor(ISO + Muscle.BACK, 7f, x3BothSides(listOf(0f to quadruped(), 0.3f to quadruped(1f, 1f, 1f), 0.75f to quadruped(1f, 1f, 1f), 0.92f to quadruped())), start = 1.2f)
}

/** In a down dog, one leg lifted high and opened out to the side. */
private val moonDog = run {
    fun dog(open: Float): Body {
        val hip = V(0f, 0.75f, -0.1f)
        val up = V(0f, -0.6f, 0.8f)
        val neck = hip + up * TORSO
        return Body(
            neck, hip, V(0f, -0.8f, -0.6f), neck + V(0f, -0.15f, 0.12f),
            arms = { s, _ -> Arm(V(s * 0.25f, PALM, 0.62f), V(s * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(s * 0.15f, 0f, 1f)) },
            legs = { s, _ ->
                if (s > 0) Leg(mix(V(0.1f, 0.13f, -0.55f), V(0.55f, 1.0f, -0.25f), open), V(0f, 0.5f, 1f), V(0f, -0.05f, 0.03f))
                else Leg(V(-0.1f, 0.13f, -0.55f), V(0f, 0.5f, 1f), V(0f, -0.09f, 0.03f))
            },
        )
    }
    x3Floor(ISO + X3_PUSH, 7f, x3BothSides(listOf(0f to dog(0f), 0.3f to dog(1f), 0.75f to dog(1f), 0.92f to dog(0f))), start = 1.2f)
}

internal val x3IsometrixScenes: Map<String, Scene> = mapOf(
    "Plank, Arm Reach" to plankArmReach,
    "Standing Leg Extension" to standingLegExtension,
    "Plank Arm, Leg Lift" to plankArmLegLift,
    "Chair Leg Lift" to chairLegLift,
    "Forearm Side Balance" to forearmSideBalance,
    "Royal Dancer" to royalDancer,
    "One Arm Sphinx" to oneArmSphinx,
    "Tree Pose" to treePose,
    "Side Arm Balance" to sideArmBalance,
    "Warrior 3" to warrior3,
    "Bound Dog" to boundDog,
    "Inner Balance" to innerBalance,
    "Bound Dog Leg Lift" to boundDogLegLift,
    "Moon Dog" to moonDog,
)
