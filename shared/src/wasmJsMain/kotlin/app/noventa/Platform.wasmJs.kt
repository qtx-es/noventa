package app.noventa

import app.noventa.res.Res
import kotlinx.coroutines.launch
import kotlinx.datetime.number
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toComposeImageBitmap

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

private fun now(): Double = js("performance.now()")

actual fun elapsedMillis(): Long = now().toLong()

actual val remindersAvailable: Boolean = false

@androidx.compose.runtime.Composable
actual fun ReminderDialog(onDismiss: () -> Unit) = onDismiss()

private fun intlNumber(value: Double): String = js("new Intl.NumberFormat(undefined, { maximumFractionDigits: 1 }).format(value)")

actual fun formatNumber(value: Double?): String = if (value == null) "—" else intlNumber(value)

private fun reducedMotion(): Boolean = js("window.matchMedia('(prefers-reduced-motion: reduce)').matches")

@androidx.compose.runtime.Composable
actual fun animationsOff(): Boolean = reducedMotion()

@androidx.compose.runtime.Composable
actual fun KeepScreenOn() {}

@androidx.compose.runtime.Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) {
    val latest = androidx.compose.runtime.rememberUpdatedState(onBack)
    androidx.compose.runtime.DisposableEffect(enabled) {
        if (!enabled) return@DisposableEffect onDispose {}
        val entry = BackEntry { latest.value() }
        BackStack.add(entry)
        onDispose { BackStack.remove(entry) }
    }
}

private class BackEntry(val onBack: () -> Unit)

private fun historyPush() { js("history.pushState({ noventa: true }, '')") }
private fun historyBack() { js("history.back()") }
private fun listenPop(callback: () -> Unit) { js("window.addEventListener('popstate', () => callback())") }

/**
 * Back in the browser (and the iOS gesture) must go back inside the app, not leave it. While some screen wants
 * the back press, one extra history entry sits on top; going back consumes it and the newest screen is told.
 */
private object BackStack {
    private val entries = mutableListOf<BackEntry>()
    private var sentinel = false
    private var silent = false

    init {
        listenPop {
            if (silent) { silent = false; return@listenPop }
            sentinel = false
            entries.lastOrNull()?.onBack?.invoke()
            // The screen that was told may still be there (it can refuse to go back): keep a place for the next press.
            sync()
        }
    }

    fun add(entry: BackEntry) { entries += entry; sync() }
    fun remove(entry: BackEntry) { entries.remove(entry); sync() }

    private fun sync() {
        if (entries.isNotEmpty() && !sentinel) { historyPush(); sentinel = true }
        else if (entries.isEmpty() && sentinel) { sentinel = false; silent = true; historyBack() }
    }
}

private fun storageGet(key: String): String? = js("window.localStorage.getItem(key)")
private fun storageSet(key: String, value: String) { js("window.localStorage.setItem(key, value)") }

@androidx.compose.runtime.Composable
actual fun rememberPrefs(name: String): Prefs = androidx.compose.runtime.remember(name) {
    object : Prefs {
        override fun getBoolean(key: String, default: Boolean) = storageGet("$name.$key")?.let { it == "true" } ?: default
        override fun putBoolean(key: String, value: Boolean) = storageSet("$name.$key", value.toString())
    }
}

actual fun imageOfPixels(pixels: IntArray, side: Int): androidx.compose.ui.graphics.ImageBitmap {
    val bitmap = org.jetbrains.skia.Bitmap()
    bitmap.allocPixels(org.jetbrains.skia.ImageInfo.makeN32(side, side, org.jetbrains.skia.ColorAlphaType.PREMUL))
    val bytes = ByteArray(pixels.size * 4)
    pixels.forEachIndexed { i, argb ->
        // N32 is blue, green, red, alpha in memory.
        bytes[i * 4] = argb.toByte()
        bytes[i * 4 + 1] = (argb shr 8).toByte()
        bytes[i * 4 + 2] = (argb shr 16).toByte()
        bytes[i * 4 + 3] = (argb shr 24).toByte()
    }
    bitmap.installPixels(bytes)
    return org.jetbrains.skia.Image.makeFromBitmap(bitmap).toComposeImageBitmap()
}

actual val blurSupported: Boolean = true



private fun intlDateTime(millis: Double): String = js("new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(millis))")

actual fun dateTimeText(epochMillis: Long): String = intlDateTime(epochMillis.toDouble())

@androidx.compose.runtime.Composable
actual fun scriptFont(tag: String, heading: Boolean): androidx.compose.ui.text.font.FontFamily? {
    val file = when (tag) {
        "zh", "ko" -> if (heading) "noto_cjk_bold" else "noto_cjk_medium"
        "hi" -> if (heading) "noto_hindi_bold" else "noto_hindi_medium"
        else -> return null
    }
    // These fonts are read as files: they only exist in the browser build.
    val bytes by androidx.compose.runtime.produceState<ByteArray?>(null, file) { value = Res.readBytes("font/$file.ttf") }
    val data = bytes ?: return null
    // One weight for all: these fonts carry only what the texts need.
    return androidx.compose.runtime.remember(data) {
        androidx.compose.ui.text.font.FontFamily(
            listOf(400, 500, 600, 700, 800).map { androidx.compose.ui.text.platform.Font(file, data, androidx.compose.ui.text.font.FontWeight(it)) },
        )
    }
}

@androidx.compose.runtime.Composable
actual fun rememberPhotoPicker(onPicked: (PhotoSource) -> Unit): () -> Unit {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val latest = androidx.compose.runtime.rememberUpdatedState(onPicked)
    return { scope.launch { WebStorage.pickPhoto()?.let { latest.value(PhotoSource(it)) } } }
}

@androidx.compose.runtime.Composable
actual fun rememberPhotoLoader(): suspend (String) -> androidx.compose.ui.graphics.ImageBitmap? = { name ->
    WebStorage.photo(name)?.let { runCatching { org.jetbrains.skia.Image.makeFromEncoded(it).toComposeImageBitmap() }.getOrNull() }
}

@androidx.compose.runtime.Composable
actual fun rememberFileExporter(): (name: String, content: ByteArray) -> Unit = { name, content -> WebStorage.download(name, content.decodeToString()) }

@androidx.compose.runtime.Composable
actual fun rememberFileImporter(limit: Int, onText: (String?) -> Unit): () -> Unit {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val latest = androidx.compose.runtime.rememberUpdatedState(onText)
    return { scope.launch { latest.value(WebStorage.pickText(limit)) } }
}
