package app.noventa

import java.time.LocalDate

/** Sessions logged as minutes and distance, on whatever one likes. */
val CARDIO = setOf("hiit", "liss")

val ACTIVITIES = listOf("row", "run", "bike", "elliptical", "swim", "walk", "other")

/** Rowing and swimming are counted in metres, the rest in kilometres. */
fun unitOf(activity: String) = if (activity == "row" || activity == "swim") "m" else "km"

/** What a logged session was done on; the first versions only knew rowing. */
fun DayLog.activity(workout: String): String = activities[workout] ?: "row"

/** The activity to offer: the one of that day, or else the last one used. */
fun AppData.activityFor(date: LocalDate, workout: String): String {
    val today = day(date)
    today.activities[workout]?.let { return it }
    if (today.sets.keys.any { it.startsWith("$workout/") }) return "row"
    val before = days.entries
        .filter { it.key < date.toString() && it.value.sets.keys.any { key -> key.startsWith("$workout/") } }
        .maxByOrNull { it.key }
    return before?.value?.activity(workout) ?: "run"
}

fun AppData.withActivity(date: LocalDate, workout: String, activity: String): AppData =
    withDay(date) { it.copy(activities = it.activities + (workout to activity)) }
