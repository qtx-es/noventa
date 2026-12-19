package app.noventa

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Shoulders & Arms in three dimensions. The arms are posed by the direction of
 * their two bones, and turn about the joints from one pose to the next, so an
 * elbow never folds on the way. The figure looks towards +z; side +1 is its left.
 */

internal val CURL = setOf(Muscle.BICEPS)
internal val KICK = setOf(Muscle.TRICEPS)
internal val RAISE = setOf(Muscle.SHOULDERS)
internal val PUSH_UP = setOf(Muscle.SHOULDERS, Muscle.TRICEPS)

internal val ACROSS = V(1f, 0f, 0f)

/** How far from the body a hanging upper arm and forearm lean. */
internal const val HANG = 0.2f
internal const val FLARE = 0.18f


/** A direction seen from the side: 0 degrees hangs down, 90 points ahead, 180 up. */
internal fun ahead(degrees: Float) = V(0f, -cos(rad(degrees)), sin(rad(degrees)))

/** A direction seen from the front: 0 hangs down, 90 points out to that side, 180 up. */
internal fun out(side: Float, degrees: Float) = V(side * sin(rad(degrees)), -cos(rad(degrees)), 0f)

/**
 * An arm with its upper bone along [upper] and its forearm along [fore]. [behind]
 * is where the elbow points while the arm is straight and has no bend to tell.
 */
internal fun posed(shoulder: V, upper: V, fore: V, line: V, behind: V = V(0f, 0f, -1f)): Arm {
    val a = upper.unit()
    val b = fore.unit()
    return Arm(shoulder + (a + b) * BONE, a - b + behind * 0.08f, Grip.DUMBBELL, line)
}

/** A weight gripped as a hammer: square to the forearm, fore and aft. */
internal fun hammer(fore: V) = fore.unit().cross(ACROSS)

/** Which of two halves of a repetition we are in, blending from one to the other between them. */
internal fun second(x: Float) = ease((x - 0.46f) / 0.08f) - ease((x - 0.92f) / 0.08f)

// --- Standing ---

internal fun standing(muscles: Set<Muscle>, period: Float, start: Float = 0.2f, arms: (x: Float, side: Float, shoulder: V) -> Arm) =
    Scene(muscles, period, V(0f, 1.02f, 0f), 0.55f, 4.1f, start) { x, parts ->
        val hip = V(0f, 0.89f, 0f)
        val neck = hip + V(0f, TORSO, 0f)
        parts(
            Body(
                neck, hip, V(0f, 0f, 1f), neck + V(0f, 0.21f, 0f),
                arms = { side, shoulder -> arms(x, side, shoulder) },
                legs = { side, _ -> Leg(V(side * 0.14f, 0.08f, 0f), V(0f, 0f, 1f), V(side * 0.03f, -0.035f, 0.13f)) },
            ),
        )
    }

// One foot ahead of the other. The weights wait at the shoulders, elbows down and
// a little forward, and one goes up and comes back before the other does.
private val alternatingPresses = Scene(PUSH_UP, 4f, V(0f, 1.02f, 0f), 0.55f, 4.1f, 0.2f) { x, parts ->
    val hip = V(0f, 0.87f, 0f)
    val neck = hip + V(0f, TORSO, 0f)
    parts(
        Body(
            neck, hip, V(0f, 0f, 1f), neck + V(0f, 0.21f, 0f),
            arms = { side, shoulder ->
                val mine = if (side < 0) x < 0.5f else x >= 0.5f
                val up = if (mine) there((x * 2f) % 1f) else 0f
                val upper = mix(V(side * 0.34f, -0.82f, 0.46f), V(side * 0.12f, 1f, 0.03f), up)
                val fore = mix(V(-side * 0.1f, 1f, -0.04f), V(-side * 0.04f, 1f, 0f), up)
                // The wrist turns on the way up: across at the shoulder, fore and aft overhead.
                val turn = rad(90f * up)
                posed(shoulder, upper, fore, V(cos(turn), 0f, -side * sin(turn)), V(side, 0f, -0.3f))
            },
            legs = { side, _ -> Leg(V(side * 0.13f, 0.08f, side * 0.19f), V(0f, 0f, 1f), V(side * 0.03f, -0.035f, 0.13f)) },
        ),
    )
}

