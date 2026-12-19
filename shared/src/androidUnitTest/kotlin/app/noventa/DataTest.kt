package app.noventa

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DataTest {
    private val monday = LocalDate.of(2026, 12, 14)

    @Test
    fun programsHaveWholeWeeksAndKnownWorkouts() {
        assertEquals(13 * 7, PROGRAMS.first { it.id == "classic" }.days.size)
        PROGRAMS.flatMap { it.days }.flatten().forEach { assertTrue(it, it in WORKOUTS) }
    }

    @Test
    fun exerciseNamesAreUniqueInsideAWorkout() {
        WORKOUTS.values.forEach { workout ->
            assertEquals(workout.name, workout.exercises.size, workout.exercises.distinctBy { it.name }.size)
        }
    }

    @Test
    fun classicCalendarMatchesTheWorksheets() {
        val days = PROGRAMS.first().days
        fun weeksWith(id: String) = days.chunked(7).mapIndexedNotNull { i, week ->
            if (week.any { id in it }) i + 1 else null
        }
        assertEquals(listOf(1, 2, 3, 9, 11), weeksWith("cb"))
        assertEquals(listOf(5, 6, 7, 10, 12), weeksWith("cst"))
    }

    @Test
    fun cyclesStartOnMondayAndBoundTheProgram() {
        val data = AppData().addCycle("", "classic", monday.plusDays(3))
        assertEquals(monday.toString(), data.cycles.single().start)
        assertEquals(listOf("cb", "arx"), data.workoutsOn(monday))
        assertNull(data.cycleOn(monday.minusDays(1)))
        assertEquals(90, data.cycles.single().dayIndex(monday.plusDays(90)))
        assertNull(data.cycleOn(monday.plusDays(91)))
    }

    @Test
    fun cyclesDoNotOverlap() {
        val data = AppData().addCycle("a", "classic", monday)
        assertEquals(data, data.addCycle("b", "lean", monday.plusWeeks(12)))
        assertEquals(data, data.addCycle("b", "lean", monday.minusWeeks(12)))
        assertEquals(2, data.addCycle("b", "lean", monday.plusWeeks(13)).cycles.size)
        assertEquals(2, data.addCycle("b", "lean", monday.minusWeeks(13)).cycles.size)
    }

    @Test
    fun theDefaultCycleIsTheNextOneNotTheLast() {
        val data = AppData().addCycle("a", "lean", monday).addCycle("b", "classic", monday.plusWeeks(20))
        assertEquals("a", data.defaultCycle(monday.minusDays(3))!!.name)
        assertEquals("b", data.defaultCycle(monday.plusWeeks(15))!!.name)
        assertEquals("b", data.defaultCycle(monday.plusWeeks(60))!!.name)
    }

    @Test
    fun removingACycleKeepsWhatWasLogged() {
        val data = AppData().addCycle("a", "classic", monday).withEntry(monday, "k", SetEntry("8"))
        val removed = data.removeCycle(data.cycles.single().id)
        assertTrue(removed.cycles.isEmpty())
        assertEquals(SetEntry("8"), removed.entry(monday, "k"))
    }

    @Test
    fun dataFromTheFirstVersionBecomesACycle() {
        val old = """{"programId":"rowing","start":"$monday","days":{"$monday":{"done":["cb"]}}}"""
        val data = AppData.fromJson(old)
        assertEquals("rowing", data.cycles.single().programId)
        assertEquals(setOf("cb"), data.day(monday).done)
        assertEquals(data, AppData.fromJson(data.toJson()))
    }

    @Test
    fun previousIsTheLatestEarlierEntry() {
        val data = AppData()
            .withEntry(monday, "k", SetEntry("8"))
            .withEntry(monday.plusDays(7), "k", SetEntry("10", "14"))
            .withEntry(monday.plusDays(14), "k", SetEntry("12"))
        assertEquals(monday.plusDays(7) to SetEntry("10", "14"), data.previous(monday.plusDays(14), "k"))
        assertNull(data.previous(monday, "k"))
    }

    @Test
    fun clearedEntriesAreRemovedAndDataRoundTrips() {
        val data = AppData().addCycle("", "classic", monday).withEntry(monday, "k", SetEntry("8"))
        assertEquals(data, AppData.fromJson(data.toJson()))
        assertTrue(data.withEntry(monday, "k", SetEntry()).day(monday).sets.isEmpty())
    }

    @Test
    fun fillingRepsAlsoTakesThePreviousWeight() {
        val last = SetEntry("10", "14")
        assertEquals(SetEntry("10", "14"), SetEntry().withReps("10", last))
        assertEquals(SetEntry("8", "16"), SetEntry(weight = "16").withReps("8", last))
        // A weight cleared on purpose stays cleared.
        assertEquals(SetEntry("9"), SetEntry("8").withReps("9", last))
        assertEquals(SetEntry("8"), SetEntry().withReps("8", null))
    }

    @Test
    fun weeklyCheckInsBecomeMeasures() {
        val old = """{"weeks":{"$monday":{"weight":"84","photo":"a.jpg"}}}"""
        val data = AppData.fromJson(old)
        assertEquals(Measure("84", "a.jpg"), data.measures[monday.toString()])
        assertTrue(data.weeks.isEmpty())
    }

    @Test
    fun measuresAreAddedMovedAndRemoved() {
        val data = AppData().saveMeasure(monday, Measure("84"))
        val moved = data.saveMeasure(monday.plusDays(2), Measure("83"), replacing = monday)
        assertEquals(mapOf(monday.plusDays(2).toString() to Measure("83")), moved.measures)
        assertTrue(moved.removeMeasure(monday.plusDays(2)).measures.isEmpty())
        assertTrue(AppData().saveMeasure(monday, Measure()).measures.isEmpty())
    }

    @Test
    fun onlyFinishedSessionsAndDailyDataTriggerAnUpload() {
        val base = AppData().addCycle("a", "classic", monday)
        assertFalse(needsSync(base, base.withEntry(monday, "k", SetEntry("8"))))
        assertFalse(needsSync(base, base.copy(theme = "DARK")))
        assertTrue(needsSync(base, base.withDay(monday) { it.copy(done = setOf("cb")) }))
        assertTrue(needsSync(base, base.withDay(monday) { it.copy(alcoholFree = false) }))
        assertTrue(needsSync(base, base.saveMeasure(monday, Measure("84"))))
    }

    @Test
    fun anEmptyPhoneNeverOverwritesTheServer() {
        assertTrue(AppData().isEmpty)
        assertTrue(AppData(theme = "DARK").withDay(monday) { it }.isEmpty)
        assertFalse(AppData().saveMeasure(monday, Measure("84")).isEmpty)
    }

    @Test
    fun remindersGoToTheNextChosenHour() {
        val morning = monday.atTime(10, 30)
        assertEquals(monday.atTime(12, 0), nextReminder(morning, setOf(20, 12)))
        assertEquals(monday.atTime(20, 0), nextReminder(monday.atTime(12, 0), setOf(20, 12)))
        assertEquals(monday.plusDays(1).atTime(12, 0), nextReminder(monday.atTime(21, 0), setOf(20, 12)))
        assertNull(nextReminder(morning, emptySet()))
    }

    @Test
    fun onlyUntickedSessionsArePending() {
        val data = AppData().addCycle("a", "classic", monday)
        assertEquals(listOf("cb", "arx"), pendingWorkouts(data, monday))
        assertEquals(listOf("arx"), pendingWorkouts(data.withDay(monday) { it.copy(done = setOf("cb")) }, monday))
        // Sunday is rest.
        assertTrue(pendingWorkouts(data, monday.plusDays(6)).isEmpty())
    }

    @Test
    fun leanAndDoublesFollowTheOfficialCalendar() {
        fun day(id: String, week: Int, day: Int) = PROGRAMS.first { it.id == id }.days[(week - 1) * 7 + day - 1]
        assertEquals(13 * 7, PROGRAMS.first { it.id == "lean" }.days.size)
        assertEquals(13 * 7, PROGRAMS.first { it.id == "doubles" }.days.size)
        assertEquals(listOf("cst", "arx"), day("lean", 5, 3))
        assertEquals(listOf("core"), day("lean", 9, 5))
        assertEquals(listOf("cardiox"), day("lean", 13, 5))
        assertEquals(listOf("cb", "arx"), day("doubles", 1, 1))
        assertEquals(listOf("cardiox", "cst", "arx"), day("doubles", 5, 1))
        assertEquals(listOf("cardiox", "plyo"), day("doubles", 9, 2))
        assertEquals(listOf("bb", "arx"), day("doubles", 10, 3))
        assertEquals(listOf("core"), day("doubles", 13, 5))
        assertTrue(PROGRAMS.flatMap { it.days.flatten() }.all { it in WORKOUTS })
    }

    @Test
    fun aNewBlockIsSuggestedOnAMondayNotInThePast() {
        val monday = LocalDate.parse("2026-12-14")
        // The Sunday before and the Monday itself suggest that Monday; the Tuesday, the next one.
        assertEquals(monday, comingMonday(monday.minusDays(1)))
        assertEquals(monday, comingMonday(monday))
        assertEquals(monday.plusWeeks(1), comingMonday(monday.plusDays(1)))
    }

    /** The order and figures of the worksheets. */
    @Test
    fun setsAreInTheOrderTheyAreDone() {
        fun names(id: String) = WORKOUTS.getValue(id).steps.map { it.exercise.name }
        fun size(id: String) = WORKOUTS.getValue(id).steps.size

        // The second round of Chest & Back swaps each pair.
        assertEquals(24, size("cb"))
        assertEquals(listOf("Wide Front Pull-Ups", "Standard Push-Ups"), names("cb").subList(12, 14))
        // Shoulders & Arms repeats each trio before the next one; the last is extra.
        assertEquals(names("sa").subList(0, 3), names("sa").subList(3, 6))
        assertEquals(30, size("sa"))
        assertEquals(6, WORKOUTS.getValue("sa").steps.count { it.exercise.optional })
        assertEquals(25, size("lb"))
        assertEquals(24, size("cst"))
        assertEquals(27, size("bb"))
        assertEquals(12, size("arx"))
        assertEquals(22, size("core"))
        // The pull-ups of Legs & Back keep the keys they were stored under.
        val pulls = WORKOUTS.getValue("lb").steps.filter { "Pull" in it.exercise.name || "Chin" in it.exercise.name }
        assertEquals(listOf(0, 0, 0, 0, 1, 1, 1, 1), pulls.map { it.round })
    }

    @Test
    fun everyExerciseFollowedSetBySetHasItsDrawing() {
        val missing = WORKOUTS.values.filter { it.id !in CARDIO && it.id !in UNDRAWN }
            .flatMap { it.exercises }.map { it.name }.distinct().filterNot(::hasFigure)
        assertEquals(emptyList<String>(), missing)
        // And there is no drawing of something no session has.
        val names = WORKOUTS.values.flatMap { it.exercises }.map { it.name }.toSet()
        assertEquals(emptyList<String>(), FIGURES.keys.filterNot { it in names })
    }

    @Test
    fun movesDoneWithBothLegsAtOnceMoveBoth() {
        // A pose made from another must not leave the far leg behind.
        listOf("In & Outs", "Crunchy Frog", "Pulse Ups", "V-Up / Roll-Up", "Calf-Raise Squats").forEach { name ->
            FIGURES.getValue(name).poses.filter { it.front != false }.forEach { assertEquals(name, it.foot, it.foot2) }
        }
    }

    @Test
    fun poundsComeBackAsTheyWereTyped() {
        for (typed in listOf("5", "12.5", "22.5", "100", "0.25")) {
            assertEquals(typed, Measured.LB.shown(Measured.LB.stored(typed)))
            assertEquals(typed, Measured.MI.shown(Measured.MI.stored(typed)))
        }
        assertEquals("22.05", Measured.LB.shown("10"))
        assertEquals("12,5", Measured.KG.shown("12,5"))
    }

    @Test
    fun noteFadesOnceDone() {
        assertEquals(MORE, pendingNote(MORE, 10.0, null))
        assertEquals(MORE, pendingNote(MORE, 10.0, 10.0))
        assertEquals("", pendingNote(MORE, 10.0, 12.0))
        assertEquals(LESS, pendingNote(LESS, 10.0, 10.0))
        assertEquals("", pendingNote(LESS, 10.0, 8.0))
        assertEquals("", pendingNote("", 10.0, 10.0))
        assertEquals(SetEntry("8"), SetEntry("8", repsNext = MORE, weightNext = LESS).withoutNotes())
    }

    @Test
    fun hintsFollowLastTimesNotes() {
        val data = AppData()
            .withEntry(monday, "k", SetEntry("10", "14", repsNext = MORE, weightNext = LESS))
        val next = monday.plusDays(7)
        assertEquals(listOf(MORE to false, LESS to true), data.pendingNotes(next, "k"))
        assertEquals(listOf(LESS to true), data.withEntry(next, "k", SetEntry("11", "14")).pendingNotes(next, "k"))
        assertEquals(emptyList<Pair<String, Boolean>>(), data.withEntry(next, "k", SetEntry("11", "12")).pendingNotes(next, "k"))
        assertEquals(emptyList<Pair<String, Boolean>>(), AppData().withEntry(monday, "k", SetEntry("10", "14")).pendingNotes(next, "k"))
    }
}
