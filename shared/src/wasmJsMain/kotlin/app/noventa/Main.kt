package app.noventa

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport {
        // The diary is read from IndexedDB before the first screen, so that nothing is drawn empty.
        val model by produceState<TrackViewModel?>(null) { value = TrackViewModel(WebEnv(WebStorage.readData())) }
        model?.let {
            CompositionLocalProvider(LocalNames provides rememberNames()) {
                NoventaTheme {
                    NoventaApp(it)
                    Disclaimer()
                }
            }
        }
    }
}