private val inAndOutCurls = standing(CURL, 4.4f) { x, side, shoulder ->
    val curl = rad(mix(12f, 145f, there((x * 2f) % 1f)))
    // The forearms curl straight ahead, then opened out to the sides.
    val open = rad(62f * second(x))
    val fore = V(side * (sin(open) * sin(curl) + FLARE), -cos(curl), cos(open) * sin(curl))
    posed(shoulder, V(side * HANG, -1f, 0f), fore, V(cos(open), 0f, -side * sin(open)))
}

// A curl from hanging to in front of the face, open to the sides, press, and all the way back down.
private val swimmersPresses = standing(PUSH_UP, 5.5f, start = 0.15f) { x, side, shoulder ->
    val curl = ease((x - 0.04f) / 0.2f) - ease((x - 0.78f) / 0.2f)
    val open = ease((x - 0.24f) / 0.12f) - ease((x - 0.68f) / 0.12f)
    val press = ease((x - 0.38f) / 0.14f) - ease((x - 0.56f) / 0.14f)
    val front = mix(V(side * HANG, -1f, 0f), V(-side * 0.14f, -0.45f, 0.9f), curl)
    val upper = mix(mix(front, V(side, 0f, 0.12f), open), V(side * 0.28f, 1f, 0f), press)
    // The forearm turns up by way of pointing ahead.
    val turned = ahead(mix(8f, 178f, curl)) + V(side * mix(FLARE, -0.02f, curl), 0f, 0f)
    val fore = mix(turned, V(-side * 0.24f, 1f, 0f), press)
    posed(shoulder, upper, fore, ACROSS, V(side, 0f, -0.3f))
}

internal val concentrationCurls = standing(CURL, 4.6f) { x, side, shoulder ->
    // One arm and then the other, turning the palm up on the way.
    val mine = if (side > 0) x < 0.5f else x >= 0.5f
    val up = if (mine) there((x * 2f) % 1f) else 0f
    val curl = rad(mix(10f, 148f, up))
    val fore = V(side * (FLARE - 0.14f * up), -cos(curl), sin(curl))
    posed(shoulder, V(side * HANG, -1f, 0f), fore, mix(hammer(fore), ACROSS * side, ease(up * 1.6f)))
}

internal val uprightRows = standing(RAISE, 2.6f) { x, side, shoulder ->
    val up = there(x)
    Arm(
        mix(shoulder + V(-side * 0.06f, -0.6f, 0.15f), V(side * 0.2f, 1.34f, 0.23f), up),
        V(side, 0.5f, -0.1f), Grip.DUMBBELL, ACROSS,
    )
}

internal val staticCurls = standing(CURL, 5f) { x, side, shoulder ->
    // One holds at a right angle while the other goes all the way, then they change.
    val moving = mix(12f, 150f, there((x * 2f) % 1f))
    val turn = second(x)
    val curl = if (side > 0) mix(moving, 90f, turn) else mix(90f, moving, turn)
    posed(shoulder, V(side * HANG, -1f, 0f), ahead(curl) + V(side * FLARE, 0f, 0f), ACROSS)
}

/** Raises with straight arms: to the sides in the first half, to the front in the second. */
internal fun raises(converge: Float) = standing(RAISE, 4.8f) { x, side, shoulder ->
    val angle = mix(13f, 92f, there((x * 2f) % 1f))
    val front = second(x)
    val inwards = V(side * (0.24f * cos(rad(angle)) - converge * sin(rad(angle))), 0f, 0f)
    val way = mix(out(side, angle), ahead(angle) + inwards, front)
    posed(shoulder, way, way, mix(V(0f, 0f, 1f), ACROSS, front), V(0f, 0f, -1f))
}

