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

/** The sync state, kept in localStorage so that it outlives the page. The token never leaves this browser. */
private class WebSyncSettings : SyncSettings {
    private val listeners = mutableListOf<() -> Unit>()
    private fun get(key: String) = WebStorage.local("sync.$key")
    private fun set(key: String, value: String?) { WebStorage.setLocal("sync.$key", value); listeners.toList().forEach { it() } }

    override var url: String
        get() = get("url").orEmpty()
        set(value) = set("url", value)
    override var token: String?
        get() = get("token")
        set(value) = set("token", value)
    override var username: String
        get() = get("username").orEmpty()
        set(value) = set("username", value)
    override var account: String?
        get() = get("account")
        set(value) = set("account", value)
    override var active: Boolean
        get() = get("active") == "true"
        set(value) = set("active", value.toString())
    override var pending: Boolean
        get() = get("pending") == "true"
        set(value) = set("pending", value.toString())
    override var lastSync: Long
        get() = get("lastSync")?.toLongOrNull() ?: 0L
        set(value) = set("lastSync", value.toString())
    override var error: String?
        get() = get("error")
        set(value) = set("error", value)

    override fun disconnect() {
        listOf("token", "active", "lastSync", "error", "pending").forEach { WebStorage.setLocal("sync.$it", null) }
        listeners.toList().forEach { it() }
    }

    override fun observe(onChange: () -> Unit): () -> Unit {
        listeners += onChange
        return { listeners -= onChange }
    }
}

/** The browser side of the app. The diary and the photos live in IndexedDB; the page uploads to the server itself. */
@OptIn(DelicateCoroutinesApi::class)
class WebEnv(private val loaded: AppData?) : Env {
    override val settings: SyncSettings = WebSyncSettings()
    private var latest: AppData? = loaded
    private var syncJob: Job? = null

    override fun readData(): AppData? = loaded
    override fun writeData(data: AppData) { latest = data; GlobalScope.launch { WebStorage.writeData(data) } }
    override fun deleteBrokenData() { GlobalScope.launch { WebStorage.removeBroken() } }

    override suspend fun importPhoto(date: LocalDate, source: PhotoSource): String? {
        val bytes = source.raw as? ByteArray ?: return null
        val name = "$date-${Clock.System.now().toEpochMilliseconds()}.jpg"
        return runCatching { WebStorage.putPhoto(name, bytes); name }.getOrNull()
    }

    override fun deletePhoto(name: String) { GlobalScope.launch { WebStorage.deletePhoto(name) } }
    override fun deleteAllPhotos() { GlobalScope.launch { WebStorage.clearPhotos() } }
    override suspend fun photoBytes(name: String): ByteArray? = WebStorage.photo(name)
    override suspend fun savePhoto(name: String, bytes: ByteArray) = WebStorage.putPhoto(name, bytes)

    /** Like the Android worker: waits a moment, uploads what is stored, and tries again later if the network or the server says no. */
    override fun scheduleSync(delaySeconds: Long) {
        syncJob?.cancel()
        syncJob = GlobalScope.launch {
            delay(delaySeconds * 1000)
            var wait = 30L
            while (true) {
                val token = settings.token
                if (token == null || !settings.active) return@launch
                try {
                    val data = latest
                    if (data != null && !data.isEmpty) {
                        Api(settings.url, token).upload(data) { photoBytes(it) }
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

    override fun cancelSync() { syncJob?.cancel(); syncJob = null }
    override fun scheduleReminders() {}
    override fun dismissReminder() {}
}
