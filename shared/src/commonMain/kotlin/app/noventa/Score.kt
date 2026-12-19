package app.noventa

import kotlin.math.roundToInt

/*
 * A mark out of ten for the latest measurements, against general reference
 * ranges for adults. A guide to watch oneself by, not a diagnosis.
 */

enum class Sex { MALE, FEMALE }

enum class Sign { BMI, FAT, MUSCLE, WATER }

enum class Level { LOW, GOOD, HIGH }

/** One figure, where it falls and the range it is held against. */
data class Reading(val sign: Sign, val value: Double, val range: ClosedFloatingPointRange<Double>, val mark: Double) {
    val level get() = if (value < range.start) Level.LOW else if (value > range.endInclusive) Level.HIGH else Level.GOOD
}

/** [mark] is null while there is nothing to judge. */
data class Score(val readings: List<Reading>, val mark: Double?)

private fun tenths(x: Double) = (x * 10).roundToInt() / 10.0

/** Ten inside the range, losing [cost] for each point outside it. */
private fun reading(sign: Sign, value: Double, range: ClosedFloatingPointRange<Double>, cost: Double): Reading {
    val outside = maxOf(range.start - value, value - range.endInclusive, 0.0)
    return Reading(sign, value, range, (10 - outside * cost).coerceIn(0.0, 10.0))
}

/** Scales give either skeletal muscle (around a third) or all of it (around three quarters). */
private const val ALL_MUSCLE = 55.0

fun score(data: AppData): Score {
    val entries = data.measures.entries.sortedBy { it.key }.map { it.value }
    fun latest(of: (Measure) -> Double?) = entries.mapNotNull(of).lastOrNull()
    val male = data.sex?.let { it == Sex.MALE }
    val readings = buildList {
        val metres = parseNumber(data.height)?.div(100)?.takeIf { it in 1.0..2.5 }
        val kilos = latest { parseNumber(it.weight) }
        if (metres != null && kilos != null) add(reading(Sign.BMI, tenths(kilos / (metres * metres)), 18.5..25.0, 1.0))
        // What the body is made of is judged differently for each sex.
        if (male != null) {
            latest { parsePercent(it.fat) }?.let { add(reading(Sign.FAT, it, if (male) 8.0..20.0 else 18.0..28.0, 0.5)) }
            latest { parsePercent(it.muscle) }?.let {
                val least = if (it > ALL_MUSCLE) { if (male) 70.0 else 60.0 } else { if (male) 33.0 else 25.0 }
                // There is no such thing as too much.
                add(reading(Sign.MUSCLE, it, least..100.0, 0.6))
            }
            latest { parsePercent(it.water) }?.let { add(reading(Sign.WATER, it, if (male) 50.0..65.0 else 45.0..60.0, 0.5)) }
        }
    }
    // Muscle weighs: where the fat is known, it says more than the weight for the height.
    val counted = if (readings.any { it.sign == Sign.FAT }) readings.filter { it.sign != Sign.BMI } else readings
    return Score(readings, if (counted.isEmpty()) null else tenths(counted.map { it.mark }.average()))
}
