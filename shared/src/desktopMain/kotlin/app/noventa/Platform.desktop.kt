package app.noventa

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.number
import java.awt.FileDialog
import java.awt.Frame
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.TextStyle
import java.util.Locale
import java.util.prefs.Preferences
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam

/** The language of the texts: the one of the system. */
private val textLocale: Locale get() = Locale.getDefault()

actual fun deviceCountry(): String = Locale.getDefault().country

/** The JDK wants the letters of a skeleton in the order of the standard (year, month, day...); Android takes any. */
private fun ordered(skeleton: String): String {
    val order = "GyYuUrQqMLlwWEecdD FgaBbhHKkmsSvzZ"
    return skeleton.toList().sortedBy { order.indexOf(it) }.joinToString("")
}

actual fun LocalDate.show(skeleton: String): String =
    DateTimeFormatterBuilder().appendLocalized(ordered(skeleton)).toFormatter(textLocale)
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

actual fun String.capitalized(): String = replaceFirstChar { it.titlecase(textLocale) }
actual fun String.upper(): String = uppercase(textLocale)

actual fun elapsedMillis(): Long = System.nanoTime() / 1_000_000

actual fun formatNumber(value: Double?): String =
    if (value == null) "—" else java.text.NumberFormat.getInstance(textLocale).apply { maximumFractionDigits = 1 }.format(value)

actual val remindersAvailable: Boolean = false

@Composable
actual fun ReminderDialog(onDismiss: () -> Unit) = onDismiss()

@Composable
actual fun animationsOff(): Boolean = false

@Composable
actual fun KeepScreenOn() {}

@Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) {}

actual val blurSupported: Boolean = true

@Composable
actual fun scriptFont(tag: String, heading: Boolean): FontFamily? = null

actual fun dateTimeText(epochMillis: Long): String =
    java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT, textLocale)
        .format(java.util.Date(epochMillis))

@Composable
actual fun rememberPrefs(name: String): Prefs = remember(name) {
    val node = Preferences.userRoot().node("app/noventa/$name")
    object : Prefs {
        override fun getBoolean(key: String, default: Boolean) = node.getBoolean(key, default)
        override fun putBoolean(key: String, value: Boolean) { node.putBoolean(key, value); node.flush() }
    }
}

/** Asks for a file with the system's own dialog. Blocks until the person chooses. */
private fun chooseFile(title: String, mode: Int, name: String? = null): File? {
    val dialog = FileDialog(null as Frame?, title, mode)
    if (name != null) dialog.file = name
    dialog.isVisible = true
    val file = dialog.file ?: return null
    return File(dialog.directory, file)
}

@Composable
actual fun rememberPhotoPicker(onPicked: (PhotoSource) -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val latest = rememberUpdatedState(onPicked)
    return {
        scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                chooseFile("Photo", FileDialog.LOAD)?.let { runCatching { scaledJpeg(it.readBytes(), 1600) }.getOrNull() }
            }
            if (bytes != null) latest.value(PhotoSource(bytes))
        }
    }
}

/** A JPEG of at most [max] pixels on its side. */
internal fun scaledJpeg(source: ByteArray, max: Int): ByteArray {
    val image = ImageIO.read(source.inputStream()) ?: error("Not an image")
    val scale = minOf(1.0, max.toDouble() / maxOf(image.width, image.height))
    val width = (image.width * scale).toInt().coerceAtLeast(1)
    val height = (image.height * scale).toInt().coerceAtLeast(1)
    // JPEG has no alpha: draw on a plain RGB picture.
    val out = java.awt.image.BufferedImage(width, height, java.awt.image.BufferedImage.TYPE_INT_RGB)
    out.createGraphics().apply {
        setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        drawImage(image, 0, 0, width, height, null)
        dispose()
    }
    val writer = ImageIO.getImageWritersByFormatName("jpeg").next()
    val params = writer.defaultWriteParam.apply { compressionMode = ImageWriteParam.MODE_EXPLICIT; compressionQuality = 0.88f }
    val bytes = ByteArrayOutputStream()
    ImageIO.createImageOutputStream(bytes).use { stream ->
        writer.output = stream
        writer.write(null, IIOImage(out, null, null), params)
    }
    writer.dispose()
    return bytes.toByteArray()
}

@Composable
actual fun rememberPhotoLoader(): suspend (String) -> ImageBitmap? = { name ->
    withContext(Dispatchers.IO) {
        val file = DesktopFiles.photo(name)
        if (!file.exists()) null
        else runCatching { org.jetbrains.skia.Image.makeFromEncoded(file.readBytes()).toComposeImageBitmap() }.getOrNull()
    }
}

@Composable
actual fun rememberFileExporter(): (name: String, content: ByteArray) -> Unit {
    val scope = rememberCoroutineScope()
    return { name, content ->
        scope.launch(Dispatchers.IO) {
            chooseFile("Save", FileDialog.SAVE, name)?.let { runCatching { it.writeBytes(content) } }
        }
    }
}

@Composable
actual fun rememberFileImporter(limit: Int, onText: (String?) -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val latest = rememberUpdatedState(onText)
    return {
        scope.launch {
            val chosen = withContext(Dispatchers.IO) { chooseFile("Open", FileDialog.LOAD) }
            if (chosen != null) {
                latest.value(withContext(Dispatchers.IO) {
                    runCatching { chosen.inputStream().use { it.readNBytes(limit).decodeToString() } }.getOrNull()
                })
            }
        }
    }
}

actual suspend fun httpRequest(method: String, url: String, token: String?, body: ByteArray?, type: String?): Pair<Int, ByteArray> =
    withContext(Dispatchers.IO) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 15_000
            connection.readTimeout = 60_000
            // A redirect would carry the token somewhere else.
            connection.instanceFollowRedirects = false
            token?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", type)
                connection.setFixedLengthStreamingMode(body.size)
                connection.outputStream.use { it.write(body) }
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                val reason = connection.errorStream?.use { it.readBytes().decodeToString().take(200).trim() }
                throw ServerError(code, reason.orEmpty())
            }
            code to connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }

actual fun deviceName(): String = System.getProperty("os.name") + " (desktop)"
