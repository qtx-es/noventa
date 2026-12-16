package app.noventa

import kotlin.math.cos
import kotlin.math.sin

/*
 * The movements done sat on a chair. Built when asked for rather than kept, so
 * that the files that list them do not have to be initialised in any order.
 */

/** On the edge of a chair, the trunk leaning [lean] degrees. */
private fun seated(muscles: Set<Muscle>, period: Float, lean: (x: Float) -> Float, arms: (x: Float, side: Float, shoulder: V) -> Arm) =
    Scene(muscles, period, V(0f, 0.68f, 0.05f), 0.8f, 4.3f, 0.55f) { x, parts ->
        val body = upright(
            V(0f, 0.59f, -0.04f), lean = lean(x), arms = { side, shoulder -> arms(x, side, shoulder) },
            legs = { side, _ -> Leg(V(side * 0.13f, 0.08f, 0.4f), V(side * 0.1f, 1f, 0.6f), V(side * 0.02f, -0.035f, 0.13f)) },
        )
        parts(body).apply { chair(0f, -0.14f) }
    }

/** Chest down over the thighs, the arms open to the sides, a little bent. */
internal fun seatedBackFlys() = seated(setOf(Muscle.BACK, Muscle.SHOULDERS), 3f, { 62f }) { x, side, shoulder ->
    val angle = 0.3f + 1.24f * there(x)
    Arm(
        shoulder + V(side * sin(angle), -cos(angle), 0.08f) * 0.585f,
        V(side * 0.2f, 0.6f, -0.8f), Grip.DUMBBELL, AHEAD_Z,
    )
}

/** Raised to the sides twice over: sat up, and then with the chest down over the thighs. */
internal fun seatedFlys() = seated(RAISE, 5f, { mix(10f, 62f, second(it)) }) { x, side, shoulder ->
    val way = out(side, mix(20f, 90f, there((x * 2f) % 1f))) + V(0f, 0f, 0.08f)
    posed(shoulder, way, way + V(0f, 0.05f, 0.15f), AHEAD_Z, V(0f, 0f, -1f))
}

