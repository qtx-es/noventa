package app.noventa

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScoreTest {
    private fun data(sex: Sex?, height: String, vararg measures: Pair<String, Measure>) =
        AppData(height = height, sex = sex, measures = mapOf(*measures))

    @Test
    fun nothingToJudge() {
        assertNull(score(data(null, "")).mark)
        assertNull(score(data(Sex.MALE, "180")).mark)
    }

    @Test
    fun withoutSexOnlyTheWeightForTheHeightCounts() {
        val result = score(data(null, "180", "2026-01-01" to Measure(weight = "97.2", fat = "30")))
        assertEquals(listOf(Sign.BMI), result.readings.map { it.sign })
        assertEquals(30.0, result.readings.single().value, 0.0)
        assertEquals(5.0, result.mark!!, 0.0)
    }

    @Test
    fun knownFatSpeaksForTheWeight() {
        val result = score(
            data(Sex.MALE, "180", "2026-01-01" to Measure(weight = "90", fat = "15", muscle = "40", water = "58")),
        )
        assertEquals(Level.HIGH, result.readings.first { it.sign == Sign.BMI }.level)
        assertEquals(10.0, result.mark!!, 0.0)
    }

    @Test
    fun theLatestOfEachFigureIsTheOneJudged() {
        val result = score(
            data(Sex.FEMALE, "", "2026-01-01" to Measure(fat = "40", muscle = "62"), "2026-02-01" to Measure(fat = "32")),
        )
        assertEquals(listOf(32.0, 62.0), result.readings.map { it.value })
        assertEquals(listOf(Level.HIGH, Level.GOOD), result.readings.map { it.level })
        assertEquals(9.0, result.mark!!, 0.0)
    }
}
