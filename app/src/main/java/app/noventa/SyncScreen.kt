package app.noventa

import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.material3.Icon
import androidx.compose.material3.Card
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.ui.res.stringResource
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
        TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
        Text(stringResource(R.string.server_title), style = MaterialTheme.typography.headlineSmall)
        NCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.size(56.dp).background(
                        if (active) GOOD.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                        CircleShape,
                    ),
                    Alignment.Center,
                ) {
                    Icon(
                        painterResource(R.drawable.ic_cloud),
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                        tint = if (active) GOOD else MaterialTheme.colorScheme.primary,
                    )
                }
                if (!connected) {
                    Text(stringResource(R.string.server_intro))
                } else if (!active) {
                    Text(
                        stringResource(if (model.otherAccount) R.string.other_account else R.string.server_has_data),
                        style = MaterialTheme.typography.titleMedium,
                    )
                } else {
                    Text(stringResource(R.string.connected_to, settings.url), style = MaterialTheme.typography.titleMedium)
                    if (settings.username.isNotEmpty()) Text(stringResource(R.string.signed_in_as, settings.username))
                    Text(
                        if (lastSync == 0L) stringResource(R.string.never_uploaded)
                        else stringResource(
                            R.string.last_copy,
                            DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, textLocale).format(Date(lastSync)),
                        ),
                    )
                    Text(
                        stringResource(R.string.auto_upload),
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
                url, { url = it.trim() }, stringResource(R.string.address), Modifier.fillMaxWidth(),
                options = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
            TextBox(
                username, { username = it.trim() }, stringResource(R.string.username), Modifier.fillMaxWidth(),
                options = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false),
            )
            TextBox(
                password, { password = it }, stringResource(R.string.password), Modifier.fillMaxWidth(),
                options = KeyboardOptions(keyboardType = KeyboardType.Password), secret = true,
            )
            if (model.codeNeeded) {
                TextBox(
                    code, { code = it.trim() }, stringResource(R.string.code_label), Modifier.fillMaxWidth(),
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
            ) { Text(stringResource(R.string.connect), style = MaterialTheme.typography.titleMedium) }
        } else if (!active) {
            NButton(onClick = { confirmDownload = true }, big, enabled = !busy) {
                Text(stringResource(R.string.bring_server))
            }
            OutlinedButton(onClick = { model.useLocalData() }, big, enabled = !busy) {
                Text(stringResource(R.string.upload_phone))
            }
            TextButton(onClick = { model.disconnect() }, enabled = !busy) { Text(stringResource(R.string.disconnect)) }
        } else {
            NButton(onClick = { confirmUpload = true }, big, enabled = !busy) {
                Text(stringResource(R.string.force_upload))
            }
            OutlinedButton(onClick = { confirmDownload = true }, big, enabled = !busy) {
                Text(stringResource(R.string.force_download))
            }
            TextButton(onClick = { browser.openUri(settings.url) }) { Text(stringResource(R.string.manage_account)) }
            TextButton(onClick = { model.disconnect() }, enabled = !busy) { Text(stringResource(R.string.disconnect)) }
        }
        OutlinedButton(
            onClick = { confirmReset = true },
            modifier = Modifier.padding(top = 24.dp).then(big),
            enabled = !busy,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) { Text(stringResource(R.string.reset_data)) }
        if (busy) CircularProgressIndicator()
        model.syncDone?.let { Text(it, color = GOOD) }
        (model.syncMessage ?: error)?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    })

    if (confirmReset) {
        ResetDialog(connected, onDismiss = { confirmReset = false }) { model.reset(it) }
    }
    if (confirmUpload) {
        Confirm(
            title = stringResource(R.string.force_upload_q),
            text = stringResource(if (model.data.isEmpty) R.string.force_upload_empty else R.string.force_upload_text),
            action = stringResource(R.string.upload),
            onDismiss = { confirmUpload = false },
        ) { model.forceUpload() }
    }
    if (confirmDownload) {
        Confirm(
            title = stringResource(R.string.force_download_q),
            text = stringResource(R.string.force_download_text),
            action = stringResource(R.string.download),
            onDismiss = { confirmDownload = false },
        ) { model.forceDownload() }
    }
}

/** Asks for something to be typed, so that it cannot happen by a slip of the finger. */
@Composable
private fun ResetDialog(connected: Boolean, onDismiss: () -> Unit, onReset: (String) -> Unit) {
    var typed by remember { mutableStateOf("") }
    val word = stringResource(R.string.confirm_word)
    val ready = if (connected) typed.isNotEmpty() else typed.trim().equals(word, ignoreCase = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reset_q)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(if (connected) R.string.reset_text_server else R.string.reset_text_phone))
                Text(stringResource(R.string.cannot_undo), color = MaterialTheme.colorScheme.error)
                TextBox(
                    typed, { typed = it },
                    if (connected) stringResource(R.string.server_password) else stringResource(R.string.type_to_confirm, word),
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
            ) { Text(stringResource(R.string.delete_all), color = if (ready) MaterialTheme.colorScheme.error else Color.Unspecified) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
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
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
