package com.example.ui.premium

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.config.LocalAppStrings
import com.example.core.firebase.PremiumAccessManager
import com.example.data.model.AdminSettings
import com.example.data.model.PremiumFeatureId
import com.example.data.model.PremiumProfileTheme
import com.example.data.model.PublicProfile
import com.example.data.model.SupportTicket
import com.example.ui.theme.WarmAmber

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PremiumCustomizationDialog(
    profile: PublicProfile,
    adminSettings: AdminSettings,
    languageCode: String,
    busy: Boolean,
    onSave: (themeId: String, tags: List<String>, existingUrls: List<String>, newUris: List<Uri>) -> Unit,
    onUpgradeToPremium: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    if (!PremiumAccessManager.checkFeatureAccess(PremiumFeatureId.PROFILE_CUSTOMIZATION.id)) {
        PremiumLockedDialog(
            featureId = PremiumFeatureId.PROFILE_CUSTOMIZATION,
            adminSettings = adminSettings,
            onUpgradeToPremium = onUpgradeToPremium,
            onDismiss = onDismiss
        )
        return
    }

    var selectedThemeId by remember { mutableStateOf(profile.profileThemeId.ifBlank { "CLASSIC" }) }
    val tags = remember {
        mutableStateListOf<String>().apply { addAll(profile.profileTags) }
    }
    var newTagInput by remember { mutableStateOf("") }
    val existingUrls = remember {
        mutableStateListOf<String>().apply { addAll(profile.additionalPhotoUrls) }
    }
    val newUris = remember { mutableStateListOf<Uri>() }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && (existingUrls.size + newUris.size) < 5) {
            newUris.add(uri)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Filled.Palette, contentDescription = null, tint = WarmAmber)
        },
        title = {
            Text(strings.premiumCustomizationTitle, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(strings.p6.profileThemeStyleLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PremiumProfileTheme.entries.forEach { theme ->
                        FilterChip(
                            selected = selectedThemeId == theme.id,
                            onClick = { selectedThemeId = theme.id },
                            label = { Text(theme.label(languageCode)) }
                        )
                    }
                }

                Text(strings.p6.profileHighlightTagsLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = newTagInput,
                        onValueChange = { newTagInput = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text(strings.p6.tagPlaceholder) }
                    )
                    OutlinedButton(
                        onClick = {
                            val clean = newTagInput.trim().take(24)
                            if (clean.isNotBlank() && tags.size < 8 && clean !in tags) {
                                tags.add(clean)
                                newTagInput = ""
                            }
                        }
                    ) {
                        Text(strings.p6.addBtn)
                    }
                }
                if (tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tags.forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(tag, style = MaterialTheme.typography.labelSmall)
                                    Spacer(Modifier.width(4.dp))
                                    IconButton(
                                        onClick = { tags.remove(tag) },
                                        modifier = Modifier.size(18.dp)
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = "Remove $tag", modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = String.format(java.util.Locale.getDefault(), strings.p6.additionalGalleryLabel, existingUrls.size + newUris.size),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = {
                        galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = (existingUrls.size + newUris.size) < 5,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.p6.addGalleryPhotoBtn)
                }

                if (existingUrls.isNotEmpty() || newUris.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(existingUrls, key = { it }) { url ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                AsyncImage(
                                    model = url,
                                    contentDescription = strings.p6.galleryPhotosLabel,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                TextButton(onClick = { existingUrls.remove(url) }) {
                                    Text(strings.p6.removeBtn, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        items(newUris, key = { it.toString() }) { uri ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = strings.p6.galleryPhotosLabel,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                TextButton(onClick = { newUris.remove(uri) }) {
                                    Text(strings.p6.removeBtn, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(selectedThemeId, tags.toList(), existingUrls.toList(), newUris.toList())
                },
                enabled = !busy,
                modifier = Modifier.testTag("save_premium_customization_btn")
            ) {
                Text(strings.saveChanges)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
fun PremiumSupportDialog(
    tickets: List<SupportTicket>,
    adminSettings: AdminSettings,
    busy: Boolean,
    onSubmitTicket: (category: String, subject: String, message: String) -> Unit,
    onUpgradeToPremium: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    if (!PremiumAccessManager.checkFeatureAccess(PremiumFeatureId.PREMIUM_SUPPORT.id)) {
        PremiumLockedDialog(
            featureId = PremiumFeatureId.PREMIUM_SUPPORT,
            adminSettings = adminSettings,
            onUpgradeToPremium = onUpgradeToPremium,
            onDismiss = onDismiss
        )
        return
    }

    var category by remember { mutableStateOf("PREMIUM_PRIORITY") }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.SupportAgent, contentDescription = null, tint = WarmAmber) },
        title = { Text(strings.premiumSupportTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "PREMIUM_PRIORITY" to strings.p6.prioritySupportLabel,
                        "BILLING" to strings.p6.priorityBillingLabel,
                        "SAFETY" to strings.p6.prioritySafetyLabel
                    ).forEach { (cat, label) ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(strings.p6.ticketSubjectLabel) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(strings.p6.priorityTicketMessageLabel) },
                    minLines = 3,
                    maxLines = 4
                )
                val priorityTickets = tickets.filter { it.priority == "HIGH" }
                if (priorityTickets.isNotEmpty()) {
                    Text(strings.p6.yourPriorityTicketsLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 150.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(priorityTickets, key = { it.id.ifBlank { it.ticketId } }) { t ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("${t.subject} • ${t.status}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                    Text(t.message, style = MaterialTheme.typography.bodySmall)
                                    if (t.adminReply.isNotBlank()) {
                                        Text(
                                            text = "${strings.p6.adminReplyPrefix} ${t.adminReply}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmitTicket(category, subject, message) },
                enabled = !busy && subject.trim().length >= 3 && message.trim().length >= 5,
                modifier = Modifier.testTag("submit_premium_support_btn")
            ) {
                Text(strings.p6.submitPriorityTicketBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close)
            }
        }
    )
}
