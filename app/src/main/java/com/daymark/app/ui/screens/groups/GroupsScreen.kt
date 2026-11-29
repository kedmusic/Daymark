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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.daymark.app.data.FakeData
import com.daymark.app.model.Circle
import com.daymark.app.ui.theme.Canvas
import com.daymark.app.ui.theme.Ink
import com.daymark.app.ui.theme.Lavender
import com.daymark.app.ui.theme.Muted
import com.daymark.app.ui.theme.Purple

@Composable
fun GroupsScreen(
    onCircleClick: (Circle) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GroupsViewModel = viewModel()
) {
    val circles by FakeData.circlesFlow.collectAsStateWithLifecycle()
    val people by FakeData.people.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val isSheetOpen by viewModel.isSheetOpen.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Canvas
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Your circles",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Ink,
                            fontWeight = FontWeight.Bold
                        )
                        Text("Better together", style = MaterialTheme.typography.bodyLarge, color = Muted)
                    }
                    IconButton(
                        onClick = viewModel::beginCreate,
                        modifier = Modifier.testTag("create_circle_icon")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Create a circle", tint = Purple)
                    }
                }
            }
            if (circles.isEmpty()) {
                item { GroupsEmptyState() }
            } else {
                items(circles, key = Circle::id) { circle ->
                    CircleCard(
                        circle = circle,
                        members = viewModel.members(circle, people),
                        onClick = { onCircleClick(circle) }
                    )
                }
            }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Lavender)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Your dates stay yours. Joining a circle never shares personal dates automatically.",
                        color = Purple,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            item {
                CreateCircleButton(onClick = viewModel::beginCreate)
            }
            item { Spacer(Modifier.height(8.dp)) }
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
}

