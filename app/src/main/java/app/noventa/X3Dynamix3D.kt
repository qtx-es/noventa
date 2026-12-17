package app.noventa

/* P90X3 Dynamix: moving stretches and mobility, on the floor and standing. The figure looks towards +z. */

private val MOBILITY = X3_CORE + X3_LEGS

private fun asideArm(side: Float, shoulder: V, z: Float = 0f) = Arm(V(side * 0.3f, PALM, shoulder.z + z), V(side * 0.5f, 0.2f, -1f), Grip.FLOOR, V(side * 0.1f, 0f, 1f))

/** Lying on the side with the top leg raised straight out and lowered. */
internal fun onSide(topLeg: Float, bottomLeg: Float = 0f, bent: Float = 0f): Body {
    val hip = V(0f, 0.24f, 0f)
    val neck = hip + V(0f, 0.025f, TORSO)
    return Body(
        neck, hip, V(1f, 0f, 0f), neck + V(0f, 0.04f, 0.19f),
        arms = { s, shoulder -> if (s < 0) Arm(V(0.12f, PALM, shoulder.z + 0.2f), V(0.5f, 0.3f, -1f), Grip.FLOOR, V(1f, 0f, 0f)) else Arm(V(0.1f, 0.3f, shoulder.z + 0.4f), V(0f, 0.3f, -1f), Grip.FIST, V(0f, 0f, 1f)) },
        legs = { s, _ ->
            if (s > 0) {
                val rest = V(0.02f, 0.27f, -0.75f)
                val raised = V(0.05f, 0.6f, -0.62f)
                val knee = V(0.05f, 0.5f, -0.3f)
                Leg(mix(mix(rest, raised, topLeg), knee, bent), V(1f, 0.3f, 0.3f), V(0.09f, 0f, 0f))
            } else Leg(mix(V(0f, 0.1f, -0.8f), V(0f, 0.45f, -0.75f), bottomLeg), V(1f, 0f, 0f), V(0.09f, 0f, 0f))
        },
    )
}

private val legLift = run { x3Floor(MOBILITY, 4f, x3BothSides(listOf(0f to onSide(0f), 0.35f to onSide(1f), 0.55f to onSide(1f), 0.9f to onSide(0f))), start = 1.2f) }
private val adductorLift = run { x3Floor(MOBILITY, 4f, x3BothSides(listOf(0f to onSide(0f), 0.35f to onSide(0f, 1f), 0.55f to onSide(0f, 1f), 0.9f to onSide(0f))), start = 1.2f) }
private val gluteLift = run { x3Floor(MOBILITY, 4.5f, x3BothSides(listOf(0f to onSide(0f, 0f, 1f), 0.35f to onSide(0.6f, 0f, 1f), 0.6f to onSide(0.6f, 0f, 1f), 0.9f to onSide(0f, 0f, 1f))), start = 1.2f) }

/**
 * Lying on the side propped on the straight lower arm, the top hand on the belly. The top leg lifts straight, draws the knee
 * up in front of the chest, steps the foot down on the floor in front of the lower leg and slides back.
 */
private val horseStep = run {
    fun at(ankle: V, pole: V): Body {
        val hip = V(0f, 0.24f, 0f)
        val neck = hip + V(0f, 0.3f, 0.4f)
        return Body(
            neck, hip, V(1f, 0f, 0f), neck + V(0.03f, 0.1f, 0.17f),
            arms = { s, _ ->
                if (s < 0) Arm(V(0.3f, PALM, 0.85f), V(-1f, 0.3f, 0f), Grip.FLOOR, V(0f, 0f, 1f))
                else Arm(V(0.15f, 0.42f, 0.1f), V(1f, 0.5f, 0f), Grip.FIST, V(0f, 0f, 1f))
            },
            legs = { s, _ ->
                if (s > 0) Leg(ankle, pole, V(0.09f, 0f, 0f))
                else Leg(V(0.05f, 0.1f, -0.78f), V(1f, 0f, 0f), V(0.09f, 0f, 0f))
            },
        )
    }
    val rest = at(V(0.05f, 0.2f, -0.78f), V(1f, 0.3f, 0.3f))
    val lift = at(V(0.3f, 0.55f, -0.65f), V(1f, 0.3f, 0.3f))
    val tuck = at(V(0.12f, 0.35f, -0.28f), V(1f, 0.4f, 0.8f))
    val step = at(V(0.4f, 0.09f, -0.25f), V(1f, 0.5f, 0.5f))
    val slide = at(V(0.25f, 0.15f, -0.55f), V(1f, 0.4f, 0.4f))
    x3Floor(MOBILITY, 3.5f, x3BothSides(listOf(0f to rest, 0.18f to lift, 0.4f to tuck, 0.58f to step, 0.74f to slide, 0.9f to rest)), start = 1.2f)
}

