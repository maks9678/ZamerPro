package com.example.zamerpro.ui.media

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.zamerpro.BuildConfig
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

/**
 * Создаёт файл назначения для системной камеры (фото/видео) в приватном
 * хранилище приложения и возвращает его content:// URI через FileProvider.
 */
object MediaCaptureFiles {

    fun newPhotoUri(context: Context, houseId: String): Uri =
        newUri(context, houseId, subDir = "photos", extension = "jpg")

    fun newVideoUri(context: Context, houseId: String): Uri =
        newUri(context, houseId, subDir = "videos", extension = "mp4")

    private fun newUri(context: Context, houseId: String, subDir: String, extension: String): Uri {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(java.util.Date())
        val dir = File(context.getExternalFilesDir(null), "media/$subDir/$houseId").apply { mkdirs() }
        val file = File(dir, "${stamp}_${UUID.randomUUID()}.$extension")
        return FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", file)
    }
}
