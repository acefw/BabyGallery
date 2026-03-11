package com.babygallery.ui.screen

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.babygallery.ui.theme.BabyGalleryTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OssLicensesScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun displaysTitle() {
        composeTestRule.setContent {
            BabyGalleryTheme {
                OssLicensesScreen(onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Open Source Licenses").assertIsDisplayed()
    }

    @Test
    fun displaysApacheLicenseInfo() {
        composeTestRule.setContent {
            BabyGalleryTheme {
                OssLicensesScreen(onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("All libraries are licensed under the Apache License 2.0")
            .assertIsDisplayed()
    }

    @Test
    fun displaysJetpackCompose() {
        composeTestRule.setContent {
            BabyGalleryTheme {
                OssLicensesScreen(onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Jetpack Compose").assertIsDisplayed()
    }

    @Test
    fun displaysCoil() {
        composeTestRule.setContent {
            BabyGalleryTheme {
                OssLicensesScreen(onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Coil").assertIsDisplayed()
    }

    @Test
    fun displaysExoPlayer() {
        composeTestRule.setContent {
            BabyGalleryTheme {
                OssLicensesScreen(onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Media3 / ExoPlayer").assertIsDisplayed()
    }

    @Test
    fun displaysKotlinSerialization() {
        composeTestRule.setContent {
            BabyGalleryTheme {
                OssLicensesScreen(onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Kotlin Serialization").assertIsDisplayed()
    }

    @Test
    fun displaysAllSevenLibraries() {
        composeTestRule.setContent {
            BabyGalleryTheme {
                OssLicensesScreen(onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Jetpack Compose").assertIsDisplayed()
        composeTestRule.onNodeWithText("Material3").assertIsDisplayed()
        composeTestRule.onNodeWithText("Coil").assertIsDisplayed()
        composeTestRule.onNodeWithText("Media3 / ExoPlayer").assertIsDisplayed()
        composeTestRule.onNodeWithText("Kotlin Serialization").assertIsDisplayed()
        composeTestRule.onNodeWithText("AppCompat").assertIsDisplayed()
    }
}
