package com.daymark.app.ui.screens.person

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.daymark.app.data.FakeData
import com.daymark.app.model.EventType
import com.daymark.app.model.Person
import com.daymark.app.model.Relation
import com.daymark.app.ui.theme.Canvas
import com.daymark.app.ui.theme.DaymarkTheme
import com.daymark.app.ui.theme.Ink
import com.daymark.app.ui.theme.Line
import com.daymark.app.ui.theme.Muted
import com.daymark.app.ui.theme.Purple
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AddEditPersonScreen(
    person: Person? = null,
    onSaved: (Person) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddEditPersonViewModel = viewModel(
        key = "add-edit-person-${person?.id ?: "new"}",
        factory = AddEditPersonViewModelFactory(person)
    )
) {
    val state by viewModel.formState.collectAsStateWithLifecycle()
    val duplicateConfirmation by viewModel.duplicateConfirmation.collectAsStateWithLifecycle()
    var showDatePicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var circleMenuExpanded by remember { mutableStateOf(false) }

    fun requestBack() {
        if (state.isDirty) showDiscardDialog = true else onCancel()
    }

    BackHandler(enabled = state.isDirty) {
        showDiscardDialog = true
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Canvas,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (person == null) "Add person" else "Edit person",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = ::requestBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Canvas)
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextButton(
                    onClick = ::requestBack,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = Muted)
                }
                androidx.compose.material3.Button(
                    onClick = {
                        when (val result = viewModel.attemptSave()) {
                            is PersonSaveResult.Saved -> onSaved(result.person)
                            is PersonSaveResult.NeedsConfirmation -> Unit
                            PersonSaveResult.Invalid -> Unit
                        }
                    },
                    enabled = state.canSave,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = Purple,
                        disabledContainerColor = Purple.copy(alpha = 0.35f)
                    )
                ) {
                    Text("Save")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FieldLabel("Name")
                OutlinedTextField(
                    value = state.name,
                    onValueChange = viewModel::onNameChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .onFocusChanged { viewModel.onNameFocusChanged(it.isFocused) },
                    placeholder = { Text("e.g. Alex") },
                    singleLine = true,
                    isError = state.nameError != null,
                    shape = RoundedCornerShape(16.dp),
                    colors = personFieldColors()
                )
                state.nameError?.let { InlineError(it) }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FieldLabel("Relation")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Relation.entries.forEach { relation ->
                        FormChip(
                            label = relation.displayName,
                            selected = state.relation == relation,
                            onClick = { viewModel.onRelationSelected(relation) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FieldLabel("Event type")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EventType.entries.forEach { eventType ->
                        FormChip(
                            label = eventType.displayName,
                            selected = state.eventType == eventType,
                            onClick = { viewModel.onEventTypeSelected(eventType) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FieldLabel("Date")
                OutlinedButton(
                    onClick = {
                        viewModel.onDateFieldOpened()
                        showDatePicker = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = state.date?.format(
                            if (state.includeYear) {
                                DateTimeFormatter.ofPattern("MMMM d, yyyy")
                            } else {
                                DateTimeFormatter.ofPattern("MMMM d")
                            }
                        ) ?: "Choose a date",
                        color = if (state.date == null) Muted else Ink
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = state.includeYear,
                        onCheckedChange = viewModel::onIncludeYearChanged
                    )
                    Text("Include year", style = MaterialTheme.typography.bodyMedium)
                }
                state.dateError?.let { InlineError(it) }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FieldLabel("Phone number")
                    Text("Optional", color = Muted, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedTextField(
                    value = state.phoneNumber,
                    onValueChange = viewModel::onPhoneNumberChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .onFocusChanged { viewModel.onPhoneFocusChanged(it.isFocused) },
                    placeholder = { Text("Phone number") },
                    singleLine = true,
                    isError = state.phoneError != null,
                    shape = RoundedCornerShape(16.dp),
                    colors = personFieldColors()
                )
                state.phoneError?.let { InlineError(it) }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FieldLabel("Circle")
                androidx.compose.foundation.layout.Box {
                    OutlinedButton(
                        onClick = { circleMenuExpanded = true },
                        enabled = !state.isPrivate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = state.circle,
                            color = if (state.isPrivate) Muted else Ink
                        )
                    }
                    androidx.compose.material3.DropdownMenu(
                        expanded = circleMenuExpanded,
                        onDismissRequest = { circleMenuExpanded = false }
                    ) {
                        (FakeData.circles.map { (it as com.daymark.app.model.ShareCircle).name } + "Personal").forEach { circle ->
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(circle) },
                                onClick = {
                                    viewModel.onCircleSelected(circle)
                                    circleMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    FieldLabel("Personal")
                    Text(
                        "Keep this private. Only I can see it.",
                        color = Muted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Switch(
                    checked = state.isPrivate,
                    onCheckedChange = viewModel::onPersonalChanged
                )
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = (state.date ?: LocalDate.now()).toUtcMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            viewModel.onDateSelected(it.toLocalDateUtc())
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Done")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    duplicateConfirmation?.let { existing ->
        AlertDialog(
            onDismissRequest = viewModel::dismissDuplicateConfirmation,
            title = { Text("Update existing reminder?") },
            text = {
                Text("A reminder for ${existing.name} already exists. Would you like to update it?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        when (val result = viewModel.confirmDuplicateSave()) {
                            is PersonSaveResult.Saved -> onSaved(result.person)
                            else -> Unit
                        }
                    }
                ) {
                    Text("Update")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDuplicateConfirmation) {
                    Text("Keep existing")
                }
            }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard changes?") },
            text = { Text("Your changes won't be saved.") },
            confirmButton = {
                TextButton(onClick = onCancel) {
                    Text("Discard")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Keep editing")
                }
            }
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = Ink,
        fontWeight = FontWeight.Medium
    )
}

@Composable
private fun InlineError(message: String) {
    Text(
        text = message,
        color = MaterialTheme.colorScheme.error,
        style = MaterialTheme.typography.bodySmall
    )
}

@Composable
private fun FormChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        modifier = Modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(16.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Purple,
            selectedLabelColor = Color.White,
            containerColor = Color.White,
            labelColor = Ink
        )
    )
}

@Composable
private fun personFieldColors() = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Purple,
    unfocusedBorderColor = Line,
    errorBorderColor = MaterialTheme.colorScheme.error,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    errorContainerColor = Color.White
)

private fun LocalDate.toUtcMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toLocalDateUtc(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

@Preview(name = "Add Person - Pixel")
@Composable
private fun AddEditPersonPreview() {
    DaymarkTheme {
        AddEditPersonScreen(
            onSaved = {},
            onCancel = {}
        )
    }
}
