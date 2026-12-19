package app.noventa

import kotlinx.datetime.number

private fun browserLanguage(): String = js("navigator.language || ''")

/** "en-US" gives "US"; a bare "en" gives nothing. */
actual fun deviceCountry(): String = browserLanguage().split('-').getOrNull(1)?.uppercase().orEmpty()

private fun intl(locale: String, year: Int, month: Int, day: Int, options: String): String =
    js("new Intl.DateTimeFormat(locale, JSON.parse(options)).format(new Date(year, month - 1, day))")

/** The language of the browser, until the texts have a language of their own here. */
private fun browserLocale(): String = js("navigator.language || 'en'")

/** The fields of a skeleton such as "yyMMMd", as the options the browser's formatter takes. */
private fun optionsOf(skeleton: String): String {
    fun count(letters: String) = skeleton.count { it in letters }
    val parts = mutableListOf<String>()
    when (count("y")) { 0 -> {}; 2 -> parts += "\"year\":\"2-digit\""; else -> parts += "\"year\":\"numeric\"" }
    when (count("ML")) { 0 -> {}; 1 -> parts += "\"month\":\"numeric\""; 2 -> parts += "\"month\":\"2-digit\""; 3 -> parts += "\"month\":\"short\""; else -> parts += "\"month\":\"long\"" }
    if (count("d") > 0) parts += "\"day\":\"numeric\""
    when (count("E")) { 0 -> {}; in 1..3 -> parts += "\"weekday\":\"short\""; else -> parts += "\"weekday\":\"long\"" }
    return "{${parts.joinToString(",")}}"
}

actual fun LocalDate.show(skeleton: String): String = intl(browserLocale(), year, month.number, day, optionsOf(skeleton))

actual fun DayOfWeek.localizedName(style: DayStyle): String {
    // The 5th of January 2026 was a Monday.
    val format = if (style == DayStyle.NARROW) "narrow" else "short"
    return intl(browserLocale(), 2026, 1, 4 + value, "{\"weekday\":\"$format\"}")
}

actual fun String.capitalized(): String = replaceFirstChar { it.uppercase() }
actual fun String.upper(): String = uppercase()

actual suspend fun httpRequest(method: String, url: String, token: String?, body: ByteArray?, type: String?): Pair<Int, ByteArray> =
    throw ServerError(0, "The web version does not sync yet")

actual fun deviceName(): String = "Web"
