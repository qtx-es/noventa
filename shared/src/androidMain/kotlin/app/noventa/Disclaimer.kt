package app.noventa

import android.content.Context
import app.noventa.res.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import org.jetbrains.compose.resources.stringResource

/** Says once, before anything else, that the app is nobody's official one. */
@Composable
fun Disclaimer() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("app", Context.MODE_PRIVATE) }
    var accepted by remember { mutableStateOf(prefs.getBoolean("disclaimer", false)) }
    if (accepted) return
    AlertDialog(
        // Only the button closes it.
        onDismissRequest = {},
        title = { Text(stringResource(Res.string.disclaimer_title)) },
        text = { Text(stringResource(Res.string.disclaimer_text)) },
        confirmButton = {
            TextButton(onClick = {
                prefs.edit().putBoolean("disclaimer", true).apply()
                accepted = true
            }) { Text(stringResource(Res.string.understood)) }
        },
    )
}
