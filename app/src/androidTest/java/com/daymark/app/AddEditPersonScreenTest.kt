package com.daymark.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.daymark.app.model.Category
import com.daymark.app.model.Person
import com.daymark.app.ui.screens.person.AddEditPersonScreen
import com.daymark.app.ui.theme.DaymarkTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AddEditPersonScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun testAddAndEditModesFieldsPreFilledInEdit() {
        // 1. Add mode test
        composeTestRule.setContent {
            DaymarkTheme {
                AddEditPersonScreen(
                    person = null,
                    onSaved = {},
                    onCancel = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Add person").assertIsDisplayed()
        composeTestRule.onNodeWithText("Choose a date").assertIsDisplayed()

        // 2. Edit mode test
        val personToEdit = Person(
            id = "test-edit-id",
            name = "Jane Doe",
            category = Category.FRIENDS,
            eventTitle = "Birthday",
            eventMonth = 8,
            eventDay = 25,
            phoneNumber = "+1 555-9876",
            isPrivate = false
        )
        composeTestRule.setContent {
            DaymarkTheme {
                AddEditPersonScreen(
                    person = personToEdit,
                    onSaved = {},
                    onCancel = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Edit person").assertIsDisplayed()
        composeTestRule.onNodeWithText("Jane Doe").assertIsDisplayed()
        composeTestRule.onNodeWithText("+1 555-9876").assertIsDisplayed()
        composeTestRule.onNodeWithText("August 25").assertIsDisplayed()
    }

    @Test
    fun testInlineErrorsAfterLeavingAField() {
        composeTestRule.setContent {
            DaymarkTheme {
                AddEditPersonScreen(
                    person = null,
                    onSaved = {},
                    onCancel = {}
                )
            }
        }

        // Focus name field then click phone field (leave name empty)
        composeTestRule.onNodeWithText("e.g. Alex").performClick()
        composeTestRule.onNodeWithText("Phone number").performClick()
        composeTestRule.onNodeWithText("Please enter a name").assertIsDisplayed()

        // Enter invalid phone number and move focus back to name field
        composeTestRule.onNodeWithText("Phone number").performTextInput("123")
        composeTestRule.onNodeWithText("e.g. Alex").performClick()
        composeTestRule.onNodeWithText("Please enter a valid phone number").assertIsDisplayed()
    }

    @Test
    fun testDiscardDialogOnBackOnlyWhenSomethingChanged() {
        var canceled = false

        // Case A: Nothing changed -> Back directly cancels without discard dialog
        composeTestRule.setContent {
            DaymarkTheme {
                AddEditPersonScreen(
                    person = null,
                    onSaved = {},
                    onCancel = { canceled = true }
                )
            }
        }
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        assertTrue("onCancel should be called directly when form is clean", canceled)
        composeTestRule.onNodeWithText("Discard changes?").assertDoesNotExist()

        // Case B: Something changed -> Back shows discard dialog
        canceled = false
        composeTestRule.setContent {
            DaymarkTheme {
                AddEditPersonScreen(
                    person = null,
                    onSaved = {},
                    onCancel = { canceled = true }
                )
            }
        }
        composeTestRule.onNodeWithText("e.g. Alex").performTextInput("Typing something")
        composeTestRule.onNodeWithContentDescription("Back").performClick()

        // Discard dialog is displayed
        composeTestRule.onNodeWithText("Discard changes?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Your changes won't be saved.").assertIsDisplayed()

        // Clicking "Keep editing" dismisses dialog
        composeTestRule.onNodeWithText("Keep editing").performClick()
        composeTestRule.onNodeWithText("Discard changes?").assertDoesNotExist()

        // Trigger back again and click "Discard"
        composeTestRule.onNodeWithContentDescription("Back").performClick()
        composeTestRule.onNodeWithText("Discard").performClick()
        assertTrue("onCancel should be called when Discard is clicked", canceled)
    }

    @Test
    fun testSavePersonShowsSnackbarAndUpdatesHome() {
        // App starts on Home Screen
        composeTestRule.onNodeWithTag("add_fab").performClick()

        // Now on Add person screen
        composeTestRule.onNodeWithText("Add person").assertIsDisplayed()

        // Enter unique name
        val newName = "Unique Test Person"
        composeTestRule.onNodeWithText("e.g. Alex").performTextInput(newName)

        // Select Date
        composeTestRule.onNodeWithText("Choose a date").performClick()
        composeTestRule.onNodeWithText("Done").performClick()

        // Click Save
        composeTestRule.onNodeWithText("Save").performClick()

        // Navigated back to Home screen: snackbar "Saved" is shown
        composeTestRule.onNodeWithText("Saved").assertIsDisplayed()

        // Home screen displays the newly created person
        composeTestRule.onNodeWithText(newName).assertIsDisplayed()
    }
}
