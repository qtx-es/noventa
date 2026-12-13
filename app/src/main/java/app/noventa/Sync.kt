package app.noventa

import android.content.Context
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

/**
 * Whether a change is worth uploading by itself: a session finished or data about
 * a day. Filling in reps is not, they travel with the next upload.
 */
fun needsSync(old: AppData, new: AppData): Boolean {
    fun AppData.daily() = days.mapValues { Triple(it.value.done, it.value.food, it.value.alcoholFree) }
        .filterValues { (done, food, alcohol) -> done.isNotEmpty() || food != null || alcohol != null }
    return old.cycles != new.cycles || old.plans != new.plans || old.measures != new.measures || old.daily() != new.daily()
}

/** True when there is nothing worth keeping, so it must not replace what the server has. */
val AppData.isEmpty get() = cycles.isEmpty() && plans.all { it == EXAMPLE_PLAN } && measures.isEmpty() && days.values.all { it.isBlank }

val AppData.photoNames get() = measures.values.mapNotNull { it.photo }.toSet()

/** The names the web page needs to read the data. */
fun catalog(): JsonObject = buildJsonObject {
    put("workouts", buildJsonObject {
        WORKOUTS.values.forEach { workout ->
            put(workout.id, buildJsonObject {
                put("name", workout.name)
                put("short", workout.short)
                // The exercises whose figures are a time, not reps.
                val timed = workout.exercises.filter { it.seconds }
                if (timed.isNotEmpty()) put("seconds", buildJsonArray { timed.forEach { add(JsonPrimitive(it.name)) } })
            })
        }
    })
    put("programs", buildJsonObject {
        // Blocks from before plans of one's own may still point at the example.
        (PROGRAMS + EXAMPLE_PLAN).forEach { program ->
            put(program.id, buildJsonObject {
                put("name", program.name)
                put("days", buildJsonArray {
                    program.days.forEach { day -> add(buildJsonArray { day.forEach { add(it) } }) }
                })
            })
        }
    })
}

/** Where to upload to. The token is not part of the app data, so it is never uploaded or backed up. */
class SyncSettings(context: Context) {
    val prefs = context.getSharedPreferences("sync", Context.MODE_PRIVATE)
    private val defaultUrl = context.getString(R.string.server_url)

    var url: String
        get() = prefs.getString("url", null) ?: defaultUrl
        set(value) = prefs.edit().putString("url", value).apply()
    var token: String?
        get() = prefs.getString("token", null)
        set(value) = prefs.edit().putString("token", value).apply()
    var username: String
        get() = prefs.getString("username", "").orEmpty()
        set(value) = prefs.edit().putString("username", value).apply()
    /** Whose copy this phone's data was last synced with. It outlives disconnecting. */
    var account: String?
        get() = prefs.getString("account", null)
        set(value) = prefs.edit().putString("account", value).apply()

    /** False until it is clear that uploading will not overwrite something wanted. */
    var active: Boolean
        get() = prefs.getBoolean("active", false)
        set(value) = prefs.edit().putBoolean("active", value).apply()
    /** A change still to be uploaded. */
    var pending: Boolean
        get() = prefs.getBoolean("pending", false)
        set(value) = prefs.edit().putBoolean("pending", value).apply()
    var lastSync: Long
        get() = prefs.getLong("lastSync", 0)
        set(value) = prefs.edit().putLong("lastSync", value).apply()
    var error: String?
        get() = prefs.getString("error", null)
        set(value) = prefs.edit().putString("error", value).apply()

    fun disconnect() = prefs.edit().remove("token").remove("active").remove("lastSync").remove("error").remove("pending").apply()
}

class ServerError(val code: Int, val reason: String = "") : IOException("HTTP $code $reason")

/** The few calls the server offers. Every method blocks. */
class Api(private val base: String, private val token: String? = null) {
    init {
        require(base.startsWith("https://")) { "Only HTTPS" }
    }

    private fun request(method: String, path: String, body: ByteArray? = null, type: String? = null): Pair<Int, ByteArray> {
        val connection = URL(base.trimEnd('/') + path).openConnection() as HttpURLConnection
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
            return code to connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }

    /** Fails with 428 when the account asks for a two-step code and there is none. */
    fun login(username: String, password: String, code: String): String {
        val body = buildJsonObject {
            put("username", username)
            put("password", password)
            put("code", code)
            put("device", "${Build.MANUFACTURER} ${Build.MODEL}")
        }.toString().encodeToByteArray()
        val (_, response) = request("POST", "/api/login", body, "application/json")
        return Json.parseToJsonElement(response.decodeToString()).jsonObject.getValue("token").jsonPrimitive.content
    }

    /** Deletes everything the server holds; it asks for the password again. */
    fun reset(password: String) {
        val body = buildJsonObject { put("password", password) }.toString().encodeToByteArray()
        request("POST", "/api/reset", body, "application/json")
    }

    fun logout() {
        request("POST", "/api/logout")
    }

    /** The data stored in the server, or null if there is none yet. */
    fun download(): AppData? {
        val (code, response) = request("GET", "/api/data")
        if (code == 204) return null
        val data = Json.parseToJsonElement(response.decodeToString()).jsonObject.getValue("data")
        return AppData.fromJson(data.toString())
    }

    private fun photos(): Set<String> {
        val (_, response) = request("GET", "/api/photos")
        return (Json.parseToJsonElement(response.decodeToString()) as kotlinx.serialization.json.JsonArray)
            .map { it.jsonPrimitive.content }.toSet()
    }

    fun photo(name: String): ByteArray = request("GET", "/api/photos/$name").second

    /** Photos go first, so the data never points to one that is not there. */
    fun upload(data: AppData, allPhotos: Boolean = false, photoFile: (String) -> File) {
        val stored = if (allPhotos) emptySet() else photos()
        (data.photoNames - stored).map { it to photoFile(it) }.filter { it.second.exists() }.forEach { (name, file) ->
            request("PUT", "/api/photos/$name", file.readBytes(), "image/jpeg")
        }
        val body = buildJsonObject {
            put("data", Json.parseToJsonElement(data.toJson()))
            put("catalog", catalog())
        }
        request("PUT", "/api/data", body.toString().encodeToByteArray(), "application/json")
    }
}

/** Uploads what is on disk. WorkManager retries it until the network and the server allow. */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val settings = SyncSettings(applicationContext)
        val token = settings.token
        if (token == null || !settings.active) return@withContext Result.success()
        try {
            val data = DataFile(applicationContext).read() ?: return@withContext Result.success()
            if (!data.isEmpty) {
                Api(settings.url, token).upload(data) { Photos.file(applicationContext, it) }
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
                settings.error = applicationContext.getString(R.string.session_expired)
                Result.failure()
            } else {
                settings.error =
                    if (code != null) applicationContext.getString(R.string.err_code, code)
                    else applicationContext.getString(R.string.offline)
                if (e is IOException) Result.retry() else Result.failure()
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
