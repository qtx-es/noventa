package app.noventa

import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

actual fun elapsedMillis(): Long = android.os.SystemClock.elapsedRealtime()

actual val remindersAvailable: Boolean = true

@androidx.compose.runtime.Composable
actual fun animationsOff(): Boolean =
    androidx.compose.ui.platform.LocalContext.current.let {
        android.provider.Settings.Global.getFloat(it.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }

@androidx.compose.runtime.Composable
actual fun KeepScreenOn() {
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

@androidx.compose.runtime.Composable
actual fun BackHandler(enabled: Boolean, onBack: () -> Unit) = androidx.activity.compose.BackHandler(enabled, onBack)

@androidx.compose.runtime.Composable
actual fun rememberPrefs(name: String): Prefs {
    val context = androidx.compose.ui.platform.LocalContext.current
    return androidx.compose.runtime.remember(name) {
        val prefs = context.getSharedPreferences(name, android.content.Context.MODE_PRIVATE)
        object : Prefs {
            override fun getBoolean(key: String, default: Boolean) = prefs.getBoolean(key, default)
            override fun putBoolean(key: String, value: Boolean) = prefs.edit().putBoolean(key, value).apply()
        }
    }
}

actual fun imageOfPixels(pixels: IntArray, side: Int): androidx.compose.ui.graphics.ImageBitmap =
    android.graphics.Bitmap.createBitmap(pixels, side, side, android.graphics.Bitmap.Config.ARGB_8888).asImageBitmap()

actual val blurSupported: Boolean = android.os.Build.VERSION.SDK_INT >= 31

actual fun formatNumber(value: Double?): String =
    if (value == null) "—" else java.text.NumberFormat.getInstance(textLocale).apply { maximumFractionDigits = 1 }.format(value)

@androidx.compose.runtime.Composable
actual fun rememberPhotoPicker(onPicked: (PhotoSource) -> Unit): () -> Unit {
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { onPicked(PhotoSource(it)) }
    }
    return {
        launcher.launch(
            androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }
}

@androidx.compose.runtime.Composable
actual fun rememberPhotoLoader(): suspend (String) -> androidx.compose.ui.graphics.ImageBitmap? {
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    return { name ->
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { Photos.load(context, name)?.asImageBitmap() }
    }
}

@androidx.compose.runtime.Composable
actual fun rememberFileExporter(): (name: String, content: ByteArray) -> Unit {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var pending by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<ByteArray?>(null) }
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val bytes = pending
        if (uri != null && bytes != null) {
            scope.launch(Dispatchers.IO) {
                runCatching { context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(bytes) } }
            }
        }
    }
    return { name, content -> pending = content; launcher.launch(name) }
}

@androidx.compose.runtime.Composable
actual fun rememberFileImporter(limit: Int, onText: (String?) -> Unit): () -> Unit {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri: android.net.Uri? ->
        if (uri != null) scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val buffer = ByteArray(limit)
                        var size = 0
                        while (size < limit) {
                            val read = input.read(buffer, size, limit - size)
                            if (read < 0) break
                            size += read
                        }
                        buffer.decodeToString(0, size)
                    }
                }.getOrNull()
            }
            onText(text)
        }
    }
    return { launcher.launch(arrayOf("*/*")) }
}

actual fun dateTimeText(epochMillis: Long): String =
    java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT, textLocale).format(java.util.Date(epochMillis))

@androidx.compose.runtime.Composable
actual fun scriptFont(tag: String, heading: Boolean): androidx.compose.ui.text.font.FontFamily? = null
