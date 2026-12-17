package app.noventa

import android.content.Context
import android.text.format.DateFormat
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAccessor
import java.util.Locale

/** The language the texts are shown in; dates and numbers follow it. */
var textLocale: Locale = Locale.getDefault()
    private set

fun useTextLocale(context: Context) {
    val texts = Locale.forLanguageTag(context.getString(R.string.locale_tag))
    val system = context.resources.configuration.locales[0]
    // The region of the phone is kept when it speaks the language shown.
    textLocale = if (system.language == texts.language) system else texts
}

/** [skeleton] names the fields wanted, such as "dMMM"; the language puts them in order. */
fun TemporalAccessor.show(skeleton: String): String =
    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(textLocale, skeleton), textLocale).format(this)

fun String.capitalized(): String = replaceFirstChar { it.titlecase(textLocale) }

// P90X names are kept in English everywhere; only our own rowing sessions are translated.

fun Context.workoutName(id: String): String = when (id) {
    "hiit" -> getString(R.string.workout_hiit)
    "liss" -> getString(R.string.workout_liss)
    else -> WORKOUTS[id]?.name ?: id
}

fun Context.workoutShort(id: String): String =
    if (id == "liss") getString(R.string.short_liss) else WORKOUTS[id]?.short ?: id

/** "Minutes" and "Meters" are the names cardio is stored under; the latter is a distance in any unit. */
fun Context.exerciseName(name: String): String = when (name) {
    "Minutes" -> getString(R.string.minutes)
    "Meters" -> getString(R.string.distance)
    else -> name
}

// The example is translated while it has not been touched.
fun Context.programName(program: Program): String = when (program.id) {
    EXAMPLE_PLAN.id -> if (program == EXAMPLE_PLAN) getString(R.string.program_cardio) else program.name
    "classic" -> getString(R.string.program_classic)
    "lean" -> getString(R.string.program_lean)
    "doubles" -> getString(R.string.program_doubles)
    "x2" -> getString(R.string.program_x2)
    else -> program.name
}

fun Context.activityName(activity: String): String = getString(
    when (activity) {
        "row" -> R.string.act_row
        "run" -> R.string.act_run
        "bike" -> R.string.act_bike
        "elliptical" -> R.string.act_elliptical
        "swim" -> R.string.act_swim
        "walk" -> R.string.act_walk
        else -> R.string.act_other
    },
)

fun Context.periodTitle(period: Period): String = when (period.kind) {
    PeriodKind.PLAN_WEEK -> getString(R.string.week_n, period.number)
    PeriodKind.WEEK -> getString(R.string.week_of, period.from.show("dMMM"))
    PeriodKind.MONTH -> period.from.show("yLLLL").capitalized()
}
