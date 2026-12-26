package com.daymark.app.ui.screens.groups

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.daymark.app.data.FakeData
import com.daymark.app.model.Circle
import com.daymark.app.model.Person
import com.daymark.app.ui.theme.Canvas
import com.daymark.app.ui.theme.Ink
import com.daymark.app.ui.theme.Lavender
import com.daymark.app.ui.theme.Line
import com.daymark.app.ui.theme.Muted
import com.daymark.app.ui.theme.Purple
import java.time.LocalDate

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun CircleDetailScreen(
    circleId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GroupsViewModel = viewModel()
) {
    val circles by FakeData.circlesFlow.collectAsStateWithLifecycle()
    val people by FakeData.people.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val isSheetOpen by viewModel.isSheetOpen.collectAsStateWithLifecycle()
    val circle = circles.firstOrNull { it.id == circleId }
    var menuExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    val members = circle?.let { viewModel.members(it, people) }.orEmpty()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Canvas,
        topBar = {
            TopAppBar(
                title = { Text(circle?.name ?: "Circle", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Circle options")
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Rename circle") },
                                onClick = {
                                    menuExpanded = false
                                    circle?.let(viewModel::beginEdit)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete circle") },
                                onClick = {
                                    menuExpanded = false
                                    showDeleteConfirmation = true
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Canvas)
            )
        }
    ) { innerPadding ->
        if (circle == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("This circle is no longer available.", color = Muted)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            circle.description.ifBlank { "A little closer, together." },
                            style = MaterialTheme.typography.bodyLarge,
                            color = Muted
                        )
                        CategoryBadge(circle.category)
                    }
                }
                item {
                    Text(
                        "People (${members.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = Ink,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                if (members.isEmpty()) {
                    item {
                        Text(
                            "No people in this circle yet.",
                            color = Muted,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    }
                } else {
                    items(members, key = Person::id) { person ->
                        CircleMemberRow(
                            person = person,
                            today = LocalDate.now()
                        )
                    }
                }
            }
        }
    }

    if (isSheetOpen) {
        CreateCircleSheet(
            state = formState,
            onNameChanged = viewModel::onNameChanged,
            onCategoryChanged = viewModel::onCategoryChanged,
            onDescriptionChanged = viewModel::onDescriptionChanged,
            onSave = { viewModel.saveCircle() },
            onCancel = viewModel::closeSheet
        )
    }

    if (showDeleteConfirmation && circle != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete ${circle.name}?") },
            text = { Text("People stay in your list but leave the circle.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        FakeData.deleteCircle(circle.id)
                        showDeleteConfirmation = false
                        onBack()
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun CircleMemberRow(
    person: Person,
    today: LocalDate
) {
    val days = person.daysUntil(today)
    val nextEvent = if (days == 0) "Today" else "In $days days"
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Lavender),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    person.avatarInitials,
                    color = Purple,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    person.name,
                    color = Ink,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(person.relation.displayName, color = Muted, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(3.dp))
                Text(
                    "${person.eventTitle} · $nextEvent",
                    color = Purple,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
