package app.noventa

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class ServerError(val code: Int, val reason: String = "") : Exception("HTTP $code $reason")

/** One request; fails with [ServerError] unless the answer is 2xx. Never follows redirects. */
expect suspend fun httpRequest(method: String, url: String, token: String?, body: ByteArray?, type: String?): Pair<Int, ByteArray>

/** The name this device is shown with in the account. */
expect fun deviceName(): String

/** The few calls the server offers. */
class Api(private val base: String, private val token: String? = null) {
    init {
        require(base.startsWith("https://")) { "Only HTTPS" }
    }

    private suspend fun request(method: String, path: String, body: ByteArray? = null, type: String? = null) =
        httpRequest(method, base.trimEnd('/') + path, token, body, type)

    /** Fails with 428 when the account asks for a two-step code and there is none. */
    suspend fun login(username: String, password: String, code: String): String {
        val body = buildJsonObject {
            put("username", username)
            put("password", password)
            put("code", code)
            put("device", deviceName())
        }.toString().encodeToByteArray()
        val (_, response) = request("POST", "/api/login", body, "application/json")
        return Json.parseToJsonElement(response.decodeToString()).jsonObject.getValue("token").jsonPrimitive.content
    }

    /** Deletes everything the server holds; it asks for the password again. */
    suspend fun reset(password: String) {
        val body = buildJsonObject { put("password", password) }.toString().encodeToByteArray()
        request("POST", "/api/reset", body, "application/json")
    }

    suspend fun logout() {
        request("POST", "/api/logout")
    }

    /** The data stored in the server, or null if there is none yet. */
    suspend fun download(): AppData? {
        val (code, response) = request("GET", "/api/data")
        if (code == 204) return null
        val data = Json.parseToJsonElement(response.decodeToString()).jsonObject.getValue("data")
        return AppData.fromJson(data.toString())
    }

    private suspend fun photos(): Set<String> {
        val (_, response) = request("GET", "/api/photos")
        return (Json.parseToJsonElement(response.decodeToString()) as JsonArray)
            .map { it.jsonPrimitive.content }.toSet()
    }

    suspend fun photo(name: String): ByteArray = request("GET", "/api/photos/$name").second

    /** Photos go first, so the data never points to one that is not there. */
    suspend fun upload(data: AppData, allPhotos: Boolean = false, photoBytes: suspend (String) -> ByteArray?) {
        val stored = if (allPhotos) emptySet() else photos()
        (data.photoNames - stored).forEach { name ->
            val bytes = photoBytes(name) ?: return@forEach
            request("PUT", "/api/photos/$name", bytes, "image/jpeg")
        }
        val body = buildJsonObject {
            put("data", Json.parseToJsonElement(data.toJson()))
            put("catalog", catalog())
        }
        request("PUT", "/api/data", body.toString().encodeToByteArray(), "application/json")
    }
}
