package com.splitsheet.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.min

object ReceiptStorage {

    suspend fun saveCompressedWebP(context: Context, sourceUri: Uri): String? =
        saveImage(context, sourceUri, folder = "receipts", prefix = "rcpt", maxDim = 1600, centerCropSquare = false)

    suspend fun saveAvatarWebP(context: Context, sourceUri: Uri): String? =
        saveImage(context, sourceUri, folder = "avatars", prefix = "avtr", maxDim = 512, centerCropSquare = true)

    fun deleteIfExists(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }

    private suspend fun saveImage(
        context: Context,
        sourceUri: Uri,
        folder: String,
        prefix: String,
        maxDim: Int,
        centerCropSquare: Boolean
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }

            var sample = 1
            while (boundsOpts.outWidth / sample > maxDim || boundsOpts.outHeight / sample > maxDim) {
                sample *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = context.contentResolver.openInputStream(sourceUri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return@runCatching null

            val finalBmp = if (centerCropSquare && decoded.width != decoded.height) {
                val side = min(decoded.width, decoded.height)
                val x = (decoded.width - side) / 2
                val y = (decoded.height - side) / 2
                Bitmap.createBitmap(decoded, x, y, side, side).also { decoded.recycle() }
            } else {
                decoded
            }

            val dir = File(context.filesDir, folder).apply { mkdirs() }
            val outFile = File(dir, "${prefix}_${UUID.randomUUID()}.webp")
            val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            FileOutputStream(outFile).use { fos ->
                finalBmp.compress(fmt, 82, fos)
            }
            finalBmp.recycle()
            outFile.absolutePath
        }.getOrNull()
    }
}
