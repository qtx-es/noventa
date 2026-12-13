package app.noventa

import kotlinx.serialization.json.Json

const val MAX_WEEK_KINDS = 12
const val MAX_PLAN_WEEKS = 52

/** Stands in for a plan that is not on this phone, until it is imported: eight empty weeks. */
fun missingProgram(id: String) = Program(id, id, listOf(List(7) { emptyList() }), List(8) { 0 })

fun Program.toJson(): String = Json.encodeToString(Program.serializer(), this)

/** A plan from a file, or null unless every part of it makes sense. */
fun parsePlan(text: String): Program? {
    val plan = try {
        Json.decodeFromString(Program.serializer(), text)
    } catch (e: Exception) {
        return null
    }
    val valid = plan.id.matches(Regex("[A-Za-z0-9_-]{1,40}")) &&
        plan.name.isNotBlank() && plan.name.length <= 60 &&
        plan.weeks.size in 1..MAX_WEEK_KINDS &&
        plan.weeks.all { week ->
            week.size == 7 && week.all { day ->
                day.size <= 6 && day.distinct() == day && day.all { it in WORKOUTS }
            }
        } &&
        plan.order.size in 1..MAX_PLAN_WEEKS && plan.order.all { it in plan.weeks.indices }
    return plan.takeIf { valid }
}

/** A plan of one's own with the same weeks, under a free id. */
fun Program.copyAs(name: String, existing: List<Program>): Program {
    val taken = existing.map { it.id }.toSet()
    val id = generateSequence(1) { it + 1 }.map { "custom-$it" }.first { it !in taken }
    return Program(id, name, weeks, order)
}

/** Removes a kind of week; the places it had in the order take the first one. */
fun Program.withoutWeek(index: Int): Program = copy(
    weeks = weeks.filterIndexed { i, _ -> i != index },
    order = order.map { if (it == index) 0 else if (it > index) it - 1 else it },
)
