package com.example.zamerpro.di

import android.app.Application
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.zamerpro.Class.House
import com.example.zamerpro.Class.HouseWithRooms
import com.example.zamerpro.Price.PRICE_SCREEN_ROUTE
import com.example.zamerpro.Price.PriceScreen
import com.example.zamerpro.home.HouseEvent
import com.example.zamerpro.home.HouseScreen
import com.example.zamerpro.home.HouseViewModel
import com.example.zamerpro.materials.MATERIAL_SCREEN_ROUTE
import com.example.zamerpro.materials.MaterialsScreen
import com.example.zamerpro.report.HouseReportEffect
import com.example.zamerpro.report.HouseReportIntent
import com.example.zamerpro.report.HouseReportViewModel
import com.example.zamerpro.report.sharePdf
import com.example.zamerpro.room.ROOM_INPUT_ROUTE
import kotlin.collections.emptyList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HouseDetailsScreen(
    rootNavController: NavController, // Контроллер верхнего уровня для возврата назад
    houseId: String
) {
    // ViewModel, которая будет общей для всех экранов внутри этого дома
    // `key` гарантирует, что ViewModel будет жить, пока мы на экране этого дома
    val application = LocalContext.current.applicationContext as Application
    val factory = AppViewModelProvider(application = application, houseId = houseId)
    val houseViewModel: HouseViewModel = viewModel(
        key = "house_$houseId",
        factory = factory
    )
    val reportViewModel: HouseReportViewModel = viewModel(
        key = "report_$houseId",
        factory = factory
    )
    val uiState by houseViewModel.houseUiState.collectAsStateWithLifecycle()
    val houseWithRooms by houseViewModel.houseWithRooms.collectAsStateWithLifecycle()
    val currentHouse = houseWithRooms?.house ?: uiState.house
    val context = LocalContext.current

    LaunchedEffect(reportViewModel) {
        reportViewModel.effects.collect { effect ->
            when (effect) {
                is HouseReportEffect.SharePdf -> sharePdf(context, effect.uri, effect.fileName)
                is HouseReportEffect.ShowMessage -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(houseViewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            houseViewModel.eventsHouse.collect { event ->
                when (event) {
                    is HouseEvent.NavigateToNewRoom ->
                        rootNavController.navigate("$ROOM_INPUT_ROUTE/$houseId") {
                            launchSingleTop = true
                        }
                    is HouseEvent.NavigateToRoom ->
                        rootNavController.navigate("$ROOM_INPUT_ROUTE/$houseId?roomId=${event.roomId}") {
                            launchSingleTop = true
                        }
                    is HouseEvent.ShowError ->
                        Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // Создаем НОВЫЙ NavController для вложенной навигации
    val detailsNavController = rememberNavController()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(currentHouse?.name?.replaceFirstChar{it.uppercase()} ?: "Загрузка...") },
                modifier = Modifier.fillMaxWidth(),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                navigationIcon = {
                    IconButton(onClick = { rootNavController.navigateUp() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = { reportViewModel.onIntent(HouseReportIntent.SharePdf) }) {
                        Icon(Icons.Default.Share, contentDescription = "Поделиться PDF")
                    }
                }
            )
        },
        // Используем нашу новую контекстную нижнюю панель
        bottomBar = { HouseDetailsBottomBar(navController = detailsNavController) }
    ) { innerPadding ->
        // Вложенный NavHost для переключения между "Комнатами" и "Материалами"
        NavHost(
            navController = detailsNavController,
            // Стартовый экран - список комнат
            startDestination = HouseDetailsNavItem.Rooms.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            // Экран со списком комнат
            composable(HouseDetailsNavItem.Rooms.route) {
                HouseScreen(
                    houseWithRooms = houseWithRooms ?: HouseWithRooms(
                        house = House(id = houseId, name = "Загрузка..."),
                        rooms = emptyList()
                    ),
                    onNavigateToRoom = {roomId ->
                        rootNavController.navigate("$ROOM_INPUT_ROUTE/$houseId?roomId=$roomId")
                    },
                    onNavigateToNewRoom = {
                        rootNavController.navigate("$ROOM_INPUT_ROUTE/$houseId")
                    },
                    onAddRoom = { houseViewModel.addNewRoom(houseId) },
                    onRemoveRoom = { roomId -> houseViewModel.deleteRoom(roomId) },
                    onEditRoom = { roomId -> houseViewModel.editRoom(roomId) },
                )
            }

            // Экран со списком материалов для этого дома
            composable(HouseDetailsNavItem.Materials.route) {
                MaterialsScreen(
                    houseWithRooms = houseWithRooms ?: HouseWithRooms(
                        house = House(id = houseId, name = "Загрузка..."),
                        rooms = emptyList()
                    ),
                )
            }
            composable(HouseDetailsNavItem.Price.route) {
                PriceScreen(
                    houseWithRooms = houseWithRooms ?: HouseWithRooms(
                        house = House(id = houseId, name = "Загрузка..."),
                        rooms = emptyList()
                    ),
                    reportViewModel = reportViewModel,
                )
            }
        }
    }
}

@Composable
fun HouseDetailsBottomBar(navController: NavController) {
    val items = listOf(
        HouseDetailsNavItem.Rooms,
        HouseDetailsNavItem.Materials,
        HouseDetailsNavItem.Price,
    )

    NavigationBar {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination

        items.forEach { screen ->
            NavigationBarItem(
                // Проверяем, активен ли текущий маршрут
                selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                onClick = {
                    navController.navigate(screen.route) {
                        // Эта логика гарантирует, что у нас не будет большой стопки экранов в нижней навигации
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(screen.icon, contentDescription = screen.title) },
                label = { Text(screen.title) }
            )
        }
    }
}

sealed class HouseDetailsNavItem(val route: String, val title: String, val icon: ImageVector) {
    // Маршрут для списка комнат конкретного дома
    // Мы добавим houseId к этому маршруту при навигации
    object Rooms : HouseDetailsNavItem(
        route = "rooms",
        title = "Комнаты",
        icon = Icons.Default.Architecture
    )

    // Маршрут для списка материалов конкретного дома
    object Materials : HouseDetailsNavItem(
        route = MATERIAL_SCREEN_ROUTE,
        title = "Материалы",
        icon = Icons.Default.Construction
    )

    object Price : HouseDetailsNavItem(
        route = PRICE_SCREEN_ROUTE,
        title = "Стоимость работ",
        icon = Icons.Default.AttachMoney
    )
}