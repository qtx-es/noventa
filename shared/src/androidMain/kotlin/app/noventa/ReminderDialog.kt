package app.noventa

import org.jetbrains.compose.resources.stringResource
import app.noventa.res.*
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat

@OptIn(ExperimentalLayoutApi::class)
@Composable
actual fun ReminderDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { ReminderSettings(context) }
    var enabled by remember { mutableStateOf(settings.enabled) }
    var hours by remember { mutableStateOf(settings.hours) }
    val allowed = NotificationManagerCompat.from(context).areNotificationsEnabled()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.reminders)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.remind_me), Modifier.weight(1f))
                    Switch(enabled, {
                        enabled = it
                        settings.enabled = it
                        Reminders.schedule(context)
                    })
                }
                if (enabled) {
                    Text(stringResource(Res.string.remind_hint))
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        REMINDER_HOURS.forEach { hour ->
                            FilterChip(
                                selected = hour in hours,
                                onClick = {
                                    hours = if (hour in hours) hours - hour else hours + hour
                                    settings.hours = hours
                                    Reminders.schedule(context)
                                },
                                label = { Text("$hour:00") },
                            )
                        }
                    }
                    if (!allowed) {
                        Text(stringResource(Res.string.notif_blocked), color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                            )
                        }) { Text(stringResource(Res.string.open_settings)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.done)) } },
    )
}
