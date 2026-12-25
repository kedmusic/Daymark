package com.daymark.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.daymark.app.model.Category
import com.daymark.app.model.Person
import com.daymark.app.ui.theme.Lavender
import com.daymark.app.ui.theme.Line
import com.daymark.app.ui.theme.Muted
import com.daymark.app.ui.theme.Purple
import java.time.LocalDate

@Composable
fun GreetingHeader(
    modifier: Modifier = Modifier,
    greeting: String = "Good Day,",
    userName: String = "Alex",
    pendingRequestCount: Int = 0,
    onRequestsClick: () -> Unit = {}
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = greeting,
                style = MaterialTheme.typography.bodyLarge,
                color = Muted
            )
            Text(
                text = userName,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        }
        IconButton(
            onClick = onRequestsClick,
            modifier = Modifier.size(48.dp)
        ) {
            BadgedBox(
                badge = {
                    if (pendingRequestCount > 0) {
                        Badge { Text(pendingRequestCount.toString()) }
                    }
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Notifications,
                    contentDescription = if (pendingRequestCount > 0) {
                        "Requests, $pendingRequestCount pending"
                    } else {
                        "Requests"
                    },
                    tint = Purple
                )
            }
        }
    }
}

@Composable
fun HeroCard(
    upcomingCount: Int,
    modifier: Modifier = Modifier,
    onPrepareWish: () -> Unit = {},
    onAddEvent: () -> Unit = {}
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hero_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Purple)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "Upcoming Moments",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.8f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$upcomingCount moments coming up",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Never miss a special date with your favorite people.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.9f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPrepareWish,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Purple
                    )
                ) {
                    Text("Prepare wish")
                }
                TextButton(
                    onClick = onAddEvent,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Add event", color = Color.White)
                }
            }
        }
    }
}

@Composable
fun CategoryFilterRow(
    selectedCategory: Category,
    onCategorySelected: (Category) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Category.entries.forEach { category ->
            FilterChip(
                selected = selectedCategory == category,
                onClick = { onCategorySelected(category) },
                label = { Text(category.displayName) },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Purple,
                    selectedLabelColor = Color.White,
                    containerColor = Lavender,
                    labelColor = Purple
                )
            )
        }
    }
}

@Composable
fun EventCard(
    person: Person,
    today: LocalDate,
    onCardClick: () -> Unit,
    onQuickAction: (String) -> Unit,
    onWishClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val days = person.daysUntil(today)
    val isToday = days == 0
    val daysText = if (isToday) "Today!" else "in $days days"

    val containerColor = if (isToday) Lavender else Color.White
    val borderColor = if (isToday) Purple else Line

    Card(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 72.dp)
            .clickable { onCardClick() }
            .testTag(if (isToday) "today_card" else "event_card")
            .semantics(mergeDescendants = true) {
                contentDescription = "${person.name}, ${person.eventTitle}, $daysText"
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Purple.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = person.avatarInitials,
                        style = MaterialTheme.typography.titleMedium,
                        color = Purple,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = person.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (person.isPrivate) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Private event",
                                tint = Muted,
                                modifier = Modifier
                                    .size(16.dp)
                                    .testTag("lock_icon")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${person.eventTitle} • $daysText",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isToday) Purple else Muted,
                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                    )
                    person.sharedBy?.let { sender ->
                        Text(
                            text = "Shared by $sender",
                            style = MaterialTheme.typography.labelSmall,
                            color = Purple
                        )
                    }
                    TextButton(
                        onClick = onWishClick,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .testTag("wish_ready_${person.id}")
                    ) {
                        Text(
                            text = "Wish ready",
                            style = MaterialTheme.typography.labelMedium,
                            color = Muted
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { onQuickAction("Call") },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = "Call ${person.name}",
                            tint = Purple
                        )
                    }
                    IconButton(
                        onClick = { onQuickAction("Message") },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Message,
                            contentDescription = "Message ${person.name}",
                            tint = Purple
                        )
                    }
                }
            }
            if (isToday) {
                Button(
                    onClick = onWishClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                        .height(48.dp)
                        .testTag("wish_button_${person.id}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Purple)
                ) {
                    Text("Wish")
                }
            }
        }
    }
}

@Composable
fun EmptyStateComponent(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "No dates yet. Tap + to add someone.",
            style = MaterialTheme.typography.bodyLarge,
            color = Muted
        )
    }
}
