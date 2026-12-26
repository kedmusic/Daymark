package com.daymark.app.ui.screens.person

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.daymark.app.data.FakeData
import com.daymark.app.model.Category
import com.daymark.app.model.EventType
import com.daymark.app.model.Person
import com.daymark.app.model.Relation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.time.Year
import java.util.UUID

data class PersonFormState(
    val name: String = "",
    val relation: Relation = Relation.FAMILY,
    val eventType: EventType = EventType.BIRTHDAY,
    val date: LocalDate? = null,
    val includeYear: Boolean = false,
    val phoneNumber: String = "",
    val circle: String = "Family",
    val isPrivate: Boolean = false,
    val nameTouched: Boolean = false,
    val dateTouched: Boolean = false,
    val phoneTouched: Boolean = false,
    val initialName: String = "",
    val initialRelation: Relation = Relation.FAMILY,
    val initialEventType: EventType = EventType.BIRTHDAY,
    val initialDate: LocalDate? = null,
    val initialIncludeYear: Boolean = false,
    val initialPhoneNumber: String = "",
    val initialCircle: String = "Family",
    val initialIsPrivate: Boolean = false
) {
    val nameError: String?
        get() = if (nameTouched && name.isBlank()) "Please enter a name" else null

    val dateError: String?
        get() = if (dateTouched && date == null) "Please choose a date" else null

    val phoneError: String?
        get() = if (phoneTouched && phoneNumber.isNotBlank() && !isPhoneValid(phoneNumber)) {
            "Please enter a valid phone number"
        } else {
            null
        }

    val canSave: Boolean
        get() = name.isNotBlank() && date != null &&
            (phoneNumber.isBlank() || isPhoneValid(phoneNumber))

    val isDirty: Boolean
        get() = name != initialName ||
            relation != initialRelation ||
            eventType != initialEventType ||
            date != initialDate ||
            includeYear != initialIncludeYear ||
            phoneNumber != initialPhoneNumber ||
            circle != initialCircle ||
            isPrivate != initialIsPrivate

    private fun isPhoneValid(value: String): Boolean {
        val trimmed = value.trim()
        val digits = trimmed.count(Char::isDigit)
        return digits in 7..15 &&
            trimmed.all { it.isDigit() || it in "+()- .\t" }
    }
}

sealed interface PersonSaveResult {
    data object Invalid : PersonSaveResult
    data class NeedsConfirmation(val existingPerson: Person) : PersonSaveResult
    data class Saved(
        val person: Person,
        val circleId: String? = null,
        val removePersonId: String? = null
    ) : PersonSaveResult
}

