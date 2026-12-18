package dev.tvsopen.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dev.tvsopen.ui.screens.HomeScreen
import dev.tvsopen.ui.screens.RideHistoryScreen
import dev.tvsopen.ui.screens.ScanScreen
import dev.tvsopen.ui.screens.SettingsScreen
import dev.tvsopen.analytics.RideDetailScreen

@Composable
fun AppNavHost(navController: NavHostController, startDestination: String = "home") {
    NavHost(navController, startDestination) {
        composable("home") {
            HomeScreen(onNavigateToScan = { navController.navigate("scan") })
        }
        composable("scan") {
            ScanScreen(onNavigateToHome = { navController.navigate("home") })
        }
        composable("history") {
            RideHistoryScreen(
                rides = emptyList(),
                onRideClick = {},
                onDeleteRide = {},
                onExportGpx = {},
                onLoadMore = {}
            )
        }
        composable(
            route = "detail/{rideId}",
        ) { backStackEntry ->
            val rideId = backStackEntry.arguments?.getString("rideId")?.toLongOrNull() ?: 0L
            RideDetailScreen(rideId = rideId, onBack = { navController.popBackStack() })
        }
        composable("settings") {
            SettingsScreen()
        }
    }
}

@Composable
fun RememberAppNavController(): NavHostController = rememberNavController()