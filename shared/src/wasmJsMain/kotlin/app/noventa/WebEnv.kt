package app.noventa

private fun storageGet(key: String): String? = js("window.localStorage.getItem(key)")
private fun storageSet(key: String, value: String) { js("window.localStorage.setItem(key, value)") }
private fun storageRemove(key: String) { js("window.localStorage.removeItem(key)") }

/** The browser side of the app. For now the data lives in localStorage and nothing is synced. */
class WebEnv : Env {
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

    override fun readData(): AppData? = storageGet(KEY)?.let { runCatching { AppData.fromJson(it) }.getOrNull() }
    override fun writeData(data: AppData) = storageSet(KEY, data.toJson())
    override fun deleteBrokenData() = storageRemove("$KEY.broken")
    override suspend fun importPhoto(date: LocalDate, source: PhotoSource): String? = null
    override fun deletePhoto(name: String) {}
    override fun deleteAllPhotos() {}
    override fun photoBytes(name: String): ByteArray? = null
    override fun savePhoto(name: String, bytes: ByteArray) {}
    override fun scheduleSync(delaySeconds: Long) {}
    override fun cancelSync() {}
    override fun scheduleReminders() {}
    override fun dismissReminder() {}

    private companion object { const val KEY = "noventa.json" }
}
