package app.noventa

import androidx.compose.ui.graphics.toComposeImageBitmap

actual fun imageOfPixels(pixels: IntArray, side: Int): androidx.compose.ui.graphics.ImageBitmap {
    val bitmap = org.jetbrains.skia.Bitmap()
    bitmap.allocPixels(org.jetbrains.skia.ImageInfo.makeN32(side, side, org.jetbrains.skia.ColorAlphaType.PREMUL))
    val bytes = ByteArray(pixels.size * 4)
    pixels.forEachIndexed { i, argb ->
        // N32 is blue, green, red, alpha in memory.
        bytes[i * 4] = argb.toByte()
        bytes[i * 4 + 1] = (argb shr 8).toByte()
        bytes[i * 4 + 2] = (argb shr 16).toByte()
        bytes[i * 4 + 3] = (argb shr 24).toByte()
    }
    bitmap.installPixels(bytes)
    return org.jetbrains.skia.Image.makeFromBitmap(bitmap).toComposeImageBitmap()
}

