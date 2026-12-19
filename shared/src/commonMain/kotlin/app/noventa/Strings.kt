package app.noventa

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import app.noventa.res.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/*
 * Texts that are needed outside a composable, in a lambda or when the data layer asks
 * for a name. Compose Resources only hands texts out inside a composable or in a
 * coroutine, so the ones such code needs are read ahead and kept here.
 */

/** A text with holes: "Week %1$d of %2$d" is kept apart from the numbers that go in it. */
class Template(private val text: String) {
    fun format(vararg args: Any): String {
        var out = text
        args.forEachIndexed { i, arg -> out = out.replace(mark(i + 1), arg.toString()) }
        return out
    }
}

private fun mark(n: Int) = "\u0001$n\u0001"

/** The arguments a template is read with, so that the holes can be told from the rest. */
private fun marks(): Array<Any> = Array(6) { mark(it + 1) }

@Composable
fun template(resource: StringResource): Template {
    val text = stringResource(resource, *marks())
    return remember(text) { Template(text) }
}

suspend fun templateNow(resource: StringResource): Template = Template(getString(resource, *marks()))

/** The names of what is trained, in the language of the texts. P90X names are kept in English. */
class Names(private val text: Map<String, String>, private val formats: Map<String, Template>) {
    private fun t(key: String) = text.getValue(key)

    fun workoutName(id: String): String = when (id) {
        "hiit" -> t("hiit")
        "liss" -> t("liss")
        else -> WORKOUTS[id]?.name ?: id
    }

    fun workoutShort(id: String): String = if (id == "liss") t("short_liss") else WORKOUTS[id]?.short ?: id

    /** "Minutes" and "Meters" are the names cardio is stored under; the latter is a distance in any unit. */
    fun exerciseName(name: String): String = when (name) {
        "Minutes" -> t("minutes")
        "Meters" -> t("distance")
        else -> name
    }

    /** The example is translated while it has not been touched. */
    fun programName(program: Program): String = when (program.id) {
        EXAMPLE_PLAN.id -> if (program == EXAMPLE_PLAN) t("cardio") else program.name
        "classic" -> t("classic")
        "lean" -> t("lean")
        "doubles" -> t("doubles")
        "x2" -> t("x2")
        else -> program.name
    }

    fun activityName(activity: String): String = t(
        when (activity) {
            "row", "run", "bike", "elliptical", "swim", "walk" -> activity
            else -> "other"
        },
    )

    fun periodTitle(period: Period): String = when (period.kind) {
        PeriodKind.PLAN_WEEK -> formats.getValue("week_n").format(period.number)
        PeriodKind.WEEK -> formats.getValue("week_of").format(period.from.show("dMMM"))
        PeriodKind.MONTH -> period.from.show("yLLLL").capitalized()
    }
}

private val NAME_TEXTS: Map<String, StringResource> = mapOf(
    "hiit" to Res.string.workout_hiit,
    "liss" to Res.string.workout_liss,
    "short_liss" to Res.string.short_liss,
    "minutes" to Res.string.minutes,
    "distance" to Res.string.distance,
    "cardio" to Res.string.program_cardio,
    "classic" to Res.string.program_classic,
    "lean" to Res.string.program_lean,
    "doubles" to Res.string.program_doubles,
    "x2" to Res.string.program_x2,
    "row" to Res.string.act_row,
    "run" to Res.string.act_run,
    "bike" to Res.string.act_bike,
    "elliptical" to Res.string.act_elliptical,
    "swim" to Res.string.act_swim,
    "walk" to Res.string.act_walk,
    "other" to Res.string.act_other,
)

private val NAME_FORMATS: Map<String, StringResource> = mapOf(
    "week_n" to Res.string.week_n,
    "week_of" to Res.string.week_of,
)

@Composable
fun rememberNames(): Names {
    val text = NAME_TEXTS.mapValues { stringResource(it.value) }
    val formats = NAME_FORMATS.mapValues { template(it.value) }
    return remember(text) { Names(text, formats) }
}

suspend fun loadNames(): Names =
    Names(NAME_TEXTS.mapValues { getString(it.value) }, NAME_FORMATS.mapValues { templateNow(it.value) })

val LocalNames = compositionLocalOf<Names> { error("No names: the screen is not inside the app") }
