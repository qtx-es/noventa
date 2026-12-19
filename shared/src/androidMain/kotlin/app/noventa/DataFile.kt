package app.noventa

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import java.io.File

/** The single file everything is stored in. */
class DataFile(context: Context) {
    private val file = AtomicFile(File(context.filesDir, "noventa.json"))

    /** Null if there is no file or it cannot be read; in that case it is kept aside. */
    fun read(): AppData? {
        if (!file.baseFile.exists()) return null
        return try {
            AppData.fromJson(file.readFully().decodeToString())
        } catch (e: Exception) {
            // Keep the unreadable file aside instead of overwriting the history.
            Log.e("Noventa", "Cannot read data file", e)
            file.baseFile.copyTo(File(file.baseFile.path + ".broken"), overwrite = true)
            null
        }
    }

    /** The copy kept aside when the file could not be read. */
    fun deleteBroken() {
        File(file.baseFile.path + ".broken").delete()
    }

    fun write(value: AppData) {
        val stream = file.startWrite()
        try {
            stream.write(value.toJson().encodeToByteArray())
            file.finishWrite(stream)
        } catch (e: Exception) {
            file.failWrite(stream)
            Log.e("Noventa", "Cannot save data file", e)
        }
    }
}