internal val congdonCurls = standing(CURL, 3.4f) { x, side, shoulder ->
    // Up as a hammer, turned at the top, down with the palms up.
    val up = ease((x - 0.05f) / 0.34f) - ease((x - 0.56f) / 0.34f)
    val flat = ease((x - 0.41f) / 0.12f) - ease((x - 0.9f) / 0.1f)
    val fore = ahead(mix(12f, 148f, up)) + V(side * FLARE, 0f, 0f)
    posed(shoulder, V(side * HANG, -1f, 0f), fore, mix(hammer(fore), ACROSS * side, flat))
}

// Hips back and knees bent, leaning well over, with the elbows inside the thighs.
internal val cohenCurls = Scene(CURL, 2.6f, V(0f, 0.75f, 0f), 0.6f, 4.6f, 0.95f) { x, parts ->
    val hip = V(0f, 0.6f, -0.22f)
    val up = V(0f, 0.64f, 0.77f)
    val neck = hip + up * TORSO
    val curl = mix(22f, 145f, there(x))
    parts(
        Body(
            neck, hip, V(0f, -up.z, up.y), neck + V(0f, 0.17f, 0.12f),
            arms = { side, shoulder -> posed(shoulder, V(-side * 0.1f, -0.93f, 0.36f), ahead(curl), ACROSS) },
            legs = { side, _ -> Leg(V(side * 0.23f, 0.08f, 0f), V(side * 0.45f, 0.2f, 1f), V(side * 0.06f, -0.035f, 0.11f)) },
        ),
    )
}

// --- Bent over ---

/** Kickbacks; [twist] turns the weights from a hammer to across as the arms straighten. */
private fun kickbacks(twist: Boolean) = Scene(KICK, 2.4f, V(0f, 0.72f, -0.1f), 0.7f, 4.6f, 1.25f) { x, parts ->
    val straight = there(x)
    val hip = V(0f, 0.82f, -0.2f)
    val up = V(0f, 0.55f, 0.835f)
    val neck = hip + up * TORSO
    parts(
        Body(
            neck, hip, V(0f, -up.z, up.y), neck + V(0f, 0.14f, 0.16f),
            arms = { side, shoulder ->
                val upper = V(side * 0.16f, -0.36f, -0.92f)
                val fore = mix(V(side * 0.18f, -1f, 0.1f), upper, straight)
                val line = if (twist) mix(hammer(fore), ACROSS * side, straight) else hammer(fore)
                posed(shoulder, upper, fore, line, V(0f, 1f, 0f))
            },
            legs = { side, _ -> Leg(V(side * 0.15f, 0.08f, 0f), V(0f, 0f, 1f), V(side * 0.02f, -0.035f, 0.13f)) },
        ),
    )
}

// --- On a chair and on the floor ---

internal val chairDips = Scene(KICK, 2.6f, V(0f, 0.55f, 0.15f), 0.8f, 4.6f, 1.2f) { x, parts ->
    val low = there(x)
    val hip = V(0f, mix(0.63f, 0.34f, low), 0.02f)
    val neck = hip + V(0f, 0.995f, -0.1f) * TORSO
    parts(
        Body(
            neck, hip, V(0f, 0f, 1f), neck + V(0f, 0.21f, 0.01f),
            arms = { side, _ -> Arm(V(side * 0.25f, 0.585f, -0.19f), V(side * 0.15f, 0f, -1f), Grip.FLOOR, V(0f, -0.3f, 1f)) },
            legs = { side, _ -> Leg(V(side * 0.11f, 0.09f, 0.62f), V(0f, 1f, 0.4f), V(0f, 0.09f, 0.07f)) },
        ),
    ).apply {
        // The chair: the seat, its legs and the back.
        val seat = 0.53f
        listOf(-0.19f, -0.55f).forEach { add(V(-0.3f, seat, it), V(0.3f, seat, it), 0.03f, 0.03f, IRON) }
        listOf(-0.3f, 0.3f).forEach {
            add(V(it, seat, -0.19f), V(it, seat, -0.55f), 0.03f, 0.03f, IRON)
            add(V(it, seat, -0.19f), V(it, 0f, -0.19f), 0.025f, 0.025f, IRON)
            add(V(it, 1.0f, -0.55f), V(it, 0f, -0.55f), 0.025f, 0.025f, IRON)
        }
        add(V(-0.3f, 0.98f, -0.55f), V(0.3f, 0.98f, -0.55f), 0.035f, 0.035f, IRON)
    }
}

