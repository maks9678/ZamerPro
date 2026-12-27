package com.example.zamerpro.ui.overview

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberSaveable
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.zamerpro.model.House
import com.example.zamerpro.model.HouseMedia
import com.example.zamerpro.model.MediaType
import com.example.zamerpro.ui.media.MediaCaptureFiles
import java.util.Locale

/**
 * Вкладка "Объект": описание, фото/видео объекта и местоположение на карте.
 */
@Composable
fun HouseOverviewScreen(
    houseId: String,
    house: House?,
    media: List<HouseMedia>,
    onUpdateDescription: (String) -> Unit,
    onAddMedia: (uri: String, type: MediaType) -> Unit,
    onDeleteMedia: (HouseMedia) -> Unit,
    onPickLocation: () -> Unit,
    onClearLocation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    var description by rememberSaveable { mutableStateOf(house?.description.orEmpty()) }
    LaunchedEffect(house?.id) {
        description = house?.description.orEmpty()
    }

    val pendingUriSaver = mapSaver(
        save = { mapOf("uri" to it.value?.toString()) },
        restore = { mutableStateOf((it["uri"] as? String)?.let(Uri::parse)) }
    )
    var pendingPhotoUri by rememberSaveable(stateSaver = pendingUriSaver) { mutableStateOf<Uri?>(null) }
    var pendingVideoUri by rememberSaveable(stateSaver = pendingUriSaver) { mutableStateOf<Uri?>(null) }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) pendingPhotoUri?.let { onAddMedia(it.toString(), MediaType.PHOTO) }
        pendingPhotoUri = null
    }
    val captureVideo = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) { success ->
        if (success) pendingVideoUri?.let { onAddMedia(it.toString(), MediaType.VIDEO) }
        pendingVideoUri = null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Описание", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Необязательное описание объекта") },
            minLines = 3
        )
        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = { onUpdateDescription(description) }) {
                Text("Сохранить описание")
            }
        }

        Text("Местоположение", style = MaterialTheme.typography.titleMedium)
        Card {
            Column(modifier = Modifier.padding(12.dp)) {
                if (house?.hasLocation == true) {
                    Text(
                        String.format(
                            Locale.US,
                            "%.5f, %.5f",
                            house.latitude,
                            house.longitude
                        )
                    )
                } else {
                    Text("Местоположение не выбрано", color = MaterialTheme.colorScheme.outline)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onPickLocation) {
                        Icon(Icons.Default.LocationOn, contentDescription = null)
                        Spacer(modifier = Modifier.height(0.dp))
                        Text("  Выбрать на карте")
                    }
                    if (house?.hasLocation == true) {
                        OutlinedButton(onClick = onClearLocation) {
                            Text("Очистить")
                        }
                    }
                }
            }
        }

        Text("Фото и видео", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                val uri = MediaCaptureFiles.newPhotoUri(context, houseId)
                pendingPhotoUri = uri
                takePicture.launch(uri)
            }) {
                Icon(Icons.Default.PhotoCamera, contentDescription = null)
                Text("  Снять фото")
            }
            OutlinedButton(onClick = {
                val uri = MediaCaptureFiles.newVideoUri(context, houseId)
                pendingVideoUri = uri
                captureVideo.launch(uri)
            }) {
                Icon(Icons.Default.Videocam, contentDescription = null)
                Text("  Записать видео")
            }
        }

        if (media.isEmpty()) {
            Text(
                "Пока нет фото или видео для этого объекта",
                color = MaterialTheme.colorScheme.outline
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(media, key = { it.id }) { item ->
                    MediaThumbnail(item = item, onDelete = { onDeleteMedia(item) })
                }
            }
        }
    }
}

@Composable
private fun MediaThumbnail(item: HouseMedia, onDelete: () -> Unit) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
    ) {
        if (item.type == MediaType.PHOTO) {
            AsyncImage(
                model = item.uri,
                contentDescription = "Фото объекта",
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.PlayCircle,
                    contentDescription = "Видео объекта",
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(
            onClick = onDelete,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(28.dp)
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Удалить",
                tint = Color.White,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.4f), shape = RoundedCornerShape(50))
            )
        }
    }
}
