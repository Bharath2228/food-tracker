package com.bharath.foodtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.bharath.foodtracker.ui.CustomLogScreen
import com.bharath.foodtracker.ui.HistoryScreen
import com.bharath.foodtracker.ui.SetupScreen
import com.bharath.foodtracker.ui.SheetSyncScreen
import com.bharath.foodtracker.ui.theme.FoodTrackerTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            FoodTrackerTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    FoodTrackerApp()
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun FoodTrackerApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val healthConnectManager = remember { HealthConnectManager(context) }
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()

    var hasPermissions by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = healthConnectManager.requestPermissionsContract()
    ) { granted ->
        scope.launch {
            hasPermissions = healthConnectManager.hasAllPermissions()
            if (!hasPermissions) {
                statusMessage = "Health Connect permissions were not granted, so entries won't sync."
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!HealthConnectManager.isAvailable(context)) {
            statusMessage = "Install the Health Connect app from the Play Store to sync your logs."
            return@LaunchedEffect
        }
        hasPermissions = healthConnectManager.hasAllPermissions()
        if (!hasPermissions) {
            permissionLauncher.launch(HealthConnectManager.PERMISSIONS)
        }
    }

    val motionDuration = 220
    NavHost(
        navController = navController,
        startDestination = "customLog",
        enterTransition = {
            fadeIn(tween(motionDuration)) +
                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(motionDuration))
        },
        exitTransition = {
            fadeOut(tween(150)) +
                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(motionDuration))
        },
        popEnterTransition = {
            fadeIn(tween(motionDuration)) +
                slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(motionDuration))
        },
        popExitTransition = {
            fadeOut(tween(150)) +
                slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(motionDuration))
        },
    ) {
        composable("customLog") {
            CustomLogScreen(
                statusMessage = statusMessage,
                onDismissStatus = { statusMessage = null },
                onViewHistory = { navController.navigate("history") },
                onSyncSheet = { navController.navigate("sheetSync") },
                onLog = { entry, onDone ->
                    scope.launch {
                        try {
                            if (!hasPermissions) {
                                hasPermissions = healthConnectManager.hasAllPermissions()
                            }
                            if (!hasPermissions) {
                                statusMessage = "Grant Health Connect permission first, then try logging again."
                                permissionLauncher.launch(HealthConnectManager.PERMISSIONS)
                                return@launch
                            }
                            healthConnectManager.logFood(entry)
                            statusMessage = "Logged to Health Connect."
                            onDone()
                        } catch (t: Throwable) {
                            statusMessage = "Couldn't save to Health Connect: ${t.message}"
                        }
                    }
                },
            )
        }
        composable("history") {
            HistoryScreen(
                healthConnectManager = healthConnectManager,
                onBack = { navController.popBackStack() },
            )
        }
        composable("sheetSync") {
            SheetSyncScreen(
                healthConnectManager = healthConnectManager,
                onBack = { navController.popBackStack() },
                onOpenSetup = { navController.navigate("setup") },
            )
        }
        composable("setup") {
            SetupScreen(onBack = { navController.popBackStack() })
        }
    }
}
