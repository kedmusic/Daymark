package com.daymark.app.ui.screens.sharing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.daymark.app.model.ShareRequest
import com.daymark.app.ui.theme.Muted

@Composable
fun ApprovalsScreen(
    requests: List<ShareRequest>,
    onApprove: (ShareRequest) -> Unit,
    onDecline: (ShareRequest) -> Unit,
    modifier: Modifier = Modifier
) {
    if (requests.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No requests right now.",
                style = MaterialTheme.typography.bodyLarge,
                color = Muted
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "A little more connected, at your pace.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            items(requests, key = { it.id }) { request ->
                IncomingRequestCard(
                    request = request,
                    onApprove = { onApprove(request) },
                    onDecline = { onDecline(request) }
                )
            }
        }
    }
}
