package com.example.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.config.LocalAppStrings
import com.example.data.model.NotificationPreferencesDoc

@Composable
fun NotificationSettingsDialog(
    prefs: NotificationPreferencesDoc,
    busy: Boolean,
    onSave: (NotificationPreferencesDoc) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var masterEnabled by remember(prefs) { mutableStateOf(prefs.notificationsEnabled) }
    var hidePreviews by remember(prefs) { mutableStateOf(prefs.hideNotificationPreviews) }
    var friendAlerts by remember(prefs) { mutableStateOf(prefs.friendRequestAlerts) }
    var chatAlerts by remember(prefs) { mutableStateOf(prefs.chatMessageAlerts) }
    var datingAlerts by remember(prefs) { mutableStateOf(prefs.datingAlerts) }
    var matchAlerts by remember(prefs) { mutableStateOf(prefs.matchAlerts) }
    var inviteAlerts by remember(prefs) { mutableStateOf(prefs.dateInvitationAlerts) }
    var profileActivityAlerts by remember(prefs) { mutableStateOf(prefs.profileActivityAlerts) }
    var premiumAlerts by remember(prefs) { mutableStateOf(prefs.premiumAlerts) }
    var securityAlerts by remember(prefs) { mutableStateOf(prefs.securityAlerts) }
    var promotionalAlerts by remember(prefs) { mutableStateOf(prefs.promotionalAlerts) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        masterEnabled = granted
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(strings.settingsNotificationsSection, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PrivacySwitchRow(
                    label = strings.notificationsToggleLabel,
                    checked = masterEnabled,
                    testTag = "notif_master_switch",
                    onCheckedChange = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            masterEnabled = enabled
                        }
                    }
                )
                PrivacySwitchRow(
                    label = strings.hideNotificationPreviewsLabel,
                    checked = hidePreviews,
                    testTag = "notif_hide_preview_switch",
                    onCheckedChange = { hidePreviews = it }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                PrivacySwitchRow(strings.p6.notifFriendRequests, friendAlerts, "notif_friend_switch") { friendAlerts = it }
                PrivacySwitchRow(strings.p6.notifChatMessages, chatAlerts, "notif_chat_switch") { chatAlerts = it }
                PrivacySwitchRow(strings.p6.notifDatingLikesRequests, datingAlerts, "notif_dating_switch") { datingAlerts = it }
                PrivacySwitchRow(strings.p6.notifMutualMatches, matchAlerts, "notif_match_switch") { matchAlerts = it }
                PrivacySwitchRow(strings.p6.notifDateInvitations, inviteAlerts, "notif_invite_switch") { inviteAlerts = it }
                PrivacySwitchRow(strings.p6.notifProfileActivity, profileActivityAlerts, "notif_profile_activity_switch") { profileActivityAlerts = it }
                PrivacySwitchRow(strings.p6.notifPremiumExpiry, premiumAlerts, "notif_premium_switch") { premiumAlerts = it }
                PrivacySwitchRow(strings.p6.notifSecurityAlerts, securityAlerts, "notif_security_switch") { securityAlerts = it }
                PrivacySwitchRow(strings.p6.notifPromotional, promotionalAlerts, "notif_promo_switch") { promotionalAlerts = it }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        prefs.copy(
                            notificationsEnabled = masterEnabled,
                            hideNotificationPreviews = hidePreviews,
                            friendRequestAlerts = friendAlerts,
                            chatMessageAlerts = chatAlerts,
                            datingAlerts = datingAlerts,
                            matchAlerts = matchAlerts,
                            dateInvitationAlerts = inviteAlerts,
                            profileActivityAlerts = profileActivityAlerts,
                            premiumAlerts = premiumAlerts,
                            securityAlerts = securityAlerts,
                            promotionalAlerts = promotionalAlerts
                        )
                    )
                    onDismiss()
                },
                enabled = !busy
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
fun ChatSettingsDialog(
    readReceiptsEnabled: Boolean,
    typingIndicatorsEnabled: Boolean,
    hideNotificationPreviews: Boolean,
    mediaAutoDownloadWifiOnly: Boolean,
    busy: Boolean,
    onSave: (
        readReceipts: Boolean,
        typingIndicators: Boolean,
        hidePreviews: Boolean,
        mediaWifiOnly: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var readReceipts by remember(readReceiptsEnabled) { mutableStateOf(readReceiptsEnabled) }
    var typingIndicators by remember(typingIndicatorsEnabled) { mutableStateOf(typingIndicatorsEnabled) }
    var hidePreviews by remember(hideNotificationPreviews) { mutableStateOf(hideNotificationPreviews) }
    var mediaWifiOnly by remember(mediaAutoDownloadWifiOnly) { mutableStateOf(mediaAutoDownloadWifiOnly) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Chat, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(strings.settingsChatSection, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PrivacySwitchRow(
                    label = strings.p6.chatReadReceiptsLabel,
                    checked = readReceipts,
                    testTag = "chat_read_receipts_switch",
                    onCheckedChange = { readReceipts = it }
                )
                PrivacySwitchRow(
                    label = strings.p6.chatTypingIndicatorLabel,
                    checked = typingIndicators,
                    testTag = "chat_typing_switch",
                    onCheckedChange = { typingIndicators = it }
                )
                PrivacySwitchRow(
                    label = strings.hideNotificationPreviewsLabel,
                    checked = hidePreviews,
                    testTag = "chat_hide_previews_switch",
                    onCheckedChange = { hidePreviews = it }
                )
                PrivacySwitchRow(
                    label = strings.p6.chatWifiMediaOnlyLabel,
                    checked = mediaWifiOnly,
                    testTag = "chat_wifi_media_switch",
                    onCheckedChange = { mediaWifiOnly = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(readReceipts, typingIndicators, hidePreviews, mediaWifiOnly)
                    onDismiss()
                },
                enabled = !busy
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
