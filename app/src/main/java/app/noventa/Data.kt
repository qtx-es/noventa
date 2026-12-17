package app.noventa

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One logged round. Kept as text so partially typed values survive. */
@Serializable
data class SetEntry(
    /** How many, or how long; the right side of an exercise done one side at a time. */
    val reps: String = "",
    val weight: String = "",
    val left: String = "",
    /** A note for next time on the reps (both sides) and the weight: [MORE], [LESS] or none. */
    val repsNext: String = "",
    val weightNext: String = "",
) {
    val isEmpty get() = reps.isBlank() && weight.isBlank() && left.isBlank()
}

/** Written down: something was done, whatever the weight. */
val SetEntry.isDone get() = reps.isNotBlank() || left.isNotBlank()

/** What last time's notes still ask for at [key] on [date]: the note, and whether it is about the weight. */
fun AppData.pendingNotes(date: LocalDate, key: String): List<Pair<String, Boolean>> {
    val last = previous(date, key)?.second ?: return emptyList()
    val now = entry(date, key)
    val reps = pendingNote(last.repsNext, parseNumber(last.reps), parseNumber(now.reps))
    val weight = pendingNote(last.weightNext, parseNumber(last.weight), parseNumber(now.weight))
    return listOf(reps to false, weight to true).filter { it.first.isNotEmpty() }
}

const val MORE = "more"
const val LESS = "less"

/** The same figures without the notes, for repeating a round. */
fun SetEntry.withoutNotes() = copy(repsNext = "", weightNext = "")

/**
 * What last time's [note] still asks for: [MORE] or [LESS] until [now] goes past
 * [before] in that direction, then nothing.
 */
fun pendingNote(note: String, before: Double?, now: Double?): String = when {
    before == null -> ""
    note == MORE && (now == null || now <= before) -> MORE
    note == LESS && (now == null || now >= before) -> LESS
    else -> ""
}

@Serializable
data class DayLog(
    val done: Set<String> = emptySet(),
    val extra: List<String> = emptyList(),
    /** Sessions of the plan taken out of this day by hand. */
    val removed: Set<String> = emptySet(),
    val sets: Map<String, SetEntry> = emptyMap(),
    /** Ate well that day; null when not answered. */
    val food: Boolean? = null,
    val alcoholFree: Boolean? = null,
    /** What each cardio session was done on, by workout id. */
    val activities: Map<String, String> = emptyMap(),
) {
    val isBlank get() = done.isEmpty() && sets.isEmpty() && food == null && alcoholFree == null
}

/** A block of weeks following one program from a given Monday. */
@Serializable
data class Cycle(
    val id: Int,
    val name: String,
    val programId: String,
    val start: String,
    /** A copy of one's own plan, so a finished block keeps what it was. */
    val plan: Program? = null,
) {
    val program: Program
        get() = plan ?: (PROGRAMS + EXAMPLE_PLAN).firstOrNull { it.id == programId } ?: missingProgram(programId)
    val first: LocalDate get() = LocalDate.parse(start)
    val last: LocalDate get() = first.plusDays(program.days.size - 1L)
    val weeks: Int get() = program.days.size / 7

    /** Zero-based day of the block, or null when [date] is outside it. */
    fun dayIndex(date: LocalDate): Int? =
        if (date < first || date > last) null else ChronoUnit.DAYS.between(first, date).toInt()

    fun scheduled(date: LocalDate): List<String> = dayIndex(date)?.let { program.days[it] }.orEmpty()
}

/** Weight, body composition and photo, stored under the day they were taken. */
@Serializable
data class Measure(
    val weight: String = "",
    val photo: String? = null,
    // Body composition, in percent.
    val fat: String = "",
    val water: String = "",
    val muscle: String = "",
) {
    val isEmpty get() = photo == null && listOf(weight, fat, water, muscle).all { it.isBlank() }
}

fun mondayOf(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

/** The first Monday that is not in the past: where a new block is suggested to start. */
fun comingMonday(today: LocalDate): LocalDate = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY))

