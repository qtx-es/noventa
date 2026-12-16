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
}
