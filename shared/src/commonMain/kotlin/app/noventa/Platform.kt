package app.noventa

/*
 * What differs from one platform to another and the rest of the code asks for.
 * Each platform fills these in under its own source set.
 */

/** The country of the device in ISO 3166 letters ("US"), or an empty string if unknown. */
expect fun deviceCountry(): String

/** [skeleton] names the fields wanted, such as "dMMM"; the language puts them in order. */
expect fun LocalDate.show(skeleton: String): String

/** SHORT is the form on its own, SHORT_FORMAT the one that goes inside a sentence or a date. */
enum class DayStyle { NARROW, SHORT, SHORT_FORMAT }

/** The name of a day of the week in the language of the texts. */
expect fun DayOfWeek.localizedName(style: DayStyle): String

/** Its first letter in capitals, as the language of the texts writes them. */
expect fun String.capitalized(): String

/** Upper case in the language of the texts. */
expect fun String.upper(): String