/** Everything the app stores. Dates are ISO strings, which sort chronologically. */
@Serializable
data class AppData(
    val cycles: List<Cycle> = emptyList(),
    /** One's own plans. */
    val plans: List<Program> = listOf(EXAMPLE_PLAN),
    val days: Map<String, DayLog> = emptyMap(),
    val measures: Map<String, Measure> = emptyMap(),
    // Weekly check-ins of version 0.3, only read to turn them into measures.
    val weeks: Map<String, Measure> = emptyMap(),
    /** Name of a [ThemeMode]. */
    val theme: String = "SYSTEM",
    /** Name of a [Units]; empty until one is chosen. */
    val units: String = "",
    /** In centimetres; empty until given. */
    val height: String = "",
    val sex: Sex? = null,
    // Single program of version 0.1, only read to turn it into a cycle.
    val programId: String? = null,
    val start: String? = null,
) {
    val themeMode: ThemeMode get() = ThemeMode.entries.firstOrNull { it.name == theme } ?: ThemeMode.SYSTEM

    fun day(date: LocalDate): DayLog = days[date.toString()] ?: DayLog()

    fun cycleOn(date: LocalDate): Cycle? = cycles.firstOrNull { it.dayIndex(date) != null }

    /** The cycle running on [today], else the next one to start, else the latest. */
    fun defaultCycle(today: LocalDate): Cycle? =
        cycleOn(today) ?: cycles.firstOrNull { it.first > today } ?: cycles.lastOrNull()

    /** Scheduled workout ids followed by the ones added by hand. */
    fun workoutsOn(date: LocalDate): List<String> =
        (scheduledOn(date) + day(date).extra).distinct()

    /** What the plan asks for on [date], less what was taken out. */
    fun scheduledOn(date: LocalDate): List<String> =
        cycleOn(date)?.scheduled(date).orEmpty() - day(date).removed

    fun addWorkout(date: LocalDate, id: String): AppData {
        val planned = id in cycleOn(date)?.scheduled(date).orEmpty()
        return withDay(date) { it.copy(removed = it.removed - id, extra = if (planned) it.extra else it.extra + id) }
    }

    /** Takes a session off [date]. What was written down stays, in case it comes back. */
    fun removeWorkout(date: LocalDate, id: String): AppData {
        val planned = id in cycleOn(date)?.scheduled(date).orEmpty()
        return withDay(date) {
            it.copy(removed = if (planned) it.removed + id else it.removed, extra = it.extra - id, done = it.done - id)
        }
    }

    val programs: List<Program> get() = PROGRAMS + plans

    private fun programFor(id: String) = programs.firstOrNull { it.id == id } ?: missingProgram(id)

    private fun clash(start: LocalDate, days: Int, others: List<Cycle>): Cycle? {
        val last = start.plusDays(days - 1L)
        return others.firstOrNull { it.first <= last && start <= it.last }
    }

    /** The existing cycle that a new one would collide with, if any. */
    fun overlapping(programId: String, start: LocalDate): Cycle? =
        clash(mondayOf(start), programFor(programId).days.size, cycles)

    /** Adds a cycle starting on the Monday of [start]; unchanged if it would overlap another. */
    fun addCycle(
        name: String,
        programId: String,
        start: LocalDate,
        defaultName: (Int) -> String = { "#$it" },
    ): AppData {
        if (overlapping(programId, start) != null) return this
        val id = (cycles.maxOfOrNull { it.id } ?: 0) + 1
        val own = plans.firstOrNull { it.id == programId }
        val cycle = Cycle(id, name.ifBlank { defaultName(id) }, programId, mondayOf(start).toString(), own)
        return copy(cycles = (cycles + cycle).sortedBy { it.start })
    }

    /** The blocks that take the changes of [plan]: those not over yet, and those still waiting for it. */
    private fun following(plan: Program, today: LocalDate) =
        cycles.filter { it.programId == plan.id && (it.plan == null || it.last >= today) }

    /** The block that [plan], with its new length, would run into. */
    fun planClash(plan: Program, today: LocalDate): Cycle? = following(plan, today).firstNotNullOfOrNull { block ->
        clash(block.first, plan.days.size, cycles.filter { it.id != block.id })
    }

    /** Stores one's own plan and updates its blocks; unchanged if one of them would overlap another. */
    fun savePlan(plan: Program, today: LocalDate): AppData {
        if (planClash(plan, today) != null) return this
        val changed = following(plan, today).map { it.id }.toSet()
        return copy(
            plans = if (plans.any { it.id == plan.id }) plans.map { if (it.id == plan.id) plan else it }
            else plans + plan,
            cycles = cycles.map { if (it.id in changed) it.copy(plan = plan) else it },
        )
    }

    /** Blocks already created keep their own copy. */
    fun removePlan(id: String): AppData = copy(plans = plans.filter { it.id != id })

    /** Removes the block only: what was logged on its days stays. */
    /** Unchanged if [name] is blank. */
    fun renameCycle(id: Int, name: String): AppData =
        if (name.isBlank()) this else copy(cycles = cycles.map { if (it.id == id) it.copy(name = name.trim()) else it })

    fun removeCycle(id: Int): AppData = copy(cycles = cycles.filter { it.id != id })

    fun entry(date: LocalDate, key: String): SetEntry = day(date).sets[key] ?: SetEntry()

    /** Most recent entry for [key] strictly before [date]. */
    fun previous(date: LocalDate, key: String, where: (DayLog) -> Boolean = { true }): Pair<LocalDate, SetEntry>? {
        val limit = date.toString()
        val found = days.entries
            .filter { it.key < limit && it.value.sets[key]?.isEmpty == false && where(it.value) }
            .maxByOrNull { it.key } ?: return null
        return LocalDate.parse(found.key) to found.value.sets.getValue(key)
    }

    fun withDay(date: LocalDate, change: (DayLog) -> DayLog): AppData =
        copy(days = days + (date.toString() to change(day(date))))

    fun withEntry(date: LocalDate, key: String, entry: SetEntry): AppData = withDay(date) {
        it.copy(sets = if (entry.isEmpty) it.sets - key else it.sets + (key to entry))
    }

    /** Stores [measure] on [date]; [replacing] is the date it had before being edited. */
    fun saveMeasure(date: LocalDate, measure: Measure, replacing: LocalDate? = null): AppData {
        val kept = if (replacing == null) measures else measures - replacing.toString()
        return copy(measures = if (measure.isEmpty) kept else kept + (date.toString() to measure))
    }

    fun removeMeasure(date: LocalDate): AppData = copy(measures = measures - date.toString())

    /** Where the log begins, never later than [today]. */
    fun firstDate(today: LocalDate): LocalDate {
        val logged = days.filterValues { !it.isBlank }.keys + measures.keys
        return (logged + cycles.map { it.start }).minOfOrNull { it }
            ?.let(LocalDate::parse)?.takeIf { it < today } ?: today
    }

    private fun migrated(): AppData {
        val data = copy(measures = weeks + measures, weeks = emptyMap())
        val old = data.start ?: return data
        return data.copy(programId = null, start = null)
            .addCycle("", data.programId ?: "classic", LocalDate.parse(old))
    }

    fun toJson(): String = json.encodeToString(serializer(), this)

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun fromJson(text: String): AppData = json.decodeFromString(serializer(), text).migrated()
    }
}

fun setKey(workout: Workout, exercise: Exercise, round: Int) = "${workout.id}/${exercise.name}/$round"

/**
 * Sets the reps of a round. The first time they are filled in, the weight of the previous
 * session is taken too, so the value shown greyed out is the one that gets stored.
 */
fun SetEntry.withReps(value: String, previous: SetEntry?): SetEntry {
    val adoptWeight = reps.isBlank() && weight.isBlank() && value.isNotBlank()
    return copy(reps = value, weight = if (adoptWeight) previous?.weight.orEmpty() else weight)
}
