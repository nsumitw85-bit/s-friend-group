package com.example.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.config.AppLanguage
import com.example.core.config.LocalAppStrings
import com.example.core.firebase.PremiumAccessManager
import com.example.data.model.AdminSettings
import com.example.data.model.DistanceFilterOption
import com.example.data.model.FriendshipPreference
import com.example.data.model.PremiumFeatureId
import com.example.data.model.PrivateUserData
import com.example.data.model.ProfileVisibilityOption
import com.example.data.model.PublicProfile
import com.example.data.model.SupportTicket
import com.example.data.model.ThemeModePreference
import com.example.ui.components.LanguageSelectorRow
import com.example.ui.components.MaharashtraDistrictPickerSheet
import com.example.ui.components.PolicyModalDialog
import com.example.ui.premium.PremiumBadgeChip
import com.example.ui.premium.PremiumSupportDialog
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmAmber
import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.auth
import java.util.Locale

@Composable
fun SettingsHomeScreen(
    profile: PublicProfile,
    privateData: PrivateUserData?,
    adminSettings: AdminSettings,
    selectedLanguage: AppLanguage,
    selectedTheme: ThemeModePreference,
    settingsViewModel: SettingsViewModel,
    supportTickets: List<SupportTicket>,
    supportBusy: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeChange: (ThemeModePreference) -> Unit,
    onUpdateDistrict: (String) -> Unit,
    onSyncNotificationSummary: (enabled: Boolean, hidePreviews: Boolean) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenLockedFeature: (PremiumFeatureId) -> Unit,
    onOpenDatingPreferences: () -> Unit,
    onSubmitSupportTicket: (isPremium: Boolean, category: String, subject: String, message: String) -> Unit,
    onDeactivateAccount: () -> Unit,
    onDeleteAccount: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val snackbarHostState = remember { SnackbarHostState() }

    val userSettings by settingsViewModel.userSettingsState.collectAsStateWithLifecycle()
    val privacyPrefs by settingsViewModel.privacyPreferencesState.collectAsStateWithLifecycle()
    val notificationPrefs by settingsViewModel.notificationPreferencesState.collectAsStateWithLifecycle()
    val blockedUsers by settingsViewModel.blockedUsersState.collectAsStateWithLifecycle()
    val settingsBusy by settingsViewModel.busy.collectAsStateWithLifecycle()
    val banner by settingsViewModel.banner.collectAsStateWithLifecycle()
    val dataSummary by settingsViewModel.dataExportSummary.collectAsStateWithLifecycle()
    val isPremium by PremiumAccessManager.isPremiumFlow.collectAsStateWithLifecycle()

    LaunchedEffect(banner) {
        val msg = banner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        settingsViewModel.clearBanner()
    }

    var showAccountDetailsDialog by remember { mutableStateOf(false) }
    var showChangeMobileInfoDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showBlockedDialog by remember { mutableStateOf(false) }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showChatDialog by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showHelpDialogWithCategory by remember { mutableStateOf<String?>(null) }
    var showPrioritySupportDialog by remember { mutableStateOf(false) }
    var activeLegalModal by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showDeactivateConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val hasEmailProvider = remember {
        Firebase.auth.currentUser?.providerData?.any {
            it.providerId == EmailAuthProvider.PROVIDER_ID
        } ?: false
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.sectionSettings,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (isPremium) {
                        PremiumBadgeChip(label = strings.premiumBadgeLabel)
                    }
                }
            }

            // 1. Account Settings Card
            item {
                SettingsSectionCard(title = strings.settingsAccountSection) {
                    SettingsNavRow(
                        icon = Icons.Filled.AccountCircle,
                        title = String.format(Locale.getDefault(), strings.p6.settingsEditProfileTitle, profile.displayName),
                        subtitle = "${strings.p6.settingsMemberIdPrefix} ${profile.displayUserId.ifBlank { profile.internalUserId }}",
                        testTag = "settings_edit_profile_row",
                        onClick = onOpenProfile
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    SettingsNavRow(
                        icon = Icons.Filled.Badge,
                        title = strings.p6.settingsAccountDetailsTitle,
                        subtitle = strings.p6.settingsAccountDetailsSub,
                        testTag = "settings_account_details_row",
                        onClick = { showAccountDetailsDialog = true }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    SettingsNavRow(
                        icon = Icons.Filled.WorkspacePremium,
                        title = strings.premiumPlanName,
                        subtitle = if (isPremium) {
                            "${strings.premiumActiveLabel} • ${PremiumAccessManager.remainingDays()} ${strings.p6.daysLeftSuffix}"
                        } else {
                            "${strings.premiumFreePlanLabel} • ${String.format(Locale.getDefault(), strings.p6.settingsUpgradePrompt, adminSettings.premiumPriceInr, adminSettings.premiumDurationDays)}"
                        },
                        tint = WarmAmber,
                        testTag = "settings_premium_row",
                        onClick = onOpenPremium
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    SettingsNavRow(
                        icon = Icons.Filled.PauseCircle,
                        title = strings.deactivateAccount,
                        subtitle = strings.p6.settingsDeactivateSub,
                        testTag = "settings_deactivate_row",
                        onClick = { showDeactivateConfirm = true }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    SettingsNavRow(
                        icon = Icons.Filled.DeleteForever,
                        title = strings.deleteAccount,
                        subtitle = strings.p6.settingsDeleteSub,
                        tint = MaterialTheme.colorScheme.error,
                        testTag = "settings_delete_account_row",
                        onClick = { showDeleteConfirm = true }
                    )
                }
            }

            // 2. Language Settings Card (1. English Default, 2. Marathi, 3. Hindi)
            item {
                SettingsSectionCard(title = strings.settingsLanguageSection) {
                    Text(
                        text = strings.p6.settingsLanguageNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    LanguageSelectorRow(
                        selected = selectedLanguage,
                        onSelect = { lang ->
                            onLanguageChange(lang)
                            settingsViewModel.saveLanguage(lang)
                        }
                    )
                }
            }

            // 3. Theme Settings Card (System Default, Light Mode, Dark Mode)
            item {
                SettingsSectionCard(title = strings.settingsThemeSection) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ThemeModePreference.SYSTEM to strings.themeSystem,
                            ThemeModePreference.LIGHT to strings.themeLight,
                            ThemeModePreference.DARK to strings.themeDark
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = selectedTheme == mode,
                                onClick = {
                                    onThemeChange(mode)
                                    settingsViewModel.saveTheme(mode)
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("theme_chip_${mode.code}")
                            )
                        }
                    }
                }
            }

            // 4. Privacy, Security, Notifications, Chat, Dating & Location Controls
            item {
                SettingsSectionCard(title = strings.p6.settingsControlsHeader) {
                    val visibilityLabel = ProfileVisibilityOption.fromCode(privacyPrefs.profileVisibility).label(selectedLanguage.code)
                    SettingsNavRow(
                        icon = Icons.Filled.PrivacyTip,
                        title = strings.settingsPrivacySection,
                        subtitle = String.format(Locale.getDefault(), strings.p6.settingsPrivacySubTemplate, visibilityLabel, blockedUsers.size),
                        testTag = "settings_privacy_row",
                        onClick = { showPrivacyDialog = true }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    SettingsNavRow(
                        icon = Icons.Filled.Shield,
                        title = strings.settingsSecuritySection,
                        subtitle = strings.p6.settingsSecuritySub,
                        testTag = "settings_security_row",
                        onClick = { showSecurityDialog = true }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    SettingsNavRow(
                        icon = Icons.Filled.Notifications,
                        title = strings.settingsNotificationsSection,
                        subtitle = if (notificationPrefs.notificationsEnabled) strings.p6.settingsNotificationsEnabledSub else strings.p6.settingsNotificationsPausedSub,
                        testTag = "settings_notifications_row",
                        onClick = { showNotificationsDialog = true }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    SettingsNavRow(
                        icon = Icons.Filled.Chat,
                        title = strings.settingsChatSection,
                        subtitle = strings.p6.settingsChatSub,
                        testTag = "settings_chat_row",
                        onClick = { showChatDialog = true }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    SettingsNavRow(
                        icon = Icons.Filled.Favorite,
                        title = strings.settingsDatingSection,
                        subtitle = strings.p6.settingsDatingSub,
                        testTag = "settings_dating_prefs_row",
                        onClick = onOpenDatingPreferences
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    SettingsNavRow(
                        icon = Icons.Filled.LocationOn,
                        title = strings.settingsLocationSection,
                        subtitle = "${strings.p6.settingsLocationCurrentPrefix} ${profile.district}, ${profile.state}",
                        testTag = "settings_location_row",
                        onClick = { showLocationDialog = true }
                    )
                }
            }

            // 5. Help & Support
            item {
                SettingsSectionCard(title = strings.settingsHelpSupportSection) {
                    SettingsNavRow(
                        icon = Icons.Filled.Help,
                        title = strings.p6.settingsHelpFaqTitle,
                        subtitle = strings.p6.settingsHelpFaqSub,
                        testTag = "settings_help_row",
                        onClick = { showHelpDialogWithCategory = "GENERAL_HELP" }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    SettingsNavRow(
                        icon = Icons.Filled.WorkspacePremium,
                        title = strings.premiumSupportTitle,
                        subtitle = if (isPremium) {
                            strings.p6.settingsPriorityQueueUnlocked
                        } else {
                            String.format(Locale.getDefault(), strings.p6.settingsPriorityQueueLocked, adminSettings.premiumPriceInr, adminSettings.premiumDurationDays)
                        },
                        tint = WarmAmber,
                        testTag = "settings_premium_support_row",
                        onClick = {
                            if (PremiumAccessManager.checkFeatureAccess(PremiumFeatureId.PREMIUM_SUPPORT.id)) {
                                showPrioritySupportDialog = true
                            } else {
                                onOpenLockedFeature(PremiumFeatureId.PREMIUM_SUPPORT)
                            }
                        }
                    )
                }
            }

            // 6. About & Legal
            item {
                SettingsSectionCard(title = strings.settingsAboutLegalSection) {
                    LegalRow(strings.p6.settingsAboutAppRow, "settings_about_row") {
                        activeLegalModal = strings.p6.settingsAboutAppRow to strings.p6.legalAboutBody
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    LegalRow(strings.privacyTitle, "settings_privacy_policy_row") {
                        activeLegalModal = strings.privacyTitle to strings.privacyContent
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    LegalRow(strings.termsTitle, "settings_terms_row") {
                        activeLegalModal = strings.termsTitle to strings.termsContent
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    LegalRow(strings.p6.settingsCommunityGuidelinesRow, "settings_community_guidelines_row") {
                        activeLegalModal = strings.p6.settingsCommunityGuidelinesRow to strings.p6.legalCommunityBody
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    LegalRow(strings.p6.settingsSafetyGuidelinesRow, "settings_safety_guidelines_row") {
                        activeLegalModal = strings.p6.settingsSafetyGuidelinesRow to strings.p6.legalSafetyBody
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    LegalRow(strings.p6.settingsSubscriptionTermsRow, "settings_refund_policy_row") {
                        activeLegalModal = strings.p6.settingsSubscriptionTermsRow to strings.p6.legalSubscriptionBody
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    LegalRow(strings.p6.settingsContactInfoRow, "settings_contact_info_row") {
                        activeLegalModal = strings.p6.settingsContactInfoRow to strings.p6.legalContactBody
                    }
                }
            }

            // 7. Logout Button
            item {
                Button(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("settings_sign_out_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.signOut, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showAccountDetailsDialog) {
        AccountOverviewDialog(
            profile = profile,
            privateData = privateData,
            languageCode = selectedLanguage.code,
            onOpenProfile = {
                showAccountDetailsDialog = false
                onOpenProfile()
            },
            onOpenDatingPreferences = {
                showAccountDetailsDialog = false
                onOpenDatingPreferences()
            },
            onOpenChangeMobile = {
                showAccountDetailsDialog = false
                showChangeMobileInfoDialog = true
            },
            onDismiss = { showAccountDetailsDialog = false }
        )
    }

    if (showChangeMobileInfoDialog) {
        AlertDialog(
            onDismissRequest = { showChangeMobileInfoDialog = false },
            icon = { Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(strings.p6.settingsChangeMobileTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.p6.settingsChangeMobileNote, style = MaterialTheme.typography.bodySmall) },
            confirmButton = {
                Button(onClick = {
                    showChangeMobileInfoDialog = false
                    showHelpDialogWithCategory = "ACCOUNT_HELP"
                }) {
                    Text(strings.settingsHelpSupportSection)
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangeMobileInfoDialog = false }) {
                    Text(strings.close)
                }
            }
        )
    }

    if (showPrivacyDialog) {
        PrivacySettingsDialog(
            prefs = privacyPrefs,
            languageCode = selectedLanguage.code,
            blockedUsers = blockedUsers,
            busy = settingsBusy,
            onSavePrivacy = { updated, gps ->
                settingsViewModel.savePrivacy(updated, gps)
            },
            onOpenBlockedUsers = { showBlockedDialog = true },
            onRequestDataExport = { settingsViewModel.generateAccountDataSummary() },
            onDismiss = { showPrivacyDialog = false }
        )
    }

    if (showBlockedDialog) {
        BlockedUsersDialog(
            blockedUsers = blockedUsers,
            busy = settingsBusy,
            onUnblock = { block ->
                settingsViewModel.unblockUser(block.blockedUid, block.blockedDisplayName)
            },
            onDismiss = { showBlockedDialog = false }
        )
    }

    if (showSecurityDialog) {
        SecuritySettingsDialog(
            hasEmailPasswordProvider = hasEmailProvider,
            mobileVerified = privateData?.mobileVerified ?: false,
            securityAlertsEnabled = userSettings.securityAlertsEnabled,
            busy = settingsBusy,
            onToggleSecurityAlerts = { enabled ->
                settingsViewModel.saveChatAndSecuritySettings(
                    languageCode = selectedLanguage.code,
                    themeMode = selectedTheme.code,
                    readReceiptsEnabled = userSettings.readReceiptsEnabled,
                    typingIndicatorsEnabled = userSettings.typingIndicatorsEnabled,
                    mediaAutoDownloadWifiOnly = userSettings.mediaAutoDownloadWifiOnly,
                    securityAlertsEnabled = enabled
                )
            },
            onOpenChangePassword = {
                showSecurityDialog = false
                showChangePasswordDialog = true
            },
            onOpenReportSuspicious = {
                showSecurityDialog = false
                showHelpDialogWithCategory = "SUSPICIOUS_ACTIVITY"
            },
            onSignOutCurrentSession = {
                showSecurityDialog = false
                onSignOut()
            },
            onDismiss = { showSecurityDialog = false }
        )
    }

    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            busy = settingsBusy,
            onChangePassword = { currentPw, newPw ->
                settingsViewModel.changePassword(currentPw, newPw) {
                    showChangePasswordDialog = false
                }
            },
            onDismiss = { showChangePasswordDialog = false }
        )
    }

    if (showNotificationsDialog) {
        NotificationSettingsDialog(
            prefs = notificationPrefs,
            busy = settingsBusy,
            onSave = { updated ->
                settingsViewModel.saveNotifications(updated)
                onSyncNotificationSummary(updated.notificationsEnabled, updated.hideNotificationPreviews)
            },
            onDismiss = { showNotificationsDialog = false }
        )
    }

    if (showChatDialog) {
        ChatSettingsDialog(
            readReceiptsEnabled = userSettings.readReceiptsEnabled,
            typingIndicatorsEnabled = userSettings.typingIndicatorsEnabled,
            hideNotificationPreviews = notificationPrefs.hideNotificationPreviews,
            mediaAutoDownloadWifiOnly = userSettings.mediaAutoDownloadWifiOnly,
            busy = settingsBusy,
            onSave = { readReceipts, typing, hidePreviews, wifiOnly ->
                settingsViewModel.saveChatAndSecuritySettings(
                    languageCode = selectedLanguage.code,
                    themeMode = selectedTheme.code,
                    readReceiptsEnabled = readReceipts,
                    typingIndicatorsEnabled = typing,
                    mediaAutoDownloadWifiOnly = wifiOnly,
                    securityAlertsEnabled = userSettings.securityAlertsEnabled
                )
                settingsViewModel.saveNotifications(
                    notificationPrefs.copy(hideNotificationPreviews = hidePreviews)
                )
                onSyncNotificationSummary(notificationPrefs.notificationsEnabled, hidePreviews)
            },
            onDismiss = { showChatDialog = false }
        )
    }

    if (showLocationDialog) {
        LocationSettingsDialog(
            profile = profile,
            privateData = privateData,
            languageCode = selectedLanguage.code,
            busy = settingsBusy,
            onSaveLocation = { district, city, village, distanceKm, discoveryEnabled, gpsGranted ->
                settingsViewModel.saveLocationSettings(
                    district = district,
                    city = city,
                    village = village,
                    preferredDistanceKm = distanceKm,
                    locationDiscoveryEnabled = discoveryEnabled,
                    gpsConsentGranted = gpsGranted
                )
                if (district != profile.district) {
                    onUpdateDistrict(district)
                }
                showLocationDialog = false
            },
            onDismiss = { showLocationDialog = false }
        )
    }

    showHelpDialogWithCategory?.let { initialCat ->
        HelpAndSupportDialog(
            tickets = supportTickets,
            initialCategory = initialCat,
            busy = supportBusy,
            onSubmitTicket = { cat, subj, msg ->
                onSubmitSupportTicket(false, cat, subj, msg)
            },
            onOpenPrioritySupport = {
                showHelpDialogWithCategory = null
                if (PremiumAccessManager.checkFeatureAccess(PremiumFeatureId.PREMIUM_SUPPORT.id)) {
                    showPrioritySupportDialog = true
                } else {
                    onOpenLockedFeature(PremiumFeatureId.PREMIUM_SUPPORT)
                }
            },
            onDismiss = { showHelpDialogWithCategory = null }
        )
    }

    if (showPrioritySupportDialog) {
        PremiumSupportDialog(
            tickets = supportTickets,
            adminSettings = adminSettings,
            busy = supportBusy,
            onSubmitTicket = { cat, subj, msg ->
                onSubmitSupportTicket(true, cat, subj, msg)
            },
            onUpgradeToPremium = {
                showPrioritySupportDialog = false
                onOpenPremium()
            },
            onDismiss = { showPrioritySupportDialog = false }
        )
    }

    dataSummary?.let { summaryText ->
        AlertDialog(
            onDismissRequest = { settingsViewModel.clearDataExportSummary() },
            icon = { Icon(Icons.Filled.Info, contentDescription = null) },
            title = { Text(strings.settingsDataSummaryTitle, fontWeight = FontWeight.Bold) },
            text = { Text(summaryText, style = MaterialTheme.typography.bodySmall) },
            confirmButton = {
                TextButton(onClick = { settingsViewModel.clearDataExportSummary() }) {
                    Text(strings.close)
                }
            }
        )
    }

    activeLegalModal?.let { (title, body) ->
        PolicyModalDialog(
            title = title,
            body = body,
            onDismiss = { activeLegalModal = null }
        )
    }

    if (showDeactivateConfirm) {
        AlertDialog(
            onDismissRequest = { showDeactivateConfirm = false },
            title = { Text(strings.deactivateAccount, fontWeight = FontWeight.Bold) },
            text = {
                Text(strings.p6.deactivateDialogBody)
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeactivateConfirm = false
                        onDeactivateAccount()
                    }
                ) {
                    Text(strings.deactivateAccount)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeactivateConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteAccount, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error) },
            text = { Text(strings.deleteAccountConfirm) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(strings.deleteAccount)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun AccountOverviewDialog(
    profile: PublicProfile,
    privateData: PrivateUserData?,
    languageCode: String,
    onOpenProfile: () -> Unit,
    onOpenDatingPreferences: () -> Unit,
    onOpenChangeMobile: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val verified = privateData?.mobileVerified ?: false
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.AccountCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(strings.p6.settingsAccountDetailsTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AccountDetailRow(strings.fullNameLabel, privateData?.fullName?.ifBlank { profile.displayName } ?: profile.displayName)
                AccountDetailRow(strings.displayNameLabel, profile.displayName)
                AccountDetailRow(strings.chatMySfgIdLabel, profile.displayUserId.ifBlank { profile.internalUserId })
                AccountDetailRow(strings.dobLabel, privateData?.dateOfBirth?.ifBlank { "—" } ?: "—")
                AccountDetailRow(strings.occupationLabel, privateData?.occupation?.ifBlank { "—" } ?: "—")
                AccountDetailRow(
                    strings.p6.settingsMobileVerifyStatusLabel,
                    if (verified) strings.otpVerifiedBadge else strings.otpNotVerifiedBadge
                )
                AccountDetailRow(
                    strings.p6.accountStatusLabel,
                    privateData?.accountStatus?.ifBlank { "ACTIVE" } ?: "ACTIVE"
                )
                AccountDetailRow(
                    strings.p6.settingsFriendshipPrefTitle,
                    FriendshipPreference.fromCode(profile.friendshipPreference).label(languageCode)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                OutlinedButton(
                    onClick = onOpenProfile,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.p6.settingsManagePhotosTitle)
                }
                OutlinedButton(
                    onClick = onOpenDatingPreferences,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.p6.settingsDatingMgmtTitle)
                }
                OutlinedButton(
                    onClick = onOpenChangeMobile,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.p6.settingsChangeMobileTitle)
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
private fun AccountDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LocationSettingsDialog(
    profile: PublicProfile,
    privateData: PrivateUserData?,
    languageCode: String,
    busy: Boolean,
    onSaveLocation: (
        district: String,
        city: String,
        village: String,
        distanceKm: Int,
        discoveryEnabled: Boolean,
        gpsGranted: Boolean?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var district by remember(profile) { mutableStateOf(profile.district.ifBlank { "Pune" }) }
    var city by remember(profile) { mutableStateOf(profile.city.ifBlank { profile.district }) }
    var village by remember(profile) { mutableStateOf(profile.village) }
    var discoveryEnabled by remember(profile) { mutableStateOf(profile.locationDiscoveryEnabled) }
    var selectedDistanceKm by remember(privateData) {
        mutableIntStateOf((privateData?.preferredDistanceKm ?: 50L).toInt())
    }
    var gpsGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var showDistrictSheet by remember { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        gpsGranted = granted
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(strings.settingsLocationSection, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (gpsGranted) SuccessGreen.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = strings.p6.locationPermissionStatusLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (gpsGranted) strings.p6.locationPermissionGranted else strings.p6.locationPermissionManualOnly,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (gpsGranted) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!gpsGranted) {
                            OutlinedButton(
                                onClick = { locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(strings.p6.locationGrantPermissionBtn)
                            }
                        }
                    }
                }

                PrivacySwitchRow(
                    label = strings.locationDiscoveryLabel,
                    checked = discoveryEnabled,
                    testTag = "location_dialog_discovery_switch",
                    onCheckedChange = { discoveryEnabled = it }
                )

                OutlinedButton(
                    onClick = { showDistrictSheet = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("location_dialog_district_btn")
                ) {
                    Text("${strings.p6.locationSelectDistrictBtn}: $district")
                }

                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it.take(60) },
                    label = { Text(strings.p6.locationCityInputLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = village,
                    onValueChange = { village = it.take(60) },
                    label = { Text(strings.p6.locationVillageInputLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = strings.p6.locationMaxDistanceLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DistanceFilterOption.entries.forEach { option ->
                        val kmValue = option.radiusKm
                        FilterChip(
                            selected = selectedDistanceKm == kmValue,
                            onClick = { selectedDistanceKm = kmValue },
                            label = { Text(option.label(languageCode)) }
                        )
                    }
                }

                Text(
                    text = strings.p6.locationApproxVisibilityNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveLocation(
                        district,
                        city,
                        village,
                        selectedDistanceKm,
                        discoveryEnabled,
                        gpsGranted
                    )
                },
                enabled = !busy,
                modifier = Modifier.testTag("save_location_settings_btn")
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

    if (showDistrictSheet) {
        MaharashtraDistrictPickerSheet(
            selectedDistrict = district,
            onSelect = { district = it },
            onDismiss = { showDistrictSheet = false }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = tint.copy(alpha = 0.12f),
            modifier = Modifier.size(38.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LegalRow(
    title: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.GppGood, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(text = title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
