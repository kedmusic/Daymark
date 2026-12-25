package com.daymark.app.ui.screens.person

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.daymark.app.model.Category
import com.daymark.app.model.Person
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.util.UUID

enum class PersonEventType(val label: String) {
    BIRTHDAY("Birthday"),
    ANNIVERSARY("Anniversary")
}

data class AddEditPersonUiState(
    val editingPersonId: String? = null,
    val name: String = "",
    val relation: Category = Category.FAMILY,
    val eventType: PersonEventType = PersonEventType.BIRTHDAY,
    val selectedDate: LocalDate? = null,
    val phoneNumber: String = "",
    val selectedCircleId: String? = null,
    val lastSelectedCircleId: String? = null,
    val isPrivate: Boolean = false,
    val showNameError: Boolean = false,
    val showDateError: Boolean = false,
    val showPhoneError: Boolean = false,
    val pendingDuplicateId: String? = null,
    val initialName: String = "",
    val initialRelation: Category = Category.FAMILY,
    val initialEventType: PersonEventType = PersonEventType.BIRTHDAY,
    val initialDate: LocalDate? = null,
    val initialPhoneNumber: String = "",
    val initialCircleId: String? = null,
    val initialIsPrivate: Boolean = false
) {
    val isNameValid: Boolean
        get() = name.trim().isNotEmpty()

    val isDateValid: Boolean
        get() = selectedDate != null

    val isPhoneValid: Boolean
        get() = phoneNumber.isBlank() || (
            phoneNumber.length <= 25 &&
                phoneNumber.all { it.isDigit() || it in "+()-. " } &&
                phoneNumber.count(Char::isDigit) in 7..15
            )

    val canSave: Boolean
        get() = isNameValid && isDateValid && isPhoneValid

    val hasChanges: Boolean
        get() = name != initialName ||
            relation != initialRelation ||
            eventType != initialEventType ||
            selectedDate != initialDate ||
            phoneNumber != initialPhoneNumber ||
            selectedCircleId != initialCircleId ||
            isPrivate != initialIsPrivate
}

sealed interface PersonSaveResult {
    data class Saved(
        val person: Person,
        val circleId: String?,
        val removePersonId: String? = null
    ) : PersonSaveResult
    data class NeedsConfirmation(val existingPerson: Person) : PersonSaveResult
    data object Invalid : PersonSaveResult
}

