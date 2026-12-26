package com.daymark.app.ui.screens.groups

import androidx.lifecycle.ViewModel
import com.daymark.app.data.FakeData
import com.daymark.app.model.Circle
import com.daymark.app.model.CircleCategory
import com.daymark.app.model.Person
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CircleFormState(
    val name: String = "",
    val category: CircleCategory = CircleCategory.FAMILY,
    val description: String = "",
    val editingCircleId: String? = null,
    val error: String? = null
)

class GroupsViewModel : ViewModel() {
    private val _formState = MutableStateFlow(CircleFormState())
    val formState = _formState.asStateFlow()

    private val _isSheetOpen = MutableStateFlow(false)
    val isSheetOpen = _isSheetOpen.asStateFlow()

    fun beginCreate() {
        _formState.value = CircleFormState()
        _isSheetOpen.value = true
    }

    fun beginEdit(circle: Circle) {
        _formState.value = CircleFormState(
            name = circle.name,
            category = circle.category,
            description = circle.description,
            editingCircleId = circle.id
        )
        _isSheetOpen.value = true
    }

    fun onNameChanged(value: String) {
        _formState.value = _formState.value.copy(name = value, error = null)
    }

    fun onCategoryChanged(value: CircleCategory) {
        _formState.value = _formState.value.copy(category = value)
    }

    fun onDescriptionChanged(value: String) {
        _formState.value = _formState.value.copy(description = value)
    }

    fun closeSheet() {
        _isSheetOpen.value = false
    }

    fun saveCircle(): Boolean {
        val state = _formState.value
        val name = state.name.trim()
        if (name.isBlank()) {
            _formState.value = state.copy(error = "Please enter a circle name")
            return false
        }

        val saved = if (state.editingCircleId == null) {
            FakeData.createCircle(name, state.category, state.description) != null
        } else {
            FakeData.updateCircle(
                Circle(
                    id = state.editingCircleId,
                    name = name,
                    category = state.category,
                    description = state.description
                )
            )
        }
        if (!saved) {
            _formState.value = state.copy(error = "A circle with this name already exists")
            return false
        }
        closeSheet()
        return true
    }

    fun members(circle: Circle, people: List<Person>): List<Person> =
        people.asSequence()
            .filter { !it.isPrivate && it.circle.equals(circle.name, ignoreCase = true) }
            .distinctBy(Person::id)
            .toList()
}
