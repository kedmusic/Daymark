package com.daymark.app.ui.screens.sharing

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.daymark.app.data.FakeData
import com.daymark.app.model.Person
import com.daymark.app.model.ShareCircle
import com.daymark.app.ui.theme.Canvas
import com.daymark.app.ui.theme.Muted
import com.daymark.app.ui.theme.Purple

@Composable
fun ShareDatesScreen(
    viewModel: SharingViewModel,
    onCancel: () -> Unit,
    initialTab: Int = 0,
    initialCircleId: String = FakeData.circles.first().id,
    circles: List<ShareCircle> = FakeData.circles,
    people: List<Person> = FakeData.samplePeople,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var showDiscardDialog by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(initialCircleId) {
        viewModel.selectCircle(initialCircleId)
    }
    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    fun requestExit() {
        if (state.stagedSelections.isNotEmpty()) {
            showDiscardDialog = true
        } else {
            onCancel()
        }
    }

    BackHandler { requestExit() }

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
                IconButton(onClick = ::requestExit, modifier = Modifier.defaultMinSize(48.dp)) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Purple)
                }
                Text(
                    text = "Share dates",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Canvas,
                contentColor = Purple
            ) {
                listOf("Share my dates", "Requests").forEachIndexed { index, label ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        modifier = Modifier.height(48.dp),
                        text = { Text(label) }
                    )
                }
            }

            if (selectedTab == 0) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Spacer(Modifier.height(14.dp))
                    CirclePicker(
                        circles = circles,
                        selectedCircleId = state.selectedCircleId,
                        onCircleSelected = viewModel::selectCircle
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Choose the dates this circle can see.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Muted,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(people, key = { it.id }) { person ->
                            OutgoingDateCard(
                                person = person,
                                status = viewModel.statusFor(person.id),
                                selected = viewModel.isSelected(person),
                                onToggle = { viewModel.toggleSelection(person) },
                                onStopSharing = { viewModel.stopSharing(person.id) }
                            )
                        }
                        item { Spacer(Modifier.height(8.dp)) }
                    }
                    ShareDatesFooter(
                        canSend = state.stagedSelections.any { (key, value) ->
                            value && key.startsWith("${state.selectedCircleId}:")
                        },
                        onSend = viewModel::sendForApproval,
                        onCancel = ::requestExit
                    )
                }
            } else {
                ApprovalsScreen(
                    requests = state.incomingRequests,
                    onApprove = viewModel::approveRequest,
                    onDecline = viewModel::declineRequest,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp)
                )
            }
        }
    }

    state.pendingApproval?.let { request ->
        AlertDialog(
            onDismissRequest = viewModel::dismissApprovalPrompt,
            title = { Text("Link to the existing person?") },
            text = {
                Text("You already have ${request.senderName} on Home. Link this date to their reminder?")
            },
            confirmButton = {
                TextButton(onClick = { viewModel.resolveApproval(linkToExisting = true) }) {
                    Text("Link", color = Purple)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.resolveApproval(linkToExisting = false) }) {
                    Text("Keep separate", color = Muted)
                }
            }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard changes?") },
            text = { Text("Your unsent date selections will be discarded.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.discardStagedChanges()
                        showDiscardDialog = false
                        onCancel()
                    }
                ) {
                    Text("Discard", color = Purple)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Keep editing", color = Muted)
                }
            }
        )
    }
}

@Composable
private fun ShareDatesFooter(
    canSend: Boolean,
    onSend: () -> Unit,
    onCancel: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onSend,
            enabled = canSend,
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Purple)
        ) {
            Text("Send for approval")
        }
        TextButton(
            onClick = onCancel,
            modifier = Modifier
                .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
        ) {
            Text("Cancel", color = Muted)
        }
    }
}
