package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.configureAppCheck
import com.example.data.UserSettings
import com.example.notifications.NotificationHelper
import com.example.ui.components.CallMateBottomBar
import com.example.ui.history.HistoryScreen
import com.example.ui.home.HomeScreen
import com.example.ui.home.HomeViewModel
import com.example.ui.navigation.CallMateRoutes
import com.example.ui.reminder.AddEditReminderScreen
import com.example.ui.reminder.AddEditReminderViewModel
import com.example.ui.settings.SettingsScreen
import com.example.ui.settings.SettingsViewModel
import com.example.ui.splash.SplashScreen
import com.example.ui.theme.CallMateTheme
import com.example.utils.CallMateServiceLocator

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase ops
        configureAppCheck(this, intent)

        // STEP 2: Ensure notification channels and edge-to-edge layout
        NotificationHelper.ensureChannels(this)
        enableEdgeToEdge()

        val settingsStore = CallMateServiceLocator.get(applicationContext).settingsDataStore

        setContent {
            val settings by settingsStore.settingsFlow.collectAsStateWithLifecycle(
                initialValue = UserSettings()
            )
            com.example.utils.DateTimeFormatterUtil.applyTimeZoneOption(settings.timeZoneOption)

            CallMateTheme(themeMode = settings.themeMode) {
                val navController = rememberNavController()
                val sharedHomeViewModel: HomeViewModel = viewModel()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route

                val topLevelRoutes = setOf(
                    CallMateRoutes.ROUTE_HOME,
                    CallMateRoutes.ROUTE_HISTORY,
                    CallMateRoutes.ROUTE_SETTINGS
                )
                val showBottomBar = currentRoute in topLevelRoutes

                val navigateTopLevel: (String) -> Unit = { targetRoute ->
                    navController.navigate(targetRoute) {
                        popUpTo(CallMateRoutes.ROUTE_HOME) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    containerColor = Color.Transparent,
                    bottomBar = {
                        AnimatedVisibility(
                            visible = showBottomBar,
                            enter = slideInVertically(tween(240)) { it } + fadeIn(tween(220)),
                            exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(180))
                        ) {
                            CallMateBottomBar(
                                currentRoute = currentRoute,
                                onNavigateToRoute = navigateTopLevel
                            )
                        }
                    }
                ) { outerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(outerPadding)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = CallMateRoutes.ROUTE_SPLASH,
                            enterTransition = {
                                fadeIn(animationSpec = tween(260)) +
                                    slideInHorizontally(animationSpec = tween(260)) { it / 14 }
                            },
                            exitTransition = {
                                fadeOut(animationSpec = tween(200))
                            },
                            popEnterTransition = {
                                fadeIn(animationSpec = tween(240))
                            },
                            popExitTransition = {
                                fadeOut(animationSpec = tween(200)) +
                                    slideOutHorizontally(animationSpec = tween(260)) { it / 14 }
                            }
                        ) {
                            composable(CallMateRoutes.ROUTE_SPLASH) {
                                SplashScreen(
                                    onSplashComplete = {
                                        navController.navigate(CallMateRoutes.ROUTE_HOME) {
                                            popUpTo(CallMateRoutes.ROUTE_SPLASH) { inclusive = true }
                                        }
                                    }
                                )
                            }

                            composable(CallMateRoutes.ROUTE_HOME) {
                                HomeScreen(
                                    viewModel = sharedHomeViewModel,
                                    onAddReminder = {
                                        navController.navigate(CallMateRoutes.ROUTE_ADD_REMINDER)
                                    },
                                    onEditReminder = { reminderId ->
                                        navController.navigate(CallMateRoutes.editReminderRoute(reminderId))
                                    },
                                    onOpenSettings = {
                                        navigateTopLevel(CallMateRoutes.ROUTE_SETTINGS)
                                    }
                                )
                            }

                            composable(CallMateRoutes.ROUTE_HISTORY) {
                                HistoryScreen(
                                    viewModel = sharedHomeViewModel,
                                    onEditReminder = { reminderId ->
                                        navController.navigate(CallMateRoutes.editReminderRoute(reminderId))
                                    }
                                )
                            }

                            composable(CallMateRoutes.ROUTE_ADD_REMINDER) {
                                val addEditViewModel: AddEditReminderViewModel = viewModel()
                                AddEditReminderScreen(
                                    reminderId = null,
                                    viewModel = addEditViewModel,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

                            composable(
                                route = CallMateRoutes.ROUTE_EDIT_REMINDER,
                                arguments = listOf(navArgument("reminderId") { type = NavType.LongType })
                            ) { backStack ->
                                val reminderId = backStack.arguments?.getLong("reminderId")
                                val addEditViewModel: AddEditReminderViewModel = viewModel()
                                AddEditReminderScreen(
                                    reminderId = reminderId,
                                    viewModel = addEditViewModel,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }

                            composable(CallMateRoutes.ROUTE_SETTINGS) {
                                val settingsViewModel: SettingsViewModel = viewModel()
                                SettingsScreen(
                                    viewModel = settingsViewModel,
                                    onNavigateBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