private val forearmPlank = run {
    x3Floor(X3_CORE, 4f, evenly(plank(0.37f, arms = { s, sh -> Arm(V(s * 0.2f, PALM, sh.z + 0.31f), V(s * 0.05f, -0.5f, -1f), Grip.FLOOR, V(0f, 0f, 1f)) }), plank(0.4f, arms = { s, sh -> Arm(V(s * 0.2f, PALM, sh.z + 0.31f), V(s * 0.05f, -0.5f, -1f), Grip.FLOOR, V(0f, 0f, 1f)) })), start = 1.2f)
}

/** Face down, one leg bent and swung over the back to the opposite side while the arms stay out. */
private val scorpion = run {
    fun at(t: Float): Body = x3Prone(
        arms = { s, sh -> Arm(V(s * 0.7f, PALM, sh.z + 0.05f), V(s * 0.5f, 0.1f, -0.2f), Grip.FLOOR, V(s, 0f, 0.2f)) },
        legs = { s, _ -> if (s > 0) Leg(mix(V(0.1f, 0.09f, -0.9f), V(-0.55f, 0.3f, -0.35f), t), V(0f, 0f, 1f), V(0f, -0.05f, -0.08f)) else Leg(V(-0.1f, 0.09f, -0.9f), V(0f, 1f, 0f), V(0f, -0.05f, -0.08f)) },
    )
    x3Floor(MOBILITY, 5f, x3BothSides(listOf(0f to at(0f), 0.35f to at(1f), 0.6f to at(1f), 0.9f to at(0f))), start = 1.2f)
}

/** Standing, one arm drawn across the chest by the other. */
private val shoulderStretch = run {
    fun at(t: Float) = upright(
        V(0f, 0.89f, 0f), arms = each(arms(V(mix(0.1f, -0.5f, t), mix(-1f, 0.1f, t), mix(0f, 0.9f, t)), V(mix(0.05f, -0.6f, t), mix(-1f, 0.1f, t), mix(0f, 0.8f, t)), grip = Grip.FIST), arms(V(mix(0.1f, -0.3f, t), mix(-1f, 0.1f, t), mix(0f, 0.9f, t)), V(mix(0.05f, 0.5f, t), mix(-1f, 0.2f, t), mix(0f, 0.6f, t)), grip = Grip.FIST)),
        legs = feet(0.12f),
    )
    x3Stand(setOf(Muscle.SHOULDERS), 5f, x3BothSides(listOf(0f to at(0f), 0.3f to at(1f), 0.7f to at(1f), 0.9f to at(0f))), start = 0.5f)
}

/** On the back with one leg straight up held in both hands. */
private val hamHipRocker = run {
    fun at(t: Float): Body = x3Supine(
        arms = { s, _ -> Arm(V(s * 0.1f, mix(0.12f, 0.8f, t), mix(0.1f, 0.55f, t)), V(s * 0.5f, 0.2f, 0.2f), Grip.FIST, V(0f, 0f, 1f)) },
        legs = { s, _ -> if (s > 0) Leg(mix(V(0.1f, 0.09f, 0.8f), V(0.08f, 0.8f, 0.2f), t), V(0f, 1f, 0f), V(0f, 0.05f, 0.08f)) else x3Flat(-1f) },
    )
    x3Floor(MOBILITY, 5f, x3BothSides(listOf(0f to at(0f), 0.3f to at(1f), 0.7f to at(1f), 0.9f to at(0f))), start = 1.2f)
}

