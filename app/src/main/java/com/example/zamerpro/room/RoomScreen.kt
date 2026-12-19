package com.example.zamerpro.room

import android.app.Application
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.zamerpro.Dao.AppDatabase
import com.example.zamerpro.Class.ItemDimension
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.collections.forEachIndexed
import kotlin.collections.toTypedArray

enum class TypeRoom(val displayName: String) {
    LIVING_ROOM("Кухня-Гостиная"),
    BEDROOM("Спальня"),
    BATHROOM("Сан.узел"),
    HALLWAY("Коридор"),

}

const val ROOM_INPUT_ROUTE = "roomInput"
const val NEW_ROOM_RESULT_KEY = "new_room_details"

@Composable
fun RoomInputScreen(
    modifier: Modifier = Modifier,
    onNavigateToHouse: () -> Unit,
    houseId: String,
    roomId: Int?,
) {

    val application = LocalContext.current.applicationContext as Application
    val viewModel: RoomViewModel = viewModel(
        factory = RoomViewModelFactory(houseId, roomId, application),
    )
    val roomUiState = viewModel.uiStateRoom.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    LaunchedEffect(
        key1 = viewModel.events,
        key2 = lifecycleOwner,
    ) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.events.collect { event ->
                when (event) {
                    is RoomEvent.NavigateBackToHouse -> onNavigateToHouse()
                    is RoomEvent.ShowError -> Toast.makeText(
                        context,
                        event.message,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    RoomInputScreenInternal(
        modifier = modifier,
        roomUiState = roomUiState,
        updateRoomName = TODO(),
        onSafeRoomClicked = TODO(),
        onAddWindowClicked = TODO(),
        onAddDoorClicked = TODO(),
        onAddCustomWallClicked = TODO(),
    )
}

@Composable
fun RoomInputScreenInternal(
    roomUiState: RoomUiState,
    updateRoomName: (String) -> Unit,

    onSafeRoomClicked: () -> Unit,
    onAddWindowClicked: () -> Unit,
    onAddDoorClicked: () -> Unit,
    onAddCustomWallClicked: () -> Unit,
    modifier: Modifier,
) {
    Scaffold(
        modifier = modifier,
        bottomBar = {
            Button(
                onClick = onSafeRoomClicked,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                enabled = roomUiState.isEnabledButtonSafeRoom
            ) {
                Icon(Icons.Filled.Done, contentDescription = "Сохранить комнату")
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text("Сохранить и добавить в дом")
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(color = MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                OutlinedTextField(
                    value = roomUiState.roomName,
                    onValueChange =,
                    label = { Text("Название комнаты") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = roomName.isBlank()
                )
            }
            item {
                // Горизонтальная прокрутка для чипов
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    items(TypeRoom.entries.toTypedArray()) { roomType ->
                        SuggestionChip(
                            onClick = { onRoomTypeSelected(roomType) },
                            label = { Text(roomType.displayName) }
                        )
                    }
                }
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Параметры комнаты",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            VariantCountingWall.entries.forEach { variant ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                )
                                {
                                    RadioButton(
                                        selected = standardOrCustomWall == variant,
                                        onClick = { updateVariantCountingWall(variant) }
                                    )
                                    Text(text = "${variant.nameVariant}")
                                }
                            }
                        }
                        if (standardOrCustomWall == VariantCountingWall.STANDARD) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                DimensionTextField(
                                    label = "Длина (м)",
                                    value = roomLength,
                                    modifier = Modifier.weight(1f),
                                    onValueChange = onRoomLengthChange, // Используем коллбэк
                                    isError = roomLength.toDoubleOrNull() == null && roomLength.isNotBlank()
                                )
                                DimensionTextField(
                                    label = "Ширина (м)",
                                    value = roomWidth,
                                    modifier = Modifier.weight(1f),
                                    onValueChange = onRoomWidthChange, // Используем коллбэк
                                    isError = roomWidth.toDoubleOrNull() == null && roomWidth.isNotBlank()
                                )
                                DimensionTextField(
                                    label = "Высота (м)",
                                    value = roomHeight,
                                    modifier = Modifier.weight(1f),
                                    onValueChange = onRoomHeightChange,
                                    isError = roomHeight.toDoubleOrNull() == null && roomHeight.isNotBlank()
                                )
                            }
                        } else {
                            DimensionListSection(
                                title = "Размер стены", items = customWalls,
                                onAddItem = onAddCustomWall,
                                onRemoveItem = onRemoveCustomWall,
                                onItemWidthChange = onCustomWallWidthChange,
                                onItemHeightChange = onCustomWallHeightChange
                            )
                        }
                    }

                }
            }

            item {
                DimensionListSection(
                    title = "Размеры дверей", items = doors,
                    onAddItem = onAddDoor,
                    onRemoveItem = onRemoveDoor,
                    onItemWidthChange = onDoorWidthChange,
                    onItemHeightChange = onDoorHeightChange
                )
            }
            item {
                DimensionListSection(
                    title = "Размеры окон", items = windows,
                    onAddItem = onAddWindow,
                    onRemoveItem = onRemoveWindow,
                    onItemWidthChange = onWindowWidthChange,
                    onItemHeightChange = onWindowHeightChange
                )
            }
            if (standardOrCustomWall == VariantCountingWall.STANDARD) {
                item {
                    DimensionListSection(
                        title = "Дополнительные стены", items = customWalls,
                        onAddItem = onAddCustomWall,
                        onRemoveItem = onRemoveCustomWall,
                        onItemWidthChange = onCustomWallWidthChange,
                        onItemHeightChange = onCustomWallHeightChange
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "RoomInputScreen (Пустое)")
@Composable
fun RoomInputScreenEmptyPreview() {
    MaterialTheme {
        RoomInputScreenInternal(

        )
    }
}

@Preview(showBackground = true, name = "RoomInputScreen с данными")
@Composable
fun RoomInputScreenWithDataPreview() {
    MaterialTheme {
        RoomInputScreenInternal(
            roomName = "Гостиная (Превью)",
            roomHeight = "2.75",
            roomWidth = "4.8",
            roomLength = "5.2",
            doors = listOf(ItemDimension(width = "0.8", height = "2.0")),
            windows = listOf(ItemDimension(width = "1.2", height = "1.5")),
            customWalls = emptyList(),
            onRoomNameChange = {},
            onRoomHeightChange = {},
            onRoomWidthChange = {},
            onRoomLengthChange = {},
            onRoomTypeSelected = {},
            onAddDoor = {},
            onRemoveDoor = {},
            onDoorWidthChange = { _, _ -> },
            onDoorHeightChange = { _, _ -> },
            onAddWindow = {},
            onRemoveWindow = {},
            onWindowWidthChange = { _, _ -> },
            onWindowHeightChange = { _, _ -> },
            onAddCustomWall = {},
            onRemoveCustomWall = {},
            onCustomWallWidthChange = { _, _ -> },
            onCustomWallHeightChange = { _, _ -> },
            standardOrCustomWall = VariantCountingWall.STANDARD,
            updateVariantCountingWall = {},
            isSaveButtonEnabled = true,
            onSaveClick = {}
        )
    }
}

class RoomViewModelFactory(
    private val houseId: String,
    private val roomId: Int?,
    private val application: Application
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RoomViewModel::class.java)) {
            val db = AppDatabase.getDatabase(application)
            @Suppress("UNCHECKED_CAST")
            return RoomViewModel(houseId, roomId, db) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DimensionTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        isError = isError
    )
}

@Composable
fun DimensionListSection(
    title: String,
    items: List<ItemDimension>, // Теперь просто List, т.к. управление через ViewModel
    onAddItem: () -> Unit,
    onRemoveItem: (ItemDimension) -> Unit, // Изменено для передачи всего объекта
    onItemWidthChange: (Int, String) -> Unit, // Новые колбэки
    onItemHeightChange: (Int, String) -> Unit  // Новые колбэки
) {
    Card(
        modifier = Modifier.fillMaxWidth(0.95f),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )

            items.forEachIndexed { index, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DimensionTextField(
                        label = "Ширина (м)",
                        value = item.width,
                        onValueChange = { newWidth ->
                            onItemWidthChange(index, newWidth)
                        },
                        modifier = Modifier.weight(1f),
                        isError = item.width.isNotBlank() && item.width.toDoubleOrNull() == null
                    )
                    DimensionTextField(
                        label = "Высота (м)",
                        value = item.height,
                        onValueChange = { newHeight ->
                            onItemHeightChange(index, newHeight)
                        },
                        modifier = Modifier.weight(1f),
                        isError = item.height.isNotBlank() && item.height.toDoubleOrNull() == null
                    )
                    IconButton(onClick = { onRemoveItem(item) }) { // Передаем объект для удаления
                        Icon(Icons.Filled.Delete, contentDescription = "Удалить")
                    }
                }
                if (index < items.size - 1) {
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
            Button(onClick = onAddItem, modifier = Modifier.fillMaxWidth()) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = "Добавить",
                    modifier = Modifier.size(ButtonDefaults.IconSize)
                )
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text("Добавить")
            }
        }
    }
}