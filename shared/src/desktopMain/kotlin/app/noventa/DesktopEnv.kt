package app.noventa

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.prefs.Preferences
import kotlin.time.Clock

/** Where the desktop app keeps its files, the usual place of each system. */
object DesktopFiles {
    val directory: File by lazy {
        val os = System.getProperty("os.name").lowercase()
        val home = System.getProperty("user.home")
        val base = when {
            "win" in os -> File(System.getenv("APPDATA") ?: "$home/AppData/Roaming", "Noventa")
            "mac" in os -> File(home, "Library/Application Support/Noventa")
            else -> File(System.getenv("XDG_DATA_HOME") ?: "$home/.local/share", "noventa")
        }
        base.also { it.mkdirs() }
    }

    fun photo(name: String) = File(File(directory, "photos"), name)
}

/** The sync state, in the user's preferences. */
private class DesktopSyncSettings : SyncSettings {
    private val node = Preferences.userRoot().node("app/noventa/sync")
    private val listeners = mutableListOf<() -> Unit>()
    private fun changed() { node.flush(); listeners.toList().forEach { it() } }

    override var url: String
        get() = node.get("url", "")
        set(value) { node.put("url", value); changed() }
    override var token: String?
        get() = node.get("token", null)
        set(value) { if (value == null) node.remove("token") else node.put("token", value); changed() }
    override var username: String
        get() = node.get("username", "")
        set(value) { node.put("username", value); changed() }
    override var account: String?
        get() = node.get("account", null)
        set(value) { if (value == null) node.remove("account") else node.put("account", value); changed() }
    override var active: Boolean
        get() = node.getBoolean("active", false)
        set(value) { node.putBoolean("active", value); changed() }
    override var pending: Boolean
        get() = node.getBoolean("pending", false)
        set(value) { node.putBoolean("pending", value); changed() }
    override var lastSync: Long
        get() = node.getLong("lastSync", 0)
        set(value) { node.putLong("lastSync", value); changed() }
    override var error: String?
        get() = node.get("error", null)
        set(value) { if (value == null) node.remove("error") else node.put("error", value); changed() }

    override fun disconnect() {
        listOf("token", "active", "lastSync", "error", "pending").forEach(node::remove)
        changed()
    }

    override fun observe(onChange: () -> Unit): () -> Unit {
        listeners += onChange
        return { listeners -= onChange }
    }
}

/** The desktop side of the app: the diary and the photos are files, and the page uploads like the browser does. */
class DesktopEnv : Env {
    private val dataFile = File(DesktopFiles.directory, "noventa.json")
    private val broken = File(DesktopFiles.directory, "noventa.json.broken")
    override val settings: SyncSettings = DesktopSyncSettings()
    private var latest: AppData? = null

    /** Null if there is no file or it cannot be read; in that case it is kept aside. */
    override fun readData(): AppData? {
        if (!dataFile.exists()) return null
        return try {
            AppData.fromJson(dataFile.readText()).also { latest = it }
        } catch (e: Exception) {
            // Keep the unreadable file aside instead of overwriting the history.
            println("Noventa: cannot read the data file: $e")
            dataFile.copyTo(broken, overwrite = true)
            null
        }
    }

    override fun writeData(data: AppData) {
        latest = data
        // Written beside and moved over, so a crash never leaves half a file.
        val part = File(dataFile.path + ".part")
        runCatching {
            part.writeText(data.toJson())
            java.nio.file.Files.move(part.toPath(), dataFile.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE)
        }.onFailure { println("Noventa: cannot save the data file: $it") }
    }

    override fun deleteBrokenData() { broken.delete() }

    override suspend fun importPhoto(date: LocalDate, source: PhotoSource): String? {
        val bytes = source.raw as? ByteArray ?: return null
        val name = "$date-${Clock.System.now().toEpochMilliseconds()}.jpg"
        return withContext(Dispatchers.IO) {
            runCatching {
                val target = DesktopFiles.photo(name)
                target.parentFile.mkdirs()
                target.writeBytes(bytes)
                name
            }.getOrNull()
        }
    }

    override fun deletePhoto(name: String) { DesktopFiles.photo(name).delete() }
    override fun deleteAllPhotos() { File(DesktopFiles.directory, "photos").deleteRecursively() }
    override suspend fun photoBytes(name: String): ByteArray? =
        withContext(Dispatchers.IO) { DesktopFiles.photo(name).takeIf { it.exists() }?.readBytes() }

    override suspend fun savePhoto(name: String, bytes: ByteArray) {
        withContext(Dispatchers.IO) {
            val target = DesktopFiles.photo(name)
            target.parentFile.mkdirs()
            val part = File(target.path + ".part")
            part.writeBytes(bytes)
            check(part.renameTo(target))
        }
    }

    private val uploader = Uploader(settings, { latest }) { photoBytes(it) }
    override fun scheduleSync(delaySeconds: Long) = uploader.schedule(delaySeconds)
    override fun cancelSync() = uploader.cancel()
    override fun scheduleReminders() {}
    override fun dismissReminder() {}
}
