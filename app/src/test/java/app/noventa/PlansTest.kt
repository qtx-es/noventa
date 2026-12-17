package app.noventa

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlansTest {
    private val monday = LocalDate.of(2026, 12, 14)
    private val classic = PROGRAMS.first()
    private val mine = classic.copyAs("Mine", PROGRAMS).copy(order = listOf(0, 1))

    @Test
    fun aCopyCanBeExportedAndImported() {
        assertEquals("custom-1", mine.id)
        assertEquals(14, mine.days.size)
        assertEquals(mine, parsePlan(mine.toJson()))
    }

    @Test
    fun brokenPlansAreRefused() {
        assertNull(parsePlan("nonsense"))
        assertNull(parsePlan(mine.copy(order = listOf(3)).toJson()))
        assertNull(parsePlan(mine.copy(weeks = listOf(List(6) { emptyList() }), order = listOf(0)).toJson()))
        assertNull(parsePlan(mine.copy(weeks = listOf(List(7) { listOf("nope") }), order = listOf(0)).toJson()))
        assertNull(parsePlan(mine.copy(id = "../x").toJson()))
    }

    @Test
    fun blocksFollowTheirPlanUntilTheyAreOver() {
        val data = AppData().savePlan(mine, monday).addCycle("old", mine.id, monday)
            .addCycle("new", mine.id, monday.plusWeeks(4))
        val edited = data.savePlan(mine.copy(order = listOf(0, 1, 2)), monday.plusWeeks(3))
        assertEquals(2, edited.cycles[0].weeks)
        assertEquals(3, edited.cycles[1].weeks)
        // Deleting the plan leaves the blocks as they were.
        assertEquals(edited.cycles, edited.removePlan(mine.id).cycles)
    }

    @Test
    fun aLongerPlanCannotRunIntoTheNextBlock() {
        val data = AppData().savePlan(mine, monday).addCycle("a", mine.id, monday)
            .addCycle("b", "classic", monday.plusWeeks(2))
        val longer = mine.copy(order = listOf(0, 1, 0))
        assertEquals("b", data.planClash(longer, monday)!!.name)
        assertEquals(data, data.savePlan(longer, monday))
    }

    @Test
    fun importingAMissingPlanFillsItsBlock() {
        val old = AppData.fromJson(
            """{"cycles":[{"id":1,"name":"a","programId":"gone","start":"$monday"}]}""",
        )
        assertEquals(8, old.cycles.single().weeks)
        assertEquals(emptyList<String>(), old.workoutsOn(monday))
        val plan = Program("gone", "Mine", classic.weeks, listOf(0, 0, 0, 0, 1, 1, 1, 1))
        assertEquals(listOf("cb", "arx"), old.savePlan(plan, monday).workoutsOn(monday))
        // Even once that block is over.
        assertEquals(plan, old.savePlan(plan, monday.plusYears(1)).cycles.single().plan)
    }

    @Test
    fun everyoneStartsWithTheExampleAndCanDeleteIt() {
        assertEquals(EXAMPLE_PLAN, parsePlan(EXAMPLE_PLAN.toJson()))
        assertEquals(listOf(EXAMPLE_PLAN), AppData.fromJson("{}").plans)
        assertTrue(AppData().isEmpty)
        val none = AppData().removePlan(EXAMPLE_PLAN.id)
        assertEquals(emptyList<Program>(), AppData.fromJson(none.toJson()).plans)
    }

    @Test
    fun blocksFromTheFirstVersionsStillKnowTheirSessions() {
        val old = AppData.fromJson("""{"cycles":[{"id":1,"name":"a","programId":"rowing","start":"$monday"}],"plans":[]}""")
        assertEquals(listOf("hiit"), old.workoutsOn(monday.plusDays(1)))
    }

    @Test
    fun cardioRemembersWhatItWasDoneOn() {
        val data = AppData()
            .withEntry(monday, "hiit/Meters/0", SetEntry("5"))
            .withActivity(monday, "hiit", "run")
        assertEquals("run", data.activityFor(monday.plusDays(7), "hiit"))
        assertEquals("run", AppData().activityFor(monday, "hiit"))
        assertEquals("km", unitOf("run"))
        assertEquals("m", unitOf("row"))
    }

    @Test
    fun aSessionCanBeTakenOffADayAndPutBack() {
        val monday = LocalDate.of(2026, 1, 5)
        val data = AppData().addCycle("A", PROGRAMS.first().id, monday)
        val planned = data.workoutsOn(monday)

        val without = data.addWorkout(monday, "hiit").removeWorkout(monday, planned.first()).removeWorkout(monday, "hiit")
        assertEquals(planned.drop(1), without.workoutsOn(monday))
        assertEquals(planned.drop(1), without.scheduledOn(monday))
        // The rest of the plan is untouched.
        assertEquals(data.workoutsOn(monday.plusWeeks(1)), without.workoutsOn(monday.plusWeeks(1)))

        assertEquals(planned, without.addWorkout(monday, planned.first()).workoutsOn(monday))
    }

    @Test
    fun aBlockCanBeRenamed() {
        val data = AppData().addCycle("A", PROGRAMS.first().id, LocalDate.of(2026, 1, 5))
        val id = data.cycles.single().id
        assertEquals("Summer", data.renameCycle(id, " Summer ").cycles.single().name)
        assertEquals("A", data.renameCycle(id, "  ").cycles.single().name)
    }

    @Test
    fun theTrainingStreakSurvivesRestAndAPendingToday() {
        val monday = LocalDate.of(2026, 1, 5)
        var data = AppData().addCycle("A", PROGRAMS.first().id, monday)
        assertEquals(0, trainingStreak(data, monday))
        // Two full weeks, rest days included.
        for (i in 0L..13L) {
            val date = monday.plusDays(i)
            data = data.withDay(date) { it.copy(done = data.workoutsOn(date).toSet()) }
        }
        val trained = (0L..13L).count { data.workoutsOn(monday.plusDays(it)).isNotEmpty() }
        assertEquals(trained, trainingStreak(data, monday.plusDays(13)))
        assertEquals(trained, trainingStreak(data, monday.plusDays(14)))
        // A missed session ends it.
        assertEquals(0, trainingStreak(data, monday.plusDays(16)))
    }

    @Test
    fun everyPlanUsesKnownSessionsAndFillsThirteenWeeks() {
        for (plan in PROGRAMS) {
            assertEquals(plan.id, 13, plan.order.size)
            assertTrue(plan.id, plan.days.flatten().all { it in WORKOUTS })
            assertTrue(plan.id, parsePlan(plan.toJson()) == plan)
        }
    }

    @Test
    fun x2SessionsFollowTheirWorksheets() {
        assertEquals(17, WORKOUTS.getValue("x2core").exercises.size)
        assertEquals(24, WORKOUTS.getValue("x2total").sequence.size)
        assertEquals(21, WORKOUTS.getValue("x2sa").sequence.size)
        assertEquals(12, WORKOUTS.getValue("x2cst").exercises.size)
        assertTrue(Exercise("Core Circle", seconds = true, sides = true) in WORKOUTS.getValue("x2core").exercises)
    }
}