internal val lyingExtensions = Scene(KICK, 2.8f, V(0f, 0.32f, -0.12f), 1.5f, 5f, 1.25f) { x, parts ->
    val bend = rad(mix(0f, 118f, there(x)))
    val hip = V(0f, 0.125f, 0f)
    val neck = hip + V(0f, 0f, -TORSO)
    parts(
        Body(
            neck, hip, V(0f, 1f, 0f), neck + V(0f, 0.045f, -0.19f),
            // The upper arms stay upright; the weights come down past the head.
            arms = { side, shoulder ->
                val fore = V(side * 0.02f, cos(bend), -sin(bend))
                posed(shoulder, V(side * 0.08f, 1f, 0f), fore, hammer(fore), V(0f, 0f, 1f))
            },
            legs = { side, _ -> Leg(V(side * 0.14f, 0.09f, 0.55f), V(0f, 1f, 0f), V(0f, -0.035f, 0.11f)) },
        ),
    )
}

// Lying on one side: the arm underneath hugs the other shoulder and the top hand,
// on the floor in front of the chest, pushes the trunk up.
internal val sideTriRises = Scene(KICK, 2.6f, V(0f, 0.27f, 0f), 2.2f, 5f, 1.5f) { x, parts ->
    val rise = there(x)
    val angle = rad(mix(9f, 34f, rise))
    val hip = V(0f, 0.22f, 0f)
    val up = V(0f, sin(angle), -cos(angle))
    val front = V(1f, 0f, 0f)
    val neck = hip + up * TORSO
    parts(
        Body(
            neck, hip, front, neck + up * 0.2f + V(0f, 0.05f * (1f - rise), 0f),
            arms = { side, _ ->
                // Side -1 is on top here, and does the pushing.
                if (side < 0) Arm(V(0.36f, 0.05f, -0.36f), V(0.5f, 0.3f, 1f), Grip.FIST, V(0f, 0f, -1f))
                else Arm(neck - up * 0.05f + V(0.11f, 0.16f, 0f), V(0.9f, -0.2f, 0.5f), Grip.FIST, -up)
            },
            legs = { side, _ -> Leg(V(0.03f, if (side > 0) 0.08f else 0.2f, 0.79f), front, V(0f, 0f, 0.09f)) },
            resting = 1f,
        ),
    )
}

internal val shouldersAndArms: Map<String, Scene> = mapOf(
    "Alternating Shoulder Presses" to alternatingPresses,
    "In & Out Bicep Curls" to inAndOutCurls,
    "Two-Arm Tricep Kickbacks" to kickbacks(twist = false),
    "Deep Swimmer's Presses" to swimmersPresses,
    "Full Supination Concentration Curls" to concentrationCurls,
    "Chair Dips" to chairDips,
    "Upright Rows" to uprightRows,
    "Static Arm Curls" to staticCurls,
    "Flip-Grip Twist Tricep Kickbacks" to kickbacks(twist = true),
    "Two-Angle Shoulder Flys" to seatedFlys(),
    "Crouching Cohen Curls" to cohenCurls,
    "Lying-Down Tricep Extensions" to lyingExtensions,
    "In & Out Straight-Arm Shoulder Flys" to raises(converge = 0.04f),
    "Congdon Curls" to congdonCurls,
    "Side Tri-Rises" to sideTriRises,
)
