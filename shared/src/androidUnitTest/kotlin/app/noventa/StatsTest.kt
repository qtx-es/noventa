package app.noventa

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StatsTest {
    private val monday = LocalDate.of(2026, 12, 14)
    private val data = AppData()
        .addCycle("", "classic", monday)
        .withDay(monday) { it.copy(done = setOf("cb", "yoga"), food = true, alcoholFree = true) }
        .withDay(monday.plusDays(1)) { it.copy(food = false, alcoholFree = true) }
        .withEntry(monday, "cb/Heavy Pants/0", SetEntry("10", "14"))
        .withEntry(monday, "cb/Heavy Pants/1", SetEntry("8", "16,5"))
        .withEntry(monday.plusDays(1), "hiit/Meters/0", SetEntry("4000"))
        .withEntry(monday.plusDays(1), "hiit/Minutes/0", SetEntry("20"))
        .saveMeasure(monday, Measure("84", fat = "22", muscle = "140"))
        .saveMeasure(monday.plusDays(4), Measure("85"))
    private val periods = cyclePeriods(data.cycles.single())

    @Test
    fun weeklyTotals() {
        val weeks = stats(data, periods, monday.plusDays(1))
        assertEquals(13, weeks.size)
        val first = weeks[0]
        // Yoga was not scheduled: it counts as a session but not towards the plan.
        assertEquals(2, first.done)
        assertEquals(1, first.scheduledDone)
        assertEquals(3, first.scheduled)
        assertEquals(18, first.reps)
        // Logged before there were activities: it was rowing.
        assertEquals(mapOf("row" to 4000.0), first.distance)
        assertEquals(20, first.minutes)
        assertEquals(84.5, first.weight!!, 0.0)
        assertEquals(22.0, first.fat!!, 0.0)
        // Not a percentage.
        assertNull(first.muscle)
        assertEquals(1, first.ateWell)
        assertEquals(2, first.foodDays)
        assertEquals(2, first.dry)
        // A week still to come has no values, rather than zeros.
        assertNull(weeks[1].done)
        assertNull(weeks[1].reps)
        assertNull(weeks[1].weight)
        assertNull(weeks[1].ateWell)
    }

    @Test
    fun theWholeLogGoesBeyondOneCycle() {
        val old = data.saveMeasure(monday.minusMonths(10), Measure("90"))
        val months = allPeriods(old, monday)
        assertEquals(11, months.size)
        assertEquals(90.0, stats(old, months, monday).first().weight!!, 0.0)
        // A short log is shown week by week.
        assertEquals(1, allPeriods(data, monday.plusDays(1)).size)
    }

    @Test
    fun streaksSurviveATodayNotYetAnswered() {
        assertEquals(2, streak(data, monday.plusDays(1)) { it.alcoholFree })
        assertEquals(2, streak(data, monday.plusDays(2)) { it.alcoholFree })
        assertEquals(0, streak(data, monday.plusDays(3)) { it.alcoholFree })
        assertEquals(0, streak(data, monday.plusDays(1)) { it.food })
    }

    @Test
    fun exerciseProgress() {
        val exercise = loggedExercises(data, periods).single()
        assertEquals("Heavy Pants (C&B)", exercise.label)
        assertEquals(ExerciseValue(18, 16.5, 10 * 14.0 + 8 * 16.5), exerciseValues(data, periods, exercise)[0])
        assertEquals(ExerciseValue(null, null), exerciseValues(data, periods, exercise)[1])
    }

    @Test
    fun bothSidesAreRepsAndSecondsAreNot() {
        val day = LocalDate.parse("2026-12-14")
        val data = AppData()
            .withEntry(day, "lb/Balanced Lunges/0", SetEntry("10", left = "8"))
            .withEntry(day, "lb/Wall Squats/0", SetEntry("60"))
        val period = listOf(Period(day, day, PeriodKind.WEEK))
        assertEquals(18, stats(data, period, day).single().reps)
    }
}
