package app.noventa

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Whether a change is worth uploading by itself: a session finished or data about
 * a day. Filling in reps is not, they travel with the next upload.
 */
fun needsSync(old: AppData, new: AppData): Boolean {
    fun AppData.daily() = days.mapValues { Triple(it.value.done, it.value.food, it.value.alcoholFree) }
        .filterValues { (done, food, alcohol) -> done.isNotEmpty() || food != null || alcohol != null }
    return old.cycles != new.cycles || old.plans != new.plans || old.measures != new.measures || old.daily() != new.daily()
}

/** True when there is nothing worth keeping, so it must not replace what the server has. */
val AppData.isEmpty get() = cycles.isEmpty() && plans.all { it == EXAMPLE_PLAN } && measures.isEmpty() && days.values.all { it.isBlank }

val AppData.photoNames get() = measures.values.mapNotNull { it.photo }.toSet()

/** The names the web page needs to read the data. */
fun catalog(): JsonObject = buildJsonObject {
    put("workouts", buildJsonObject {
        WORKOUTS.values.forEach { workout ->
            put(workout.id, buildJsonObject {
                put("name", workout.name)
                put("short", workout.short)
                // The exercises whose figures are a time, not reps.
                val timed = workout.exercises.filter { it.seconds }
                if (timed.isNotEmpty()) put("seconds", buildJsonArray { timed.forEach { add(JsonPrimitive(it.name)) } })
            })
        }
    })
    put("programs", buildJsonObject {
        // Blocks from before plans of one's own may still point at the example.
        (PROGRAMS + EXAMPLE_PLAN).forEach { program ->
            put(program.id, buildJsonObject {
                put("name", program.name)
                put("days", buildJsonArray {
                    program.days.forEach { day -> add(buildJsonArray { day.forEach { add(it) } }) }
                })
            })
        }
    })
}
