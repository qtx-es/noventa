package app.noventa

import org.junit.Assert.assertTrue
import org.junit.Test

class Movements3DTest {
    @Test
    fun everyExerciseHasAScene() {
        val missing = WORKOUTS.values.filter { it.id != "hiit" && it.id != "liss" && it.id !in UNDRAWN }
            .flatMap { it.exercises }.map { it.name }.distinct().filter { it !in SCENES }
        assertTrue("Without a figure: $missing", missing.isEmpty())
    }

    @Test
    fun everyScene() {
        val sunk = mutableMapOf<String, String>()
        SCENES.forEach { (name, scene) ->
            // The opening message has a figure of its own, with no exercise behind it.
            assertTrue("$name has no flat figure", name == ENCOURAGEMENT || hasFigure(name))
            for (i in 0..200) {
                val parts = scene.at(i * scene.period / 200)
                for (n in 0 until parts.count) for (end in listOf(parts.a, parts.b)) {
                    val x = end[n * 4]
                    val y = end[n * 4 + 1]
                    val z = end[n * 4 + 2]
                    assertTrue("$name: not a number", x.isFinite() && y.isFinite() && z.isFinite())
                    // Posts and legs of a stool stand on the floor; nothing goes through it.
                    // A disc (group 4) is wide only across its axis.
                    val reach = if (parts.paint[n * 4 + 3] == 4f && name == "Floor Flys") 0f else end[n * 4 + 3]
                    if (y - reach <= -0.035f) sunk.getOrPut(name) { "part $n at step $i: ${y - reach}" }
                }
            }
        }
        assertTrue("Below the floor: $sunk", sunk.isEmpty())
    }
}
