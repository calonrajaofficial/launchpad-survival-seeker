package com.calonraja.launchpadsurvival

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.calonraja.launchpadsurvival.ui.theme.LaunchpadSurvivalTheme
import com.calonraja.launchpadsurvival.ui.SurvivalBoardScreen
import com.calonraja.launchpadsurvival.ui.TokenDetailScreen
import com.calonraja.launchpadsurvival.ui.WalletDialogs
import com.calonraja.launchpadsurvival.ui.WatchlistScreen

/**
 * Launchpad Survival — Seeker Edition.
 * Scope-frozen: exactly 3 screens (Survival Board, Token Detail, Watchlist).
 * No WebView anywhere — native Kotlin + Jetpack Compose (Long Tail rules §1.2).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            LaunchpadSurvivalTheme {
                val viewModel: MainViewModel = viewModel()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val boardState by viewModel.boardState.collectAsStateWithLifecycle()
                val navController = rememberNavController()

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        NavigationBar {
                            val navBackStackEntry by navController.currentBackStackEntryAsState()
                            val currentDestination = navBackStackEntry?.destination
                            Destination.entries.forEach { destination ->
                                NavigationBarItem(
                                    selected = currentDestination?.hierarchy?.any {
                                        it.route == destination.route
                                    } == true,
                                    onClick = {
                                        navController.navigate(destination.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(destination.icon, contentDescription = null) },
                                    label = { Text(destination.label) },
                                )
                            }
                        }
                    },
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Destination.BOARD.route,
                        modifier = Modifier.padding(innerPadding),
                    ) {
                        composable(Destination.BOARD.route) {
                            SurvivalBoardScreen(
                                state = boardState,
                                onTokenClick = { mint ->
                                    viewModel.selectToken(mint)
                                    navController.navigate(Destination.DETAIL.route) {
                                        launchSingleTop = true
                                    }
                                },
                                onRetry = { viewModel.loadBoard() },
                            )
                        }
                        composable(Destination.DETAIL.route) {
                            TokenDetailScreen(
                                state = boardState,
                                onToggleWatch = { viewModel.toggleWatch(it) },
                            )
                        }
                        composable(Destination.WATCHLIST.route) {
                            WatchlistScreen(
                                state = boardState,
                                walletAddress = state.address,
                                isLoading = state.isLoading,
                                message = state.message,
                                onConnect = { viewModel.connect(this@MainActivity) },
                                onSignMessage = {
                                    viewModel.signMessage(
                                        this@MainActivity,
                                        "Launchpad Survival — sign in with Solana",
                                    )
                                },
                                onDisconnect = { viewModel.disconnect() },
                                onTokenClick = { mint ->
                                    viewModel.selectToken(mint)
                                    navController.navigate(Destination.DETAIL.route) {
                                        launchSingleTop = true
                                    }
                                },
                            )
                        }
                    }
                }
                WalletDialogs(viewModel)
            }
        }
    }
}

enum class Destination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    BOARD("board", "Board", Icons.Default.List),
    DETAIL("detail", "Detail", Icons.Default.Info),
    WATCHLIST("watchlist", "Watchlist", Icons.Default.Star),
}
