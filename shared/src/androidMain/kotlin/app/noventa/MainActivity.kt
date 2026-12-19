package app.noventa

import androidx.compose.material3.NavigationRailItem
import app.noventa.res.*
import androidx.compose.material3.NavigationRail
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.annotation.StringRes
import org.jetbrains.compose.resources.stringResource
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
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import org.jetbrains.compose.resources.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import org.jetbrains.compose.resources.painterResource
import androidx.lifecycle.viewmodel.compose.viewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val model: TrackViewModel = viewModel()
            // Always dark: light icons on the bars.
            LaunchedEffect(Unit) {
                val bars = SystemBarStyle.dark(Color.TRANSPARENT)
                enableEdgeToEdge(bars, bars)
            }
            AskForNotifications(hasPlan = model.data.cycles.isNotEmpty())
            val localeTag = stringResource(Res.string.locale_tag)
            remember(localeTag) { useTextLocale(this@MainActivity, localeTag) }
            CompositionLocalProvider(LocalNames provides rememberNames()) {
                NoventaTheme {
                    NoventaApp(model)
                    Disclaimer()
                }
            }
        }
    }
}

@Composable
private fun NoventaApp(model: TrackViewModel) {
    var page by rememberSaveable { mutableStateOf(Page.HOME) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    // The session to go straight into when the day is opened, if there is only one left to do.
    var straight by rememberSaveable { mutableStateOf<String?>(null) }
    var server by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { padding ->
        // Going into a day (or out of it) is a soft crossfade with a slight zoom, not a hard cut.
        AnimatedContent(
            targetState = Triple(server, open, page),
            // The fade works in a layer as big as the screen, so what runs on under the bars is not cut off while it lasts.
            modifier = Modifier.fillMaxSize(),
            transitionSpec = {
                val into = targetState.second != null && initialState.second == null
                val out = targetState.second == null && initialState.second != null
                // Not clipped: Home's flames and the backgrounds run on under the navigation bar, past the padding.
                (if (into) (fadeIn(tween(320, delayMillis = 60)) + scaleIn(tween(380), initialScale = 0.94f)) togetherWith fadeOut(tween(220))
                else if (out) (fadeIn(tween(320, delayMillis = 60)) + scaleIn(tween(380), initialScale = 1.05f)) togetherWith fadeOut(tween(220))
                else {
                    // Between places they travel like spokes of a hub: those left of Home come in from the left, those right of it from the right.
                    val way = Integer.signum(PAGE_ORDER.indexOf(targetState.third) - PAGE_ORDER.indexOf(initialState.third))
                    (fadeIn(tween(240)) + slideInHorizontally(tween(300)) { way * it / 8 }) togetherWith (fadeOut(tween(160)) + slideOutHorizontally(tween(300)) { -way * it / 8 })
                }) using SizeTransform(clip = false)
            },
            label = "screen",
        ) { (serverNow, openNow, pageNow) ->
            val dateNow = openNow?.let(LocalDate::parse)
            Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
                if (serverNow) {
                    BackHandler { server = false }
                    SyncScreen(model) { server = false }
                } else if (dateNow != null) {
                    BackHandler { open = null; straight = null }
                    DayScreen(model, dateNow, onBack = { open = null; straight = null }, start = straight)
                } else {
                    BackHandler(enabled = pageNow != Page.HOME) { page = Page.HOME }
                    when (pageNow) {
                        Page.HOME -> CalendarScreen(
                            model,
                            onOpen = { straight = null; open = it.toString() },
                            onStart = { day ->
                                val left = model.data.workoutsOn(day).filter { it !in model.data.day(day).done }
                                // Only worth going straight in when there is something to log; a session with no sets is just ticked off in the day.
                                straight = left.singleOrNull()?.takeIf { WORKOUTS[it]?.exercises?.isNotEmpty() == true }
                                open = day.toString()
                            },
                            onNewCycle = { page = Page.PLANS },
                            onGo = { page = it },
                        )
                        else -> Column(Modifier.fillMaxSize()) {
                            Box(Modifier.weight(1f)) {
                              androidx.compose.runtime.CompositionLocalProvider(LocalUnderBar provides PAGE_BAR_HEIGHT) {
                                when (pageNow) {
                                    Page.BODY -> MeasuresScreen(model)
                                    Page.PROGRESS -> ProgressScreen(model)
                                    Page.PLANS -> CyclesScreen(model)
                                    else -> SettingsScreen(model) { server = true }
                                }
                              }
                            }
                            val today = LocalDate.now()
                            val block = model.data.cycleOn(today)
                            PageBar(pageNow, { page = it }, block?.weeks ?: 0, block?.dayIndex(today) ?: 0, model.data.todayPending(today))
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
