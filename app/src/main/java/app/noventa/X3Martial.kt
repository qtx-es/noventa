package app.noventa

/*
 * Stand-up fighting for MMX and The Warrior: a guard, punches, elbows, knees, kicks and the sprawl. The figure
 * looks towards +z with its left side forward, as an orthodox fighter stands.
 */

internal val FIGHT_MUSCLES = X3_PUSH + X3_CORE + Muscle.LEGS

private val GUARD = arms(V(0.25f, -0.85f, 0.45f), V(-0.05f, 0.85f, 0.5f), grip = Grip.FIST)
private val STRAIGHT = arms(V(0.1f, -0.05f, 1f), V(0.05f, 0f, 1f), grip = Grip.FIST)
private val HOOK = arms(V(0.95f, 0f, 0.25f), V(-0.6f, 0f, 0.75f), grip = Grip.FIST)
private val UPPERCUT = arms(V(0.1f, -0.45f, 0.85f), V(0.05f, 0.95f, 0.5f), grip = Grip.FIST)
private val ELBOW = arms(V(0.3f, 0f, 1f), V(-0.35f, 0.3f, -0.85f), grip = Grip.FIST)
private val ELBOW_DOWN = arms(V(0.3f, -0.1f, 0.2f), V(0.05f, -1f, 0.4f), grip = Grip.FIST)

/** What an arm does in a fight. */
internal enum class Strike { GUARD, JAB, HOOK, UPPERCUT, ELBOW, ELBOW_DOWN }

private fun Strike.arm() = when (this) {
    Strike.GUARD -> GUARD
    Strike.JAB -> STRAIGHT
    Strike.HOOK -> HOOK
    Strike.UPPERCUT -> UPPERCUT
    Strike.ELBOW -> ELBOW
    Strike.ELBOW_DOWN -> ELBOW_DOWN
}

/** Which leg does what: stays planted, or goes up or out. */
internal enum class Foot { PLANTED, KNEE, SNAP, PUSH, CRESCENT, BACK, CHECK }

/**
 * The fighter's stance with the left arm and the right doing [lead] and [rear], the trunk turned [turn] degrees
 * (negative is the left shoulder ahead), the right leg doing [kick] and sunk [sink] into the knees.
 */
internal fun fighter(lead: Strike = Strike.GUARD, rear: Strike = Strike.GUARD, turn: Float = -30f, kick: Foot = Foot.PLANTED, leftKick: Foot = Foot.PLANTED, sink: Float = 0.1f, lean: Float = 6f): Body {
    val front = 0.26f
    fun leg(side: Float, what: Foot, ahead: Float): Leg = when (what) {
        Foot.PLANTED -> if (side > 0) foot(0.14f, front, 0.1f) else tiptoe(-0.14f, -front, 0.04f, 0.35f).let { Leg(it.ankle, V(0f, 0.1f, 1f), it.toe) }
        Foot.KNEE -> Leg(V(side * 0.1f, 0.55f, 0.25f), V(0f, 0.6f, 1f), V(0f, -0.11f, 0.07f))
        Foot.SNAP -> Leg(V(side * 0.1f, 0.75f, 0.7f), V(0f, 1f, 0.2f), V(0f, -0.1f, 0.05f))
        Foot.PUSH -> Leg(V(side * 0.1f, 0.62f, 0.75f), V(0f, 1f, 0.2f), V(0f, 0.0f, 0.12f))
        Foot.CRESCENT -> Leg(V(side * 0.1f - 0.3f * side, 0.7f, 0.55f), V(0f, 1f, 0.2f), V(0f, -0.1f, 0.05f))
        Foot.BACK -> Leg(V(side * 0.1f, 0.65f, -0.7f), V(0f, -1f, 0.1f), V(0f, -0.1f, -0.03f))
        Foot.CHECK -> Leg(V(side * 0.1f, 0.5f, 0.4f), V(0f, 0.4f, 1f), V(0f, -0.1f, 0.06f))
    }
    return upright(
        V(0f, 0.87f - sink, 0f), lean = lean, twist = turn,
        arms = each(lead.arm(), rear.arm()),
        legs = { side, _ -> leg(side, if (side > 0) leftKick else kick, front) },
    )
}

/** Down from the stance with the legs thrown back, the hips low and the hands on the floor: a sprawl. */
internal fun sprawl(low: Float): Body {
    val plankLow = plank(mix(0.62f, 0.3f, low))
    return plankLow
}

/** A fighting scene: [keys] are bodies spread over [period] seconds, seen from the side first. */
internal fun fight(period: Float, keys: List<Pair<Float, Body>>, muscles: Set<Muscle> = FIGHT_MUSCLES, start: Float = 0.9f) =
    x3Stand(muscles, period, keys, start = start, zoom = 3.7f, swing = 1.0f)

/** A combination, a strike at a time, back to the guard between; done on the left then the right. */
internal fun combo(period: Float, vararg steps: Body): List<Pair<Float, Body>> {
    val rest = fighter()
    val keys = listOf(rest) + steps.flatMap { listOf(it, rest) }
    return keys.mapIndexed { i, b -> i / keys.size.toFloat() to b }
}
