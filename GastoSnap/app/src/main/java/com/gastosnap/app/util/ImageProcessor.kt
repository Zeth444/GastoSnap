package com.gastosnap.app.util

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import java.io.File
import kotlin.math.ceil
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ImageProcessor {
    private const val MAX_SIDE = 1280
    private const val JPEG_QUALITY = 70

    suspend fun compress(source: File, targetDir: File): File = withContext(Dispatchers.IO) {
        val bitmap = decode(source)
        val output = File.createTempFile("recibo_", ".jpg", targetDir)
        try {
            output.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
        } finally {
            bitmap.recycle()
        }
        source.delete()
        output
    }

    private fun decode(file: File): Bitmap =
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val longest = max(info.size.width, info.size.height)
            if (longest > MAX_SIDE) {
                decoder.setTargetSampleSize(ceil(longest.toDouble() / MAX_SIDE).toInt())
            }
        }
}
