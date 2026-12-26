package com.daymark.app.ui.screens.groups

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.daymark.app.ui.theme.Canvas
import com.daymark.app.ui.theme.Muted
import com.daymark.app.ui.theme.Purple

@Composable
fun CircleDetailScreen(
    circleId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GroupsViewModel = viewModel(),
    pendingSnackbarMessage: String? = null,
    onPendingSnackbarConsumed: () -> Unit = {},
    onAddPerson: (String) -> Unit = {},
    onShareDates: (String) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val circle = state.circles.firstOrNull { it.id == circleId }
    val members = viewModel.members(circleId, state)
    val snackbarHostState = remember { SnackbarHostState() }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showAddMemberDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.snackbarMessage, pendingSnackbarMessage) {
        val message = pendingSnackbarMessage ?: state.snackbarMessage
        message?.let {
            snackbarHostState.showSnackbar(it)
            if (pendingSnackbarMessage != null) onPendingSnackbarConsumed()
            else viewModel.clearSnackbar()
        }
    }

    if (circle == null) {
        LaunchedEffect(circleId) { onBack() }
        return
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Canvas,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { insets ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Purple)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        circle.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${members.size} ${if (members.size == 1) "member" else "members"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircleActionButton(
                    label = "Add person",
                    onClick = { onAddPerson(circle.id) },
                    modifier = Modifier.weight(1f),
                    primary = true
                )
                CircleActionButton(
                    label = "Share dates",
                    onClick = { onShareDates(circle.id) },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.Start
            ) {
                CircleActionButton(
                    label = "Add existing person",
                    onClick = { showAddMemberDialog = true }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.End
            ) {
                CircleActionButton(
                    label = "Rename circle",
                    onClick = { showRenameDialog = true }
                )
                CircleActionButton(
                    label = "Delete circle",
                    onClick = { showDeleteDialog = true }
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (members.isEmpty()) {
                    item {
                        Text(
                            "No people in this circle yet.",
                            color = Muted,
                            modifier = Modifier.padding(vertical = 20.dp)
                        )
                    }
                } else {
                    items(members, key = { it.id }) { person ->
                        CircleMemberRow(person = person)
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }

    if (showAddMemberDialog) {
        AddMemberDialog(
            availablePeople = state.people.filter { person ->
                !person.isPrivate && state.circleByPersonId[person.id] != circleId
            },
            onDismiss = { showAddMemberDialog = false },
            onPersonSelected = { person ->
                viewModel.assignPerson(person.id, circleId)
                showAddMemberDialog = false
            }
        )
    }

    if (showRenameDialog) {
        CircleNameDialog(
            title = "Rename circle",
            initialName = circle.name,
            confirmLabel = "Save",
            onDismiss = { showRenameDialog = false },
            onConfirm = { name ->
                if (viewModel.renameCircle(circle.id, name)) showRenameDialog = false
            }
        )
    }

    if (showDeleteDialog) {
        DeleteCircleDialog(
            circleName = circle.name,
            onDismiss = { showDeleteDialog = false },
            onConfirm = {
                viewModel.deleteCircle(circle.id)
                showDeleteDialog = false
                onBack()
            }
        )
    }
}
