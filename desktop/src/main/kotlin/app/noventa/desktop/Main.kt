package app.noventa.desktop

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.res.loadImageBitmap
import androidx.compose.ui.res.useResource
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.noventa.Disclaimer
import app.noventa.DesktopEnv
import app.noventa.LocalNames
import app.noventa.NoventaApp
import app.noventa.NoventaTheme
import app.noventa.TrackViewModel
import app.noventa.rememberNames

fun main() = application {
    val model = remember { TrackViewModel(DesktopEnv()) }
    val icon = remember { BitmapPainter(useResource("icon.png", ::loadImageBitmap)) }
    Window(
        onCloseRequest = ::exitApplication,
        title = "Noventa",
        icon = icon,
        state = rememberWindowState(size = DpSize(1100.dp, 780.dp)),
    ) {
        CompositionLocalProvider(LocalNames provides rememberNames()) {
            NoventaTheme {
                NoventaApp(model)
                Disclaimer()
            }
        }
    }
}
