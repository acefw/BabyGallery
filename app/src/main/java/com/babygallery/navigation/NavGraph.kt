package com.babygallery.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.babygallery.ui.screen.AppInfoScreen
import com.babygallery.ui.screen.BabyViewScreen
import com.babygallery.ui.screen.MediaPickerScreen
import com.babygallery.ui.screen.OssLicensesScreen
import com.babygallery.ui.screen.SettingsScreen
import com.babygallery.ui.screen.SetupScreen
import com.babygallery.viewmodel.GalleryViewModel

@Composable
fun NavGraph(viewModel: GalleryViewModel = viewModel()) {
    val mediaUris by viewModel.mediaUris.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

    if (isLoading) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black),
            contentAlignment = Alignment.Center
        ) {}
        return
    }

    // Compute once after loading — don't re-navigate on folder switch
    val startDestination = remember { if (mediaUris.isEmpty()) "setup" else "baby_view" }
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = startDestination) {
        composable("setup") {
            SetupScreen(
                viewModel = viewModel,
                onStartBabyView = {
                    navController.navigate("baby_view") {
                        popUpTo("setup") { inclusive = true }
                    }
                },
                onNavigateToPicker = {
                    navController.navigate("media_picker")
                },
                onNavigateToSettings = {
                    navController.navigate("settings")
                }
            )
        }
        composable("media_picker") {
            MediaPickerScreen(
                alreadySelectedUris = mediaUris,
                onConfirm = { selectedUris ->
                    viewModel.replaceMediaUris(selectedUris)
                    navController.popBackStack()
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }
        composable("baby_view") {
            BabyViewScreen(
                viewModel = viewModel,
                onNavigateToSetup = {
                    navController.navigate("setup") {
                        popUpTo("baby_view") { inclusive = true }
                    }
                }
            )
        }
        composable("settings") {
            SettingsScreen(
                viewModel = viewModel,
                onBack = {
                    navController.popBackStack()
                },
                onNavigateToAppInfo = {
                    navController.navigate("app_info")
                },
                onNavigateToOssLicenses = {
                    navController.navigate("oss_licenses")
                }
            )
        }
        composable("app_info") {
            AppInfoScreen(
                onBack = {
                    navController.popBackStack()
                }
            )
        }
        composable("oss_licenses") {
            OssLicensesScreen(
                onBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
