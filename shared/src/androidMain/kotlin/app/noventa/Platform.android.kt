package app.noventa

import android.text.format.DateFormat
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.datetime.number

actual fun deviceCountry(): String = Locale.getDefault().country

actual fun LocalDate.show(skeleton: String): String =
    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(textLocale, skeleton), textLocale)
        .format(java.time.LocalDate.of(year, month.number, day))

actual fun DayOfWeek.localizedName(style: DayStyle): String =
    java.time.DayOfWeek.of(value).getDisplayName(
        when (style) {
            DayStyle.NARROW -> TextStyle.NARROW_STANDALONE
            DayStyle.SHORT -> TextStyle.SHORT_STANDALONE
            DayStyle.SHORT_FORMAT -> TextStyle.SHORT
        },
        textLocale,
    )

/** For the Android calls that only take java.time. */
fun LocalDate.toJava(): java.time.LocalDate = java.time.LocalDate.of(year, month.number, day)

actual fun String.capitalized(): String = replaceFirstChar { it.titlecase(textLocale) }
actual fun String.upper(): String = uppercase(textLocale)
