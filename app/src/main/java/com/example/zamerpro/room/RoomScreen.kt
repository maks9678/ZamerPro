package com.example.zamerpro.room

import android.app.Application
import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.material3.CardElevation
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
import com.example.zamerpro.Dao.AppDatabase
import com.example.zamerpro.Class.ItemDimension
import kotlin.collections.forEachIndexed
import kotlin.collections.toTypedArray
import androidx.compose.runtime.getValue
import com.example.zamerpro.Dao.HouseRepositoryImpl
import com.example.zamerpro.R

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
    val roomUiState by viewModel.uiStateRoom.collectAsStateWithLifecycle()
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
        onAction = viewModel::onAction,

        )
}

@Composable
fun RoomInputScreenInternal(
    roomUiState: RoomUiState,
    onAction: (action: RoomAction) -> Unit,
    modifier: Modifier,
) {
    Scaffold(
        modifier = modifier,
        bottomBar = {
            Button(
                onClick = { onAction(RoomAction.SaveClicked) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                enabled = roomUiState.isSaveEnabled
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
                    onValueChange = { onAction(RoomAction.RoomNameChanged(it)) },
                    label = { Text("Название комнаты") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = roomUiState.roomName.isBlank()
                )
            }
            item {
                // Горизонтальная прокрутка для чипов
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    items(BilletNameRoom.entries.toTypedArray()) { roomType ->
                        SuggestionChip(
                            onClick = { onAction(RoomAction.BilletNameRoomChanged(roomType)) },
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
                                        selected = roomUiState.variantCountingWall == variant,
                                        onClick = {
                                            onAction(
                                                RoomAction.VariantCountingWallChanged(
                                                    variant
                                                )
                                            )
                                        }
                                    )
                                    Text(text = variant.nameVariant)
                                }
                            }
                        }
                        if (roomUiState.variantCountingWall == VariantCountingWall.STANDARD) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                DimensionTextField(
                                    label = "Ширина (м)",
                                    value = roomUiState.width,
                                    modifier = Modifier.weight(1f),
                                    onValueChange = { onAction(RoomAction.RoomWightChanged(it)) }, // Используем коллбэк
                                    isError = roomUiState.width.replace(",", ".")
                                        .toDoubleOrNull() == null && roomUiState.width.isNotBlank()
                                )
                                DimensionTextField(
                                    label = "Длина (м)",
                                    value = roomUiState.length,
                                    modifier = Modifier.weight(1f),
                                    onValueChange = { onAction(RoomAction.RoomLengthChanged(it)) },
                                    isError = roomUiState.length.replace(",", ".")
                                        .toDoubleOrNull() == null && roomUiState.height.isNotBlank()
                                )
                                DimensionTextField(
                                    label = "Высота (м)",
                                    value = roomUiState.height,
                                    modifier = Modifier.weight(1f),
                                    onValueChange = { onAction(RoomAction.RoomHeightChanged(it)) }, // Используем коллбэк
                                    isError = roomUiState.height.replace(",", ".")
                                        .toDoubleOrNull() == null && roomUiState.height.isNotBlank()
                                )
                            }
                        } else {
                            SingleValueSection(
                                title = "Размер стены",
                                items = roomUiState.customWalls,
                                onAddItem = { onAction(RoomAction.AddCustomWall) },
                                onRemoveItem = { onAction(RoomAction.RemoveCustomWall(it)) },
                                onItemChange = { onAction(RoomAction.RoomCustomWallChanged(it)) }
                            )
                        }
                    }

                }
            }

            item {
                DimensionListSection(
                    title = "Размеры дверей", items = roomUiState.listDoor,
                    onAddItem = { onAction(RoomAction.AddDoor) },
                    onRemoveItem = { onAction(RoomAction.RemoveDoor(it)) },
                    onItemChange = { onAction(RoomAction.RoomDoorChanged(it)) }
                )
            }
            item {
                DimensionListSection(
                    title = "Размеры окон", items = roomUiState.listWindows,
                    onAddItem = { onAction(RoomAction.AddWindow) },
                    onRemoveItem = { onAction(RoomAction.RemoveWindow(it)) },
                    onItemChange = { onAction(RoomAction.RoomWindowChanged(it)) }
                )
            }
            item {
                SingleValueSection(
                    title = "Дополнительные стены",
                    items = roomUiState.listCustomArea,
                    onAddItem = { onAction(RoomAction.AddCustomArea) },
                    onRemoveItem = { onAction(RoomAction.RemoveCustomArea(it)) },
                    onItemChange = { onAction(RoomAction.RoomCustomAreaChanged(it.id, it.value)) }
                )
            }
            item {
                SingleValueSection(
                    title = "Дополнительный метраж",
                    items = roomUiState.listCustomFootage,
                    onAddItem = { onAction(RoomAction.AddCustomFootage) },
                    onRemoveItem = { onAction(RoomAction.RemoveCustomFootage(it)) },
                    onItemChange = { onAction(RoomAction.RoomCustomFootageChanged(it.id, it.value)) }
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "RoomInputScreen (Пустое)")
@Composable
fun RoomInputScreenEmptyPreview() {
    MaterialTheme {
        RoomInputScreenInternal(
            roomUiState = RoomUiState(
                roomName = "Котельная",
                height = "123.3",
                width = "23",
                length = "12",
                customWalls = listOf(SingleValueInput(value = "235.67")),
                variantCountingWall = VariantCountingWall.STANDARD,
                listWindows = listOf(DimensionInput(width = "234.2", height = "21.3")),
                listDoor = listOf(DimensionInput(width = "234.2", height = "21.3")),
                listCustomArea = listOf(SingleValueInput(value = "235.67")),
                isLoading = false
            ),
            onAction = {},
            modifier = Modifier
        )
    }
}

@Preview(showBackground = true, name = "RoomInputScreen с данными")
@Composable
fun RoomInputScreenWithDataPreview() {
    MaterialTheme {
        RoomInputScreenInternal(
            roomUiState = RoomUiState(),
            onAction = { },
            modifier = Modifier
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
            val repository = HouseRepositoryImpl(
                db.houseDao(), db.roomDao()
            )
            @Suppress("UNCHECKED_CAST")
            return RoomViewModel(houseId, roomId, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}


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
fun SingleValueSection(
    title: String,
    items: List<SingleValueInput>,
    onAddItem: () -> Unit,
    onRemoveItem: (String) -> Unit,
    onItemChange: (SingleValueInput) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(0.95f),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {

        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = title)
            items.forEach { item ->
                Row {

                    DimensionTextField(
                        label = "Значение",
                        value = item.value,
                        onValueChange = { newValue ->
                            onItemChange(item.copy(value = newValue))
                        }
                    )
                    Button(onClick = { onRemoveItem(item.id) }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "удалить $title"
                        )
                    }

                }

            }
            IconButton(onClick = onAddItem) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "добавить $title"
                )
            }
        }
    }
}

@Composable
fun DimensionListSection(
    title: String,
    items: List<DimensionInput>,
    onAddItem: () -> Unit,
    onRemoveItem: (String) -> Unit,
    onItemChange: (DimensionInput) -> Unit,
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
                            onItemChange(item.copy(width = newWidth))
                        },
                        modifier = Modifier.weight(1f),
                        isError = item.width.isNotBlank() && item.width.toDoubleOrNull() == null
                    )
                    DimensionTextField(
                        label = "Высота (м)",
                        value = item.height,
                        onValueChange = { newHeight ->
                            onItemChange(item.copy(height = newHeight))
                        },
                        modifier = Modifier.weight(1f),
                        isError = item.height.isNotBlank() && item.height.toDoubleOrNull() == null
                    )
                    IconButton(onClick = { onRemoveItem(item.id) }) { // Передаем объект для удаления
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