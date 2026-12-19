package app.noventa

/* P90X3 Pilates X: mat work on the back, the belly and the side. The figure looks towards +z when upright; lying on the back the head is at -z. */

private val MAT = X3_CORE + X3_LEGS

/** On the back, the head and shoulders curled up by [curl] (0 flat, 1 high), the arms and legs as given. */
private fun lying(curl: Float, hipUp: Float = 0f, arms: (Float, V) -> Arm, legs: (Float, V) -> Leg): Body {
    val hip = V(0f, 0.13f + hipUp, 0f)
    val up = V(0f, mix(-hipUp * 0.6f, 0.8f, curl), -1f).unit()
    val neck = hip + up * TORSO
    return Body(neck, hip, V(0f, 1f, 0f), neck + up * 0.2f + V(0f, 0.02f, 0f), arms, legs)
}

private fun beside(y: Float = 0.15f, z: Float = 0.1f): (Float, V) -> Arm = { s, _ -> Arm(V(s * 0.25f, y, z), V(s * 0.5f, -0.2f, 0.3f), Grip.FIST, V(0f, 0f, 1f)) }
private fun behindHead(): (Float, V) -> Arm = { s, sh -> Arm(V(s * 0.1f, sh.y + 0.14f, sh.z - 0.1f), V(s, 0.3f, 0.4f), Grip.FIST, V(0f, 0f, -1f)) }
private fun straightUp(s: Float, a: Float = 0.58f, b: Float = 0.6f) = Leg(V(s * 0.08f, 0.13f + a, b), V(0f, 0.3f, 1f), V(0f, 0.05f, 0.08f))
private fun outLow(s: Float) = Leg(V(s * 0.08f, 0.35f, 0.74f), V(0f, 1f, 0f), V(0f, 0.05f, 0.08f))
private fun tucked(s: Float, pull: Float = 1f) = Leg(mix(V(s * 0.1f, 0.35f, 0.74f), V(s * 0.12f, 0.6f, 0.3f), pull), V(0f, 1f, 0.3f), V(0f, 0.05f, 0.08f))

private val hundreds = run {
    fun at(p: Float) = lying(0.6f, arms = beside(0.14f + 0.1f * p, 0.1f), legs = { s, _ -> straightUp(s) })
    x3Floor(MAT, 0.8f, evenly(at(0f), at(1f)), start = 1.0f)
}

private val singleLegStretch = run {
    fun at(left: Boolean): Body = lying(
        0.7f,
        arms = { s, sh -> Arm(V(s * 0.12f, 0.6f, 0.35f), V(s * 0.6f, 0.1f, 0.2f), Grip.FIST, V(0f, 0f, 1f)) },
        legs = { s, _ -> if ((s > 0) == left) tucked(s) else Leg(V(s * 0.08f, 0.55f, 0.6f), V(0f, 0.3f, 1f), V(0f, 0.05f, 0.08f)) },
    )
    x3Floor(MAT, 3f, evenly(at(true), at(false)), start = 1.0f)
}

private val doubleLegStretch = run {
    val close = lying(0.7f, arms = { s, _ -> Arm(V(s * 0.12f, 0.6f, 0.3f), V(s * 0.6f, 0.1f, 0.2f), Grip.FIST, V(0f, 0f, 1f)) }, legs = { s, _ -> tucked(s) })
    val open = lying(0.6f, arms = { s, _ -> Arm(V(s * 0.1f, 0.75f, -0.75f), V(s * 0.4f, 0.1f, 0.5f), Grip.FIST, V(0f, 0f, -1f)) }, legs = { s, _ -> Leg(V(s * 0.08f, 0.5f, 0.64f), V(0f, 0.3f, 1f), V(0f, 0.05f, 0.08f)) })
    x3Floor(MAT, 4f, evenly(close, open), start = 1.0f)
}

