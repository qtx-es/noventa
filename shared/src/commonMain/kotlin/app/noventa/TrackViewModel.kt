package app.noventa

import app.noventa.res.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.channels.Channel
import kotlin.time.Clock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class TrackViewModel(private val env: Env) : ViewModel() {
    val settings = env.settings

    private fun write(job: () -> Unit) = Companion.write(job)

    private suspend fun text(res: StringResource) = getString(res)

    var data by mutableStateOf(env.readData() ?: AppData())
        private set

    /** Set when a photo could not be imported. */
    var photoError by mutableStateOf(false)
        private set

    var syncBusy by mutableStateOf(false)
        private set
    var syncMessage by mutableStateOf<String?>(null)
        private set
    /** Outcome of the last forced transfer that went well. */
    var syncDone by mutableStateOf<String?>(null)
        private set
    /** The account has two-step verification: connecting needs a code too. */
    var codeNeeded by mutableStateOf(false)
        private set
    /** The server account is not the one this phone's data was synced with. */
    var otherAccount by mutableStateOf(false)
        private set

    init {
        env.scheduleReminders()
        // Only what could not be uploaded before: opening the app must not overwrite
        // the server with a phone that has lost something.
        if (settings.active && settings.pending) env.scheduleSync()
    }

    /** Copies a picked image into the app and hands its file name to [onDone]. */
    fun importPhoto(date: LocalDate, source: PhotoSource, onDone: (String) -> Unit) {
        photoError = false
        viewModelScope.launch {
            val name = env.importPhoto(date, source)
            if (name == null) photoError = true else onDone(name)
        }
    }

    fun deletePhoto(name: String) {
        write { env.deletePhoto(name) }
    }

    fun saveMeasure(date: LocalDate, measure: Measure, replacing: LocalDate?) {
        val stale = listOfNotNull(replacing, date)
            .mapNotNull { data.measures[it.toString()]?.photo }
            .filter { it != measure.photo }
        update { it.saveMeasure(date, measure, replacing) }
        stale.forEach(::deletePhoto)
    }

    fun removeMeasure(date: LocalDate) {
        val photo = data.measures[date.toString()]?.photo
        update { it.removeMeasure(date) }
        photo?.let(::deletePhoto)
    }

    fun update(change: (AppData) -> AppData) {
        val old = data
        val next = change(old)
        data = next
        // A reminder on screen is stale as soon as the session is ticked.
        if (pendingWorkouts(next, LocalDate.now()).isEmpty()) env.dismissReminder()
        val upload = settings.active && needsSync(old, next)
        if (upload) settings.pending = true
        write {
            env.writeData(next)
            if (upload) env.scheduleSync()
        }
    }

    fun syncNow() {
        syncMessage = null
        syncDone = null
        settings.error = null
        settings.pending = true
        env.scheduleSync(delaySeconds = 0)
    }

    /** Runs a server operation, showing its failure to the user. */
    private fun server(block: suspend () -> Unit) {
        if (syncBusy) return
        syncBusy = true
        syncMessage = null
        syncDone = null
        viewModelScope.launch {
            try {
                block()
            } catch (e: Exception) {
                println("Noventa: server request failed: $e")
                syncMessage = when ((e as? ServerError)?.code) {
                    401 -> text(Res.string.err_auth)
                    429 -> text(Res.string.err_attempts)
                    null -> text(Res.string.err_connect)
                    else -> getString(Res.string.err_code, (e as ServerError).code)
                }
            }
            syncBusy = false
        }
    }

    fun connect(url: String, username: String, password: String, code: String) = server {
        val address = url.trimEnd('/')
        val name = username.trim().lowercase()
        val (token, stored) = try {
            val token = Api(address).login(name, password, code)
            token to Api(address, token).download()
        } catch (e: ServerError) {
            when {
                e.code == 428 -> {
                    codeNeeded = true
                    syncMessage = text(Res.string.code_needed)
                }
                e.code == 401 && e.reason == "wrong code" -> syncMessage = text(Res.string.wrong_code)
                e.code == 401 -> syncMessage = text(Res.string.wrong_login)
                e.code == 403 -> syncMessage = text(Res.string.root_no_diary)
                else -> throw e
            }
            return@server
        }
        codeNeeded = false
        settings.url = address
        settings.username = name
        settings.error = null
        val account = "$address|$name"
        otherAccount = settings.account != null && settings.account != account && !data.isEmpty
        settings.account = account
        // With data already there, or data that was someone else's copy, nothing
        // is uploaded until the user chooses.
        settings.active = !otherAccount && (stored == null || stored.isEmpty)
        settings.token = token
        if (settings.active) syncNow()
    }

    fun useLocalData() {
        if (data.isEmpty) {
            viewModelScope.launch { syncMessage = text(Res.string.no_local_data) }
            return
        }
        settings.active = true
        syncNow()
    }

    /** Sends everything right now, photos included, whatever the server has. */
    fun forceUpload() = server {
        val snapshot = data
        Api(settings.url, settings.token).upload(snapshot, allPhotos = true) { env.photoBytes(it) }
        settings.active = true
        settings.lastSync = Clock.System.now().toEpochMilliseconds()
        settings.error = null
        settings.pending = false
        syncDone = text(Res.string.uploaded_all)
    }

    /** Replaces what is on the phone with what the server has, photos included. */
    fun forceDownload() = server {
        // Nothing queued must reach the server before it is read.
        env.cancelSync()
        settings.pending = false
        val api = Api(settings.url, settings.token)
        var missing = 0
        val restored = api.download()
        restored?.photoNames?.forEach { name ->
            val bytes = try {
                api.photo(name)
            } catch (e: ServerError) {
                // One lost photo must not keep the rest of the data from coming.
                if (e.code != 404) throw e
                missing++
                return@forEach
            }
            env.savePhoto(name, bytes)
        }
        if (restored == null) {
            syncMessage = text(Res.string.server_empty)
        } else {
            val next = restored.copy(theme = data.theme, units = data.units)
            data = next
            write { env.writeData(next) }
            settings.active = true
            settings.error = null
            syncDone = text(Res.string.downloaded_all) +
                if (missing > 0) " " + getString(Res.string.missing_photos, missing) else ""
        }
    }

    /**
     * Deletes every entry and photo, in the server first: if that fails nothing
     * is touched. Without a connection only the phone is emptied.
     */
    fun reset(password: String) = server {
        val token = settings.token
        if (token != null) {
            env.cancelSync()
            settings.pending = false
            try {
                Api(settings.url, token).reset(password)
            } catch (e: ServerError) {
                if (e.code != 403) throw e
                syncMessage = text(Res.string.wrong_password_reset)
                return@server
            }
        }
        val next = AppData(theme = data.theme, units = data.units)
        data = next
        write {
            env.writeData(next)
            env.deleteBrokenData()
            env.deleteAllPhotos()
        }
        settings.lastSync = 0
        settings.error = null
        // Both sides are empty, so there is nothing left to choose between.
        if (token != null) settings.active = true
        syncDone = text(if (token != null) Res.string.reset_done else Res.string.reset_done_phone)
    }

    fun disconnect() {
        val api = settings.token?.let { Api(settings.url, it) }
        settings.disconnect()
        syncMessage = null
        syncDone = null
        // Best effort: the token is forgotten here even if the server is unreachable.
        api?.let { viewModelScope.launch { runCatching { it.logout() } } }
    }

    private companion object {
        // One consumer for the whole process keeps writes in order.
        val writes = Channel<() -> Unit>(Channel.UNLIMITED)

        @OptIn(DelicateCoroutinesApi::class)
        val consumer = GlobalScope.launch(Dispatchers.Default) {
            for (job in writes) runCatching(job)
        }

        fun write(job: () -> Unit) {
            consumer.start()
            writes.trySend(job)
        }
    }
}
