package com.example.ui.dating

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.config.AppLanguage
import com.example.core.config.LocalAppStrings
import com.example.data.model.DateInvitation
import com.example.data.model.DateInvitationStatus
import com.example.data.model.DatingMatch
import com.example.data.model.DatingProfile
import com.example.data.model.DatingRequest
import com.example.data.model.PrivateUserData
import com.example.data.model.UserBlock
import com.example.data.model.VenueCategory
import com.example.ui.components.MemberAvatar

@Composable
fun DatingMatchesSection(
    matches: List<DatingMatch>,
    currentUid: String,
    isBusy: Boolean,
    onStartChat: (DatingMatch) -> Unit,
    onInviteOnDate: (DatingMatch) -> Unit,
    onUnmatch: (DatingMatch) -> Unit,
    onReport: (uid: String, name: String) -> Unit,
    onBlock: (uid: String, name: String) -> Unit
) {
    val strings = LocalAppStrings.current
    if (matches.isEmpty()) {
        DatingEmptyStateCard(
            title = strings.datingTabMatches,
            body = "Mutual matches appear here once both members like each other or accept a Dating Request. From here you can launch Private Chat or send a public-venue Date Invitation."
        )
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(matches, key = { it.matchId.ifBlank { it.id } }) { match ->
            val otherUid = match.otherParticipantId(currentUid)
            val otherName = match.otherName(currentUid)
            val otherAge = match.otherAge(currentUid)
            val otherCity = match.otherCity(currentUid)
            val otherPhoto = match.otherPhoto(currentUid)

            Card(
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dating_match_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MemberAvatar(
                            displayName = otherName,
                            photoUri = otherPhoto,
                            photoVisible = !otherPhoto.isNullOrBlank(),
                            colorIndex = (otherUid.hashCode() and 0x7),
                            size = 58.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$otherName, $otherAge",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (otherCity.isNotBlank()) {
                                Text(
                                    text = "$otherCity, Maharashtra",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { onReport(otherUid, otherName) }) {
                            Icon(Icons.Filled.Flag, contentDescription = strings.discoverReportUser)
                        }
                        IconButton(onClick = { onBlock(otherUid, otherName) }) {
                            Icon(
                                Icons.Filled.Block,
                                contentDescription = strings.discoverBlockUser,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onStartChat(match) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("match_start_chat_button")
                        ) {
                            Icon(Icons.Filled.ChatBubble, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.datingStartPrivateChatBtn, maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = { onInviteOnDate(match) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("match_invite_date_button")
                        ) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.datingInviteOnDateBtn, maxLines = 1)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = { onUnmatch(match) },
                            enabled = !isBusy,
                            modifier = Modifier.testTag("match_unmatch_button")
                        ) {
                            Text(strings.datingUnmatchBtn, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun DatingRequestsSection(
    incomingRequests: List<DatingRequest>,
    sentRequests: List<DatingRequest>,
    isBusy: Boolean,
    onRespond: (DatingRequest, Boolean) -> Unit,
    onCancel: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    if (incomingRequests.isEmpty() && sentRequests.isEmpty()) {
        DatingEmptyStateCard(
            title = strings.datingTabRequests,
            body = "Incoming and sent Dating Requests appear here. Accepting a Dating Request creates a Mutual Match immediately."
        )
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (incomingRequests.isNotEmpty()) {
            item {
                Text(
                    text = "Incoming Requests (${incomingRequests.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            items(incomingRequests, key = { it.requestId.ifBlank { it.id } }) { req ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MemberAvatar(
                                displayName = req.senderDisplayName,
                                photoUri = req.senderPhotoUrl,
                                photoVisible = req.senderPhotoUrl.isNotBlank(),
                                colorIndex = (req.senderUid.hashCode() and 0x7),
                                size = 50.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${req.senderDisplayName}, ${req.senderAge}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (req.senderCity.isNotBlank()) {
                                    Text(
                                        text = "${req.senderCity}, Maharashtra",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (req.introMessage.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = req.introMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onRespond(req, false) },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(strings.datingRejectInvitationBtn)
                            }
                            Button(
                                onClick = { onRespond(req, true) },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("accept_dating_request_button")
                            ) {
                                Text(strings.chatAcceptRequest)
                            }
                        }
                    }
                }
            }
        }

        if (sentRequests.isNotEmpty()) {
            item {
                Text(
                    text = "Sent Requests (${sentRequests.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            items(sentRequests, key = { it.requestId.ifBlank { it.id } }) { req ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${req.receiverDisplayName}, ${req.receiverAge}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Status: ${req.status}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (req.status == "PENDING") {
                            OutlinedButton(
                                onClick = { onCancel(req.requestId.ifBlank { req.id }) },
                                enabled = !isBusy
                            ) {
                                Text(strings.cancel)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun DatingInvitationsSection(
    invitations: List<DateInvitation>,
    currentUid: String,
    language: AppLanguage,
    isBusy: Boolean,
    onAccept: (DateInvitation) -> Unit,
    onReject: (DateInvitation) -> Unit,
    onSuggestAlternative: (DateInvitation) -> Unit,
    onCancel: (DateInvitation) -> Unit,
    onMarkCompleted: (DateInvitation) -> Unit,
    onReportInvitation: (DateInvitation) -> Unit
) {
    val strings = LocalAppStrings.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Filled.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = strings.datingSafetyChecklistTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.datingSafetyChecklistBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (invitations.isEmpty()) {
            item {
                DatingEmptyStateCard(
                    title = strings.datingTabInvitations,
                    body = "No Date Invitations yet. Open My Matches to send a respectful, public-venue Date Invitation."
                )
            }
        } else {
            items(invitations, key = { it.invitationId.ifBlank { it.id } }) { inv ->
                val statusEnum = DateInvitationStatus.fromCode(inv.status)
                val venueEnum = VenueCategory.fromCode(inv.venueCategory)
                val otherName = inv.otherDisplayName(currentUid)
                val awaitingMe = inv.isAwaitingMyResponse(currentUid)

                Card(
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("date_invitation_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = otherName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (inv.senderUid == currentUid) "Sent by you" else "Received invitation",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AssistChip(
                                onClick = {},
                                label = { Text(statusEnum.label(language.code)) }
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${venueEnum.label(language.code)}: ${inv.meetingPlace} (${inv.city}, ${inv.district})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${inv.proposedDate} • ${inv.proposedTime}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        if (inv.message.isNotBlank()) {
                            Text(
                                text = inv.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (inv.status == DateInvitationStatus.COUNTER_PROPOSED.code && inv.counterPlace.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "Alternative Proposal:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${inv.counterPlace} • ${inv.counterDate} at ${inv.counterTime}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (inv.counterNote.isNotBlank()) {
                                        Text(
                                            text = inv.counterNote,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (awaitingMe) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onAccept(inv) },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("invitation_accept_button")
                                ) {
                                    Text(strings.datingAcceptInvitationBtn)
                                }
                                OutlinedButton(
                                    onClick = { onReject(inv) },
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(strings.datingRejectInvitationBtn)
                                }
                            }
                            FilledTonalButton(
                                onClick = { onSuggestAlternative(inv) },
                                enabled = !isBusy,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("invitation_counter_button")
                            ) {
                                Text(strings.datingCounterProposeBtn)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (inv.status == DateInvitationStatus.ACCEPTED.code) {
                                    FilledTonalButton(
                                        onClick = { onMarkCompleted(inv) },
                                        enabled = !isBusy
                                    ) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.datingMarkCompletedBtn)
                                    }
                                }
                                if (inv.status in listOf(
                                        DateInvitationStatus.PENDING.code,
                                        DateInvitationStatus.COUNTER_PROPOSED.code,
                                        DateInvitationStatus.ACCEPTED.code
                                    )
                                ) {
                                    TextButton(
                                        onClick = { onCancel(inv) },
                                        enabled = !isBusy
                                    ) {
                                        Text(strings.datingCancelInvitationBtn, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            IconButton(onClick = { onReportInvitation(inv) }) {
                                Icon(
                                    Icons.Filled.Flag,
                                    contentDescription = strings.discoverReportUser,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun DatingSafetySettingsSection(
    ownProfile: DatingProfile?,
    privateData: PrivateUserData?,
    blockedUsers: List<UserBlock>,
    isBusy: Boolean,
    onToggleDatingActive: (Boolean) -> Unit,
    onToggleDiscoveryVisible: (Boolean) -> Unit,
    onToggleAllowRequests: (Boolean) -> Unit,
    onToggleLikesConsent: (Boolean) -> Unit,
    onToggleDatingNotifications: (Boolean) -> Unit,
    onUnblockUser: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Dating Privacy & Consent Controls",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                SafetySwitchRow(
                    label = strings.datingPauseProfileLabel,
                    checked = ownProfile?.datingActive ?: false,
                    enabled = ownProfile != null && !isBusy,
                    onCheckedChange = onToggleDatingActive
                )
                HorizontalDivider()
                SafetySwitchRow(
                    label = strings.datingDiscoveryVisibleLabel,
                    checked = ownProfile?.discoveryEnabled ?: false,
                    enabled = ownProfile != null && !isBusy,
                    onCheckedChange = onToggleDiscoveryVisible
                )
                HorizontalDivider()
                SafetySwitchRow(
                    label = strings.datingAllowRequestsLabel,
                    checked = ownProfile?.allowDatingRequests ?: true,
                    enabled = ownProfile != null && !isBusy,
                    onCheckedChange = onToggleAllowRequests
                )
                HorizontalDivider()
                SafetySwitchRow(
                    label = strings.datingShowLikesConsentLabel,
                    checked = (ownProfile?.showIncomingLikesConsent ?: true) &&
                        (privateData?.allowIncomingLikesVisibility ?: true),
                    enabled = !isBusy,
                    onCheckedChange = onToggleLikesConsent
                )
                HorizontalDivider()
                SafetySwitchRow(
                    label = strings.datingNotificationsLabel,
                    checked = privateData?.datingNotificationsEnabled ?: true,
                    enabled = !isBusy,
                    onCheckedChange = onToggleDatingNotifications
                )
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = strings.datingSafetyChecklistTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.datingSafetyChecklistBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Blocked Users (${blockedUsers.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (blockedUsers.isEmpty()) {
                    Text(
                        text = "You haven't blocked anyone. Blocked users are instantly hidden from Discover, Dating, Likes, Matches, and Chat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    blockedUsers.forEach { block ->
                        val targetUid = block.blockedUid.ifBlank { block.id }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = block.blockedDisplayName.ifBlank { targetUid.take(12) },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            TextButton(
                                onClick = { onUnblockUser(targetUid) },
                                enabled = !isBusy
                            ) {
                                Text("Unblock")
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SafetySwitchRow(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}
