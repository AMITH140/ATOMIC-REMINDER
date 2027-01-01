package com.avero.atomicreminder.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.avero.atomicreminder.ui.focus.FocusScreen
import com.avero.atomicreminder.ui.settings.SettingsScreen
import com.avero.atomicreminder.ui.stats.StatsScreen
import com.avero.atomicreminder.ui.today.TodayScreen

private data class Dest(val route: String, val label: String, val icon: ImageVector)

private val destinations = listOf(
    Dest("today", "Today", Icons.Outlined.DateRange),
    Dest("focus", "Focus", Icons.Outlined.PlayArrow),
    Dest("stats", "Progress", Icons.Outlined.Star),
    Dest("settings", "Settings", Icons.Outlined.Settings),
)

@Composable
fun AtomicApp(
    notificationGranted: Boolean,
    onRequestNotifications: () -> Unit,
    openFocus: Boolean,
    onOpenFocusConsumed: () -> Unit = {},
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: "today"
    val appViewModel: AppViewModel = viewModel()
    val settings by appViewModel.settings.collectAsStateWithLifecycle()

    LaunchedEffect(openFocus) {
        if (openFocus) {
            navController.navigate("focus")
            onOpenFocusConsumed()
        }
    }

    if (!settings.onboardingComplete) {
        OnboardingScreen(
            onContinue = {
                onRequestNotifications()
                appViewModel.completeOnboarding()
            },
        )
        return
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                destinations.forEach { dest ->
                    NavigationBarItem(
                        selected = route == dest.route,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "today",
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn(animationSpec = androidx.compose.animation.core.tween(200)) + slideInHorizontally(animationSpec = androidx.compose.animation.core.tween(200)) { it / 16 } },
            exitTransition = { fadeOut(animationSpec = androidx.compose.animation.core.tween(180)) + slideOutHorizontally(animationSpec = androidx.compose.animation.core.tween(180)) { -it / 20 } },
            popEnterTransition = { fadeIn(animationSpec = androidx.compose.animation.core.tween(200)) },
            popExitTransition = { fadeOut(animationSpec = androidx.compose.animation.core.tween(180)) },
        ) {
            composable("today") {
                TodayScreen(
                    notificationGranted = notificationGranted,
                    onRequestNotifications = onRequestNotifications,
                )
            }
            composable("focus") { FocusScreen() }
            composable("stats") { StatsScreen() }
            composable("settings") {
                SettingsScreen(
                    notificationGranted = notificationGranted,
                    onRequestNotifications = onRequestNotifications,
                )
            }
        }
    }
}
