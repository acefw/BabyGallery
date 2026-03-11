package com.babygallery.ui.component

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.babygallery.ui.theme.BabyGalleryTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PinUnlockDialogTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun dialogDisplaysTitleAndPrompt() {
        composeTestRule.setContent {
            BabyGalleryTheme {
                PinUnlockDialog(
                    correctPin = "1234",
                    onUnlocked = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Parent Unlock").assertIsDisplayed()
        composeTestRule.onNodeWithText("Enter 4-digit PIN").assertIsDisplayed()
    }

    @Test
    fun correctPinCallsOnUnlocked() {
        var unlocked = false
        composeTestRule.setContent {
            BabyGalleryTheme {
                PinUnlockDialog(
                    correctPin = "1234",
                    onUnlocked = { unlocked = true },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasSetTextAction()).performTextInput("1234")
        composeTestRule.onNodeWithText("Unlock").performClick()
        assertTrue(unlocked)
    }

    @Test
    fun wrongPinShowsError() {
        composeTestRule.setContent {
            BabyGalleryTheme {
                PinUnlockDialog(
                    correctPin = "1234",
                    onUnlocked = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasSetTextAction()).performTextInput("0000")
        composeTestRule.onNodeWithText("Unlock").performClick()
        composeTestRule.onNodeWithText("Incorrect PIN").assertIsDisplayed()
    }

    @Test
    fun dismissButtonCallsOnDismiss() {
        var dismissed = false
        composeTestRule.setContent {
            BabyGalleryTheme {
                PinUnlockDialog(
                    correctPin = "1234",
                    onUnlocked = {},
                    onDismiss = { dismissed = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Cancel").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun wrongPinClearsInput() {
        var unlockCalled = false
        composeTestRule.setContent {
            BabyGalleryTheme {
                PinUnlockDialog(
                    correctPin = "1234",
                    onUnlocked = { unlockCalled = true },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        // Enter wrong PIN
        composeTestRule.onNode(hasSetTextAction()).performTextInput("0000")
        composeTestRule.onNodeWithText("Unlock").performClick()
        composeTestRule.onNodeWithText("Incorrect PIN").assertIsDisplayed()

        // Now enter correct PIN (input should have been cleared)
        composeTestRule.onNode(hasSetTextAction()).performTextInput("1234")
        composeTestRule.onNodeWithText("Unlock").performClick()
        assertTrue(unlockCalled)
    }
}
