package app.noventa

import android.content.Context
import android.net.Uri
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The phone side of the app: files, preferences, WorkManager and notifications. */
class AndroidEnv(context: Context) : Env {
    private val app = context.applicationContext
    private val file = DataFile(app)
    override val settings: SyncSettings = PrefsSyncSettings(app)

    override fun readData() = file.read()
    override fun writeData(data: AppData) = file.write(data)
    override fun deleteBrokenData() = file.deleteBroken()
    override suspend fun importPhoto(date: LocalDate, source: PhotoSource): String? =
        withContext(Dispatchers.IO) { Photos.import(app, source.raw as Uri, date) }
    override fun deletePhoto(name: String) { Photos.file(app, name).delete() }
    override fun deleteAllPhotos() = Photos.deleteAll(app)
    override suspend fun photoBytes(name: String): ByteArray? = Photos.file(app, name).takeIf { it.exists() }?.readBytes()
    override suspend fun savePhoto(name: String, bytes: ByteArray) {
        val target = Photos.file(app, name)
        target.parentFile?.mkdirs()
        val part = target.resolveSibling("$name.part")
        part.writeBytes(bytes)
        check(part.renameTo(target))
    }
    override fun scheduleSync(delaySeconds: Long) = SyncWorker.schedule(app, delaySeconds)
    override fun cancelSync() = SyncWorker.cancel(app)
    override fun scheduleReminders() = Reminders.schedule(app)
    override fun dismissReminder() = Reminders.dismiss(app)
}

@Composable
fun rememberTrackViewModel(): TrackViewModel {
    val context = LocalContext.current.applicationContext
    return viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T =
            TrackViewModel(AndroidEnv(context)) as T
    })
}
