package com.example.ui.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.config.LocalAppStrings
import com.example.data.model.PrivacyPreferencesDoc
import com.example.data.model.ProfileVisibilityOption
import com.example.data.model.UserBlock
import com.example.ui.theme.SuccessGreen
import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth

@Composable
fun PrivacySettingsDialog(
    prefs: PrivacyPreferencesDoc,
    languageCode: String,
    blockedUsers: List<UserBlock>,
    busy: Boolean,
    onSavePrivacy: (PrivacyPreferencesDoc, Boolean?) -> Unit,
    onOpenBlockedUsers: () -> Unit,
    onRequestDataExport: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var visibility by remember(prefs) { mutableStateOf(prefs.profileVisibility) }
    var onlineVisible by remember(prefs) { mutableStateOf(prefs.onlineStatusVisible) }
    var lastSeenVisible by remember(prefs) { mutableStateOf(prefs.lastSeenVisible) }
    var visitorsVisible by remember(prefs) { mutableStateOf(prefs.profileVisitorsVisible) }
    var incomingLikesVisible by remember(prefs) { mutableStateOf(prefs.allowIncomingLikesVisibility) }
    var datingVisible by remember(prefs) { mutableStateOf(prefs.datingProfileVisible) }
    var locationDiscovery by remember(prefs) { mutableStateOf(prefs.locationDiscoveryEnabled) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        locationDiscovery = granted
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.PrivacyTip, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(strings.settingsPrivacySection, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(strings.p6.privacyProfileVisibilityLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                ProfileVisibilityOption.entries.forEach { option ->
                    FilterChip(
                        selected = visibility == option.code,
                        onClick = { visibility = option.code },
                        label = { Text(option.label(languageCode)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("privacy_visibility_${option.code}")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                PrivacySwitchRow(
                    label = strings.p6.privacyShowOnlineLabel,
                    checked = onlineVisible,
                    testTag = "privacy_online_switch",
                    onCheckedChange = { onlineVisible = it }
                )
                PrivacySwitchRow(
                    label = strings.p6.privacyShowLastSeenLabel,
                    checked = lastSeenVisible,
                    testTag = "privacy_last_seen_switch",
                    onCheckedChange = { lastSeenVisible = it }
                )
                PrivacySwitchRow(
                    label = strings.p6.privacyRecordVisitorsLabel,
                    checked = visitorsVisible,
                    testTag = "privacy_visitors_switch",
                    onCheckedChange = { visitorsVisible = it }
                )
                PrivacySwitchRow(
                    label = strings.p6.privacyIncomingLikesLabel,
                    checked = incomingLikesVisible,
                    testTag = "privacy_likes_switch",
                    onCheckedChange = { incomingLikesVisible = it }
                )
                PrivacySwitchRow(
                    label = strings.p6.privacyDatingVisibleLabel,
                    checked = datingVisible,
                    testTag = "privacy_dating_visible_switch",
                    onCheckedChange = { datingVisible = it }
                )
                PrivacySwitchRow(
                    label = strings.locationDiscoveryLabel,
                    checked = locationDiscovery,
                    testTag = "privacy_location_switch",
                    onCheckedChange = { enabled ->
                        if (enabled) {
                            locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        } else {
                            locationDiscovery = false
                        }
                    }
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SuccessGreen.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = SuccessGreen)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.p6.privacyContactLockedNotice,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenBlockedUsers,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("${strings.settingsBlockedUsersTitle} (${blockedUsers.size})")
                    }
                    OutlinedButton(
                        onClick = onRequestDataExport,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.p6.privacyMyDataBtn)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSavePrivacy(
                        prefs.copy(
                            profileVisibility = visibility,
                            onlineStatusVisible = onlineVisible,
                            lastSeenVisible = lastSeenVisible,
                            profileVisitorsVisible = visitorsVisible,
                            allowIncomingLikesVisibility = incomingLikesVisible,
                            datingProfileVisible = datingVisible,
                            locationDiscoveryEnabled = locationDiscovery
                        ),
                        locationDiscovery
                    )
                    onDismiss()
                },
                enabled = !busy,
                modifier = Modifier.testTag("save_privacy_settings_btn")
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
fun PrivacySwitchRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
fun BlockedUsersDialog(
    blockedUsers: List<UserBlock>,
    busy: Boolean,
    onUnblock: (UserBlock) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
        title = { Text(strings.settingsBlockedUsersTitle, fontWeight = FontWeight.Bold) },
        text = {
            if (blockedUsers.isEmpty()) {
                Text(
                    text = strings.p6.blockedUsersEmpty,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(blockedUsers, key = { it.blockedUid.ifBlank { it.id } }) { block ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = block.blockedDisplayName.ifBlank { "Member (${block.blockedUid.take(6)})" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { onUnblock(block) },
                                    enabled = !busy
                                ) {
                                    Text(strings.p6.unblockBtn)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close)
            }
        }
    )
}

@Composable
fun SecuritySettingsDialog(
    hasEmailPasswordProvider: Boolean,
    mobileVerified: Boolean,
    securityAlertsEnabled: Boolean,
    busy: Boolean,
    onToggleSecurityAlerts: (Boolean) -> Unit,
    onOpenChangePassword: () -> Unit,
    onOpenReportSuspicious: () -> Unit,
    onSignOutCurrentSession: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val activeProviders = remember {
        Firebase.auth.currentUser?.providerData
            ?.mapNotNull { info ->
                when (info.providerId) {
                    PhoneAuthProvider.PROVIDER_ID -> "Phone OTP"
                    GoogleAuthProvider.PROVIDER_ID -> "Google Sign-In"
                    EmailAuthProvider.PROVIDER_ID -> "Email / Password"
                    else -> null
                }
            }
            ?.distinct()
            ?.joinToString(", ")
            ?.ifBlank { "Firebase Auth" }
            ?: "Firebase Auth"
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(strings.settingsSecuritySection, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = if (mobileVerified) SuccessGreen else MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(strings.p6.securityMobileVerificationTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (mobileVerified) strings.otpVerifiedBadge else strings.otpNotVerifiedBadge,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(strings.p6.securityLoginInfoTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${strings.p6.securityAuthProviderPrefix} $activeProviders",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = strings.p6.securityActiveSessionNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                PrivacySwitchRow(
                    label = strings.p6.securityAlertsToggleLabel,
                    checked = securityAlertsEnabled,
                    testTag = "security_alerts_switch",
                    onCheckedChange = onToggleSecurityAlerts
                )

                if (hasEmailPasswordProvider) {
                    OutlinedButton(
                        onClick = onOpenChangePassword,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("security_change_password_btn")
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.settingsChangePasswordTitle)
                    }
                }

                OutlinedButton(
                    onClick = onOpenReportSuspicious,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("security_report_suspicious_btn")
                ) {
                    Icon(Icons.Filled.ReportProblem, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.settingsReportSuspiciousTitle)
                }

                OutlinedButton(
                    onClick = onSignOutCurrentSession,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.p6.securitySignOutSessionBtn)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close)
            }
        }
    )
}

@Composable
fun ChangePasswordDialog(
    busy: Boolean,
    onChangePassword: (currentPassword: String, newPassword: String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var currentPw by remember { mutableStateOf("") }
    var newPw by remember { mutableStateOf("") }
    var confirmPw by remember { mutableStateOf("") }
    val valid = currentPw.length >= 6 && newPw.length >= 8 && newPw == confirmPw

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Key, contentDescription = null) },
        title = { Text(strings.settingsChangePasswordTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = currentPw,
                    onValueChange = { currentPw = it },
                    label = { Text(strings.p6.changePwCurrentLabel) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPw,
                    onValueChange = { newPw = it },
                    label = { Text(strings.p6.changePwNewLabel) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPw,
                    onValueChange = { confirmPw = it },
                    label = { Text(strings.p6.changePwConfirmLabel) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    isError = confirmPw.isNotEmpty() && confirmPw != newPw,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onChangePassword(currentPw, newPw) },
                enabled = !busy && valid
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