class AddEditPersonViewModel(
    person: Person? = null,
    initialCircleId: String? = null
) : ViewModel() {
    private val initialDate = person?.let {
        Person.createSafeDate(LocalDate.now().year, it.eventMonth, it.eventDay)
    }
    private val initialCircle = when {
        person?.isPrivate == true -> null
        person != null -> initialCircleId
        else -> initialCircleId
    }
    private val _uiState = MutableStateFlow(
        AddEditPersonUiState(
            editingPersonId = person?.id,
            name = person?.name.orEmpty(),
            relation = person?.category?.takeIf { it != Category.ALL } ?: Category.FAMILY,
            eventType = eventTypeFromTitle(person?.eventTitle),
            selectedDate = initialDate,
            phoneNumber = person?.phoneNumber.orEmpty(),
            selectedCircleId = initialCircle,
            lastSelectedCircleId = initialCircle,
            isPrivate = person?.isPrivate ?: false,
            initialName = person?.name.orEmpty(),
            initialRelation = person?.category?.takeIf { it != Category.ALL } ?: Category.FAMILY,
            initialEventType = eventTypeFromTitle(person?.eventTitle),
            initialDate = initialDate,
            initialPhoneNumber = person?.phoneNumber.orEmpty(),
            initialCircleId = initialCircle,
            initialIsPrivate = person?.isPrivate ?: false
        )
    )
    val uiState: StateFlow<AddEditPersonUiState> = _uiState.asStateFlow()

    fun updateName(name: String) = update { copy(name = name) }

    fun updateRelation(relation: Category) {
        if (relation !in relationCategories) return
        update { copy(relation = relation) }
    }

    fun updateEventType(eventType: PersonEventType) = update { copy(eventType = eventType) }

    fun updateDate(date: LocalDate?) = update {
        copy(selectedDate = date, showDateError = false)
    }

    fun updatePhoneNumber(phoneNumber: String) = update {
        copy(phoneNumber = phoneNumber, showPhoneError = false)
    }

    fun selectCircle(circleId: String?) {
        val state = _uiState.value
        if (state.isPrivate) return
        update {
            copy(
                selectedCircleId = circleId,
                lastSelectedCircleId = circleId
            )
        }
    }

    fun setPrivate(isPrivate: Boolean) {
        val state = _uiState.value
        if (state.isPrivate == isPrivate) return
        update {
            if (isPrivate) {
                copy(
                    isPrivate = true,
                    lastSelectedCircleId = selectedCircleId ?: lastSelectedCircleId,
                    selectedCircleId = null
                )
            } else {
                copy(
                    isPrivate = false,
                    selectedCircleId = lastSelectedCircleId
                )
            }
        }
    }

    fun onNameFocusLost() {
        update { copy(showNameError = true) }
    }

    fun onPhoneFocusLost() {
        update { copy(showPhoneError = true) }
    }

    fun onDatePickerDismissed() {
        update { copy(showDateError = selectedDate == null) }
    }

    fun save(people: List<Person>): PersonSaveResult {
        val state = _uiState.value
        _uiState.value = state.copy(
            showNameError = true,
            showDateError = true,
            showPhoneError = true
        )
        if (!state.canSave) return PersonSaveResult.Invalid

        val duplicate = people.firstOrNull {
            it.id != state.editingPersonId &&
                it.name.trim().equals(state.name.trim(), ignoreCase = true)
        }
        if (duplicate != null) {
            _uiState.value = _uiState.value.copy(pendingDuplicateId = duplicate.id)
            return PersonSaveResult.NeedsConfirmation(duplicate)
        }
        return PersonSaveResult.Saved(buildPerson(state.editingPersonId), selectedCircle(state))
    }

    fun confirmUpdateExisting(people: List<Person>): PersonSaveResult {
        val state = _uiState.value
        val duplicate = people.firstOrNull { it.id == state.pendingDuplicateId }
            ?: return PersonSaveResult.Invalid
        _uiState.value = state.copy(pendingDuplicateId = null)
        return PersonSaveResult.Saved(
            person = buildPerson(duplicate.id),
            circleId = selectedCircle(state),
            removePersonId = state.editingPersonId?.takeIf { it != duplicate.id }
        )
    }

    fun dismissDuplicateConfirmation() {
        update { copy(pendingDuplicateId = null) }
    }

    fun discardChanges() {
        update {
            copy(
                name = initialName,
                relation = initialRelation,
                eventType = initialEventType,
                selectedDate = initialDate,
                phoneNumber = initialPhoneNumber,
                selectedCircleId = initialCircleId,
                lastSelectedCircleId = initialCircleId,
                isPrivate = initialIsPrivate,
                showNameError = false,
                showDateError = false,
                showPhoneError = false,
                pendingDuplicateId = null
            )
        }
    }

    private fun selectedCircle(state: AddEditPersonUiState): String? =
        if (state.isPrivate) null else state.selectedCircleId

    private fun buildPerson(id: String?): Person {
        val state = _uiState.value
        val date = requireNotNull(state.selectedDate)
        val cleanName = state.name.trim()
        return Person(
            id = id ?: "person-${UUID.randomUUID()}",
            name = cleanName,
            category = state.relation,
            eventTitle = state.eventType.label,
            eventMonth = date.monthValue,
            eventDay = date.dayOfMonth,
            phoneNumber = state.phoneNumber.trim().takeIf { it.isNotEmpty() },
            isPrivate = state.isPrivate,
            avatarInitials = cleanName.split(Regex("\\s+"))
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercase() }
        )
    }

    private inline fun update(transform: AddEditPersonUiState.() -> AddEditPersonUiState) {
        _uiState.value = _uiState.value.transform()
    }

    class Factory(
        private val person: Person?,
        private val initialCircleId: String?
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(AddEditPersonViewModel::class.java))
            return AddEditPersonViewModel(person, initialCircleId) as T
        }
    }

    private companion object {
        val relationCategories = setOf(
            Category.FAMILY,
            Category.FRIENDS,
            Category.OFFICE,
            Category.OTHER
        )

        fun eventTypeFromTitle(title: String?): PersonEventType =
            if (title?.contains("anniversary", ignoreCase = true) == true) {
                PersonEventType.ANNIVERSARY
            } else {
                PersonEventType.BIRTHDAY
            }
    }
}
