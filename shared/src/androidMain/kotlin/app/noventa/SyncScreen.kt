package app.noventa

import androidx.compose.ui.draw.clip
import app.noventa.res.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Row
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.material3.Icon
import androidx.compose.material3.Card
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import org.jetbrains.compose.resources.stringResource
import android.content.SharedPreferences
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

@Composable
fun SyncScreen(model: TrackViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val settings = remember { SyncSettings(context) }
    // The worker writes its result to the preferences; redraw when it does.
    var version by remember { mutableIntStateOf(0) }
    DisposableEffect(settings) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> version++ }
        settings.prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { settings.prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    var url by rememberSaveable { mutableStateOf(settings.url) }
    var username by rememberSaveable { mutableStateOf(settings.username) }
    var password by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    val browser = LocalUriHandler.current
    var confirmDownload by rememberSaveable { mutableStateOf(false) }
    var confirmUpload by rememberSaveable { mutableStateOf(false) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }
    val connected = remember(version) { settings.token != null }
    val active = remember(version) { settings.active }
    val lastSync = remember(version) { settings.lastSync }
    val error = remember(version) { settings.error }
    val busy = model.syncBusy
    // It is only needed to connect: it must not wait in the field for the next one.
    LaunchedEffect(connected) { if (connected) password = "" }

    Panes(spacing = 10, first = {
        TextButton(onClick = onBack) { Text(stringResource(Res.string.back)) }
        Text(stringResource(Res.string.server_title), style = MaterialTheme.typography.headlineSmall)
        // What is going on with the server, at a glance: a tile, a state, and the details under it.
        NCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(52.dp).clip(RoundedCornerShape(16.dp))
                            .background(if (active) GOOD.copy(alpha = 0.2f) else Red.copy(alpha = 0.16f)),
                        Alignment.Center,
                    ) {
                        Icon(
                            painterResource(Res.drawable.ic_cloud),
                            contentDescription = null,
                            modifier = Modifier.size(28.dp),
                            tint = if (active) GOOD else Ember,
                        )
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(if (active) Res.string.server_on else Res.string.server_off),
                            style = MaterialTheme.typography.titleLarge,
                            color = if (active) GOOD else MaterialTheme.colorScheme.onSurface,
                        )
                        if (active) Text(settings.url, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
                if (!connected) {
                    Text(stringResource(Res.string.server_intro), color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else if (!active) {
                    Text(stringResource(if (model.otherAccount) Res.string.other_account else Res.string.server_has_data))
                } else {
                    if (settings.username.isNotEmpty()) Text(stringResource(Res.string.signed_in_as, settings.username))
                    Text(
                        if (lastSync == 0L) stringResource(Res.string.never_uploaded)
                        else stringResource(
                            Res.string.last_copy,
                            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, textLocale).format(Date(lastSync)),
                        ),
                    )
                    Text(
                        stringResource(Res.string.auto_upload),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }, second = {
        val big = Modifier.fillMaxWidth().height(54.dp)
        if (!connected) {
            TextBox(
                url, { url = it.trim() }, stringResource(Res.string.address), Modifier.fillMaxWidth(),
                options = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
            TextBox(
                username, { username = it.trim() }, stringResource(Res.string.username), Modifier.fillMaxWidth(),
                options = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false),
            )
            TextBox(
                password, { password = it }, stringResource(Res.string.password), Modifier.fillMaxWidth(),
                options = KeyboardOptions(keyboardType = KeyboardType.Password), secret = true,
            )
            if (model.codeNeeded) {
                TextBox(
                    code, { code = it.trim() }, stringResource(Res.string.code_label), Modifier.fillMaxWidth(),
                    options = KeyboardOptions(keyboardType = KeyboardType.Ascii, autoCorrectEnabled = false),
                )
            }
            NButton(
                onClick = {
                    model.connect(url, username, password, code)
                    code = ""
                },
                enabled = !busy && username.isNotEmpty() && password.isNotEmpty() && url.startsWith("https://"),
                modifier = big,
            ) { Text(stringResource(Res.string.connect), style = MaterialTheme.typography.titleMedium) }
        } else if (!active) {
            NButton(onClick = { confirmDownload = true }, big, enabled = !busy) {
                Text(stringResource(Res.string.bring_server))
            }
            NOutlinedButton(onClick = { model.useLocalData() }, big, enabled = !busy) {
                Text(stringResource(Res.string.upload_phone))
            }
            NOutlinedButton(onClick = { model.disconnect() }, big, enabled = !busy, danger = true) { Text(stringResource(Res.string.disconnect)) }
        } else {
            NButton(onClick = { confirmUpload = true }, big, enabled = !busy) {
                Text(stringResource(Res.string.force_upload))
            }
            NOutlinedButton(onClick = { confirmDownload = true }, big, enabled = !busy) {
                Text(stringResource(Res.string.force_download))
            }
            NOutlinedButton(onClick = { browser.openUri(settings.url) }, big) { Text(stringResource(Res.string.manage_account)) }
            NOutlinedButton(onClick = { model.disconnect() }, big, enabled = !busy, danger = true) { Text(stringResource(Res.string.disconnect)) }
        }
        NOutlinedButton(
            onClick = { confirmReset = true },
            modifier = Modifier.padding(top = 16.dp).then(big),
            enabled = !busy,
            danger = true,
        ) { Text(stringResource(Res.string.reset_data)) }
        if (busy) CircularProgressIndicator()
        model.syncDone?.let { Text(it, color = GOOD) }
        (model.syncMessage ?: error)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    })

    if (confirmReset) {
        ResetDialog(connected, onDismiss = { confirmReset = false }) { model.reset(it) }
    }
    if (confirmUpload) {
        Confirm(
            title = stringResource(Res.string.force_upload_q),
            text = stringResource(if (model.data.isEmpty) Res.string.force_upload_empty else Res.string.force_upload_text),
            action = stringResource(Res.string.upload),
            onDismiss = { confirmUpload = false },
        ) { model.forceUpload() }
    }
    if (confirmDownload) {
        Confirm(
            title = stringResource(Res.string.force_download_q),
            text = stringResource(Res.string.force_download_text),
            action = stringResource(Res.string.download),
            onDismiss = { confirmDownload = false },
        ) { model.forceDownload() }
    }
}

/** Asks for something to be typed, so that it cannot happen by a slip of the finger. */
@Composable
private fun ResetDialog(connected: Boolean, onDismiss: () -> Unit, onReset: (String) -> Unit) {
    var typed by remember { mutableStateOf("") }
    val word = stringResource(Res.string.confirm_word)
    val ready = if (connected) typed.isNotEmpty() else typed.trim().equals(word, ignoreCase = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.reset_q)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(if (connected) Res.string.reset_text_server else Res.string.reset_text_phone))
                Text(stringResource(Res.string.cannot_undo), color = MaterialTheme.colorScheme.error)
                TextBox(
                    typed, { typed = it },
                    if (connected) stringResource(Res.string.server_password) else stringResource(Res.string.type_to_confirm, word),
                    Modifier.fillMaxWidth(),
                    options = KeyboardOptions(keyboardType = if (connected) KeyboardType.Password else KeyboardType.Text),
                    secret = connected,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    onReset(typed)
                },
                enabled = ready,
            ) { Text(stringResource(Res.string.delete_all), color = if (ready) MaterialTheme.colorScheme.error else Color.Unspecified) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun Confirm(title: String, text: String, action: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = {
                onDismiss()
                onConfirm()
            }) { Text(action) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
