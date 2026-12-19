package app.noventa

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.window.ComposeViewport

private fun noventaReady() { js("window.noventaReady && window.noventaReady()") }

private fun vibrate(ms: Int) { js("if (navigator.vibrate) navigator.vibrate(ms)") }

/** A short buzz where the browser allows it (Android); iOS has none and nothing happens. */
private object BrowserHaptics : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        vibrate(if (hapticFeedbackType == HapticFeedbackType.LongPress) 25 else 10)
    }
}

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport(viewportContainerId = "app") {
        // The diary is read from IndexedDB before the first screen, so that nothing is drawn empty.
        val model by produceState<TrackViewModel?>(null) { value = TrackViewModel(WebEnv(WebStorage.readData())) }
        model?.let {
            // The loading screen of the page goes once the first screen is there.
            LaunchedEffect(Unit) { withFrameNanos { }; withFrameNanos { }; noventaReady() }
            CompositionLocalProvider(LocalNames provides rememberNames(), LocalHapticFeedback provides BrowserHaptics) {
                NoventaTheme {
                    NoventaApp(it)
                    Disclaimer()
                }
            }
        }
    }
}
