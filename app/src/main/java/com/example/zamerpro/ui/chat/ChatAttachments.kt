package com.example.zamerpro.ui.chat

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil3.compose.AsyncImage
import com.example.zamerpro.BuildConfig
import com.example.zamerpro.data.chat.Attachment
import com.example.zamerpro.data.chat.OutgoingFile
import com.example.zamerpro.ui.media.MediaCaptureFiles
import java.io.File

/** Скрепка: выбор из галереи или съёмка системной камерой. */
@Composable
fun AttachButton(onPicked: (List<OutgoingFile>) -> Unit) {
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    // Переживает пересоздание экрана, пока открыта камера
    var cameraUri by rememberSaveable { mutableStateOf<String?>(null) }

    fun deliver(uris: List<Uri>) {
        if (uris.isNotEmpty()) onPicked(uris.mapNotNull { outgoingFile(context, it) })
    }

    val gallery = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { deliver(it) }
    val photo = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        if (saved) deliver(listOfNotNull(cameraUri?.let(Uri::parse)))
    }
    val video = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { saved ->
        if (saved) deliver(listOfNotNull(cameraUri?.let(Uri::parse)))
    }

    Box {
        IconButton(onClick = { menu = true }) {
            Icon(Icons.Default.AttachFile, contentDescription = "Прикрепить")
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text("Из галереи") },
                onClick = {
                    menu = false
                    gallery.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                    )
                },
            )
            DropdownMenuItem(
                text = { Text("Снять фото") },
                onClick = {
                    menu = false
                    val uri = MediaCaptureFiles.newPhotoUri(context, "chat")
                    cameraUri = uri.toString()
                    photo.launch(uri)
                },
            )
            DropdownMenuItem(
                text = { Text("Снять видео") },
                onClick = {
                    menu = false
                    val uri = MediaCaptureFiles.newVideoUri(context, "chat")
                    cameraUri = uri.toString()
                    video.launch(uri)
                },
            )
        }
    }
}

private fun outgoingFile(context: Context, uri: Uri): OutgoingFile? {
    val resolver = context.contentResolver
    val mime = resolver.getType(uri) ?: return null
    val size = resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: return null
    return OutgoingFile(mime, size) {
        checkNotNull(resolver.openInputStream(uri)) { "Файл недоступен" }
    }
}

@Composable
fun PendingFiles(files: List<PendingFile>, enabled: Boolean, onRemove: (String) -> Unit) {
    if (files.isEmpty()) return
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        files.forEachIndexed { index, pending ->
            AssistChip(
                onClick = { onRemove(pending.key) },
                enabled = enabled,
                label = { Text((if (pending.isVideo) "Видео " else "Фото ") + (index + 1)) },
                trailingIcon = { Icon(Icons.Default.Close, contentDescription = "Убрать") },
            )
        }
    }
}

/** Фото подгружаются сами, видео — по нажатию, чтобы не тратить трафик. */
@Composable
fun AttachmentView(
    attachment: Attachment,
    file: File?,
    isLoading: Boolean,
    onLoad: () -> Unit,
    onOpen: (File) -> Unit,
) {
    if (!attachment.isVideo) {
        LaunchedEffect(attachment.id) { onLoad() }
    }
    when {
        !attachment.isVideo && file != null -> AsyncImage(
            model = file,
            contentDescription = "Фото",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(200.dp).clickable { onOpen(file) },
        )
        else -> {
            val kind = if (attachment.isVideo) "видео" else "фото"
            val megabytes = "%.1f МБ".format(attachment.size / 1_048_576.0)
            TextButton(
                onClick = { if (file != null) onOpen(file) else onLoad() },
                enabled = !isLoading,
            ) {
                Text(
                    when {
                        isLoading -> "Загрузка: $kind…"
                        file != null -> "Открыть $kind"
                        else -> "Скачать $kind, $megabytes"
                    }
                )
            }
        }
    }
}

fun openFile(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", file)
    val mime = if (file.extension == "mp4") "video/mp4" else "image/*"
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, mime)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "Нет приложения для просмотра", Toast.LENGTH_SHORT).show()
    }
}
