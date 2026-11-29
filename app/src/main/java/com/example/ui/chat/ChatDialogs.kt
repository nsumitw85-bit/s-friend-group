package com.example.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.core.config.AppConstants
import com.example.core.config.AppLanguage
import com.example.core.config.LocalAppStrings
import com.example.data.model.ContactShareField
import com.example.data.model.ContactShareStatus
import com.example.data.model.ContactSharingRequest
import com.example.data.model.FriendshipPreference
import com.example.data.model.GenderOption
import com.example.data.model.PublicProfile
import com.example.data.model.ReportReason
import com.example.ui.components.MemberAvatar
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmAmber

@Composable
fun FindMemberByIdDialog(
    myDisplayId: String,
    isSearching: Boolean,
    foundMember: PublicProfile?,
    errorMessage: String?,
    busy: Boolean,
    onSearch: (String) -> Unit,
    onStartChat: (PublicProfile) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var queryText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.chatFindByIdTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Badge,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${strings.chatMySfgIdLabel}: $myDisplayId",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                OutlinedTextField(
                    value = queryText,
                    onValueChange = { queryText = it.take(24) },
                    label = { Text(strings.chatFindByIdHint) },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(
                            onClick = { onSearch(queryText) },
                            enabled = !isSearching && queryText.isNotBlank(),
                            modifier = Modifier.testTag("chat_find_id_search_btn")
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = strings.chatFindByIdAction)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_find_id_input"),
                    shape = RoundedCornerShape(14.dp)
                )

                if (isSearching) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (foundMember != null) {
                    val foundUid = foundMember.userId.ifBlank { foundMember.id }
                    val foundDisplayId = foundMember.displayUserId.ifBlank { AppConstants.generateDisplayUserId(foundUid) }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MemberAvatar(
                                    displayName = foundMember.displayName,
                                    photoUri = foundMember.photoUri,
                                    photoVisible = foundMember.photoVisible,
                                    colorIndex = foundMember.avatarColorIndex.toInt(),
                                    size = 46.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${foundMember.displayName}, ${foundMember.age}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${foundMember.cityOrVillage}, ${foundMember.district}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "ID: $foundDisplayId",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Button(
                                onClick = { onStartChat(foundMember) },
                                enabled = !busy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_find_id_start_chat_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(strings.discoverStartChat, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (foundMember == null) {
                Button(
                    onClick = { onSearch(queryText) },
                    enabled = !isSearching && queryText.isNotBlank()
                ) {
                    Text(strings.chatFindByIdAction)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.close) }
        }
    )
}

@Composable
fun ChatReportDialog(
    memberName: String,
    selectedLanguage: AppLanguage,
    busy: Boolean,
    onSubmit: (ReportReason, String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedReason by remember { mutableStateOf(ReportReason.HARASSMENT) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${strings.discoverReportTitle}: $memberName", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReportReason.CHAT_REPORT_REASONS.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReason = reason }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason }
                        )
                        Text(
                            text = reason.label(selectedLanguage.code),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(400) },
                    label = { Text(strings.discoverReportDetailsHint) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_report_details_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedReason, details) },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("chat_report_submit_btn")
            ) {
                Text(strings.discoverSubmitReport)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun MutualConsentContactShareDialog(
    currentUserId: String,
    isPremium: Boolean,
    defaultOwnMobile: String,
    activeRequests: List<ContactSharingRequest>,
    otherName: String,
    busy: Boolean,
    onOpenPremium: () -> Unit,
    onRequestShare: (ContactShareField, String) -> Unit,
    onApproveRequest: (ContactSharingRequest, String) -> Unit,
    onDeclineRequest: (String) -> Unit,
    onRevokeRequest: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedField by remember { mutableStateOf(ContactShareField.MOBILE_NUMBER) }
    var contactInput by remember(defaultOwnMobile) { mutableStateOf(defaultOwnMobile) }

    val latestActive = activeRequests.firstOrNull {
        it.status == ContactShareStatus.APPROVED.code || it.status == ContactShareStatus.PENDING.code
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Shield, contentDescription = null, tint = WarmAmber)
                Spacer(Modifier.width(8.dp))
                Text(strings.chatContactShareTitle, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.chatContactShareMutualNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (latestActive != null) {
                    val reqId = latestActive.requestId.ifBlank { latestActive.id }
                    val isRequester = latestActive.requesterUid == currentUserId
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (latestActive.status == ContactShareStatus.APPROVED.code) {
                                SuccessGreen.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            }
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = when (latestActive.status) {
                                    ContactShareStatus.APPROVED.code -> "Mutual Consent Active (${latestActive.requestedField})"
                                    else -> if (isRequester) "Waiting for $otherName's explicit approval"
                                    else "$otherName requested mutual contact sharing (${latestActive.requestedField})"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )

                            if (latestActive.status == ContactShareStatus.APPROVED.code) {
                                val otherContact = if (isRequester) {
                                    latestActive.recipientSharedContact
                                } else {
                                    latestActive.requesterSharedContact
                                }
                                Text(
                                    text = "$otherName: $otherContact",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SuccessGreen
                                )
                                OutlinedButton(
                                    onClick = { onRevokeRequest(reqId) },
                                    enabled = !busy,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("contact_share_revoke_btn")
                                ) {
                                    Text(strings.chatContactShareRevokeBtn, color = MaterialTheme.colorScheme.error)
                                }
                            } else if (!isRequester) {
                                OutlinedTextField(
                                    value = contactInput,
                                    onValueChange = { contactInput = it.take(120) },
                                    label = {
                                        Text(
                                            if (latestActive.requestedField == ContactShareField.MOBILE_NUMBER.code) {
                                                "Your mobile number to share"
                                            } else {
                                                "Your social handle to share"
                                            }
                                        )
                                    },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onDeclineRequest(reqId) },
                                        enabled = !busy,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(strings.chatContactShareDeclineBtn)
                                    }
                                    Button(
                                        onClick = { onApproveRequest(latestActive, contactInput) },
                                        enabled = !busy && contactInput.isNotBlank(),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("contact_share_approve_btn")
                                    ) {
                                        Text(strings.chatContactShareApproveBtn)
                                    }
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { onRevokeRequest(reqId) },
                                    enabled = !busy,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(strings.cancel)
                                }
                            }
                        }
                    }
                } else if (!isPremium) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WarmAmber.copy(alpha = 0.14f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = WarmAmber)
                                Spacer(Modifier.width(8.dp))
                                Text("Premium Feature", fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = strings.chatContactSharePremiumOnly,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenPremium()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(strings.sectionPremium)
                            }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedField == ContactShareField.MOBILE_NUMBER,
                            onClick = {
                                selectedField = ContactShareField.MOBILE_NUMBER
                                contactInput = defaultOwnMobile
                            },
                            label = { Text("Mobile Number") }
                        )
                        FilterChip(
                            selected = selectedField == ContactShareField.SOCIAL_HANDLE,
                            onClick = {
                                selectedField = ContactShareField.SOCIAL_HANDLE
                                contactInput = ""
                            },
                            label = { Text("Social Handle") }
                        )
                    }
                    OutlinedTextField(
                        value = contactInput,
                        onValueChange = { contactInput = it.take(120) },
                        label = {
                            Text(
                                if (selectedField == ContactShareField.MOBILE_NUMBER) "Your +91 number to share if approved"
                                else "Your Instagram / social handle"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = { onRequestShare(selectedField, contactInput) },
                        enabled = !busy && contactInput.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contact_share_request_btn")
                    ) {
                        Text(strings.chatContactShareRequestBtn)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.close) }
        }
    )
}

