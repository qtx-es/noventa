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
            val dark = isDark(model.data.themeMode)
            // Status bar icons follow the theme of the app, not the one of the system.
            LaunchedEffect(dark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(bars, bars)
            }
            AskForNotifications(hasPlan = model.data.cycles.isNotEmpty())
            NoventaTheme(dark) {
                NoventaApp(model)
                Disclaimer()
            }
        }
    }
}

@Composable
private fun navColors() = androidx.compose.material3.NavigationBarItemDefaults.colors(
    selectedIconColor = Ember,
    selectedTextColor = Ember,
    indicatorColor = Red.copy(alpha = 0.18f),
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
)

private enum class Tab(@StringRes val label: Int, val icon: Int) {
    CALENDAR(R.string.nav_calendar, R.drawable.ic_calendar),
    MEASURES(R.string.nav_body, R.drawable.ic_scale),
    PROGRESS(R.string.nav_progress, R.drawable.ic_progress),
    CYCLES(R.string.nav_plans, R.drawable.ic_dumbbell),
}

@Composable
private fun NoventaApp(model: TrackViewModel) {
    var tab by rememberSaveable { mutableStateOf(Tab.CALENDAR) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val date = open?.let(LocalDate::parse)
    var server by rememberSaveable { mutableStateOf(false) }
    var settings by rememberSaveable { mutableStateOf(false) }

    // Upright the tabs go along the bottom; lying down, along the side, where height is not wasted.
    val tabs = date == null && !server
    val side = isLandscape()
    Row(Modifier.fillMaxSize()) {
        if (tabs && side) {
            NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLow, windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)) {
                Spacer(Modifier.weight(1f))
                Tab.entries.forEach {
                    NavigationRailItem(
                        selected = tab == it,
                        onClick = { tab = it },
                        icon = { Icon(painterResource(it.icon), contentDescription = null) },
                        label = { Text(stringResource(it.label), maxLines = 1, style = MaterialTheme.typography.titleSmall.copy(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 14.sp)) },
                        colors = androidx.compose.material3.NavigationRailItemDefaults.colors(
                            selectedIconColor = Ember, selectedTextColor = Ember, indicatorColor = Red.copy(alpha = 0.18f),
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant, unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
                Spacer(Modifier.weight(1f))
            }
        }
        Scaffold(
            modifier = Modifier.weight(1f)
                .then(if (tabs && side) Modifier.consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Start)) else Modifier),
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (tabs && !side) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Tab.entries.forEach {
                            NavigationBarItem(
                                selected = tab == it,
                                onClick = { tab = it },
                                icon = { Icon(painterResource(it.icon), contentDescription = null) },
                                label = { Text(stringResource(it.label), maxLines = 1, style = MaterialTheme.typography.titleSmall.copy(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 14.sp)) },
                                colors = navColors(),
                            )
                        }
                    }
                }
            },
        ) { padding ->
            Box(Modifier.padding(padding).consumeWindowInsets(padding)) {
                if (server) {
                    BackHandler { server = false }
                    SyncScreen(model) { server = false }
                } else if (date != null) {
                    BackHandler { open = null }
                    DayScreen(model, date, onBack = { open = null })
                } else {
                    BackHandler(enabled = tab != Tab.CALENDAR) { tab = Tab.CALENDAR }
                    when (tab) {
                        Tab.CALENDAR -> CalendarScreen(model, { open = it.toString() }, { tab = Tab.CYCLES })
                        Tab.MEASURES -> MeasuresScreen(model)
                        Tab.PROGRESS -> ProgressScreen(model)
                        Tab.CYCLES -> Column(Modifier.fillMaxSize()) {
                            // Plans and settings share one tab, with a switch on top.
                            val pad = if (isShort()) 8.dp else 16.dp
                            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(start = pad, end = pad, top = 8.dp)) {
                                listOf(false to R.string.nav_plans, true to R.string.nav_settings).forEachIndexed { i, (isSettings, label) ->
                                    SegmentedButton(
                                        selected = settings == isSettings,
                                        onClick = { settings = isSettings },
                                        shape = SegmentedButtonDefaults.itemShape(i, 2),
                                        colors = SegmentedButtonDefaults.colors(
                                            activeContainerColor = Red.copy(alpha = 0.18f), activeContentColor = Ember,
                                            activeBorderColor = Red.copy(alpha = 0.5f),
                                        ),
                                        label = { Text(stringResource(label), style = MaterialTheme.typography.titleSmall.copy(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 15.sp)) },
                                    )
                                }
                            }
                            Box(Modifier.weight(1f)) {
                                if (settings) SettingsScreen(model) { server = true } else CyclesScreen(model)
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
