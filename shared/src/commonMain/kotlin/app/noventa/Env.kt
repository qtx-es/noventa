package app.noventa

/** Where to upload to. The token is not part of the app data, so it is never uploaded or backed up. */
interface SyncSettings {
    var url: String
    var token: String?
    var username: String
    /** Whose copy this device's data was last synced with. It outlives disconnecting. */
    var account: String?
    /** False until it is clear that uploading will not overwrite something wanted. */
    var active: Boolean
    /** A change still to be uploaded. */
    var pending: Boolean
    var lastSync: Long
    var error: String?
    fun disconnect()
    /** Calls [onChange] whenever a value changes, even from another process; returns how to stop. */
    fun observe(onChange: () -> Unit): () -> Unit
}

/** A picture chosen by the user: a content Uri on Android, the bytes in the browser. */
class PhotoSource(val raw: Any)

/** Everything the view model needs from the platform it runs on. */
interface Env {
    val settings: SyncSettings
    fun readData(): AppData?
    fun writeData(data: AppData)
    fun deleteBrokenData()
    /** Returns the stored file name, or null if [source] cannot be read. */
    suspend fun importPhoto(date: LocalDate, source: PhotoSource): String?
    fun deletePhoto(name: String)
    fun deleteAllPhotos()
    suspend fun photoBytes(name: String): ByteArray?
    suspend fun savePhoto(name: String, bytes: ByteArray)
    /** Queues an upload of what is stored; the platform retries it until it works. */
    fun scheduleSync(delaySeconds: Long = 5)
    fun cancelSync()
    fun scheduleReminders()
    fun dismissReminder()
}
