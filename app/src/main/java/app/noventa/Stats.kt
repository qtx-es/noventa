package app.noventa

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

enum class PeriodKind { PLAN_WEEK, WEEK, MONTH }

/** A bar or point on the time axis: a week or a month, both ends included. */
data class Period(val from: LocalDate, val to: LocalDate, val kind: PeriodKind, val number: Int = 0) {
    /** The short name under the chart. */
    val tick: String get() = when (kind) {
        PeriodKind.PLAN_WEEK -> "$number"
        PeriodKind.WEEK -> from.show("dM")
        PeriodKind.MONTH -> from.show("LLL")
    }
    val dates: List<LocalDate> get() = (0..ChronoUnit.DAYS.between(from, to)).map { from.plusDays(it) }
}

/** What happened in a period. Null means there is nothing to plot, which is not the same as zero. */
data class Stat(
    val period: Period,
    /** Every session ticked, scheduled or not. */
    val done: Int?,
    val scheduled: Int,
    val scheduledDone: Int,
    val reps: Int?,
    /** Cardio time. */
    val minutes: Int?,
    /** Cardio distance by activity, each in its own unit. */
    val distance: Map<String, Double>,
    // Averages of the measurements taken in the period.
    val weight: Double?,
    val fat: Double?,
    val water: Double?,
    val muscle: Double?,
    val ateWell: Int?,
    val foodDays: Int,
    val dry: Int?,
    val alcoholDays: Int,
)

data class ExerciseRef(val workoutId: String, val name: String, val seconds: Boolean = false) {
    val prefix get() = "$workoutId/$name/"
    val label get() = "$name (${WORKOUTS[workoutId]?.short ?: workoutId})"
}

/** [volume] is reps times weight added up over every round that has both, the load moved. */
data class ExerciseValue(val reps: Int?, val weight: Double?, val volume: Double? = null)