/** From a deep squat with the hands inside the feet, the hips raising up and sinking again. */
private val groiners = run {
    fun at(up: Float): Body = upright(
        V(0f, mix(0.42f, 0.6f, up), mix(-0.3f, -0.05f, up)), lean = mix(55f, 70f, up),
        arms = { s, _ -> Arm(V(s * 0.15f, PALM, 0.28f), V(s * 0.6f, 0.2f, -1f), Grip.FLOOR, V(s * 0.1f, 0f, 1f)) },
        legs = { s, _ -> foot(s * 0.32f, 0.1f, 0.6f) },
    )
    x3Floor(MOBILITY, 5f, evenly(at(0f), at(1f), at(0f)), start = 0.9f).let { it }
}

/** The pigeon: one leg folded in front, the other stretched out behind, the body folded over. */
private val pigeon = run {
    fun at(fold: Float): Body {
        val hip = V(0f, 0.22f, 0f)
        val up = V(0f, mix(0.8f, 0.15f, fold), mix(0.6f, 1f, fold)).unit()
        val neck = hip + up * TORSO
        return Body(
            neck, hip, V(0f, -up.z, up.y), neck + up * 0.2f,
            arms = { s, _ -> Arm(V(s * 0.2f, PALM, mix(0.35f, 0.9f, fold)), V(s * 0.6f, 0.2f, -1f), Grip.FLOOR, V(0f, 0f, 1f)) },
            legs = { s, _ -> if (s > 0) Leg(V(-0.2f, 0.09f, 0.4f), V(1f, 0.4f, 0.3f), V(0.07f, -0.03f, 0f)) else Leg(V(-0.1f, 0.09f, -0.82f), V(0f, 1f, 0f), V(0f, -0.05f, -0.08f)) },
        )
    }
    x3Floor(MOBILITY, 6f, x3BothSides(listOf(0f to at(0f), 0.3f to at(1f), 0.75f to at(1f), 0.92f to at(0f))), start = 1.0f)
}

/** A lunge with the hands on the floor, a push-up there, and back up. */
private val lungePushUps = run {
    fun at(low: Float): Body = upright(
        V(0f, mix(0.55f, 0.4f, low), -0.05f), lean = mix(60f, 70f, low),
        arms = { s, sh -> Arm(V(s * 0.22f, PALM, 0.4f), V(s * 0.8f, 0.2f, -0.7f), Grip.FLOOR, V(s * 0.1f, 0f, 1f)) },
        legs = { s, _ -> if (s > 0) foot(0.15f, 0.35f, 0.3f) else x3Rear(-0.1f, -0.75f, 0.1f) },
    )
    x3Floor(MOBILITY + X3_PUSH, 5f, x3BothSides(listOf(0f to at(0f), 0.2f to at(1f), 0.4f to at(0f), 0.6f to at(1f), 0.8f to at(0f))), start = 1.0f)
}

/** Wide stance, folded forward with the hands walking to the floor. */
private val polkaStretch = run {
    fun at(fold: Float): Body = upright(
        V(0f, mix(0.89f, 0.75f, fold), mix(0f, -0.2f, fold)), lean = 90f * fold,
        arms = { s, sh -> if (fold > 0.5f) Arm(V(s * 0.3f, PALM, 0.3f), V(s * 0.6f, 0.2f, -1f), Grip.FLOOR, V(0f, 0f, 1f)) else X3_FISTS(s, sh) },
        legs = feet(0.45f, 0f, 0.4f),
    )
    x3Stand(MOBILITY, 6f, listOf(0f to at(0f), 0.3f to at(1f), 0.7f to at(1f), 0.92f to at(0f)), start = 0.7f)
}

