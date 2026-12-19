package app.noventa

import kotlin.time.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlinx.datetime.until

/*
 * Dates on every platform. The code was written against java.time, which exists on
 * Android and the desktop but not in the browser; this keeps its calls as they were
 * on top of kotlinx-datetime.
 */

typealias LocalDate = kotlinx.datetime.LocalDate
typealias DayOfWeek = kotlinx.datetime.DayOfWeek

fun dayOfWeekOf(isoDay: Int): DayOfWeek = kotlinx.datetime.DayOfWeek(isoDay)

/** The given day of the same week, Monday to Sunday. */
fun LocalDate.with(day: DayOfWeek): LocalDate = plusDays(day.value - dayOfWeek.value)

fun kotlinx.datetime.LocalDate.Companion.now(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())

fun kotlinx.datetime.LocalDate.Companion.of(year: Int, month: Int, day: Int): LocalDate = LocalDate(year, month, day)

fun kotlinx.datetime.LocalDate.Companion.ofEpochDay(day: Long): LocalDate = fromEpochDays(day.toInt())

fun LocalDate.toEpochDay(): Long = toEpochDays().toLong()

fun LocalDate.plusDays(n: Long): LocalDate = plus(n, DateTimeUnit.DAY)
fun LocalDate.plusDays(n: Int): LocalDate = plusDays(n.toLong())
fun LocalDate.minusDays(n: Long): LocalDate = minus(n, DateTimeUnit.DAY)
fun LocalDate.minusDays(n: Int): LocalDate = minusDays(n.toLong())
fun LocalDate.plusWeeks(n: Long): LocalDate = plusDays(n * 7)
fun LocalDate.plusWeeks(n: Int): LocalDate = plusDays(n * 7L)
fun LocalDate.minusWeeks(n: Long): LocalDate = minusDays(n * 7)
fun LocalDate.minusWeeks(n: Int): LocalDate = minusDays(n * 7L)
fun LocalDate.plusMonths(n: Long): LocalDate = plus(n, DateTimeUnit.MONTH)
fun LocalDate.plusMonths(n: Int): LocalDate = plusMonths(n.toLong())
fun LocalDate.minusMonths(n: Long): LocalDate = minus(n, DateTimeUnit.MONTH)
fun LocalDate.minusMonths(n: Int): LocalDate = minusMonths(n.toLong())
fun LocalDate.plusYears(n: Long): LocalDate = plus(n, DateTimeUnit.YEAR)
fun LocalDate.plusYears(n: Int): LocalDate = plusYears(n.toLong())

fun LocalDate.isBefore(other: LocalDate): Boolean = this < other
fun LocalDate.isAfter(other: LocalDate): Boolean = this > other

val LocalDate.monthValue: Int get() = month.number

fun LocalDate.withDayOfMonth(day: Int): LocalDate = LocalDate(year, month.number, day)

fun LocalDate.lengthOfMonth(): Int = YearMonth.from(this).lengthOfMonth()

/** Monday is 1 and Sunday 7, as in java.time. */
val DayOfWeek.value: Int get() = isoDayNumber

/** The units [between] counts in. */
enum class ChronoUnit {
    DAYS, WEEKS, MONTHS;

    fun between(from: YearMonth, to: YearMonth): Long = (to.year - from.year) * 12L + (to.monthValue - from.monthValue)

    fun between(from: LocalDate, to: LocalDate): Long = when (this) {
        DAYS -> to.toEpochDay() - from.toEpochDay()
        WEEKS -> (to.toEpochDay() - from.toEpochDay()) / 7
        MONTHS -> from.until(to, DateTimeUnit.MONTH).toLong()
    }
}

/** A month of a year. */
data class YearMonth(val year: Int, val monthValue: Int) : Comparable<YearMonth> {
    val month: kotlinx.datetime.Month get() = kotlinx.datetime.Month(monthValue)

    fun atDay(day: Int): LocalDate = LocalDate(year, monthValue, day)
    fun atEndOfMonth(): LocalDate = atDay(lengthOfMonth())
    fun lengthOfMonth(): Int = when (monthValue) {
        2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }

    fun plusMonths(n: Long): YearMonth {
        val total = year * 12L + (monthValue - 1) + n
        return YearMonth((total / 12).toInt(), (total % 12).toInt() + 1)
    }
    fun plusMonths(n: Int): YearMonth = plusMonths(n.toLong())
    fun minusMonths(n: Long): YearMonth = plusMonths(-n)
    fun minusMonths(n: Int): YearMonth = plusMonths(-n.toLong())

    override fun compareTo(other: YearMonth): Int = compareValuesBy(this, other, { it.year }, { it.monthValue })

    /** 2026-03, as java.time writes it. */
    override fun toString(): String = "${year.toString().padStart(4, '0')}-${monthValue.toString().padStart(2, '0')}"

    companion object {
        fun from(date: LocalDate): YearMonth = YearMonth(date.year, date.month.number)
        fun of(year: Int, month: Int): YearMonth = YearMonth(year, month)
        fun parse(text: String): YearMonth {
            val (y, m) = text.split('-')
            return YearMonth(y.toInt(), m.toInt())
        }
    }
}
