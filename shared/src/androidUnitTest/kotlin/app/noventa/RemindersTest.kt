package app.noventa

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RemindersTest {
    private val monday = LocalDate.of(2026, 12, 14)

    @Test
    fun remindersGoToTheNextChosenHour() {
        val morning = monday.atTime(10, 30)
        assertEquals(monday.atTime(12, 0), nextReminder(morning, setOf(20, 12)))
        assertEquals(monday.atTime(20, 0), nextReminder(monday.atTime(12, 0), setOf(20, 12)))
        assertEquals(monday.plusDays(1).atTime(12, 0), nextReminder(monday.atTime(21, 0), setOf(20, 12)))
        assertNull(nextReminder(morning, emptySet()))
    }
}