/** The same fold, with a reach of one arm to the ceiling, then the other. */
private val polkaPlus = run {
    fun at(twist: Float): Body = upright(
        V(0f, 0.75f, -0.2f), lean = 60f, twist = twist,
        arms = if (twist >= 0f) each(arms(V(0f, 1f, 0f), V(0f, 1f, 0f), grip = Grip.FIST), arms(V(0.2f, -1f, 0.1f), V(0.1f, -1f, 0.1f), grip = Grip.FIST))
        else each(arms(V(0.2f, -1f, 0.1f), V(0.1f, -1f, 0.1f), grip = Grip.FIST), arms(V(0f, 1f, 0f), V(0f, 1f, 0f), grip = Grip.FIST)),
        legs = feet(0.45f, 0f, 0.4f),
    )
    x3Stand(MOBILITY, 6f, x3BothSides(listOf(0f to at(0f), 0.4f to at(60f), 0.7f to at(60f), 0.9f to at(0f))), start = 0.7f)
}

/** On hands and knees, the hips drawn in a circle. */
private val hipCircles = run {
    fun at(angle: Float): Body {
        val hip = V(0.12f * kotlin.math.sin(angle), 0.52f, -0.2f + 0.12f * kotlin.math.cos(angle))
        val neck = V(0f, 0.54f, 0.3f)
        val up = (neck - hip).unit()
        return Body(
            neck, neck - up * TORSO, V(0f, -1f, 0f), neck + V(0f, 0.04f, 0.19f),
            arms = { s, _ -> Arm(V(s * 0.18f, PALM, 0.32f), V(s * 0.8f, 0.25f, -0.7f), Grip.FLOOR, V(s * 0.1f, 0f, 1f)) },
            legs = { s, _ -> Leg(V(s * 0.1f, 0.09f, -0.62f), V(0f, -0.05f, 1f), V(0f, -0.06f, -0.08f)) },
        )
    }
    x3Floor(MOBILITY, 6f, (0 until 6).map { it / 6f to at(it * PI_F / 3f) }, start = 1.2f)
}

/** On the back, both knees drawn up to the chest and held. */
private val doubleKneePulls = run {
    fun at(t: Float): Body = x3Supine(
        arms = { s, _ -> Arm(V(s * 0.12f, mix(0.12f, 0.55f, t), mix(0.1f, 0.4f, t)), V(s * 0.6f, 0.1f, 0.2f), Grip.FIST, V(0f, 0f, 1f)) },
        legs = { s, _ -> Leg(mix(V(s * 0.1f, 0.09f, 0.8f), V(s * 0.12f, 0.45f, 0.1f), t), V(0f, 1f, 0.5f), V(0f, 0.05f, 0.08f)) },
    )
    x3Floor(MOBILITY, 5f, listOf(0f to at(0f), 0.3f to at(1f), 0.75f to at(1f), 0.92f to at(0f)), start = 1.2f)
}

/** A lunge forward and back, the front foot then the back one. */
private val frontToBackLunges = run {
    val keys = listOf(0f to x3Lunge(1f, 0f, X3_FORWARD, 0.05f), 0.25f to x3Lunge(1f, 1f, X3_FORWARD), 0.5f to x3Lunge(1f, 0f, X3_FORWARD, 0.05f), 0.75f to x3Lunge(-1f, 1f, X3_FORWARD))
    x3Stand(X3_LEGS, 6f, x3BothSides(keys), start = 0.9f)
}

/** Face down, both feet held in the hands behind and the chest lifted. */
private val doubleQuadStretch = run {
    fun at(t: Float): Body = x3Prone(
        arms = { s, _ -> Arm(V(s * 0.13f, mix(PALM, 0.3f, t), mix(0.3f, -0.55f, t)), V(s * 0.5f, 0.2f, -0.7f), Grip.FIST, V(0f, 0f, 1f)) },
        legs = { s, _ -> Leg(mix(V(s * 0.1f, 0.09f, -0.8f), V(s * 0.12f, 0.3f, -0.5f), t), V(0f, 1f, 0.3f), V(0f, 0.05f, -0.08f)) },
        chest = t,
    )
    x3Floor(MOBILITY, 6f, listOf(0f to at(0f), 0.3f to at(1f), 0.75f to at(1f), 0.92f to at(0f)), start = 1.2f)
}

/** A long step forward into a low lunge and back, gliding. */
private val glideLunge = run {
    val keys = listOf(0f to x3Lunge(1f, 0f, X3_OVERHEAD, 0.05f), 0.3f to x3Lunge(1f, 1f, X3_OVERHEAD, 0.5f), 0.65f to x3Lunge(1f, 1f, X3_OVERHEAD, 0.5f), 0.9f to x3Lunge(1f, 0f, X3_OVERHEAD, 0.05f))
    x3Stand(X3_LEGS, 5f, x3BothSides(keys), start = 0.9f)
}

