package app.noventa

import android.content.Context
import android.text.format.DateFormat
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAccessor
import java.util.Locale

/** The language the texts are shown in; dates and numbers follow it. */
var textLocale: Locale = Locale.getDefault()
    private set

fun useTextLocale(context: Context, tag: String) {
    val texts = Locale.forLanguageTag(tag)
    val system = context.resources.configuration.locales[0]
    // The region of the phone is kept when it speaks the language shown.
    textLocale = if (system.language == texts.language) system else texts
}

/** [skeleton] names the fields wanted, such as "dMMM"; the language puts them in order. */
fun TemporalAccessor.show(skeleton: String): String =
    DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(textLocale, skeleton), textLocale).format(this)

