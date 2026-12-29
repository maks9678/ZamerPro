package com.example.zamerpro.ui.materials

import com.example.zamerpro.model.MaterialType
import android.app.Application
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.zamerpro.model.House
import com.example.zamerpro.model.HouseWithRooms
import com.example.zamerpro.model.Material
import com.example.zamerpro.di.AppViewModelProvider
import com.example.zamerpro.domain.formatSize

const val MATERIAL_SCREEN_ROUTE = "materialScreen"

@Composable
fun MaterialsScreen(
    modifier: Modifier = Modifier,
    houseWithRooms: HouseWithRooms,
) {
    val application = LocalContext.current.applicationContext as Application
    val materialsViewModel: MaterialsViewModel = viewModel(
        factory = AppViewModelProvider(application, houseWithRooms.house.id)
    )
    val uiState by materialsViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(materialsViewModel) {
        materialsViewModel.effects.collect { effect ->
            when (effect) {
                is MaterialsEffect.ShowMessage -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    MaterialsScreenInternal(
        modifier = modifier,
        uiState = uiState,
        house = houseWithRooms.house,
        totalWallArea = houseWithRooms.totalWallArea,
        totalFootage = houseWithRooms.totalFootage,
        onIntent = materialsViewModel::onIntent,
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewMaterialsScreen() {
    val previewHouse = House(name = "fdg")
    MaterialsScreenInternal(
        uiState = MaterialsUiState(
            house = previewHouse,
            houseMaterials = listOf(
                MaterialRow(Material(2, "fsdg", MaterialType.AREA, 12), 24),
                MaterialRow(Material(3, "fsdfdg", MaterialType.AREA, 112), 224),
            ),
            catalogMaterials = listOf(
                Material(2, "fsdg", MaterialType.AREA, 12),
                Material(3, "fsdfdg", MaterialType.AREA, 112),
            ),
            isLoading = false,
        ),
        house = previewHouse,
        totalWallArea = 12.0,
        totalFootage = 4.0,
        onIntent = {},
    )
}

@Preview(showBackground = true)
@Composable
fun PreviewMaterialsItem() {
    MaterialItem(
        row = MaterialRow(
            Material(name = "serpyanca", intake = 1, unit = MaterialType.AREA),
            quantity = 10,
        ),
        modifier = Modifier.fillMaxWidth(),
        onEdit = {},
        onRemove = {},
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialsScreenInternal(
    uiState: MaterialsUiState,
    onIntent: (MaterialsIntent) -> Unit,
    modifier: Modifier = Modifier,
    house: House,
    totalWallArea: Double,
    totalFootage: Double,
) {
    val houseName = house.name
    Scaffold(
        modifier = modifier,
        bottomBar = {
            Box(modifier = Modifier.fillMaxWidth()) {
                Button(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    onClick = { onIntent(MaterialsIntent.StartAdd) }
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = "Добавить материал",
                        modifier = Modifier.size(18.dp)
                    )
                    Text("Добавить")
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .padding(top = 8.dp)
        ) {
            LazyColumn(
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .fillMaxWidth()
                    .background(color = MaterialTheme.colorScheme.surfaceVariant),
                contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                stickyHeader {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Название",
                            modifier = Modifier
                                .weight(1f)
                                .wrapContentWidth(Alignment.CenterHorizontally),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Расход",
                            modifier = Modifier
                                .weight(0.5f)
                                .wrapContentWidth(Alignment.CenterHorizontally),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Кол-во",
                            modifier = Modifier
                                .weight(0.5f)
                                .wrapContentWidth(Alignment.CenterHorizontally),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.width(30.dp))
                    }
                }
                items(uiState.houseMaterials, key = { it.material.id }) { row ->
                    MaterialItem(
                        row = row,
                        modifier = Modifier,
                        onEdit = { onIntent(MaterialsIntent.StartEdit(row.material)) },
                        onRemove = { onIntent(MaterialsIntent.RemoveFromHouse(row.material.id)) },
                    )
                }
            }
        }

        if (uiState.dialogVisible && house != null) {
            AlertDialog(
                onDismissRequest = { onIntent(MaterialsIntent.DismissDialog) },
                title = {
                    Text(
                        if (uiState.dialogMode == DialogMode.ADD)
                            "Добавить материал"
                        else
                            "Редактировать материал",
                        style = MaterialTheme.typography.bodyLarge
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.editor.name,
                            onValueChange = { onIntent(MaterialsIntent.UpdateName(it)) },
                            label = { Text("Название") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = uiState.editor.intake.takeIf { it > 0 }?.toString() ?: "",
                            onValueChange = {
                                onIntent(MaterialsIntent.UpdateIntake(it.toIntOrNull() ?: 0))
                            },
                            label = { Text("расход на 1 кв/м ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SegmentedButton(
                                selected = uiState.editor.unit == MaterialType.AREA,
                                onClick = { onIntent(MaterialsIntent.UpdateUnit(MaterialType.AREA)) },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("м²")
                            }
                            SegmentedButton(
                                selected = uiState.editor.unit == MaterialType.METRE,
                                onClick = { onIntent(MaterialsIntent.UpdateUnit(MaterialType.METRE)) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("метр")
                            }
                        }

                        Text(
                            text = "Количество: ${
                                if (uiState.editor.unit == MaterialType.AREA) formatSize(totalWallArea)
                                else formatSize(totalFootage)
                            } ${if (uiState.editor.unit == MaterialType.AREA) "м²" else "м"}",
                            style = MaterialTheme.typography.labelMedium
                        )

                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 128.dp),
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(uiState.availableCatalog) { item ->
                                Button(onClick = { onIntent(MaterialsIntent.AddCatalogToHouse(item.id)) }) {
                                    Text(text = item.name)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = uiState.editor.isValid,
                        onClick = { onIntent(MaterialsIntent.Save) }
                    ) {
                        Text(if (uiState.dialogMode == DialogMode.ADD) "Добавить" else "Сохранить")
                    }
                },
                dismissButton = {
                    Button(onClick = { onIntent(MaterialsIntent.DismissDialog) }) {
                        Text("Отмена")
                    }
                }
            )
        }
    }
}

@Composable
fun MaterialItem(
    row: MaterialRow,
    modifier: Modifier,
    onEdit: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .border(
                2.dp, MaterialTheme.colorScheme.outline,
                RoundedCornerShape(10.dp)
            )
            .padding(horizontal = 8.dp)
            .clickable { onEdit() },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(modifier = Modifier.weight(1f)) {
            Text(
                modifier = Modifier
                    .weight(1f)
                    .wrapContentWidth(Alignment.CenterHorizontally),
                text = row.material.name,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                modifier = Modifier
                    .weight(0.5f)
                    .wrapContentWidth(Alignment.CenterHorizontally),
                text = row.material.intake.toString(),
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                modifier = Modifier
                    .weight(0.5f)
                    .wrapContentWidth(Alignment.CenterHorizontally),
                text = row.quantity.toString(),
                style = MaterialTheme.typography.bodyLarge
            )
        }
        IconButton(
            modifier = Modifier.size(30.dp),
            onClick = onRemove,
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
}
