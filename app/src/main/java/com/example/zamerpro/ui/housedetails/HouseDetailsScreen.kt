package com.example.zamerpro.ui.housedetails

import com.example.zamerpro.di.AppViewModelProvider

import android.app.Application
import android.widget.Toast
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.zamerpro.BuildConfig
import com.example.zamerpro.ZamerProApplication
import com.example.zamerpro.ui.sites.SitesViewModel
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Info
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
import com.example.zamerpro.model.House
import com.example.zamerpro.model.HouseWithRooms
import com.example.zamerpro.ui.map.LocationPickerScreen
import com.example.zamerpro.ui.overview.HouseOverviewScreen
import com.example.zamerpro.ui.price.PRICE_SCREEN_ROUTE
import com.example.zamerpro.ui.price.PriceScreen
import com.example.zamerpro.ui.home.HouseEvent
import com.example.zamerpro.ui.home.HouseScreen
import com.example.zamerpro.ui.home.HouseViewModel
import com.example.zamerpro.ui.materials.MATERIAL_SCREEN_ROUTE
import com.example.zamerpro.ui.materials.MaterialsScreen
import com.example.zamerpro.ui.report.HouseReportEffect
import com.example.zamerpro.ui.report.HouseReportIntent
import com.example.zamerpro.ui.report.HouseReportViewModel
import com.example.zamerpro.ui.report.sharePdf
import com.example.zamerpro.ui.room.ROOM_INPUT_ROUTE
import kotlin.collections.emptyList

private const val LOCATION_PICKER_ROUTE = "location_picker"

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
    val sitesViewModel: SitesViewModel = viewModel(key = "share_$houseId", factory = factory)
    val shareState by sitesViewModel.state.collectAsStateWithLifecycle()
    var confirmShare by remember { mutableStateOf(false) }
    val uiState by houseViewModel.houseUiState.collectAsStateWithLifecycle()
    val houseWithRooms by houseViewModel.houseWithRooms.collectAsStateWithLifecycle()
    val media by houseViewModel.media.collectAsStateWithLifecycle()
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

    LaunchedEffect(shareState.openSiteId) {
        shareState.openSiteId?.let {
            sitesViewModel.onSiteOpened()
            rootNavController.navigate("site/$it") { launchSingleTop = true }
        }
    }
    LaunchedEffect(shareState.error) {
        shareState.error?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            sitesViewModel.onErrorShown()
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

    if (confirmShare) {
        AlertDialog(
            onDismissRequest = { confirmShare = false },
            title = { Text("Участники объекта") },
            text = {
                Text(
                    "Название объекта будет отправлено на сервер, чтобы приглашённые могли " +
                        "переписываться. Комнаты и расчёты остаются на телефоне."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmShare = false
                    currentHouse?.let { sitesViewModel.shareHouse(houseId, it.name) }
                }) { Text("Продолжить") }
            },
            dismissButton = { TextButton(onClick = { confirmShare = false }) { Text("Отмена") } },
        )
    }

    // Создаем НОВЫЙ NavController для вложенной навигации
    val detailsNavController = rememberNavController()
    val detailsBackStackEntry by detailsNavController.currentBackStackEntryAsState()
    val isLocationPicker = detailsBackStackEntry?.destination?.route == LOCATION_PICKER_ROUTE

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
                    if (BuildConfig.AUTH_BASE_URL.isNotBlank()) {
                        IconButton(
                            onClick = {
                                // Без входа сначала показываем экран с предложением войти
                                if ((application as ZamerProApplication).sessionStore.load() == null) {
                                    rootNavController.navigate("sites")
                                } else {
                                    confirmShare = true
                                }
                            },
                            enabled = currentHouse != null && !shareState.isLoading,
                        ) {
                            Icon(Icons.Default.Group, contentDescription = "Участники")
                        }
                    }
                    IconButton(onClick = { reportViewModel.onIntent(HouseReportIntent.SharePdf) }) {
                        Icon(Icons.Default.Share, contentDescription = "Поделиться PDF")
                    }
                }
            )
        },
        // Используем нашу новую контекстную нижнюю панель.
        // На экране выбора местоположения её скрываем, чтобы карта занимала весь экран.
        bottomBar = {
            if (!isLocationPicker) {
                HouseDetailsBottomBar(navController = detailsNavController)
            }
        }
    ) { innerPadding ->
        // Вложенный NavHost для переключения между вкладками дома
        NavHost(
            navController = detailsNavController,
            // Стартовый экран - список комнат
            startDestination = HouseDetailsNavItem.Rooms.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            // Экран "Объект": описание, фото/видео, местоположение
            composable(HouseDetailsNavItem.Overview.route) {
                HouseOverviewScreen(
                    houseId = houseId,
                    house = currentHouse,
                    media = media,
                    onUpdateDescription = { houseViewModel.updateDescription(it) },
                    onAddMedia = { uri, type -> houseViewModel.addMedia(uri, type) },
                    onDeleteMedia = { houseViewModel.deleteMedia(it) },
                    onPickLocation = { detailsNavController.navigate(LOCATION_PICKER_ROUTE) },
                    onClearLocation = { houseViewModel.clearLocation() },
                )
            }

            composable(LOCATION_PICKER_ROUTE) {
                LocationPickerScreen(
                    initialLatitude = currentHouse?.latitude,
                    initialLongitude = currentHouse?.longitude,
                    onConfirm = { lat, lon ->
                        houseViewModel.updateLocation(lat, lon)
                        detailsNavController.popBackStack()
                    },
                    onCancel = { detailsNavController.popBackStack() },
                )
            }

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
        HouseDetailsNavItem.Overview,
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
    // Вкладка с описанием, фото/видео и местоположением объекта
    object Overview : HouseDetailsNavItem(
        route = "overview",
        title = "Объект",
        icon = Icons.Default.Info
    )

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