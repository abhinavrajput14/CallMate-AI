package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.configureAppCheck
import com.example.data.UserSettings
import com.example.notifications.NotificationHelper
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

                NavHost(
                    navController = navController,
                    startDestination = CallMateRoutes.ROUTE_SPLASH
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
                        val homeViewModel: HomeViewModel = viewModel()
                        HomeScreen(
                            viewModel = homeViewModel,
                            onAddReminder = {
                                navController.navigate(CallMateRoutes.ROUTE_ADD_REMINDER)
                            },
                            onEditReminder = { reminderId ->
                                navController.navigate(CallMateRoutes.editReminderRoute(reminderId))
                            },
                            onOpenSettings = {
                                navController.navigate(CallMateRoutes.ROUTE_SETTINGS)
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
                    ) { backStackEntry ->
                        val reminderId = backStackEntry.arguments?.getLong("reminderId")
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
