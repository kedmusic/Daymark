package com.daymark.app

import com.daymark.app.data.FakeData
import com.daymark.app.ui.screens.person.AddEditPersonViewModel
import com.daymark.app.ui.screens.person.PersonSaveResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

class AddEditPersonViewModelTest {

    private lateinit var viewModel: AddEditPersonViewModel

    @Before
    fun setup() {
        viewModel = AddEditPersonViewModel()
    }

    @Test
    fun testNameRequired() {
        var state = viewModel.formState.value
        assertNull(state.nameError) // Not touched yet
        assertFalse(state.canSave)

        viewModel.onNameFocusChanged(true)
        viewModel.onNameFocusChanged(false) // Unfocused -> touched
        state = viewModel.formState.value
        assertEquals("Please enter a name", state.nameError)

        viewModel.onNameChanged("John")
        state = viewModel.formState.value
        assertNull(state.nameError)
    }

    @Test
    fun testSaveDisabledUntilNameAndDateAreValid() {
        var state = viewModel.formState.value
        assertFalse("Save should be disabled initially when name and date are missing", state.canSave)

        viewModel.onNameChanged("Alice")
        state = viewModel.formState.value
        assertFalse("Save should be disabled when date is missing", state.canSave)

        viewModel.onDateSelected(LocalDate.of(2026, 6, 15))
        state = viewModel.formState.value
        assertTrue("Save should be enabled when name and date are valid", state.canSave)
    }

    @Test
    fun testSavesWithoutAPhone() {
        viewModel.onNameChanged("Bob")
        viewModel.onDateSelected(LocalDate.of(2026, 7, 20))
        viewModel.onPhoneNumberChanged("")

        val state = viewModel.formState.value
        assertTrue("Should be saveable without a phone number", state.canSave)
        assertNull(state.phoneError)

        val result = viewModel.attemptSave()
        assertTrue("Save result should be Saved", result is PersonSaveResult.Saved)
        val savedPerson = (result as PersonSaveResult.Saved).person
        assertNull("Saved person's phone number should be null", savedPerson.phoneNumber)
    }

    @Test
    fun testLoosePhoneValidation() {
        viewModel.onNameChanged("Charlie")
        viewModel.onDateSelected(LocalDate.of(2026, 8, 10))

        // Valid phone numbers (7 to 15 digits with valid characters + - ( ) . space)
        val validPhones = listOf(
            "1234567",
            "+1 555-0192",
            "(555) 123-4567",
            "+44 20 7946 0958",
            "555.123.4567"
        )

        for (phone in validPhones) {
            viewModel.onPhoneNumberChanged(phone)
            viewModel.onPhoneFocusChanged(true)
            viewModel.onPhoneFocusChanged(false)
            val state = viewModel.formState.value
            assertTrue("Phone '$phone' should be valid", state.canSave)
            assertNull("Phone '$phone' should have no error", state.phoneError)
        }

        // Invalid phone numbers
        val invalidPhones = listOf(
            "123456", // Too short (6 digits < 7)
            "abc-def-ghij", // No digits / invalid characters
            "1234567890123456", // Too long (16 digits > 15)
            "555-HELP" // Invalid characters
        )

        for (phone in invalidPhones) {
            viewModel.onPhoneNumberChanged(phone)
            viewModel.onPhoneFocusChanged(true)
            viewModel.onPhoneFocusChanged(false)
            val state = viewModel.formState.value
            assertFalse("Phone '$phone' should be invalid", state.canSave)
            assertEquals("Please enter a valid phone number", state.phoneError)
        }
    }

    @Test
    fun testPersonalToggleForcesCircleToPersonal() {
        var state = viewModel.formState.value
        assertEquals("Family", state.circle)
        assertFalse(state.isPrivate)

        // Turn personal toggle ON
        viewModel.onPersonalChanged(true)
        state = viewModel.formState.value
        assertTrue(state.isPrivate)
        assertEquals("Personal", state.circle)

        // Turn personal toggle OFF
        viewModel.onPersonalChanged(false)
        state = viewModel.formState.value
        assertFalse(state.isPrivate)
        assertEquals("Family", state.circle)

        // Select "Personal" circle from circle selector
        viewModel.onCircleSelected("Personal")
        state = viewModel.formState.value
        assertTrue(state.isPrivate)
        assertEquals("Personal", state.circle)
    }

    @Test
    fun testDuplicateNameUpdatesPersonOnlyAfterConfirmation() {
        // "Sarah Jenkins" exists in FakeData
        val existingName = "Sarah Jenkins"
        assertNotNull(FakeData.findPersonByName(existingName))

        viewModel.onNameChanged(existingName)
        viewModel.onDateSelected(LocalDate.of(2026, 5, 15))

        // Attempt save -> requires confirmation
        val attemptResult = viewModel.attemptSave()
        assertTrue(attemptResult is PersonSaveResult.NeedsConfirmation)
        val confirmationPerson = (attemptResult as PersonSaveResult.NeedsConfirmation).existingPerson
        assertEquals(existingName, confirmationPerson.name)
        assertNotNull(viewModel.duplicateConfirmation.value)

        // Confirm duplicate save -> updates person
        val confirmResult = viewModel.confirmDuplicateSave()
        assertTrue(confirmResult is PersonSaveResult.Saved)
        val savedPerson = (confirmResult as PersonSaveResult.Saved).person
        assertEquals(confirmationPerson.id, savedPerson.id)
        assertNull(viewModel.duplicateConfirmation.value)
    }
}
