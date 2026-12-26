package com.example.zamerpro.Price

import android.app.Application
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.zamerpro.Class.House
import com.example.zamerpro.Class.HouseWithRooms
import com.example.zamerpro.Class.Supplies
import com.example.zamerpro.Class.Work
import com.example.zamerpro.di.AppViewModelProvider
import com.example.zamerpro.domain.formatSize
import com.example.zamerpro.home.previewHouse
import com.example.zamerpro.materials.DialogMode
import com.example.zamerpro.report.HouseReportIntent
import com.example.zamerpro.report.HouseReportViewModel

const val PRICE_SCREEN_ROUTE = "priceScreen"

enum class Multiplicand(val displayName: String) {
    SQUARE("квадратура"),
    METRE("метраж"),
    CUSTOM("свое число")
}

@ExperimentalMaterial3Api
@Composable
fun PriceScreen(
    houseWithRooms: HouseWithRooms,
    reportViewModel: HouseReportViewModel? = null,
) {
    val application = LocalContext.current.applicationContext as Application
    val viewModel: PriceViewModel = viewModel(
        factory = AppViewModelProvider(application, houseWithRooms.house.id)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is PriceEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
                PriceEffect.RequestShareReport -> {
                    if (reportViewModel != null) {
                        reportViewModel.onIntent(HouseReportIntent.SharePdf)
                    } else {
                        Toast.makeText(context, "Не удалось поделиться отчётом", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    WorkScreenInternal(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onIntent = viewModel::onIntent,
        houseWithRooms = houseWithRooms,
    )
}

@ExperimentalMaterial3Api
@Composable
@Preview(showBackground = true)
fun Preview() {
    val previewHouseWithRooms = HouseWithRooms(
        house = previewHouse,
        rooms = emptyList()
    )
    WorkScreenInternal(
        uiState = PriceUiState(
            house = previewHouse,
            isLoading = false,
        ),
        snackbarHostState = SnackbarHostState(),
        onIntent = {},
        houseWithRooms = previewHouseWithRooms,
    )
}

@ExperimentalMaterial3Api
@Composable
fun WorkScreenInternal(
    uiState: PriceUiState,
    snackbarHostState: SnackbarHostState,
    onIntent: (PriceIntent) -> Unit,
    houseWithRooms: HouseWithRooms,
) {
    val currentHouse = houseWithRooms.house
    val totalWallArea = houseWithRooms.totalWallArea
    val totalFootage = houseWithRooms.totalFootage
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Button(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    onClick = { onIntent(PriceIntent.ShareReport) }
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Поделиться PDF")
                }
            }
            item {
                Text("Виды работ:")
            }
            items(uiState.worksInHouse, key = { it.work.idWork }) { row ->
                PointWorkItem(
                    row = row,
                    onEdit = { onIntent(PriceIntent.StartEdit(row.work)) },
                    onDelete = { onIntent(PriceIntent.RemoveWork(row.work)) },
                )
            }
            item {
                Button(onClick = { onIntent(PriceIntent.StartAdd) }) {
                    Text(text = "Добавить работу")
                }
                Text(text = "Сумма по работам : ${uiState.worksTotal}")
            }
            item {
                Check(
                    listSupplies = currentHouse?.listSupplies.orEmpty(),
                    nameInput = uiState.suppliesName,
                    priceInput = uiState.suppliesPrice,
                    onNameChange = { onIntent(PriceIntent.UpdateSuppliesName(it)) },
                    onPriceChange = { onIntent(PriceIntent.UpdateSuppliesPrice(it)) },
                    onAddSupplies = { onIntent(PriceIntent.AddSupplies) },
                    onDeleteSupplies = { onIntent(PriceIntent.DeleteSupplies(it)) },
                )
                Text("Сумма по расходникам :${uiState.suppliesTotal} ")
                Text(text = "Итого за объект :${uiState.grandTotal} ")
            }
        }
        if (uiState.dialogVisible && currentHouse != null) {
            WorkDialog(
                house = currentHouse,
                uiState = uiState,
                onIntent = onIntent,
                totalWallArea = totalWallArea,
                totalFootage = totalFootage,
            )
        }
    }
}

@Composable
private fun WorkDialog(
    house: House,
    totalWallArea: Double,
    totalFootage: Double,
    uiState: PriceUiState,
    onIntent: (PriceIntent) -> Unit,
) {
    val editor = uiState.editor
    AlertDialog(
        onDismissRequest = { onIntent(PriceIntent.DismissDialog) },
        title = {
            Text(
                if (uiState.dialogMode == DialogMode.ADD) "Добавить работу"
                else "Редактировать работу"
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = editor.name,
                    onValueChange = { onIntent(PriceIntent.UpdateName(it)) },
                    label = { Text("Название работы") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = editor.priceWork.takeIf { it > 0 }?.toString() ?: "",
                    onValueChange = {
                        onIntent(PriceIntent.UpdatePrice(it.toIntOrNull() ?: 0))
                    },
                    label = { Text("цена кв/м") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                when (editor.areaMetreCustom) {
                    Multiplicand.CUSTOM -> {
                        OutlinedTextField(
                            value = editor.customMultiplicand.takeIf { it > 0 }?.toString() ?: "",
                            onValueChange = {
                                onIntent(PriceIntent.UpdateCustom(it.toIntOrNull() ?: 0))
                            },
                            label = { Text("Свое число") }
                        )
                    }
                    Multiplicand.SQUARE -> {
                        Text(
                            text = "Квадратура : ${formatSize(totalWallArea)} м²",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    Multiplicand.METRE -> {
                        Text(
                            text = "Метраж : ${formatSize(totalFootage)} м",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Multiplicand.entries.forEach { option ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            RadioButton(
                                selected = editor.areaMetreCustom == option,
                                onClick = { onIntent(PriceIntent.UpdateMultiplicand(option)) }
                            )
                            Text(text = option.displayName)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("Доступные работы")
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(uiState.availableWorks) { item ->
                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onIntent(PriceIntent.AddCatalogWork(item.idWork)) }
                        ) {
                            Text(item.name, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = editor.isValid,
                onClick = { onIntent(PriceIntent.Save) }
            ) {
                Text("ОК")
            }
        },
        dismissButton = {
            TextButton(onClick = { onIntent(PriceIntent.DismissDialog) }) {
                Text("Отмена")
            }
        }
    )
}

@Composable
@Preview(showBackground = true)
fun PreviewPointWorkItem() {
    PointWorkItem(
        row = WorkRow(
            work = Work(name = "dsgsd", priceWork = 12, areaMetreCustom = Multiplicand.METRE),
            amount = 12,
            multiplierLabel = "4 м",
        ),
        onEdit = {},
        onDelete = {},
    )
}

@Composable
fun PointWorkItem(
    row: WorkRow,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.primary,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.secondaryContainer),
        modifier = modifier
            .clickable { onEdit() }
            .padding(horizontal = 16.dp)
            .fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp, 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.work.name,
                    textAlign = TextAlign.Start,
                )
                Text(text = "${row.work.priceWork} р * ${row.multiplierLabel} = ${row.amount} р")
            }
            IconButton(
                modifier = Modifier.size(40.dp),
                onClick = onDelete
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Удалить работу"
                )
            }
        }
    }
}

@Composable
fun Check(
    listSupplies: List<Supplies>,
    nameInput: String,
    priceInput: String,
    onNameChange: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onAddSupplies: () -> Unit,
    onDeleteSupplies: (Supplies) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            "Расходники:", Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        listSupplies.forEach { item ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.secondaryContainer),
                color = MaterialTheme.colorScheme.primary
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        modifier = Modifier.weight(1f),
                        text = "${item.name}: ${item.price} ₽"
                    )
                    IconButton(
                        modifier = Modifier.size(40.dp),
                        onClick = { onDeleteSupplies(item) }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Удалить"
                        )
                    }
                }
            }
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        OutlinedTextField(
            value = nameInput,
            onValueChange = { input ->
                if (input.all { it.isLetter() || it.isWhitespace() }) {
                    onNameChange(input)
                }
            },
            label = { Text("Чек") },
            modifier = Modifier.fillMaxWidth(0.7f),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
        )
        OutlinedTextField(
            value = priceInput,
            onValueChange = { input ->
                if (input.all { it.isDigit() }) {
                    onPriceChange(input)
                }
            },
            label = { Text("Цена") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
    }
    Button(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        onClick = onAddSupplies
    ) {
        Text("Добавить чек")
    }
}
