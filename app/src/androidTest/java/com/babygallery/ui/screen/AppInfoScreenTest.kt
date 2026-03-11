package com.babygallery.ui.screen

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.babygallery.ui.theme.BabyGalleryTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppInfoScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun displaysTitle() {
        composeTestRule.setContent {
            BabyGalleryTheme {
                AppInfoScreen(onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("About ShowU Baby").assertIsDisplayed()
    }

    @Test
    fun displaysAppName() {
        composeTestRule.setContent {
            BabyGalleryTheme {
                AppInfoScreen(onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("ShowU Baby").assertIsDisplayed()
    }

    @Test
    fun displaysWhatSection() {
        composeTestRule.setContent {
            BabyGalleryTheme {
                AppInfoScreen(onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("What is ShowU Baby?").assertIsDisplayed()
    }

    @Test
    fun displaysHowToUseSection() {
        composeTestRule.setContent {
            BabyGalleryTheme {
                AppInfoScreen(onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("How to Use").assertIsDisplayed()
    }

    @Test
    fun displaysSafetySection() {
        composeTestRule.setContent {
            BabyGalleryTheme {
                AppInfoScreen(onBack = {})
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Safety Features").assertIsDisplayed()
    }

    @Test
    fun backButtonCallsCallback() {
        var backCalled = false
        composeTestRule.setContent {
            BabyGalleryTheme {
                AppInfoScreen(onBack = { backCalled = true })
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        assertTrue(backCalled)
    }
}
