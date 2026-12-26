package com.daymark.app.ui.screens.sharing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.daymark.app.model.Person
import com.daymark.app.model.ShareCircle
import com.daymark.app.model.ShareRequest
import com.daymark.app.model.ShareStatus
import com.daymark.app.data.FakeData
import com.daymark.app.ui.theme.Coral
import com.daymark.app.ui.theme.Green
import com.daymark.app.ui.theme.Lavender
import com.daymark.app.ui.theme.Line
import com.daymark.app.ui.theme.Muted
import com.daymark.app.ui.theme.Purple
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CirclePicker(
    circles: List<ShareCircle>,
    selectedCircleId: String,
    onCircleSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = circles.firstOrNull { it.id == selectedCircleId }
    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(
                text = selected?.name ?: "Choose a circle",
                modifier = Modifier.weight(1f),
                color = Purple
            )
            Text("⌄", color = Purple)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(Color.White)
        ) {
            circles.forEach { circle ->
                DropdownMenuItem(
                    text = { Text(circle.name) },
                    onClick = {
                        onCircleSelected(circle.id)
                        expanded = false
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                )
            }
        }
    }
}

@Composable
fun OutgoingDateCard(
    person: Person,
    status: ShareStatus?,
    selected: Boolean,
    onToggle: () -> Unit,
    onStopSharing: () -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleStatus = if (person.isPrivate) null else status
    val visibleSelection = !person.isPrivate && selected
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InitialsBadge(person.avatarInitials)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        person.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${person.eventTitle} · ${monthDay(person.eventMonth, person.eventDay)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Muted
                        )
                        if (person.isPrivate) {
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Personal date",
                                tint = Muted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Switch(
                    checked = visibleSelection,
                    onCheckedChange = { onToggle() },
                    enabled = !person.isPrivate &&
                        (visibleStatus == null || visibleStatus !in activeStatuses),
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                )
            }

            if (person.isPrivate) {
                Text(
                    text = "Personal dates can't be shared.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    modifier = Modifier.padding(start = 60.dp, top = 4.dp)
                )
            } else if (visibleStatus != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusChip(visibleStatus)
                    if (visibleStatus == ShareStatus.APPROVED || visibleStatus == ShareStatus.PENDING) {
                        TextButton(
                            onClick = onStopSharing,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text("Stop sharing", color = Muted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatusChip(status: ShareStatus, modifier: Modifier = Modifier) {
    val (backgroundColor, foregroundColor) = when (status) {
        ShareStatus.PENDING -> Lavender to Muted
        ShareStatus.APPROVED -> Color(0xFFE7F5EF) to Green
        ShareStatus.DECLINED -> Color(0xFFFFECE8) to Coral
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = backgroundColor
    ) {
        Text(
            text = status.label,
            color = foregroundColor,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun IncomingRequestCard(
    request: ShareRequest,
    onApprove: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, Line)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialsBadge(request.senderInitials)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        request.senderName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "wants to share their ${request.eventType.lowercase()} with you in ${circleName(request.circleId)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Muted
                    )
                    Text(
                        monthDay(request.eventMonth, request.eventDay),
                        style = MaterialTheme.typography.labelLarge,
                        color = Purple
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onApprove,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Purple)
                ) {
                    Text("Approve")
                }
                OutlinedButton(
                    onClick = onDecline,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Line)
                ) {
                    Text("Decline", color = Coral)
                }
            }
        }
    }
}

@Composable
private fun InitialsBadge(initials: String) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Lavender),
        contentAlignment = Alignment.Center
    ) {
        Text(initials, color = Purple, fontWeight = FontWeight.Bold)
    }
}

private fun monthDay(month: Int, day: Int): String =
    "${Month.of(month).getDisplayName(TextStyle.SHORT, Locale.getDefault())} $day"

private fun circleName(circleId: String): String =
    FakeData.circles.firstOrNull { it.id == circleId }?.name ?: "your circle"

private val activeStatuses = setOf(ShareStatus.PENDING, ShareStatus.APPROVED)