fun parseNumber(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()

/** A percentage, or null if the text is not one. */
fun parsePercent(text: String): Double? = parseNumber(text)?.takeIf { it in 0.0..100.0 }

private fun Iterable<Int>.sumOrNull(): Int? = toList().takeIf { it.isNotEmpty() }?.sum()

private fun Iterable<Double>.meanOrNull(): Double? = toList().takeIf { it.isNotEmpty() }?.average()

fun cyclePeriods(cycle: Cycle): List<Period> = (0 until cycle.weeks).map { i ->
    val from = cycle.first.plusWeeks(i.toLong())
    Period(from, from.plusDays(6), PeriodKind.PLAN_WEEK, i + 1)
}

/** Whole weeks, from the one of [from] to the one of [to]. */
fun weekPeriods(from: LocalDate, to: LocalDate): List<Period> =
    generateSequence(mondayOf(from)) { it.plusWeeks(1) }.takeWhile { it <= to }.map {
        Period(it, it.plusDays(6), PeriodKind.WEEK)
    }.toList()

fun monthPeriods(from: LocalDate, to: LocalDate): List<Period> =
    generateSequence(YearMonth.from(from)) { it.plusMonths(1) }.takeWhile { it <= YearMonth.from(to) }.map {
        Period(it.atDay(1), it.atEndOfMonth(), PeriodKind.MONTH)
    }.toList()

/** The whole log: by weeks while it is short, by months afterwards. */
fun allPeriods(data: AppData, today: LocalDate): List<Period> {
    val first = data.firstDate(today)
    return if (ChronoUnit.WEEKS.between(mondayOf(first), today) < 26) weekPeriods(first, today)
    else monthPeriods(first, today)
}

fun stats(data: AppData, periods: List<Period>, today: LocalDate): List<Stat> = periods.map { period ->
    val dates = period.dates
    val past = dates.filter { it <= today }
    val logs = dates.map { data.day(it) }
    val sets = logs.flatMap { it.sets.entries }
    val measures = dates.mapNotNull { data.measures[it.toString()] }
    val distance = mutableMapOf<String, Double>()
    var minutes: Int? = null
    logs.forEach { log ->
        log.sets.forEach { (key, set) ->
            val workout = key.substringBefore('/')
            val value = parseNumber(set.reps)
            if (workout in CARDIO && value != null) {
                if ("/Minutes/" in key) minutes = (minutes ?: 0) + value.toInt()
                if ("/Meters/" in key) distance.merge(log.activity(workout), value, Double::plus)
            }
        }
    }
    val food = logs.mapNotNull { it.food }
    val alcohol = logs.mapNotNull { it.alcoholFree }
    Stat(
        period = period,
        done = if (past.isEmpty()) null else logs.sumOf { it.done.size },
        scheduled = past.sumOf { data.scheduledOn(it).size },
        scheduledDone = past.sumOf { date ->
            data.scheduledOn(date).count { it in data.day(date).done }
        },
        reps = sets.filter { it.key.substringBefore('/') !in CARDIO && !isTimed(it.key) }
            .flatMap { it.value.counts() }.sumOrNull(),
        minutes = minutes,
        distance = distance,
        weight = measures.mapNotNull { parseNumber(it.weight) }.meanOrNull(),
        fat = measures.mapNotNull { parsePercent(it.fat) }.meanOrNull(),
        water = measures.mapNotNull { parsePercent(it.water) }.meanOrNull(),
        muscle = measures.mapNotNull { parsePercent(it.muscle) }.meanOrNull(),
        ateWell = if (food.isEmpty()) null else food.count { it },
        foodDays = food.size,
        dry = if (alcohol.isEmpty()) null else alcohol.count { it },
        alcoholDays = alcohol.size,
    )
}

/**
 * Days in a row, up to [today], for which [habit] is true. A today not yet
 * filled in does not break the streak.
 */
fun streak(data: AppData, today: LocalDate, habit: (DayLog) -> Boolean?): Int {
    var date = if (habit(data.day(today)) == null) today.minusDays(1) else today
    var count = 0
    while (habit(data.day(date)) == true) {
        count++
        date = date.minusDays(1)
    }
    return count
}

/**
 * Training days in a row, up to [today], with every session done. Rest days of
 * a plan neither count nor break it, and today only breaks it once it is past.
 */
fun trainingStreak(data: AppData, today: LocalDate): Int {
    val first = (data.days.keys + data.cycles.map { it.start }).minOrNull()?.let(LocalDate::parse) ?: return 0
    var count = 0
    var date = today
    while (date >= first) {
        val ids = data.workoutsOn(date)
        when {
            ids.isNotEmpty() && data.day(date).done.containsAll(ids) -> count++
            date == today -> {}
            // Outside any plan, a day with nothing done ends the run.
            ids.isNotEmpty() || data.cycleOn(date) == null -> break
        }
        date = date.minusDays(1)
    }
    return count
}

/** Both sides of a set, when it has them. */
private fun SetEntry.counts() = listOfNotNull(reps.toIntOrNull(), left.toIntOrNull())

/** Whether the set stored under [key] is a time held, not something to add to the reps. */
private fun isTimed(key: String): Boolean {
    val workout = WORKOUTS[key.substringBefore('/')] ?: return false
    return workout.exercises.any { it.seconds && key.startsWith("${workout.id}/${it.name}/") }
}

/** Exercises with something logged in the periods, in program order. Cardio has its own charts. */
fun loggedExercises(data: AppData, periods: List<Period>): List<ExerciseRef> {
    val keys = periods.flatMap { it.dates }.flatMap { data.day(it).sets.keys }
    return WORKOUTS.values.filter { it.id !in CARDIO }
        .flatMap { workout -> workout.exercises.map { ExerciseRef(workout.id, it.name, it.seconds) } }
        .filter { ref -> keys.any { it.startsWith(ref.prefix) } }
}

/** Total reps, heaviest weight and volume (reps × weight) of one exercise in each period. */
fun exerciseValues(data: AppData, periods: List<Period>, exercise: ExerciseRef): List<ExerciseValue> =
    periods.map { period ->
        val sets = period.dates.flatMap { data.day(it).sets.entries }
            .filter { it.key.startsWith(exercise.prefix) }
            .map { it.value }
        ExerciseValue(
            reps = sets.flatMap { it.counts() }.sumOrNull(),
            weight = sets.mapNotNull { parseNumber(it.weight) }.maxOrNull(),
            volume = sets.mapNotNull { set -> parseNumber(set.weight)?.let { it * set.counts().sum() } }.takeIf { it.isNotEmpty() }?.sum(),
        )
    }
