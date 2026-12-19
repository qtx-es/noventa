package app.noventa

import androidx.compose.ui.graphics.asImageBitmap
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
