package app.noventa

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport {
        val model = remember { TrackViewModel(WebEnv()) }
        CompositionLocalProvider(LocalNames provides rememberNames()) {
            NoventaTheme {
                NoventaApp(model)
                Disclaimer()
            }
        }
    }
}
