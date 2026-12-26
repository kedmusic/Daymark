package com.daymark.app.ui.screens.groups

import androidx.lifecycle.ViewModel
import com.daymark.app.data.FakeData
import com.daymark.app.model.Category
import com.daymark.app.model.Person
import com.daymark.app.model.ShareCircle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Clock
import java.time.LocalDate

data class GroupsUiState(
    val circles: List<ShareCircle> = FakeData.circles,
    val people: List<Person> = FakeData.samplePeople,
    val circleByPersonId: Map<String, String> = groupInitialMembership(
        FakeData.samplePeople,
        FakeData.circles
    ),
    val snackbarMessage: String? = null
)

private fun groupInitialMembership(
    people: List<Person>,
    circles: List<ShareCircle>
): Map<String, String> {
    val circleByCategory = mapOf(
        Category.FAMILY to "family",
        Category.FRIENDS to "friends",
        Category.OFFICE to "work"
    )
    return people
        .filterNot { it.isPrivate }
        .mapNotNull { person ->
            circleByCategory[person.category]
                ?.takeIf { id -> circles.any { it.id == id } }
                ?.let { person.id to it }
        }
        .toMap()
}

class GroupsViewModel(
    private val clock: Clock = Clock.systemDefaultZone(),
    initialPeople: List<Person> = FakeData.samplePeople,
    initialCircles: List<ShareCircle> = FakeData.circles
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        GroupsUiState(
            circles = initialCircles,
            people = initialPeople,
            circleByPersonId = groupInitialMembership(initialPeople, initialCircles)
        )
    )
    val uiState: StateFlow<GroupsUiState> = _uiState.asStateFlow()

    fun createCircle(name: String): Boolean {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return false
        val state = _uiState.value
        if (state.circles.any { it.name.equals(trimmedName, ignoreCase = true) }) return false
        val circle = ShareCircle(
            id = "circle-${java.util.UUID.randomUUID()}",
            name = trimmedName
        )
        _uiState.value = state.copy(
            circles = state.circles + circle,
            snackbarMessage = "Circle created"
        )
        return true
    }

    fun renameCircle(circleId: String, name: String): Boolean {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return false
        val state = _uiState.value
        if (state.circles.any {
                it.id != circleId && it.name.equals(trimmedName, ignoreCase = true)
            }
        ) return false
        if (state.circles.none { it.id == circleId }) return false
        _uiState.value = state.copy(
            circles = state.circles.map {
                if (it.id == circleId) it.copy(name = trimmedName) else it
            },
            snackbarMessage = "Circle renamed"
        )
        return true
    }

    fun deleteCircle(circleId: String) {
        val state = _uiState.value
        if (state.circles.none { it.id == circleId }) return
        _uiState.value = state.copy(
            circles = state.circles.filterNot { it.id == circleId },
            circleByPersonId = state.circleByPersonId.filterValues { it != circleId },
            snackbarMessage = "Circle deleted"
        )
    }

    fun assignPerson(personId: String, circleId: String?) {
        val state = _uiState.value
        val person = state.people.firstOrNull { it.id == personId } ?: return
        if (person.isPrivate) return
        if (circleId != null && state.circles.none { it.id == circleId }) return
        val membership = if (circleId == null) {
            state.circleByPersonId - personId
        } else {
            state.circleByPersonId + (personId to circleId)
        }
        _uiState.value = state.copy(circleByPersonId = membership)
    }

    fun savePerson(person: Person, circleId: String?, removePersonId: String? = null) {
        val state = _uiState.value
        val retainedPeople = state.people.filterNot { it.id == removePersonId }
        val updatedPeople = if (retainedPeople.any { it.id == person.id }) {
            retainedPeople.map { if (it.id == person.id) person else it }
        } else retainedPeople + person
        val membership = state.circleByPersonId - person.id
        val membershipAfterMerge = removePersonId?.let { membership - it } ?: membership
        val safeCircleId = circleId?.takeIf { id ->
            !person.isPrivate && state.circles.any { it.id == id }
        }
        _uiState.value = state.copy(
            people = updatedPeople,
            circleByPersonId = if (safeCircleId == null) membershipAfterMerge
            else membershipAfterMerge + (person.id to safeCircleId)
        )
    }

    fun members(circleId: String, state: GroupsUiState = _uiState.value): List<Person> =
        state.people.filter { person ->
            !person.isPrivate && state.circleByPersonId[person.id] == circleId
        }

    fun nextEvent(circleId: String, state: GroupsUiState = _uiState.value): Person? {
        val today = LocalDate.now(clock)
        return members(circleId, state).minByOrNull { it.daysUntil(today) }
    }

    fun clearSnackbar() {
        _uiState.value = _uiState.value.copy(snackbarMessage = null)
    }
}
