package com.example.zamerpro.ui.houses

import android.app.Application
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.zamerpro.model.House
import com.example.zamerpro.BuildConfig
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.zamerpro.model.HouseWithRooms
import com.example.zamerpro.domain.formatSize
import com.example.zamerpro.di.AppViewModelProvider
import kotlinx.coroutines.launch

const val HOUSES_LIST_SCREEN_ROUTE = "housesListScreen"

fun formatTimestamp(timestamp: Long): String {
    return java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault())
        .format(java.util.Date(timestamp))
}


@Preview(showBackground = true, name = "Список домов с данными")
@Composable
fun HousesListScreenWithDataPreview() {
    MaterialTheme { // Оберните в вашу тему
        val previewHouses = listOf(
            "Дом у озера (Превью)",
            "Квартира в центре (Превью)",
        ).mapIndexed { index, name ->
            HouseWithRooms(house = House(id = "$index", name = name), rooms = emptyList())
        }
        HousesListScreenInternal(
            houses = previewHouses,
            modifier = Modifier,
            showDialog = false,
            newHouseName = "",
            onNewHouseNameChange = {},
            onShowDialogChange = {},
            onConfirmNewHouse = {},
            onDeleteHouse = {},
            onHouseClick = {},
            onNewHouseCreate = {}
        )
    }
}

@Preview(showBackground = true, name = "Пустой список домов")
@Composable
fun HousesListScreenEmptyPreview() {
    MaterialTheme {
        HousesListScreenInternal(
            houses = emptyList(),
            modifier = Modifier,
            showDialog = false,
            newHouseName = "",
            onNewHouseNameChange = {},
            onShowDialogChange = {},
            onConfirmNewHouse = {},
            onDeleteHouse = {},
            onHouseClick = {},
            onNewHouseCreate = {}
        )
    }
}

@Preview(showBackground = true, name = "Экран с диалогом создания")
@Composable
fun HousesListScreenWithDialogPreview() {
    MaterialTheme {
        HousesListScreenInternal(
            houses = emptyList(),
            modifier = Modifier,
            showDialog = true, // Показываем диалог
            newHouseName = "Мой новый дом",
            onNewHouseNameChange = {},
            onShowDialogChange = {},
            onConfirmNewHouse = {},
            onDeleteHouse = {},
            onHouseClick = {},
            onNewHouseCreate = {},
        )
    }
}

