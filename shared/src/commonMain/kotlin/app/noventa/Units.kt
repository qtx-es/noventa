package app.noventa

import kotlin.math.abs
import kotlin.math.roundToLong

/*
 * Figures are stored in kilograms, kilometres and metres whatever is shown, so
 * changing units never rewrites what was logged.
 */

/** [factor] is how many of this one make one of the stored unit. */
enum class Measured(val symbol: String, val factor: Double) {
    KG("kg", 1.0),
    LB("lb", 2.2046226218),
    KM("km", 1.0),
    MI("mi", 0.6213711922),
    M("m", 1.0),
    YD("yd", 1.0936132983);

    /** A stored figure as written in this unit; kept as typed if it is not a number. */
    fun shown(stored: String): String =
        if (factor == 1.0) stored else parseNumber(stored)?.let { plain(it * factor, 100) } ?: stored

    /** What was typed in this unit, as it is stored: with decimals enough to come back the same. */
    fun stored(typed: String): String =
        if (factor == 1.0) typed else parseNumber(typed)?.let { plain(it / factor, 10_000) } ?: typed
}

/** Kilograms and kilometres, or the American pounds, miles and yards. */
enum class Units(val weight: Measured, val long: Measured, val short: Measured) {
    METRIC(Measured.KG, Measured.KM, Measured.M),
    US(Measured.LB, Measured.MI, Measured.YD);

    /** How far is counted for [activity]: lengths of a pool or a rower are short, the rest long. */
    fun distance(activity: String): Measured = if (unitOf(activity) == "m") short else long
}

/** The one chosen, or the one of the country of the phone. */
val AppData.unitSystem: Units
    get() = Units.entries.firstOrNull { it.name == units }
        ?: if (deviceCountry() in setOf("US", "LR", "MM")) Units.US else Units.METRIC

/** A copy of the log written in [units], only to be read: charts and tables. */
fun AppData.inUnits(units: Units): AppData = if (units == Units.METRIC) this else copy(
    measures = measures.mapValues { it.value.copy(weight = units.weight.shown(it.value.weight)) },
    days = days.mapValues { (_, day) ->
        day.copy(
            sets = day.sets.mapValues { (key, set) ->
                val (workout, exercise) = key.split('/').let { it[0] to it.getOrElse(1) { "" } }
                if (exercise == "Meters") {
                    set.copy(reps = units.distance(day.activity(workout)).shown(set.reps))
                } else {
                    set.copy(weight = units.weight.shown(set.weight))
                }
            },
        )
    },
)

/** Without trailing zeros and without floating point noise. */
fun plain(value: Double, per: Int = 100): String {
    val parts = (value * per).roundToLong()
    if (parts % per == 0L) return "${parts / per}"
    // Four decimals, as "%.4f" writes them, and then without the zeros at the end.
    val scaled = (parts.toDouble() / per * 10000).roundToLong()
    val sign = if (scaled < 0) "-" else ""
    val magnitude = abs(scaled)
    return "$sign${magnitude / 10000}.${(magnitude % 10000).toString().padStart(4, '0')}".trimEnd('0')
}