internal fun bridge(left: Float, right: Float) = lying(
    0f, hipUp = 0.4f, arms = beside(0.12f, -0.2f),
    legs = { s, _ -> val up = if (s > 0) left else right
        Leg(mix(V(s * 0.12f, 0.09f, 0.5f), V(s * 0.08f, 1.3f, 0.2f), up), V(0f, mix(1f, 0.3f, up), 1f), V(0f, mix(-0.03f, 0.05f, up), 0.08f)) },
)

private val petersBridge = run { x3Floor(MAT, 6f, evenly(bridge(0f, 0f), bridge(1f, 0f), bridge(0f, 0f), bridge(0f, 1f)), start = 1.0f) }
private val bridgeLifts = run { x3Floor(MAT, 4f, x3BothSides(listOf(0f to bridge(0f, 0f), 0.2f to bridge(0f, 0f), 0.4f to bridge(1f, 0f), 0.7f to bridge(1f, 0f), 0.9f to bridge(0f, 0f))), start = 1.0f) }

private fun vShape(rock: Float): Body {
    // the seat on the floor, the trunk and legs up in a V; rocking moves the seat back and forth
    val hip = V(0f, 0.12f, 0.1f * rock)
    val up = V(0f, 0.7f, -0.7f + 0.3f * rock).unit()
    val neck = hip + up * TORSO
    return Body(
        neck, hip, V(0f, 0.7f, 0.7f), neck + up * 0.2f,
        arms = { s, _ -> Arm(V(s * 0.12f, 0.62f + 0.05f * rock, 0.65f), V(s * 0.3f, 0.1f, -0.1f), Grip.FIST, V(0f, 0f, 1f)) },
        legs = { s, _ -> Leg(V(s * 0.08f, 0.7f, 0.5f), V(0f, 0.2f, 1f), V(0f, 0.05f, 0.08f)) },
    )
}

private val teaser = run { x3Floor(MAT, 5f, listOf(0f to lying(0f, arms = { s, _ -> Arm(V(s * 0.1f, 0.2f, -0.9f), V(s * 0.3f, 0.2f, 0.3f), Grip.FIST, V(0f, 0f, -1f)) }, legs = { s, _ -> outLow(s) }), 0.35f to vShape(0f), 0.65f to vShape(0f), 0.9f to lying(0f, arms = beside(), legs = { s, _ -> outLow(s) })), start = 1.0f) }
private val vRocker = run { x3Floor(MAT, 3f, evenly(vShape(-1f), vShape(0f), vShape(1f), vShape(0f)), start = 1.0f) }

private val scissorBall = run {
    fun at(left: Boolean): Body = lying(
        0.5f, arms = { s, _ -> Arm(V(s * 0.1f, 0.6f, 0.2f), V(s * 0.4f, 0.1f, 0.2f), Grip.FIST, V(0f, 0f, 1f)) },
        legs = { s, _ -> if ((s > 0) == left) straightUp(s, 0.7f, 0.3f) else outLow(s) },
    )
    x3Floor(MAT, 2.4f, evenly(at(true), at(false)), start = 1.0f)
}

private val bicycle = run {
    fun at(left: Boolean): Body = lying(
        0.8f, arms = behindHead(),
        legs = { s, _ -> if ((s > 0) == left) Leg(V(s * 0.12f, 0.6f, 0.3f), V(0f, 1f, 0.3f), V(0f, 0.05f, 0.08f)) else Leg(V(s * 0.08f, 0.45f, 0.7f), V(0f, 0.3f, 1f), V(0f, 0.05f, 0.08f)) },
    )
    x3Floor(MAT, 2.4f, evenly(at(true), at(false)), start = 1.0f)
}