/** Walking on the spot with the legs straight out in front, each toe touched by the opposite hand. */
private val tinManZombie = run {
    fun at(left: Boolean): Body = upright(
        V(0f, 0.89f, 0f), arms = if (left) each(arms(V(0.1f, 0f, 1f), V(0.05f, 0f, 1f), grip = Grip.FIST), arms(V(0.1f, 0f, 1f), V(0.05f, 0f, 1f), grip = Grip.FIST)) else X3_FORWARD,
        legs = { s, _ -> if ((s > 0) == left) Leg(V(s * 0.1f, 0.85f, 0.75f), V(0f, 1f, 0f), V(0f, 0.05f, 0.08f)) else foot(s * 0.1f, 0f, 0.1f) },
    )
    x3Stand(X3_LEGS, 3f, evenly(at(true), at(false)), start = 0.6f)
}

/** On the back, an ankle crossed over the other knee, the legs rocked towards the chest. */
private fun figureFour(pull: Float): Body = x3Supine(
    arms = { s, _ -> Arm(V(s * 0.12f, mix(0.12f, 0.5f, pull), mix(0.1f, 0.35f, pull)), V(s * 0.6f, 0.1f, 0.2f), Grip.FIST, V(0f, 0f, 1f)) },
    legs = { s, _ -> if (s > 0) Leg(mix(V(0.1f, 0.09f, 0.8f), V(0.1f, 0.5f, 0.2f), pull), V(0f, 1f, 0.5f), V(0f, 0.05f, 0.08f)) else Leg(mix(V(-0.1f, 0.09f, 0.8f), V(-0.05f, 0.55f, 0.18f), pull), V(-1f, 0.4f, 0.4f), V(0f, 0.05f, 0.08f)) },
)

private val gluteRocker = run { x3Floor(MOBILITY, 5f, x3BothSides(listOf(0f to figureFour(0f), 0.25f to figureFour(1f), 0.45f to figureFour(0.6f), 0.65f to figureFour(1f), 0.9f to figureFour(0f))), start = 1.2f) }
private val doublePigeonPull = run { x3Floor(MOBILITY, 6f, x3BothSides(listOf(0f to figureFour(0f), 0.3f to figureFour(1f), 0.75f to figureFour(1f), 0.92f to figureFour(0f))), start = 1.2f) }

/** On the back with the arms out, the knees dropped over to one side, then the other. */
private val spinalTwist = run {
    fun at(t: Float): Body = x3Supine(
        arms = { s, sh -> Arm(V(s * 0.75f, PALM, sh.z + 0.05f), V(s * 0.5f, 0.1f, 0.2f), Grip.FLOOR, V(s, 0f, 0.2f)) },
        legs = { s, _ -> Leg(mix(V(s * 0.1f, 0.09f, 0.8f), V(0.5f * t + s * 0.05f, mix(0.09f, 0.3f, kotlin.math.abs(t)), 0.2f), kotlin.math.abs(t)), V(t, 0.5f, 0.5f), V(0f, 0.05f, 0.08f)) },
    )
    x3Floor(MOBILITY, 7f, evenly(at(0f), at(1f), at(0f), at(-1f)), start = 1.2f)
}

/** On the back, one leg straight up and drawn to the chest, the other flat, and the legs scissored. */
private val fiferScissorStretch = run {
    fun at(up: Boolean): Body = x3Supine(
        arms = { s, _ -> Arm(V(s * 0.1f, 0.6f, 0.35f), V(s * 0.5f, 0.2f, 0.2f), Grip.FIST, V(0f, 0f, 1f)) },
        legs = { s, _ -> if ((s > 0) == up) Leg(V(s * 0.08f, 0.78f, 0.25f), V(0f, 1f, 0f), V(0f, 0.05f, 0.08f)) else Leg(V(s * 0.08f, 0.3f, 0.78f), V(0f, 1f, 0f), V(0f, 0.05f, 0.08f)) },
    )
    x3Floor(MOBILITY, 3f, evenly(at(true), at(false)), start = 1.2f)
}

