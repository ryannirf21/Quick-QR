package com.example.qr

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

object GallerySaver {

    suspend fun saveQrPngToGallery(
        context: Context,
        bitmap: Bitmap,
        resolutionPx: Int,
        complexityTag: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = "QuickQR_${resolutionPx}px_${complexityTag}_${System.currentTimeMillis()}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveViaMediaStoreQPlus(context, bitmap, fileName)
            } else {
                saveLegacyMediaStore(context, bitmap, fileName)
            }
        }.also {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    private fun saveViaMediaStoreQPlus(
        context: Context,
        bitmap: Bitmap,
        fileName: String
    ): Uri {
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(
                MediaStore.Images.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_PICTURES}/QuickQR"
            )
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }

        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            ?: throw IOException("Gagal membuat entri MediaStore")

        var writeSucceeded = false
        try {
            val outputStream = resolver.openOutputStream(uri)
                ?: throw IOException("Gagal membuka stream output MediaStore")

            outputStream.use { stream ->
                val compressed = bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                if (!compressed) {
                    throw IOException("Gagal mengompresi gambar PNG")
                }
            }

            val publishValues = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, publishValues, null, null)
            writeSucceeded = true
            return uri
        } finally {
            if (!writeSucceeded) {
                runCatching { resolver.delete(uri, null, null) }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun saveLegacyMediaStore(
        context: Context,
        bitmap: Bitmap,
        fileName: String
    ): Uri {
        val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        val quickQrDir = File(picturesDir, "QuickQR")
        if (!quickQrDir.exists() && !quickQrDir.mkdirs()) {
            throw IOException("Gagal membuat folder QuickQR")
        }

        val targetFile = File(quickQrDir, fileName)
        FileOutputStream(targetFile).use { stream ->
            val compressed = bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            if (!compressed) {
                throw IOException("Gagal menulis file PNG")
            }
        }

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.DATA, targetFile.absolutePath)
        }

        val insertedUri = context.contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values
        )

        MediaScannerConnection.scanFile(
            context,
            arrayOf(targetFile.absolutePath),
            arrayOf("image/png"),
            null
        )

        return insertedUri ?: Uri.fromFile(targetFile)
    }
}
