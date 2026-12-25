package com.daymark.app.ui.screens.person

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.daymark.app.model.Category
import com.daymark.app.model.Person
import com.daymark.app.model.ShareCircle
import com.daymark.app.ui.theme.Canvas
import com.daymark.app.ui.theme.Line
import com.daymark.app.ui.theme.Muted
import com.daymark.app.ui.theme.Purple
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AddEditPersonScreen(
    people: List<Person>,
    circles: List<ShareCircle>,
    onSave: (Person, String?, String?) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    person: Person? = null,
    initialCircleId: String? = null,
    viewModel: AddEditPersonViewModel = viewModel(
        key = "add-edit-person-${person?.id ?: "new"}-${initialCircleId ?: "personal"}",
        factory = remember(person?.id, initialCircleId) {
            AddEditPersonViewModel.Factory(person, initialCircleId)
        }
    )
) {
    val state by viewModel.uiState.collectAsState()
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showDiscardConfirmation by rememberSaveable { mutableStateOf(false) }
    var circleMenuExpanded by remember { mutableStateOf(false) }
    var nameWasFocused by remember { mutableStateOf(false) }
    var phoneWasFocused by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = state.selectedDate?.toUtcMillis()
    )

    fun requestCancel() {
        if (state.hasChanges) showDiscardConfirmation = true else onCancel()
    }

    fun applySaveResult(result: PersonSaveResult) {
        when (result) {
            is PersonSaveResult.Saved ->
                onSave(result.person, result.circleId, result.removePersonId)
            is PersonSaveResult.NeedsConfirmation -> Unit
            PersonSaveResult.Invalid -> Unit
        }
    }

    BackHandler { requestCancel() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Canvas
    ) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(insets)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (person == null) "Add person" else "Edit person",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = viewModel::updateName,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) {
                                nameWasFocused = true
                            } else if (nameWasFocused) {
                                nameWasFocused = false
                                viewModel.onNameFocusLost()
                            }
                        },
                    label = { Text("Name") },
                    singleLine = true,
                    isError = state.showNameError && !state.isNameValid,
                    supportingText = {
                        if (state.showNameError && !state.isNameValid) {
                            Text("Please enter a name")
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = personFieldColors()
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Relation", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        relationOptions.forEach { (category, label) ->
                            FilterChip(
                                selected = state.relation == category,
                                onClick = { viewModel.updateRelation(category) },
                                label = { Text(label) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Purple,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Event type", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PersonEventType.entries.forEach { eventType ->
                            FilterChip(
                                selected = state.eventType == eventType,
                                onClick = { viewModel.updateEventType(eventType) },
                                label = { Text(eventType.label) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Purple,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Date (year optional)", style = MaterialTheme.typography.labelLarge)
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (state.showDateError && !state.isDateValid) {
                                MaterialTheme.colorScheme.error
                            } else {
                                Line
                            }
                        )
                    ) {
                        Text(
                            state.selectedDate?.format(dateFormatter) ?: "Choose a date",
                            modifier = Modifier.fillMaxWidth(),
                            color = if (state.selectedDate == null) Muted
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (state.showDateError && !state.isDateValid) {
                        Text(
                            "Please choose a date",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                OutlinedTextField(
                    value = state.phoneNumber,
                    onValueChange = viewModel::updatePhoneNumber,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp)
                        .onFocusChanged { focusState ->
                            if (focusState.isFocused) {
                                phoneWasFocused = true
                            } else if (phoneWasFocused) {
                                phoneWasFocused = false
                                viewModel.onPhoneFocusLost()
                            }
                        },
                    label = { Text("Phone number (Optional)") },
                    singleLine = true,
                    isError = state.showPhoneError && !state.isPhoneValid,
                    supportingText = {
                        if (state.showPhoneError && !state.isPhoneValid) {
                            Text("Please check the phone number")
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = personFieldColors()
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Circle", style = MaterialTheme.typography.labelLarge)
                    androidx.compose.foundation.layout.Box {
                        OutlinedButton(
                            onClick = { if (!state.isPrivate) circleMenuExpanded = true },
                            enabled = !state.isPrivate,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            val circleName = if (state.isPrivate) {
                                "Personal"
                            } else {
                                circles.firstOrNull { it.id == state.selectedCircleId }?.name
                                    ?: "Unassigned"
                            }
                            Text(circleName, modifier = Modifier.fillMaxWidth())
                        }
                        DropdownMenu(
                            expanded = circleMenuExpanded,
                            onDismissRequest = { circleMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Unassigned") },
                                onClick = {
                                    viewModel.selectCircle(null)
                                    circleMenuExpanded = false
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                            circles.forEach { circle ->
                                DropdownMenuItem(
                                    text = { Text(circle.name) },
                                    onClick = {
                                        viewModel.selectCircle(circle.id)
                                        circleMenuExpanded = false
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 56.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Keep this private. Only I can see it.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = state.isPrivate,
                        onCheckedChange = viewModel::setPrivate,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    )
                }
                Spacer(Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { applySaveResult(viewModel.save(people)) },
                    enabled = state.canSave,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Purple)
                ) {
                    Text("Save")
                }
                TextButton(
                    onClick = ::requestCancel,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 80.dp, minHeight = 48.dp)
                ) {
                    Text("Cancel", color = Muted)
                }
            }
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = {
                viewModel.onDatePickerDismissed()
                showDatePicker = false
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selectedMillis ->
                            viewModel.updateDate(selectedMillis.toLocalDateUtc())
                        } ?: viewModel.onDatePickerDismissed()
                        showDatePicker = false
                    }
                ) {
                    Text("OK", color = Purple)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.onDatePickerDismissed()
                    showDatePicker = false
                }) {
                    Text("Cancel", color = Muted)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    state.pendingDuplicateId?.let { duplicateId ->
        val duplicate = people.firstOrNull { it.id == duplicateId }
        AlertDialog(
            onDismissRequest = viewModel::dismissDuplicateConfirmation,
            title = { Text("Update this reminder?") },
            text = {
                Text(
                    duplicate?.let { "${it.name} is already in your reminders. Update that person instead?" }
                        ?: "A person with this name already exists. Update that reminder instead?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val result = viewModel.confirmUpdateExisting(people)
                        applySaveResult(result)
                    }
                ) {
                    Text("Update", color = Purple)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDuplicateConfirmation) {
                    Text("Keep editing", color = Muted)
                }
            }
        )
    }

    if (showDiscardConfirmation) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirmation = false },
            title = { Text("Discard changes?") },
            text = { Text("Your changes to this person will be discarded.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.discardChanges()
                        showDiscardConfirmation = false
                        onCancel()
                    }
                ) {
                    Text("Discard", color = Purple)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirmation = false }) {
                    Text("Keep editing", color = Muted)
                }
            }
        )
    }
}

@Composable
private fun personFieldColors() = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Purple,
    unfocusedBorderColor = Line,
    errorBorderColor = MaterialTheme.colorScheme.error,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White
)

private val relationOptions = listOf(
    Category.FAMILY to "Family",
    Category.FRIENDS to "Friend",
    Category.OFFICE to "Office",
    Category.OTHER to "Other"
)

private val dateFormatter = DateTimeFormatter.ofPattern("MMMM d", Locale.getDefault())

private fun LocalDate.toUtcMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toLocalDateUtc(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
