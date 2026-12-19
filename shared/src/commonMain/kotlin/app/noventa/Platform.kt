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

/** Milliseconds from a clock that only goes forward. */
expect fun elapsedMillis(): Long

/** The moment the figure of the encouragement scene started moving. */
internal var introStart = 0L

/** A number with at most one decimal, written the way the language of the texts does. */
expect fun formatNumber(value: Double?): String

/** Whether this platform can show notifications at set times. */
expect val remindersAvailable: Boolean

@androidx.compose.runtime.Composable
expect fun ReminderDialog(onDismiss: () -> Unit)

/** The 3D figure of an exercise, or nothing if it has no scene. */
@androidx.compose.runtime.Composable
internal expect fun ExerciseFigure3D(exercise: String, color: androidx.compose.ui.graphics.Color, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier, turnable: Boolean = true)

/** True when the user has turned animations off in the system. */
@androidx.compose.runtime.Composable
expect fun animationsOff(): Boolean

/** Keeps the screen on while this is shown. */
@androidx.compose.runtime.Composable
expect fun KeepScreenOn()

/** Calls [onBack] when the user goes back (the system gesture or key). */
@androidx.compose.runtime.Composable
expect fun BackHandler(enabled: Boolean = true, onBack: () -> Unit)

/** Small settings kept between runs. */
interface Prefs {
    fun getBoolean(key: String, default: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)
}

@androidx.compose.runtime.Composable
expect fun rememberPrefs(name: String): Prefs

/** A square picture from its pixels, as 0xAARRGGBB. */
expect fun imageOfPixels(pixels: IntArray, side: Int): androidx.compose.ui.graphics.ImageBitmap

/** Whether a blurred copy of what is behind a panel can be drawn. */
expect val blurSupported: Boolean

/** Opens the picker of the device and hands the chosen image to [onPicked]; the result is what starts it. */
@androidx.compose.runtime.Composable
expect fun rememberPhotoPicker(onPicked: (PhotoSource) -> Unit): () -> Unit

/** Loads a stored progress photo, or null if it cannot be read. */
@androidx.compose.runtime.Composable
expect fun rememberPhotoLoader(): suspend (String) -> androidx.compose.ui.graphics.ImageBitmap?

/** Writes a file the user names, through the system's save dialog; the result is what starts it. */
@androidx.compose.runtime.Composable
expect fun rememberFileExporter(): (name: String, content: ByteArray) -> Unit

/** Asks the user for a file and hands its text (at most [limit] bytes) to [onText]; null if it could not be read. */
@androidx.compose.runtime.Composable
expect fun rememberFileImporter(limit: Int, onText: (String?) -> Unit): () -> Unit

/** A moment, in epoch milliseconds, as a date and time in the language of the texts. */
expect fun dateTimeText(epochMillis: Long): String

/**
 * The font that has the letters of a language the main fonts lack (Chinese, Korean, Hindi), or null when they do.
 * The browser has no system fonts to fall back to, so it carries its own; Android uses the system's.
 */
@androidx.compose.runtime.Composable
expect fun scriptFont(tag: String, heading: Boolean): androidx.compose.ui.text.font.FontFamily?
