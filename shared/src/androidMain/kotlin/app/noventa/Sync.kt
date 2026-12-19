package app.noventa

import android.content.Context
import android.content.SharedPreferences
import app.noventa.res.*
import org.jetbrains.compose.resources.getString
import android.os.Build
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class PrefsSyncSettings(context: Context) : SyncSettings {
    val prefs = context.getSharedPreferences("sync", Context.MODE_PRIVATE)
    private val defaultUrl = context.getString(R.string.server_url)

    override var url: String
        get() = prefs.getString("url", null) ?: defaultUrl
        set(value) = prefs.edit().putString("url", value).apply()
    override var token: String?
        get() = prefs.getString("token", null)
        set(value) = prefs.edit().putString("token", value).apply()
    override var username: String
        get() = prefs.getString("username", "").orEmpty()
        set(value) = prefs.edit().putString("username", value).apply()
    /** Whose copy this phone's data was last synced with. It outlives disconnecting. */
    override var account: String?
        get() = prefs.getString("account", null)
        set(value) = prefs.edit().putString("account", value).apply()

    /** False until it is clear that uploading will not overwrite something wanted. */
    override var active: Boolean
        get() = prefs.getBoolean("active", false)
        set(value) = prefs.edit().putBoolean("active", value).apply()
    /** A change still to be uploaded. */
    override var pending: Boolean
        get() = prefs.getBoolean("pending", false)
        set(value) = prefs.edit().putBoolean("pending", value).apply()
    override var lastSync: Long
        get() = prefs.getLong("lastSync", 0)
        set(value) = prefs.edit().putLong("lastSync", value).apply()
    override var error: String?
        get() = prefs.getString("error", null)
        set(value) = prefs.edit().putString("error", value).apply()

    override fun observe(onChange: () -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> onChange() }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        return { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    override fun disconnect() = prefs.edit().remove("token").remove("active").remove("lastSync").remove("error").remove("pending").apply()
}

/** Blocking connection work moved off the caller's thread. */
actual suspend fun httpRequest(method: String, url: String, token: String?, body: ByteArray?, type: String?): Pair<Int, ByteArray> =
    withContext(Dispatchers.IO) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 15_000
            connection.readTimeout = 60_000
            // A redirect would carry the token somewhere else.
            connection.instanceFollowRedirects = false
            token?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", type)
                connection.setFixedLengthStreamingMode(body.size)
                connection.outputStream.use { it.write(body) }
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                val reason = connection.errorStream?.use { it.readBytes().decodeToString().take(200).trim() }
                throw ServerError(code, reason.orEmpty())
            }
            code to connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }

actual fun deviceName(): String = "${Build.MANUFACTURER} ${Build.MODEL}"

/** Uploads what is on disk. WorkManager retries it until the network and the server allow. */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val settings = PrefsSyncSettings(applicationContext)
        val token = settings.token
        if (token == null || !settings.active) return@withContext Result.success()
        try {
            val data = DataFile(applicationContext).read() ?: return@withContext Result.success()
            if (!data.isEmpty) {
                Api(settings.url, token).upload(data) { name -> Photos.file(applicationContext, name).takeIf { it.exists() }?.readBytes() }
                settings.lastSync = System.currentTimeMillis()
                settings.error = null
                settings.pending = false
            }
            Result.success()
        } catch (e: Exception) {
            Log.w("Noventa", "Sync failed", e)
            val code = (e as? ServerError)?.code
            if (code == 401) {
                settings.disconnect()
                settings.error = getString(Res.string.session_expired)
                Result.failure()
            } else {
                settings.error =
                    if (code != null) getString(Res.string.err_code, code)
                    else getString(Res.string.offline)
                if (e !is ServerError) Result.retry() else Result.failure()
            }
        }
    }

    companion object {
        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork("sync")
        }

        fun schedule(context: Context, delaySeconds: Long = 5) {
            val request = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork("sync", ExistingWorkPolicy.REPLACE, request)
        }
    }
}