@Composable
fun ChatMemberQuickProfileDialog(
    profile: PublicProfile,
    selectedLanguage: AppLanguage,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val uid = profile.userId.ifBlank { profile.id }
    val displayId = profile.displayUserId.ifBlank { AppConstants.generateDisplayUserId(uid) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MemberAvatar(
                    displayName = profile.displayName,
                    photoUri = profile.photoUri,
                    photoVisible = profile.photoVisible,
                    colorIndex = profile.avatarColorIndex.toInt(),
                    size = 54.dp
                )
                Column {
                    Text(
                        text = "${profile.displayName}, ${profile.age}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${profile.cityOrVillage}, ${profile.district}, ${profile.state}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SuccessGreen.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.verified18Badge, style = MaterialTheme.typography.labelSmall, color = SuccessGreen)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "ID: $displayId",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                HorizontalDivider()
                Text(
                    text = "${strings.genderLabel}: ${GenderOption.fromCode(profile.gender).label(selectedLanguage.code)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "${strings.preferenceLabel}: ${FriendshipPreference.fromCode(profile.friendshipPreference).label(selectedLanguage.code)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (profile.bio.isNotBlank()) {
                    Text(
                        text = profile.bio,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.mobilePrivateHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings.close) }
        }
    )
}

@Composable
fun FullScreenImageDialog(
    imageUrl: String,
    caption: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
        ) {
            AsyncImage(
                model = imageUrl,
                contentDescription = caption.ifBlank { "Shared chat image" },
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Close image", tint = Color.White)
            }
            if (caption.isNotBlank()) {
                Text(
                    text = caption,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(16.dp)
                )
            }
        }
    }
}