/** In a glute bridge, the knees marching up one at a time. */
private val marchingBridge = run {
    fun at(left: Boolean?): Body = x3Supine(
        hipUp = 0.4f,
        legs = { s, _ -> if (left != null && (s > 0) == left) Leg(V(s * 0.12f, 0.7f, 0.15f), V(0f, 1f, 0.5f), V(0f, -0.05f, 0.08f)) else Leg(V(s * 0.12f, 0.09f, 0.5f), V(0f, 1f, 0.3f), V(0f, -0.03f, 0.13f)) },
    )
    x3Floor(MOBILITY, 4f, evenly(at(null), at(true), at(null), at(false)), start = 1.2f)
}

/** On the back, a knee drawn to the chest while the other leg lies flat. */
private val farrthingStretch = run {
    fun at(t: Float): Body = x3Supine(
        arms = { s, _ -> Arm(V(s * 0.12f, mix(0.12f, 0.5f, if (s > 0) t else 0f), mix(0.1f, 0.35f, if (s > 0) t else 0f)), V(s * 0.6f, 0.1f, 0.2f), Grip.FIST, V(0f, 0f, 1f)) },
        legs = { s, _ -> if (s > 0) Leg(mix(V(0.1f, 0.09f, 0.8f), V(0.1f, 0.45f, 0.1f), t), V(0f, 1f, 0.5f), V(0f, 0.05f, 0.08f)) else x3Flat(-1f) },
    )
    x3Floor(MOBILITY, 5f, x3BothSides(listOf(0f to at(0f), 0.3f to at(1f), 0.75f to at(1f), 0.92f to at(0f))), start = 1.2f)
}

/** Lying on the side, the body bent like a banana with the arms and legs reaching to the same side. */
private val sideBanana = run {
    fun at(bend: Float): Body = stretched(PI_F / 2f, 0.24f, 0.3f, 0.9f, 1.1f).let { b ->
        Body(
            b.neck, b.hip, b.front, b.head,
            arms = { s, sh -> b.arms(s, sh).let { Arm(it.hand + V(0f, 0f, 0f) + V(0.45f * bend, 0f, -0.1f * bend), it.pole, it.grip, it.line) } },
            legs = { s, j -> b.legs(s, j).let { Leg(it.ankle + V(0.45f * bend, 0f, 0.1f * bend), it.pole, it.toe) } },
        )
    }
    x3Floor(MOBILITY, 6f, x3BothSides(listOf(0f to at(0f), 0.35f to at(1f), 0.75f to at(1f), 0.92f to at(0f))), start = 1.2f)
}

internal val x3DynamixScenes: Map<String, Scene> = mapOf(
    "Leg Lift" to legLift,
    "Adductor Lift" to adductorLift,
    "Horse Step" to horseStep,
    "Forearm Plank" to forearmPlank,
    "Glute Lift" to gluteLift,
    "Scorpion" to scorpion,
    "Shoulder Stretch" to shoulderStretch,
    "Ham / Hip Rocker" to hamHipRocker,
    "Groiners" to groiners,
    "Pigeon" to pigeon,
    "Lunge Push-Ups" to lungePushUps,
    "Polka Stretch" to polkaStretch,
    "Polka Plus" to polkaPlus,
    "Hip Circles" to hipCircles,
    "Double Knee Pulls" to doubleKneePulls,
    "Front to Back Lunges" to frontToBackLunges,
    "Double Quad Stretch" to doubleQuadStretch,
    "Glide Lunge" to glideLunge,
    "Tin Man Zombie" to tinManZombie,
    "Glute Rocker" to gluteRocker,
    "Double Knee Pull" to doubleKneePulls,
    "Double Pigeon Pull" to doublePigeonPull,
    "Spinal Twist" to spinalTwist,
    "Fifer Scissor Stretch" to fiferScissorStretch,
    "Marching Bridge" to marchingBridge,
    "Farrthing Stretch" to farrthingStretch,
    "Side Banana" to sideBanana,
)
