package com.daymark.app.ui.screens.wishes

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.daymark.app.model.EventType
import com.daymark.app.model.Person
import com.daymark.app.ui.theme.Canvas
import com.daymark.app.ui.theme.Ink
import com.daymark.app.ui.theme.Lavender
import com.daymark.app.ui.theme.Line
import com.daymark.app.ui.theme.Muted
import com.daymark.app.ui.theme.Purple

data class WishTemplate(
    val title: String,
    val text: String
)

fun getWishTemplates(person: Person): List<WishTemplate> {
    val name = person.name
    return if (person.eventType == EventType.ANNIVERSARY) {
        listOf(
            WishTemplate(
                title = "🎉 Warm Anniversary",
                text = "Happy Anniversary, $name! 🥂 Wishing you both another year of endless love, joy, and wonderful memories together!"
            ),
            WishTemplate(
                title = "✨ Short & Sweet",
                text = "Happy Anniversary, $name! Wishing you many more years of happiness!"
            ),
            WishTemplate(
                title = "❤️ Heartfelt Wish",
                text = "Dearest $name, happy anniversary! May your love continue to grow stronger and brighter with every passing day! 🌟"
            )
        )
    } else {
        listOf(
            WishTemplate(
                title = "🎂 Warm Birthday",
                text = "Happy Birthday, $name! 🥳 Wishing you a fantastic day filled with laughter, joy, and all your favorite things!"
            ),
            WishTemplate(
                title = "✨ Short & Sweet",
                text = "Wishing you the happiest of birthdays, $name! Hope your day is as special as you are! 🎉"
            ),
            WishTemplate(
                title = "🌟 Heartfelt Wish",
                text = "Happy Birthday, $name! May this new year bring you great health, boundless happiness, and success in everything you do! 🎁"
            )
        )
    }
}

@Composable
fun WishDialog(
    person: Person,
    onDismiss: () -> Unit,
    onWishCopied: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val templates = remember(person) { getWishTemplates(person) }
    var selectedTemplateIndex by remember { mutableIntStateOf(0) }
    val currentWish = templates[selectedTemplateIndex].text

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Canvas,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Send Wish to ${person.name}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Ink
                    )
                    Text(
                        text = "${person.eventTitle} Wish Templates",
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Muted
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Select a Wish Template:",
                    style = MaterialTheme.typography.labelMedium,
                    color = Ink,
                    fontWeight = FontWeight.SemiBold
                )

                templates.forEachIndexed { index, template ->
                    val isSelected = index == selectedTemplateIndex
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedTemplateIndex = index }
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) Purple else Line,
                                shape = RoundedCornerShape(12.dp)
                            ),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) Lavender else Color.White
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = template.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Purple else Ink
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = template.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = Ink
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(currentWish))
                        onWishCopied("Wish copied to clipboard!")
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Copy")
                }

                Button(
                    onClick = {
                        sendWishViaWhatsApp(context, person.phoneNumber, currentWish)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Purple)
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("WhatsApp")
                }
            }
        }
    )
}

private fun sendWishViaWhatsApp(context: Context, phone: String?, message: String) {
    val cleanPhone = phone?.replace(Regex("[^0-9+]"), "").orEmpty()
    val url = if (cleanPhone.isNotEmpty()) {
        "https://api.whatsapp.com/send?phone=$cleanPhone&text=${Uri.encode(message)}"
    } else {
        "https://api.whatsapp.com/send?text=${Uri.encode(message)}"
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Wish"))
    }
}