class AddEditPersonViewModel(
    private val originalPerson: Person? = null
) : ViewModel() {

    private val initialForm = originalPerson.toFormState()
    private val _formState = MutableStateFlow(initialForm)
    val formState = _formState.asStateFlow()

    private val _duplicateConfirmation = MutableStateFlow<Person?>(null)
    val duplicateConfirmation = _duplicateConfirmation.asStateFlow()

    private var wasNameFocused = false
    private var wasPhoneFocused = false

    fun onNameChanged(value: String) {
        _formState.value = _formState.value.copy(name = value)
    }

    fun onNameFocusChanged(focused: Boolean) {
        val state = _formState.value
        _formState.value = state.copy(
            nameTouched = state.nameTouched || (wasNameFocused && !focused)
        )
        wasNameFocused = focused
    }

    fun onRelationSelected(value: Relation) {
        _formState.value = _formState.value.copy(relation = value)
    }

    fun onEventTypeSelected(value: EventType) {
        _formState.value = _formState.value.copy(eventType = value)
    }

    fun onDateFieldOpened() {
        _formState.value = _formState.value.copy(dateTouched = true)
    }

    fun onDateSelected(value: LocalDate) {
        _formState.value = _formState.value.copy(date = value)
    }

    fun onIncludeYearChanged(value: Boolean) {
        _formState.value = _formState.value.copy(includeYear = value)
    }

    fun onPhoneNumberChanged(value: String) {
        _formState.value = _formState.value.copy(phoneNumber = value)
    }

    fun onPhoneFocusChanged(focused: Boolean) {
        val state = _formState.value
        _formState.value = state.copy(
            phoneTouched = state.phoneTouched || (wasPhoneFocused && !focused)
        )
        wasPhoneFocused = focused
    }

    fun onCircleSelected(value: String) {
        _formState.value = _formState.value.copy(
            circle = value,
            isPrivate = value == "Personal"
        )
    }

    fun onPersonalChanged(value: Boolean) {
        val state = _formState.value
        _formState.value = state.copy(
            isPrivate = value,
            circle = if (value) "Personal" else {
                if (state.circle == "Personal") "Family" else state.circle
            }
        )
    }

    fun attemptSave(): PersonSaveResult {
        val state = _formState.value.copy(
            nameTouched = true,
            dateTouched = true,
            phoneTouched = true
        )
        _formState.value = state
        if (!state.canSave) return PersonSaveResult.Invalid

        val candidate = state.toPerson(originalPerson?.id ?: UUID.randomUUID().toString())
        val existingPerson = FakeData.findPersonByName(candidate.name)
        if (existingPerson != null && existingPerson.id != originalPerson?.id) {
            _duplicateConfirmation.value = existingPerson
            return PersonSaveResult.NeedsConfirmation(existingPerson)
        }

        return PersonSaveResult.Saved(FakeData.savePerson(candidate))
    }

    fun confirmDuplicateSave(): PersonSaveResult {
        val target = _duplicateConfirmation.value ?: return PersonSaveResult.Invalid
        _duplicateConfirmation.value = null
        val state = _formState.value
        if (!state.canSave) return PersonSaveResult.Invalid
        val candidate = state.toPerson(originalPerson?.id ?: UUID.randomUUID().toString())
        if (target.name.equals(candidate.name, ignoreCase = true)) {
            return PersonSaveResult.Saved(FakeData.savePerson(candidate))
        }
        return attemptSave()
    }

    fun dismissDuplicateConfirmation() {
        _duplicateConfirmation.value = null
    }

    private fun PersonFormState.toPerson(id: String): Person {
        val selectedDate = requireNotNull(date)
        val selectedRelation = relation
        return Person(
            id = id,
            name = name.trim(),
            category = when (selectedRelation) {
                Relation.FAMILY -> Category.FAMILY
                Relation.FRIEND -> Category.FRIENDS
                Relation.OFFICE -> Category.OFFICE
                Relation.OTHER -> Category.ALL
            },
            eventTitle = eventType.displayName,
            eventMonth = selectedDate.monthValue,
            eventDay = selectedDate.dayOfMonth,
            phoneNumber = phoneNumber.trim().ifEmpty { null },
            isPrivate = isPrivate,
            relation = relation,
            eventType = eventType,
            eventYear = if (includeYear) selectedDate.year else null,
            circle = if (isPrivate) "Personal" else circle
        )
    }

    private fun Person?.toFormState(): PersonFormState {
        val selectedDate = this?.let {
            val year = it.eventYear ?: Year.now().value
            Person.createSafeDate(year, it.eventMonth, it.eventDay)
        }
        return PersonFormState(
            name = this?.name.orEmpty(),
            relation = this?.relation ?: Relation.FAMILY,
            eventType = this?.eventType ?: EventType.BIRTHDAY,
            date = selectedDate,
            includeYear = this?.eventYear != null,
            phoneNumber = this?.phoneNumber.orEmpty(),
            circle = if (this?.isPrivate == true) "Personal" else this?.circle ?: "Family",
            isPrivate = this?.isPrivate ?: false,
            initialName = this?.name.orEmpty(),
            initialRelation = this?.relation ?: Relation.FAMILY,
            initialEventType = this?.eventType ?: EventType.BIRTHDAY,
            initialDate = selectedDate,
            initialIncludeYear = this?.eventYear != null,
            initialPhoneNumber = this?.phoneNumber.orEmpty(),
            initialCircle = if (this?.isPrivate == true) "Personal" else this?.circle ?: "Family",
            initialIsPrivate = this?.isPrivate ?: false
        )
    }
}

class AddEditPersonViewModelFactory(
    private val person: Person?
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(AddEditPersonViewModel::class.java)) {
            "Unsupported ViewModel type: ${modelClass.name}"
        }
        return AddEditPersonViewModel(person) as T
    }
}
