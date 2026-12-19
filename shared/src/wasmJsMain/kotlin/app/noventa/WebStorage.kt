@file:OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)

package app.noventa

import kotlin.io.encoding.Base64
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine
import kotlin.js.Promise

private suspend fun <T : JsAny?> Promise<T>.await(): T = suspendCoroutine { continuation ->
    then(
        onFulfilled = { value -> continuation.resume(value); null },
        onRejected = { error -> continuation.resumeWithException(RuntimeException(error.toString())); null },
    )
}

// The helpers live in index.html (window.noventaDb): IndexedDB, pickers and downloads.
private fun dbGet(key: String): Promise<JsString?> = js("window.noventaDb.get(key)")
private fun dbPut(key: String, value: String): Promise<JsAny?> = js("window.noventaDb.put(key, value)")
private fun dbRemove(key: String): Promise<JsAny?> = js("window.noventaDb.remove(key)")
private fun dbPhotoGet(name: String): Promise<JsString?> = js("window.noventaDb.photoGet(name)")
private fun dbPhotoPut(name: String, base64: String): Promise<JsAny?> = js("window.noventaDb.photoPut(name, base64)")
private fun dbPhotoDelete(name: String): Promise<JsAny?> = js("window.noventaDb.photoDelete(name)")
private fun dbPhotoClear(): Promise<JsAny?> = js("window.noventaDb.photoClear()")
private fun jsPickPhoto(max: Int): Promise<JsString?> = js("window.noventaDb.pickPhoto(max)")
private fun jsPickText(limit: Int): Promise<JsString?> = js("window.noventaDb.pickText(limit)")
private fun jsDownload(name: String, text: String) { js("window.noventaDb.download(name, text)") }
private fun jsRequest(method: String, url: String, token: String?, hasBody: Boolean, body: String, type: String?): Promise<JsString?> =
    js("window.noventaDb.request(method, url, token, hasBody, body, type)")
private fun localSet(key: String, value: String) { js("window.localStorage.setItem(key, value)") }
private fun legacyGet(key: String): String? = js("window.localStorage.getItem(key)")
private fun legacyRemove(key: String) { js("window.localStorage.removeItem(key)") }
private fun askPersistence() { js("if (navigator.storage && navigator.storage.persist) navigator.storage.persist()") }

object WebStorage {
    private const val DATA = "data"

    /** The diary as it was last saved; the first time, what the earlier localStorage version kept. */
    suspend fun readData(): AppData? {
        askPersistence()
        val stored = dbGet(DATA).await()?.toString() ?: legacyGet("noventa.json")
        return stored?.let { runCatching { AppData.fromJson(it) }.getOrNull() }
    }

    suspend fun writeData(data: AppData) {
        dbPut(DATA, data.toJson()).await()
        legacyRemove("noventa.json")
    }

    /** Small values kept in localStorage: the server address and token, and the state of the sync. */
    fun local(key: String): String? = legacyGet(key)
    fun setLocal(key: String, value: String?) { if (value == null) legacyRemove(key) else localSet(key, value) }

    suspend fun removeBroken() { dbRemove("$DATA.broken").await() }

    suspend fun photo(name: String): ByteArray? =
        dbPhotoGet(name).await()?.toString()?.let { runCatching { Base64.decode(it) }.getOrNull() }

    suspend fun putPhoto(name: String, bytes: ByteArray) { dbPhotoPut(name, Base64.encode(bytes)).await() }
    suspend fun deletePhoto(name: String) { dbPhotoDelete(name).await() }
    suspend fun clearPhotos() { dbPhotoClear().await() }

    /** Asks for a picture and returns it as a JPEG of at most 1600 pixels a side; null if none was chosen. */
    suspend fun pickPhoto(): ByteArray? =
        runCatching { jsPickPhoto(1600).await()?.toString()?.let { Base64.decode(it) } }.getOrNull()

    suspend fun pickText(limit: Int): String? = runCatching { jsPickText(limit).await()?.toString() }.getOrNull()
    fun download(name: String, text: String) = jsDownload(name, text)

    /** One call to the server. Fails with [ServerError] unless the answer is 2xx; other failures (no network, CORS) are plain exceptions. */
    suspend fun request(method: String, url: String, token: String?, body: ByteArray?, type: String?): Pair<Int, ByteArray> {
        val raw = jsRequest(method, url, token, body != null, body?.let { Base64.encode(it) } ?: "", type).await()?.toString()
            ?: throw RuntimeException("No answer")
        val answer = kotlinx.serialization.json.Json.parseToJsonElement(raw) as kotlinx.serialization.json.JsonObject
        val status = (answer["s"] as kotlinx.serialization.json.JsonPrimitive).content.toInt()
        val bytes = Base64.decode((answer["b"] as kotlinx.serialization.json.JsonPrimitive).content)
        if (status !in 200..299) throw ServerError(status, bytes.decodeToString().take(200).trim())
        return status to bytes
    }
}
