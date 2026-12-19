package app.noventa

/* P90X3 MMX: striking combinations, done on the left then the right. The fighter stands with the left side forward and the right foot behind. */

private val G = fighter()
private val jab = fighter(Strike.JAB, Strike.GUARD, -22f)
private val cross = fighter(Strike.GUARD, Strike.JAB, 12f, sink = 0.14f)
private val leadHook = fighter(Strike.HOOK, Strike.GUARD, -8f, sink = 0.14f)
private val rearHook = fighter(Strike.GUARD, Strike.HOOK, 18f, sink = 0.14f)
private val leadUppercut = fighter(Strike.UPPERCUT, Strike.GUARD, -18f, sink = 0.24f)
private val rearUppercut = fighter(Strike.GUARD, Strike.UPPERCUT, 12f, sink = 0.24f)
private val hookElbow = fighter(Strike.ELBOW, Strike.GUARD, -4f, sink = 0.14f)
private val downElbow = fighter(Strike.ELBOW_DOWN, Strike.GUARD, -20f, sink = 0.3f, lean = 20f)
private val overTheTop = fighter(Strike.GUARD, Strike.ELBOW_DOWN, 20f, sink = 0.26f, lean = 14f)
private val upperElbow = fighter(Strike.UPPERCUT, Strike.GUARD, -14f, sink = 0.2f)
private val backElbow = fighter(Strike.GUARD, Strike.ELBOW, 40f, sink = 0.12f)
private val frontKnee = fighter(Strike.GUARD, Strike.GUARD, -30f, leftKick = Foot.KNEE, sink = 0.04f, lean = 12f)
private val backKnee = fighter(Strike.GUARD, Strike.GUARD, -10f, kick = Foot.KNEE, sink = 0.04f, lean = 12f)
private val snapKick = fighter(Strike.GUARD, Strike.GUARD, -30f, kick = Foot.SNAP, sink = 0.02f, lean = -6f)
private val leadSnap = fighter(Strike.GUARD, Strike.GUARD, -30f, leftKick = Foot.SNAP, sink = 0.02f, lean = -6f)
private val pushKick = fighter(Strike.GUARD, Strike.GUARD, -30f, leftKick = Foot.PUSH, sink = 0.02f, lean = -12f)
private val crescent = fighter(Strike.GUARD, Strike.GUARD, -20f, kick = Foot.CRESCENT, sink = 0.02f, lean = -4f)
private val backKick = fighter(Strike.GUARD, Strike.GUARD, 80f, kick = Foot.BACK, sink = 0.02f, lean = 55f)
private val legCheck = fighter(Strike.GUARD, Strike.GUARD, -30f, leftKick = Foot.CHECK, sink = 0.04f)

private val powerKnee = fighter(Strike.UPPERCUT, Strike.UPPERCUT, 0f, leftKick = Foot.KNEE, sink = 0.04f, lean = 20f)

private val lowPlank = plank(0.3f).withLegs { side, _ -> Leg(V(side * 0.09f, 0.13f, TOES - 0.2f), V(0f, 0.5f, 1f), V(0f, -0.09f, 0.03f)) }
private val sprawlBody = lowPlank
private val crouch = upright(
    V(0f, 0.5f, -0.28f), lean = 70f,
    arms = { side, _ -> Arm(V(side * 0.22f, PALM, 0.34f), V(side, 0.2f, -0.3f), Grip.FLOOR, V(side * 0.15f, 0f, 1f)) },
    legs = { side, _ -> tiptoe(side * 0.12f, -0.1f, 0.06f) },
)
private val superman = upright(
    V(0f, 1.0f, 0.15f), lean = 18f,
    arms = each(arms(V(0.2f, -0.7f, -0.5f), V(0.1f, -0.9f, -0.2f), grip = Grip.FIST), arms(V(0.1f, 0.05f, 1f), V(0.05f, 0.05f, 1f), grip = Grip.FIST)),
    legs = { side, _ -> if (side > 0) x3Dangle(0.1f, 0.35f, 0.15f, V(0f, 0.8f, 1f)) else x3Dangle(-0.1f, 0.5f, -0.55f, V(0f, 0.1f, 1f)) },
)
private val gladiator = upright(V(0f, 0.7f, 0f), arms = arms(V(0.7f, 0.5f, 0f), V(0.2f, 1f, 0f), grip = Grip.FIST), legs = feet(0.3f, 0f, 0.5f))

/** The moves one after the other, back to the guard between, done on the left and then on the right. */
private fun moves(vararg steps: Body): Scene {
    val keys = listOf(G) + steps.flatMap { listOf(it, G) }
    val timed = keys.mapIndexed { i, b -> i / keys.size.toFloat() to b }
    return fight(steps.size * 2.2f + 1f, x3BothSides(timed))
}

internal val x3MmxScenes: Map<String, Scene> = mapOf(
    "High and Low Jab / Cross" to moves(jab, cross, crouch.withArms(G.arms), cross),
    "Hook / Uppercut / Front Knee" to moves(leadHook, rearUppercut, frontKnee),
    "Triple Jab / Cross / Back Knee" to moves(jab, jab, jab, cross, backKnee),
    "Hook Elbow / Down Elbow" to moves(hookElbow, downElbow),
    "Jab / Over Top Elbow / Crescent Kick" to moves(jab, overTheTop, crescent),
    "Superman Punch / Scramble / Sprawl" to moves(superman, crouch, sprawlBody),
    "Lead Uppercut / Hook Elbow / Snap Kick" to moves(leadUppercut, hookElbow, snapKick),
    "Sprawl / Power Knees / Hook & Upper Elbow" to moves(sprawlBody, powerKnee, backKnee, leadHook, upperElbow),
    "Upper Back Elbow / Hook Elbow / Back Kick" to moves(upperElbow, backElbow, backKick),
    "Jab / Cross / Sprawl / Hook / Uppercut / Sprawl" to moves(jab, cross, sprawlBody, leadHook, rearUppercut, sprawlBody),
    "Push Kick / Snap Kick" to moves(pushKick, leadSnap),
    "Hook / Uppercut / Hook / Uppercut / Sprawl" to moves(leadHook, rearUppercut, rearHook, leadUppercut, sprawlBody),
    "Front Leg Check / Snap Kick / Superman Punch" to moves(legCheck, snapKick, superman),
    "Jab / Cross / Sprawl / Scramble" to moves(jab, cross, sprawlBody, crouch),
    "Jab / Cross / Hook Elbow / Over Top Elbow" to moves(jab, cross, hookElbow, overTheTop),
    "Gladiator / Sprawl / Jab / Cross / Hook / Uppercut" to moves(gladiator, sprawlBody, jab, cross, leadHook, rearUppercut),
)