private fun prone(chest: Float, legLift: (Float) -> Float = { 0f }, armLift: (Float) -> Float = { 0f }, reachAhead: Boolean = false, bentLeg: Int = 0): Body = x3Prone(
    arms = { s, sh ->
        val lift = armLift(s)
        if (reachAhead) Arm(V(s * 0.12f, 0.1f + 0.25f * lift, 0.95f), V(s * 0.3f, 0.2f, -1f), Grip.FIST, V(0f, 0f, 1f))
        else Arm(V(s * 0.25f, 0.25f * chest + 0.05f, -0.1f), V(s * 0.5f, 0.2f, 0.3f), Grip.FIST, V(0f, 0f, -1f))
    },
    legs = { s, _ -> val l = legLift(s)
        if (bentLeg == s.toInt() && l > 0f) Leg(V(s * 0.1f, 0.13f + 0.1f * l, -0.2f), V(0f, 1f, 0.3f), V(0f, 0.05f, -0.08f))
        else Leg(V(s * 0.1f, 0.09f + 0.3f * l, -0.8f + 0.02f * l), V(0f, 1f, 0f), V(0f, 0.02f, -0.08f)) },
    chest = chest,
)

private val floatingCobra = run { x3Floor(MAT + Muscle.BACK, 5f, listOf(0f to prone(0f), 0.3f to prone(1f, { 1f }, { 1f }), 0.7f to prone(1f, { 1f }, { 1f }), 0.9f to prone(0f)), start = 1.2f) }

private fun swim(leftArm: Boolean) = prone(0.6f, { s -> if ((s > 0) != leftArm) 1f else 0f }, { s -> if ((s > 0) == leftArm) 1f else 0f }, reachAhead = true)
private val swimmer = run { x3Floor(MAT + Muscle.BACK, 1.6f, evenly(swim(true), swim(false)), start = 1.2f) }
private val flutter = run { x3Floor(MAT, 1.2f, evenly(prone(0.5f, { s -> if (s > 0) 1f else 0f }), prone(0.5f, { s -> if (s > 0) 0f else 1f })), start = 1.2f) }
private val badAttitude = run { x3Floor(MAT, 4f, x3BothSides(listOf(0f to prone(0.4f), 0.3f to prone(0.4f, { s -> if (s > 0) 1f else 0f }, bentLeg = 1), 0.7f to prone(0.4f, { s -> if (s > 0) 1f else 0f }, bentLeg = 1), 0.9f to prone(0.4f))), start = 1.2f) }

/** Seated with the legs wide: the body turns and reaches down one leg, then the other. */
private val saw = run {
    fun at(twist: Float, lean: Float): Body = upright(
        V(0f, 0.13f, 0f), lean = lean, twist = twist,
        arms = { s, sh -> if (lean > 10f) Arm(V(-twist.coerceIn(-1f, 1f) * 0f + s * 0.2f + (twist / 45f) * 0.3f, 0.25f, 0.7f), V(s * 0.5f, 0.2f, -0.4f), Grip.FIST, V(0f, 0f, 1f)) else X3_OUT(s, sh) },
        legs = { s, _ -> Leg(V(s * 0.45f, 0.09f, 0.68f), V(0f, 1f, 0f), V(0f, 0.09f, 0.03f)) },
    )
    x3Floor(MAT, 6f, x3BothSides(listOf(0f to at(0f, 0f), 0.25f to at(40f, 0f), 0.5f to at(40f, 45f), 0.75f to at(40f, 0f), 0.92f to at(0f, 0f))), start = 1.0f)
}

private val alphabetSoup = run {
    fun at(a: Float): Body = lying(0.2f, arms = beside(0.13f, 0.0f), legs = { s, _ -> Leg(V(s * 0.04f + 0.18f * kotlin.math.sin(a), 0.45f + 0.15f * kotlin.math.cos(a), 0.66f), V(0f, 0.3f, 1f), V(0f, 0.05f, 0.08f)) })
    x3Floor(MAT, 6f, (0 until 6).map { it / 6f to at(it * PI_F / 3f) }, start = 1.0f)
}

private val scissorSidePlank = run {
    fun at(open: Float): Body = sidePlank(1f, V(0.03f, 0.6f, 0f), 0.55f).let { b ->
        b.withLegs { s, j -> val l = b.legs(s, j); if (s > 0) Leg(l.ankle + V(0f, 0.2f * open, 0.35f * open - 0.1f), l.pole, l.toe) else l }
    }
    x3Floor(MAT, 4f, x3BothSides(listOf(0f to at(0f), 0.2f to at(1f), 0.4f to at(-1f), 0.6f to at(1f), 0.8f to at(-1f), 0.95f to at(0f))), start = 1.4f)
}

