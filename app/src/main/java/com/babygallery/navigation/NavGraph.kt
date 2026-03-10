package com.babygallery.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.babygallery.ui.screen.BabyViewScreen
import com.babygallery.ui.screen.MediaPickerScreen
import com.babygallery.ui.screen.SetupScreen
import com.babygallery.viewmodel.GalleryViewModel

@Composable
fun NavGraph(viewModel: GalleryViewModel = viewModel()) {
    val mediaUris by viewModel.mediaUris.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

    if (isLoading) return

    val startDestination = if (mediaUris.isEmpty()) "setup" else "baby_view"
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
    }
}
