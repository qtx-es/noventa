package app.noventa

import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRail
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import android.graphics.Color
import android.os.Bundle
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        useTextLocale(this)
        enableEdgeToEdge()
        setContent {
            val model: TrackViewModel = viewModel()
            // Always dark: light icons on the bars.
            LaunchedEffect(Unit) {
                val bars = SystemBarStyle.dark(Color.TRANSPARENT)
                enableEdgeToEdge(bars, bars)
            }
            AskForNotifications(hasPlan = model.data.cycles.isNotEmpty())
            NoventaTheme {
                NoventaApp(model)
                Disclaimer()
            }
        }
    }
}

@Composable
private fun NoventaApp(model: TrackViewModel) {
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    var server by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { padding ->
        // Going into a day (or out of it) is a soft crossfade with a slight zoom, not a hard cut.
        AnimatedContent(
            targetState = Triple(server, open, page),
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
            transitionSpec = {
                val into = targetState.second != null && initialState.second == null
                val out = targetState.second == null && initialState.second != null
                if (into) (fadeIn(tween(320, delayMillis = 60)) + scaleIn(tween(380), initialScale = 0.94f)) togetherWith fadeOut(tween(220))
                else if (out) (fadeIn(tween(320, delayMillis = 60)) + scaleIn(tween(380), initialScale = 1.05f)) togetherWith fadeOut(tween(220))
                else fadeIn(tween(220)) togetherWith fadeOut(tween(160))
            },
            label = "screen",
        ) { (serverNow, openNow, pageNow) ->
            val dateNow = openNow?.let(LocalDate::parse)
            Box(Modifier.fillMaxSize()) {
                if (serverNow) {
                    BackHandler { server = false }
                    SyncScreen(model) { server = false }
                } else if (dateNow != null) {
                    BackHandler { open = null }
                    DayScreen(model, dateNow, onBack = { open = null })
                } else {
                    BackHandler(enabled = pageNow != Page.HOME) { page = Page.HOME }
                    when (pageNow) {
                        Page.HOME -> CalendarScreen(model, { open = it.toString() }, { page = Page.PLANS }, { page = it })
                        else -> Column(Modifier.fillMaxSize()) {
                            BackToHome { page = Page.HOME }
                            Box(Modifier.weight(1f)) {
                                when (pageNow) {
                                    Page.BODY -> MeasuresScreen(model)
                                    Page.PROGRESS -> ProgressScreen(model)
                                    Page.PLANS -> CyclesScreen(model)
                                    else -> SettingsScreen(model) { server = true }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Android 13 needs permission; it is asked once, when there is a plan to remind of. */
@Composable
private fun AskForNotifications(hasPlan: Boolean) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(hasPlan) {
        val settings = ReminderSettings(context)
        if (hasPlan && settings.enabled && !settings.asked) {
            settings.asked = true
            request.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
