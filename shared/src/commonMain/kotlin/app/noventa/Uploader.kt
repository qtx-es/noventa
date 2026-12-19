package app.noventa

import app.noventa.res.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock

/**
 * What the Android worker does, for platforms that have none: waits a moment, uploads what is stored, and tries
 * again later if the network says no. A refusal from the server is not retried.
 */
@OptIn(DelicateCoroutinesApi::class)
class Uploader(
    private val settings: SyncSettings,
    private val data: () -> AppData?,
    private val photo: suspend (String) -> ByteArray?,
) {
    private var job: Job? = null

    fun schedule(delaySeconds: Long) {
        job?.cancel()
        job = GlobalScope.launch {
            delay(delaySeconds * 1000)
            var wait = 30L
            while (true) {
                val token = settings.token
                if (token == null || !settings.active) return@launch
                try {
                    val current = data()
                    if (current != null && !current.isEmpty) {
                        Api(settings.url, token).upload(current, photoBytes = photo)
                        settings.lastSync = Clock.System.now().toEpochMilliseconds()
                        settings.error = null
                        settings.pending = false
                    }
                    return@launch
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    val code = (e as? ServerError)?.code
                    if (code == 401) {
                        settings.disconnect()
                        settings.error = getString(Res.string.session_expired)
                        return@launch
                    }
                    settings.error = if (code != null) getString(Res.string.err_code, code) else getString(Res.string.offline)
                    if (code != null) return@launch
                    delay(wait * 1000)
                    wait = minOf(wait * 2, 600)
                }
            }
        }
    }

    fun cancel() { job?.cancel(); job = null }
}
