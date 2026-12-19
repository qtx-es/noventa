package app.noventa

import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlin.time.Clock

/** The browser side of the app. The diary and the photos live in IndexedDB; nothing is synced yet. */
@OptIn(DelicateCoroutinesApi::class)
class WebEnv(private val loaded: AppData?) : Env {
    override val settings: SyncSettings = object : SyncSettings {
        override var url = ""
        override var token: String? = null
        override var username = ""
        override var account: String? = null
        override var active = false
        override var pending = false
        override var lastSync = 0L
        override var error: String? = null
        override fun disconnect() { token = null; active = false; lastSync = 0; error = null; pending = false }
        override fun observe(onChange: () -> Unit): () -> Unit = {}
    }

    override fun readData(): AppData? = loaded
    override fun writeData(data: AppData) { GlobalScope.launch { WebStorage.writeData(data) } }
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
    override fun scheduleSync(delaySeconds: Long) {}
    override fun cancelSync() {}
    override fun scheduleReminders() {}
    override fun dismissReminder() {}
}
