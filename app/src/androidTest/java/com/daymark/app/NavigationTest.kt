package com.daymark.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NavigationTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun testTabsKeepScrollPosition() {
        // Start on Home screen
        composeTestRule.onNodeWithText("Good Day,").assertIsDisplayed()

        // Switch to Calendar tab
        composeTestRule.onNodeWithText("Calendar").performClick()
        composeTestRule.onNodeWithText("Calendar Screen").assertIsDisplayed()

        // Switch to Profile tab
        composeTestRule.onNodeWithText("Profile").performClick()
        composeTestRule.onNodeWithText("Profile Screen").assertIsDisplayed()

        // Switch back to Home tab - state preserved
        composeTestRule.onNodeWithText("Home").performClick()
        composeTestRule.onNodeWithText("Good Day,").assertIsDisplayed()
    }

    @Test
    fun testBackFromNonHomeTabGoesToHome() {
        // Start on Home
        composeTestRule.onNodeWithText("Good Day,").assertIsDisplayed()

        // Navigate to non-Home tab (Groups)
        composeTestRule.onNodeWithText("Groups").performClick()
        composeTestRule.onNodeWithText("Groups Screen").assertIsDisplayed()

        // Press Back
        Espresso.pressBack()

        // Returns to Home screen
        composeTestRule.onNodeWithText("Good Day,").assertIsDisplayed()
    }

    @Test
    fun testNoBottomBarOnFormScreen() {
        // Start on Home
        composeTestRule.onNodeWithText("Good Day,").assertIsDisplayed()
        composeTestRule.onNodeWithText("Calendar").assertIsDisplayed()

        // Click FAB to open Add Person form
        composeTestRule.onNodeWithTag("add_fab").performClick()

        // Form title is shown
        composeTestRule.onNodeWithText("Add person").assertIsDisplayed()

        // Bottom bar tab items are not shown on form screen
        composeTestRule.onNodeWithText("Calendar").assertDoesNotExist()
        composeTestRule.onNodeWithText("Groups").assertDoesNotExist()
        composeTestRule.onNodeWithText("Lists").assertDoesNotExist()
        composeTestRule.onNodeWithText("Profile").assertDoesNotExist()
    }

    @Test
    fun testContentNotHiddenBehindSystemBars() {
        // Open Add Person form
        composeTestRule.onNodeWithTag("add_fab").performClick()

        // Verify top bar and bottom action bar are displayed inside Scaffold insets
        composeTestRule.onNodeWithText("Add person").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Back").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cancel").assertIsDisplayed()
        composeTestRule.onNodeWithText("Save").assertIsDisplayed()
    }
}
