package com.auralis.music.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.auralis.music.MainViewModel
import com.auralis.music.ui.components.AuralisBottomBar
import com.auralis.music.ui.components.AuralisMiniPlayer
import com.auralis.music.ui.screens.HomeScreen
import com.auralis.music.ui.screens.LibraryScreen
import com.auralis.music.ui.screens.NowPlayingScreen
import com.auralis.music.ui.screens.SearchScreen
import com.auralis.music.ui.screens.SettingsScreen

enum class Screen {
    Home,
    Search,
    Library,
    Settings,
    NowPlaying,
    Lyrics,
    Downloads
}

@Composable
fun AuralisApp(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Home.name

    val isNowPlayingOpen = currentRoute == Screen.NowPlaying.name

    val currentSong by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val dynamicArtwork by viewModel.dynamicArtwork.collectAsState()
    val windowSpec = rememberAuralisWindowSpec()

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.startDestinationId) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Row(modifier = Modifier.fillMaxSize()) {
        if (windowSpec.useNavigationRail && !isNowPlayingOpen) {
            NavigationRail(
                modifier = Modifier.fillMaxHeight(),
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                val navItems = listOf(
                    Triple(Screen.Home.name, "Home", Icons.Default.Home),
                    Triple(Screen.Search.name, "Search", Icons.Default.Search),
                    Triple(Screen.Library.name, "Library", Icons.Default.LibraryMusic),
                    Triple(Screen.Settings.name, "Settings", Icons.Default.Settings)
                )
                navItems.forEach { (route, label, icon) ->
                    NavigationRailItem(
                        selected = currentRoute == route,
                        onClick = { navigateTab(route) },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) }
                    )
                }
            }
        }

        Scaffold(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            bottomBar = {
                if (!isNowPlayingOpen) {
                    Column {
                        AuralisMiniPlayer(
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            onPlayPause = { viewModel.togglePlayPause() },
                            onClick = { navController.navigate(Screen.NowPlaying.name) },
                            dynamicArtworkEnabled = dynamicArtwork
                        )
                        if (!windowSpec.useNavigationRail) {
                            AuralisBottomBar(
                                currentRoute = currentRoute,
                                onNavigate = navigateTab
                            )
                        }
                    }
                }
            }
        ) { paddingValues ->
            NavHost(
                navController = navController,
                startDestination = Screen.Home.name,
                modifier = Modifier.padding(if (isNowPlayingOpen) PaddingValues(0.dp) else paddingValues)
            ) {
                composable(Screen.Home.name) {
                    HomeScreen(
                        viewModel = viewModel,
                        onNavigate = { route -> navController.navigate(route) }
                    )
                }
                composable(Screen.Search.name) {
                    SearchScreen(viewModel = viewModel)
                }
                composable(Screen.Library.name) {
                    LibraryScreen(viewModel = viewModel)
                }
                composable(Screen.Settings.name) {
                    SettingsScreen(viewModel = viewModel, onNavigate = { route -> navController.navigate(route) })
                }
                composable("Diagnostics") {
                    com.auralis.music.ui.screens.DiagnosticsScreen(
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("Storage") {
                    com.auralis.music.ui.screens.StorageScreen(
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("Equalizer") {
                    com.auralis.music.ui.screens.EqualizerScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("BackupPrivacy") {
                    com.auralis.music.ui.screens.PrivacyAndBackupScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("Licenses") {
                    com.auralis.music.ui.screens.LicensesScreen(
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("Integrations") {
                    com.auralis.music.ui.screens.IntegrationsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("ListeningStats") {
                    com.auralis.music.ui.screens.ListeningStatsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Screen.NowPlaying.name) {
                    NowPlayingScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onNavigateToLyrics = { navController.navigate(Screen.Lyrics.name) }
                    )
                }
                composable(Screen.Lyrics.name) {
                    com.auralis.music.ui.screens.LyricsScreen(
                        viewModel = viewModel,
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
                composable(Screen.Downloads.name) {
                    com.auralis.music.ui.screens.DownloadsScreen(
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