private val sphinxFlag = run {
    fun at(up: Float): Body = sidePlank(1f, V(0.03f, 0.6f * up, 0f), 0.5f).let { b ->
        b.withLegs { s, j -> val l = b.legs(s, j); if (s > 0) Leg(l.ankle + V(0f, 0.25f * up, 0f), l.pole, l.toe) else l }
    }
    x3Floor(MAT, 5f, x3BothSides(listOf(0f to at(0f), 0.3f to at(1f), 0.7f to at(1f), 0.92f to at(0f))), start = 1.4f)
}

private val clamKiller = run {
    fun at(open: Float): Body = onSide(0f).withLegs { s, _ ->
        Leg(V(0.03f, 0.27f, -0.45f), if (s > 0) V(0.5f, mix(0.3f, 1.2f, open), 0.3f) else V(0.5f, 0f, 0.3f), V(0.09f, 0f, 0f))
    }
    x3Floor(MAT, 3f, x3BothSides(listOf(0f to at(0f), 0.3f to at(1f), 0.55f to at(1f), 0.85f to at(0f))), start = 1.2f)
}

private val tsT = run {
    val top = plank(0.62f)
    x3Floor(MAT + X3_PUSH, 6f, x3BothSides(listOf(0f to top, 0.25f to sidePlank(1f, V(0.03f, 0.6f, 0f)), 0.7f to sidePlank(1f, V(0.03f, 0.6f, 0f)), 0.92f to top)), start = 1.4f)
}

private val scissorRoller = run {
    fun at(curl: Float, left: Boolean): Body = lying(curl, arms = { s, _ -> Arm(V(s * 0.12f, 0.6f, 0.3f), V(s * 0.6f, 0.1f, 0.2f), Grip.FIST, V(0f, 0f, 1f)) }, legs = { s, _ -> if ((s > 0) == left) straightUp(s, 0.7f, 0.3f) else outLow(s) })
    x3Floor(MAT, 4f, evenly(at(0.2f, true), at(0.9f, false), at(0.2f, false), at(0.9f, true)), start = 1.0f)
}

private val pretzel = run {
    fun at(t: Float): Body = onSide(0f).withLegs { s, _ ->
        if (s > 0) Leg(mix(V(0.02f, 0.27f, -0.75f), V(0.05f, 0.3f, -0.3f), t), V(-0.5f, 0.3f, 1f), V(0.09f, 0f, 0f))
        else Leg(mix(V(0f, 0.1f, -0.8f), V(0.2f, 0.12f, -0.45f), t), V(1f, 0.1f, 0.3f), V(0.09f, 0f, 0f))
    }
    x3Floor(MAT, 6f, x3BothSides(listOf(0f to at(0f), 0.3f to at(1f), 0.7f to at(1f), 0.92f to at(0f))), start = 1.2f)
}

internal val x3PilatesScenes: Map<String, Scene> = mapOf(
    "Hundreds" to hundreds, "Single Leg Stretch" to singleLegStretch, "Double Leg Stretch" to doubleLegStretch,
    "Peter's Bridge" to petersBridge, "Teaser" to teaser, "V Rocker" to vRocker, "Bridge Lifts" to bridgeLifts,
    "Scissor Ball" to scissorBall, "Bicycle" to bicycle, "Floating Cobra" to floatingCobra, "The Swimmer" to swimmer,
    "The Flutter" to flutter, "The Bad Attitude" to badAttitude, "Saw" to saw, "Alphabet Soup" to alphabetSoup,
    "Scissor Side Plank" to scissorSidePlank, "Sphinx Flag" to sphinxFlag, "Clam Killer" to clamKiller, "T's T" to tsT,
    "Scissor Roller" to scissorRoller, "The Pretzel" to pretzel,
)
