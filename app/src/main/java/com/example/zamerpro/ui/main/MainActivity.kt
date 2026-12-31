package com.example.zamerpro.ui.main

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.zamerpro.ui.auth.AuthScreen
import com.example.zamerpro.ui.chat.ChatScreen
import com.example.zamerpro.ui.housedetails.HouseDetailsScreen
import com.example.zamerpro.ui.home.HOUSE_SCREEN_ROUTE
import com.example.zamerpro.ui.houses.HousesListScreen
import com.example.zamerpro.ui.room.ROOM_INPUT_ROUTE
import com.example.zamerpro.ui.room.RoomInputScreen
import com.example.zamerpro.ui.sites.SiteScreen
import com.example.zamerpro.ui.sites.SitesScreen
import com.example.zamerpro.ui.theme.ZamerProTheme
const val MAIN_SCREEN_ROUTE = "main_screen"


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent {
            ZamerProTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Главный NavController для всего приложения
                    val rootNavController = rememberNavController()

                    NavHost(
                        navController = rootNavController,
                        startDestination = "houses_list" // Стартуем со списка всех объектов
                    ) {
                        // 1. Экран со списком ВСЕХ домов (без нижней панели)
                        composable(route = "houses_list") {
                            HousesListScreen(
                                modifier = Modifier,
                                onAccountClick = {
                                    rootNavController.navigate("account") { launchSingleTop = true }
                                },
                                onSitesClick = {
                                    rootNavController.navigate("sites") { launchSingleTop = true }
                                },
                                onNavigateToHouse = {houseId->
                                    rootNavController.navigate("$HOUSE_SCREEN_ROUTE/$houseId") {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable(route = "account") {
                            AuthScreen(onBack = { rootNavController.navigateUp() })
                        }

                        composable(route = "sites") {
                            SitesScreen(
                                onBack = { rootNavController.navigateUp() },
                                onSignIn = { rootNavController.navigate("account") },
                                onOpenSite = { rootNavController.navigate("site/$it") },
                            )
                        }

                        composable(
                            route = "site/{siteId}",
                            arguments = listOf(navArgument("siteId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            backStackEntry.arguments?.getString("siteId")?.let { siteId ->
                                SiteScreen(
                                    siteId = siteId,
                                    onBack = { rootNavController.popBackStack() },
                                    onOpenChat = { peerId ->
                                        val peer = peerId?.let { "?peer=$it" }.orEmpty()
                                        rootNavController.navigate("chat/$siteId$peer")
                                    },
                                )
                            }
                        }

                        composable(
                            route = "chat/{siteId}?peer={peer}",
                            arguments = listOf(
                                navArgument("siteId") { type = NavType.StringType },
                                navArgument("peer") {
                                    type = NavType.StringType
                                    nullable = true
                                }
                            )
                        ) { backStackEntry ->
                            backStackEntry.arguments?.getString("siteId")?.let { siteId ->
                                ChatScreen(
                                    siteId = siteId,
                                    peerId = backStackEntry.arguments?.getString("peer"),
                                    onBack = { rootNavController.popBackStack() },
                                )
                            }
                        }

                        // 2. Экран КОНКРЕТНОГО дома (который содержит вложенную навигацию)
                        composable(
                            route = "$HOUSE_SCREEN_ROUTE/{houseId}",
                            arguments = listOf(navArgument("houseId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val houseId = backStackEntry.arguments?.getString("houseId")
                            if (houseId != null) {
                                // Этот экран теперь является контейнером с собственной нижней панелью
                                HouseDetailsScreen(
                                    rootNavController = rootNavController, // Для возврата назад или перехода на другие глобальные экраны
                                    houseId = houseId
                                )
                            }
                        }

                        // 3. Экран для создания/редактирования комнаты (без нижней панели)
                        composable(
                            route = "$ROOM_INPUT_ROUTE/{houseId}?roomId={roomId}",
                            arguments = listOf(
                                navArgument("houseId") { type = NavType.StringType },
                                navArgument("roomId") {
                                    type = NavType.IntType
                                    defaultValue = -1
                                }
                            )
                        ) { backStackEntry ->
                            val houseId = backStackEntry.arguments?.getString("houseId")
                            val roomId = backStackEntry.arguments?.getInt("roomId")

                            if (houseId != null) {
                                RoomInputScreen(
                                    onNavigateToHouse = { rootNavController.navigateUp() },
                                    houseId = houseId,
                                    roomId = if (roomId == -1) null else roomId,
                                )
                            }
                        }
                    }
                }
            }
        }

    }
}

