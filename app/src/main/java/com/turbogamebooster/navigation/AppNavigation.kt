package com.turbogamebooster.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.turbogamebooster.achievements.AchievementsScreen
import com.turbogamebooster.gamelibrary.GameLibraryScreen
import com.turbogamebooster.gameprofile.GameProfileScreen
import com.turbogamebooster.home.HomeScreen
import com.turbogamebooster.keymapping.KeyMappingEditorScreen
import com.turbogamebooster.musicplayer.MusicPlayerScreen
import com.turbogamebooster.performance.PerformanceScreen
import com.turbogamebooster.settings.SettingsScreen

sealed class Screen(val route: String) {
    data object Home : Screen("home")
    data object GameLibrary : Screen("game_library")
    data object GameProfile : Screen("game_profile/{gameId}") {
        fun buildRoute(gameId: String): String = "game_profile/$gameId"
    }
    data object KeyMapping : Screen("key_mapping/{gameId}") {
        fun buildRoute(gameId: String): String = "key_mapping/$gameId"
    }
    data object Performance : Screen("performance")
    data object MusicPlayer : Screen("music_player")
    data object Achievements : Screen("achievements")
    data object Settings : Screen("settings")
}

@Composable
fun AppNavigation(navController: NavHostController = rememberNavController()) {
    NavHost(navController = navController, startDestination = Screen.Home.route) {
        composable(Screen.Home.route) { HomeScreen(navController) }
        composable(Screen.GameLibrary.route) { GameLibraryScreen(navController) }
        composable(Screen.GameProfile.route) { entry ->
            GameProfileScreen(navController, entry.arguments?.getString("gameId").orEmpty())
        }
        composable(Screen.KeyMapping.route) { entry ->
            KeyMappingEditorScreen(entry.arguments?.getString("gameId").orEmpty())
        }
        composable(Screen.Performance.route) { PerformanceScreen() }
        composable(Screen.MusicPlayer.route) { MusicPlayerScreen() }
        composable(Screen.Achievements.route) { AchievementsScreen() }
        composable(Screen.Settings.route) { SettingsScreen() }
    }
}
