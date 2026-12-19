package app.noventa

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.Log
import java.io.File
import java.time.LocalDate

/** Progress photos, kept as downscaled copies in the app's private storage. */
object Photos {
    private const val MAX_SIDE = 1600

    fun file(context: Context, name: String) = File(File(context.filesDir, "photos"), name)

    fun deleteAll(context: Context) {
        File(context.filesDir, "photos").deleteRecursively()
    }

    /** Returns the stored file name, or null if [source] cannot be read. */
    fun import(context: Context, source: Uri, date: LocalDate): String? {
        val name = "$date-${System.currentTimeMillis()}.jpg"
        val target = file(context, name)
        return try {
            val bitmap = decode(ImageDecoder.createSource(context.contentResolver, source), MAX_SIDE)
            target.parentFile?.mkdirs()
            target.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it)) }
            name
        } catch (e: Exception) {
            Log.e("Noventa", "Cannot import photo", e)
            target.delete()
            null
        }
    }

    fun load(context: Context, name: String): Bitmap? = try {
        decode(ImageDecoder.createSource(file(context, name)), MAX_SIDE)
    } catch (e: Exception) {
        Log.e("Noventa", "Cannot load photo $name", e)
        null
    }

    // ImageDecoder already applies the EXIF rotation.
    private fun decode(source: ImageDecoder.Source, maxSide: Int): Bitmap =
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val largest = maxOf(info.size.width, info.size.height)
            if (largest > maxSide) {
                decoder.setTargetSize(
                    info.size.width * maxSide / largest,
                    info.size.height * maxSide / largest,
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
}