@Composable
fun HousesListScreen(
    modifier: Modifier = Modifier,
    onNavigateToHouse: (String) -> Unit,
    onAccountClick: () -> Unit,
    onSitesClick: () -> Unit,

    ) {
    val application = LocalContext.current.applicationContext as Application
    val viewModel: HousesListViewModel = viewModel(factory = AppViewModelProvider(application))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current

    LaunchedEffect(viewModel.events, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.events.collect { event ->
                when (event) {
                    is HousesEvent.NavigateToHouse -> onNavigateToHouse(event.houseId)
                    is HousesEvent.ShowError -> Toast.makeText(
                        context,
                        event.message,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }
    HousesListScreenInternal(
        modifier = modifier,
        houses = uiState.listHouse,
        showDialog = uiState.isDialogNewHouseVisible,
        newHouseName = uiState.newHouseName,
        onNewHouseNameChange = viewModel::onNewHouseNameChange,
        onShowDialogChange = viewModel::onShowDialogChange,
        onConfirmNewHouse = viewModel::createNewHouse,
        onDeleteHouse = viewModel::deleteHouse,
        onHouseClick = { house -> onNavigateToHouse(house.id) },
        onNewHouseCreate = { viewModel.onShowDialogChange(true) },
        onAccountClick = onAccountClick,
        onSitesClick = onSitesClick,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HousesListScreenInternal(
    modifier: Modifier,
    houses: List<HouseWithRooms>,
    showDialog: Boolean,
    newHouseName: String,
    onNewHouseNameChange: (String) -> Unit,
    onShowDialogChange: (Boolean) -> Unit,
    onConfirmNewHouse: () -> Unit,
    onDeleteHouse: (House) -> Unit,
    onHouseClick: (House) -> Unit,
    onNewHouseCreate: () -> Unit,
    onAccountClick: () -> Unit = {},
    onSitesClick: () -> Unit = {},
) {
    Scaffold(
        modifier,
        topBar = {
            TopAppBar(
                title = { Text("Объекты") },
                actions = {
                    if (BuildConfig.AUTH_BASE_URL.isNotBlank()) {
                        IconButton(onClick = onSitesClick) {
                            Icon(Icons.Default.Forum, contentDescription = "Общие объекты")
                        }
                        IconButton(onClick = onAccountClick) {
                            Icon(Icons.Default.AccountCircle, contentDescription = "Аккаунт")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
    ) { paddingValues ->
        Box(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .padding(paddingValues)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.Top,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Контент экрана (список домов или текст)
                if (houses.isEmpty()) {
                    Text(
                        modifier = Modifier.padding(16.dp),
                        textAlign = TextAlign.Center,
                        text = "У вас пока нет объектов. Нажмите '+' для создания."
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(16.dp), // Добавляем отступ снизу, чтобы FAB не перекрывал последний элемент
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    )
                    {
                        items(houses, key = { it.house.id }) { house ->
                            HouseListItem(
                                house = house,
                                onClick = { onHouseClick(house.house) },
                                onDelete = { onDeleteHouse(house.house) }
                            )
                        }
                    }
                }
            }
            Button(
                shape = RoundedCornerShape(28.dp),
                onClick = { onNewHouseCreate() },
                modifier = Modifier
                    .size(100.dp)
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                Text(
                    "+",
                    modifier = Modifier.align(Alignment.CenterVertically),
                    fontSize = 24.sp
                )
            }
            // Диалог создания остается здесь, он будет показан поверх всего
            if (showDialog) {
                AlertDialog(
                    onDismissRequest = { onShowDialogChange(false) },
                    title = { Text("Новый объект") },
                    text = {
                        OutlinedTextField(
                            value = newHouseName,
                            onValueChange = onNewHouseNameChange,
                            label = { Text("Название объекта") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Done)
                        )
                    },
                    confirmButton = {
                        Button(onClick = onConfirmNewHouse) { Text("Создать") }
                    },
                    dismissButton = {
                        Button(onClick = { onShowDialogChange(false) }) { Text("Отмена") }
                    }
                )
            }
        }
    }
}

@ExperimentalMaterial3Api
@Composable
fun HouseListItem(
    house: HouseWithRooms,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialogDelete by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()
    val scope = rememberCoroutineScope()
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(120.dp)
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = MaterialTheme.shapes.medium,
        // 3. Можно задать цвета, если нужно (по умолчанию они из темы)
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant, // Чуть другой фон
        )
    ) {
        Column(
            modifier = Modifier
                .padding(8.dp)
                .fillMaxSize(),

            ) {
            Text(
                house.house.name.uppercase(),//чтоб только первый .replaseFirstChar{it.uppercase()}
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.weight(1f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    val area = house.rooms.sumOf { it.netWallArea }
                    Text(
                        text = "Квадратура: ${formatSize(area)}",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    val footage  = house.rooms.sumOf { it.netFootage }
                    Text(
                        text = "Метраж: ${formatSize(footage)}",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                IconButton(
                    modifier = Modifier.size(30.dp),
                    onClick = { showDialogDelete = true },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Удалить объект",
                        tint = MaterialTheme.colorScheme.error

                    )
                }
            }
            Text(
                "Изменен: ${formatTimestamp(house.house.lastModified)}",
                style = MaterialTheme.typography.bodySmall
            )
        }
        if (showDialogDelete) {
            ModalBottomSheet(
                onDismissRequest = { showDialogDelete = false },
                sheetState = sheetState
            ) {
                // Содержимое вашего BottomSheet
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Заголовок
                    Text(
                        text = "Подтвердите удаление",
                        style = MaterialTheme.typography.titleLarge
                    )
                    // Поясняющий текст
                    Text(
                        text = "Вы уверены, что хотите удалить объект '${house.house.name}'? Это действие нельзя будет отменить.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Кнопка отмены
                        Button(
                            onClick = {
                                scope.launch { sheetState.hide() }.invokeOnCompletion {
                                    if (!sheetState.isVisible) {
                                        showDialogDelete = false
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        ) {
                            Text("Отмена")
                        }
                        // Кнопка подтверждения удаления
                        Button(
                            onClick = {
                                // Закрываем BottomSheet
                                scope.launch { sheetState.hide() }.invokeOnCompletion {
                                    if (!sheetState.isVisible) {
                                        showDialogDelete = false
                                    }
                                }
                                // Вызываем колбэк удаления
                                onDelete()
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        ) {
                            Text("Удалить")
                        }
                    }
                }
            }
        }
    }
}