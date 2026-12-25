package com.daymark.app.ui.screens.sharing

import androidx.lifecycle.ViewModel
import com.daymark.app.data.FakeData
import com.daymark.app.data.FakeSharingData
import com.daymark.app.model.ApprovedShare
import com.daymark.app.model.Category
import com.daymark.app.model.OutgoingShare
import com.daymark.app.model.Person
import com.daymark.app.model.ShareRequest
import com.daymark.app.model.ShareStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SharingUiState(
    val selectedCircleId: String = FakeData.circles.first().id,
    val outgoingShares: List<OutgoingShare> = FakeSharingData.outgoingShares,
    val incomingRequests: List<ShareRequest> = FakeSharingData.incomingRequests,
    val approvedShares: List<ApprovedShare> = emptyList(),
    val stagedSelections: Map<String, Boolean> = emptyMap(),
    val pendingApproval: ShareRequest? = null,
    val snackbarMessage: String? = null
) {
    val pendingRequestCount: Int
        get() = incomingRequests.size
}

class SharingViewModel(
    private val people: List<Person> = FakeData.samplePeople
) : ViewModel() {
    private val _uiState = MutableStateFlow(SharingUiState())
    val uiState: StateFlow<SharingUiState> = _uiState.asStateFlow()

    fun selectCircle(circleId: String) {
        if (FakeData.circles.none { it.id == circleId }) return
        _uiState.value = _uiState.value.copy(selectedCircleId = circleId)
    }

    fun statusFor(personId: String, circleId: String = _uiState.value.selectedCircleId): ShareStatus? =
        _uiState.value.outgoingShares.firstOrNull {
            it.personId == personId && it.circleId == circleId
        }?.status

    fun isSelected(person: Person): Boolean {
        val state = _uiState.value
        if (person.isPrivate) return false
        val key = selectionKey(state.selectedCircleId, person.id)
        return state.stagedSelections[key] ?: hasActiveShare(person.id, state)
    }

    fun toggleSelection(person: Person) {
        if (person.isPrivate || statusFor(person.id)?.let { it in activeStatuses } == true) return
        val state = _uiState.value
        val key = selectionKey(state.selectedCircleId, person.id)
        val baselineSelected = hasActiveShare(person.id, state)
        val nextSelected = !(state.stagedSelections[key] ?: baselineSelected)
        val staged = if (nextSelected == baselineSelected) {
            state.stagedSelections - key
        } else {
            state.stagedSelections + (key to nextSelected)
        }
        _uiState.value = state.copy(
            stagedSelections = staged
        )
    }

    fun sendForApproval() {
        val state = _uiState.value
        val selectedIds = state.stagedSelections
            .filter { (key, selected) ->
                selected && key.startsWith("${state.selectedCircleId}:")
            }
            .keys
            .map { it.substringAfter(':') }
            .toSet()
        val eligibleIds = people.filter { !it.isPrivate }.map { it.id }.toSet()
        val safeIds = selectedIds intersect eligibleIds
        val updatedShares = state.outgoingShares
            .filterNot { it.circleId == state.selectedCircleId && it.personId in safeIds } +
            safeIds.map { OutgoingShare(it, state.selectedCircleId, ShareStatus.PENDING) }
        _uiState.value = state.copy(
            outgoingShares = updatedShares,
            stagedSelections = state.stagedSelections.filterKeys {
                !it.startsWith("${state.selectedCircleId}:")
            },
            snackbarMessage = "Sent for approval"
        )
    }

    fun stopSharing(personId: String) {
        val state = _uiState.value
        _uiState.value = state.copy(
            outgoingShares = state.outgoingShares.filterNot {
                it.personId == personId && it.circleId == state.selectedCircleId
            },
            stagedSelections = state.stagedSelections - selectionKey(state.selectedCircleId, personId),
            snackbarMessage = "Sharing stopped"
        )
    }

    fun approveRequest(request: ShareRequest) {
        val existingPerson = people.firstOrNull { it.name.equals(request.senderName, ignoreCase = true) }
        if (existingPerson != null) {
            _uiState.value = _uiState.value.copy(pendingApproval = request)
        } else {
            completeApproval(request, linkedPersonId = null)
        }
    }

    fun resolveApproval(linkToExisting: Boolean) {
        val request = _uiState.value.pendingApproval ?: return
        val linkedPersonId = if (linkToExisting) {
            people.firstOrNull { it.name.equals(request.senderName, ignoreCase = true) }?.id
        } else {
            null
        }
        completeApproval(request, linkedPersonId)
    }

    fun declineRequest(request: ShareRequest) {
        val state = _uiState.value
        _uiState.value = state.copy(
            incomingRequests = state.incomingRequests.filterNot { it.id == request.id },
            snackbarMessage = "Declined"
        )
    }

    fun clearSnackbar() {
        _uiState.value = _uiState.value.copy(snackbarMessage = null)
    }

    fun dismissApprovalPrompt() {
        _uiState.value = _uiState.value.copy(pendingApproval = null)
    }

    fun discardStagedChanges() {
        val state = _uiState.value
        _uiState.value = state.copy(stagedSelections = emptyMap())
    }

    fun homePeople(basePeople: List<Person> = people): List<Person> {
        val shares = _uiState.value.approvedShares
        val linked = shares.filter { it.linkedPersonId != null }.associateBy { it.linkedPersonId }
        val updatedBase = basePeople.map { person ->
            linked[person.id]?.let { share ->
                person.copy(
                    eventTitle = share.request.eventType,
                    eventMonth = share.request.eventMonth,
                    eventDay = share.request.eventDay,
                    sharedBy = share.request.senderName
                )
            } ?: person
        }
        val additions = shares.filter { it.linkedPersonId == null }.map { share ->
            val request = share.request
            Person(
                id = "shared-${request.id}",
                name = request.senderName,
                category = Category.FRIENDS,
                eventTitle = request.eventType,
                eventMonth = request.eventMonth,
                eventDay = request.eventDay,
                phoneNumber = null,
                isPrivate = false,
                sharedBy = request.senderName
            )
        }
        return (updatedBase + additions).distinctBy { it.id }
    }

    private fun completeApproval(request: ShareRequest, linkedPersonId: String?) {
        val state = _uiState.value
        _uiState.value = state.copy(
            incomingRequests = state.incomingRequests.filterNot { it.id == request.id },
            approvedShares = state.approvedShares + ApprovedShare(request, linkedPersonId),
            pendingApproval = null,
            snackbarMessage = "Approved"
        )
    }

    private fun selectionKey(circleId: String, personId: String) = "$circleId:$personId"

    private fun hasActiveShare(personId: String, state: SharingUiState): Boolean =
        state.outgoingShares.any {
            it.personId == personId &&
                it.circleId == state.selectedCircleId &&
                it.status in activeStatuses
        }

    private companion object {
        val activeStatuses = setOf(ShareStatus.PENDING, ShareStatus.APPROVED)
    }
}
