package com.example.ui.dating

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.config.AppLanguage
import com.example.core.config.LocalAppStrings
import com.example.core.firebase.PremiumAccessManager
import com.example.data.model.DateInvitation
import com.example.data.model.DatingMatch
import com.example.data.model.DatingProfile
import com.example.data.model.DatingSection
import com.example.data.model.PremiumFeatureId
import com.example.data.model.PrivateUserData
import com.example.data.model.PublicProfile

private data class DatingReportTarget(
    val uid: String,
    val displayName: String,
    val reportSource: String,
    val invitationId: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatingHomeScreen(
    viewModel: DatingViewModel,
    currentUid: String,
    baseProfile: PublicProfile?,
    privateData: PrivateUserData?,
    language: AppLanguage,
    onBack: () -> Unit,
    onOpenChatWithMatch: (DatingMatch) -> Unit,
    onOpenLockedFeature: (PremiumFeatureId) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showFiltersSheet by remember { mutableStateOf(false) }
    var requestTargetProfile by remember { mutableStateOf<DatingProfile?>(null) }
    var inviteTargetMatch by remember { mutableStateOf<DatingMatch?>(null) }
    var acceptSafetyInvitation by remember { mutableStateOf<DateInvitation?>(null) }
    var counterInvitation by remember { mutableStateOf<DateInvitation?>(null) }
    var unmatchTarget by remember { mutableStateOf<DatingMatch?>(null) }
    var blockTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var reportTarget by remember { mutableStateOf<DatingReportTarget?>(null) }
    var showSelfieVerificationDialog by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    LaunchedEffect(currentUid, baseProfile?.updatedAt, privateData?.updatedAt) {
        viewModel.bindUser(currentUid, baseProfile, privateData)
    }

    LaunchedEffect(uiState.feedbackMessage, uiState.errorMessage) {
        val msg = uiState.errorMessage ?: uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = strings.datingHubTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.datingHubSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("dating_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.back
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 8-Section Scrollable Pill Navigation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DatingSectionPill(
                    label = strings.datingTabDiscover,
                    icon = Icons.Filled.Favorite,
                    selected = uiState.selectedSection == DatingSection.DISCOVER,
                    badgeCount = 0,
                    testTag = "dating_tab_discover",
                    onClick = { viewModel.selectSection(DatingSection.DISCOVER) }
                )
                DatingSectionPill(
                    label = strings.datingTabMyLikes,
                    icon = Icons.Filled.ThumbUp,
                    selected = uiState.selectedSection == DatingSection.MY_LIKES,
                    badgeCount = uiState.myLikedProfiles.size,
                    testTag = "dating_tab_my_likes",
                    onClick = { viewModel.selectSection(DatingSection.MY_LIKES) }
                )
                DatingSectionPill(
                    label = strings.datingTabLikedMe,
                    icon = Icons.Filled.FavoriteBorder,
                    selected = uiState.selectedSection == DatingSection.LIKED_ME,
                    badgeCount = if (PremiumAccessManager.checkFeatureAccess(PremiumFeatureId.WHO_LIKED_ME.id)) {
                        uiState.likedMeProfiles.size
                    } else 0,
                    testTag = "dating_tab_liked_me",
                    onClick = {
                        if (PremiumAccessManager.checkFeatureAccess(PremiumFeatureId.WHO_LIKED_ME.id)) {
                            viewModel.selectSection(DatingSection.LIKED_ME)
                        } else {
                            onOpenLockedFeature(PremiumFeatureId.WHO_LIKED_ME)
                        }
                    }
                )
                DatingSectionPill(
                    label = strings.datingTabMatches,
                    icon = Icons.Filled.People,
                    selected = uiState.selectedSection == DatingSection.MATCHES,
                    badgeCount = uiState.activeMatches.size,
                    testTag = "dating_tab_matches",
                    onClick = { viewModel.selectSection(DatingSection.MATCHES) }
                )
                DatingSectionPill(
                    label = strings.datingTabRequests,
                    icon = Icons.Filled.MailOutline,
                    selected = uiState.selectedSection == DatingSection.REQUESTS,
                    badgeCount = uiState.incomingPendingRequests.size,
                    testTag = "dating_tab_requests",
                    onClick = { viewModel.selectSection(DatingSection.REQUESTS) }
                )
                DatingSectionPill(
                    label = strings.datingTabInvitations,
                    icon = Icons.Filled.CalendarMonth,
                    selected = uiState.selectedSection == DatingSection.INVITATIONS,
                    badgeCount = uiState.pendingInvitationsCount,
                    testTag = "dating_tab_invitations",
                    onClick = { viewModel.selectSection(DatingSection.INVITATIONS) }
                )
                DatingSectionPill(
                    label = strings.datingTabPreferences,
                    icon = Icons.Filled.Tune,
                    selected = uiState.selectedSection == DatingSection.PREFERENCES,
                    badgeCount = 0,
                    testTag = "dating_tab_preferences",
                    onClick = { viewModel.selectSection(DatingSection.PREFERENCES) }
                )
                DatingSectionPill(
                    label = strings.datingTabSafety,
                    icon = Icons.Filled.Shield,
                    selected = uiState.selectedSection == DatingSection.SAFETY,
                    badgeCount = 0,
                    testTag = "dating_tab_safety",
                    onClick = { viewModel.selectSection(DatingSection.SAFETY) }
                )
            }

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                AnimatedContent(
                    targetState = uiState.selectedSection,
                    label = "dating_section_content",
                    modifier = Modifier.weight(1f)
                ) { section ->
                    when (section) {
                        DatingSection.DISCOVER -> DatingDiscoverSection(
                            cards = uiState.discoveryCards,
                            ownProfile = uiState.ownDatingProfile,
                            language = language,
                            isBusy = uiState.isBusy,
                            onOpenFilters = {
                                if (PremiumAccessManager.checkFeatureAccess(PremiumFeatureId.ADVANCED_DATING_FILTERS.id)) {
                                    showFiltersSheet = true
                                } else {
                                    onOpenLockedFeature(PremiumFeatureId.ADVANCED_DATING_FILTERS)
                                }
                            },
                            onLike = { viewModel.likeProfile(it) },
                            onPass = { viewModel.passProfile(it) },
                            onSendRequest = { requestTargetProfile = it },
                            onReport = { p ->
                                reportTarget = DatingReportTarget(
                                    uid = p.userId.ifBlank { p.id },
                                    displayName = p.displayName,
                                    reportSource = "DATING_PROFILE"
                                )
                            },
                            onBlock = { p ->
                                blockTarget = (p.userId.ifBlank { p.id }) to p.displayName
                            },
                            onClearPasses = { viewModel.clearPassedProfiles() },
                            onOpenPreferences = { viewModel.selectSection(DatingSection.PREFERENCES) }
                        )

                        DatingSection.MY_LIKES -> DatingMyLikesSection(
                            likedProfiles = uiState.myLikedProfiles,
                            matchedUids = uiState.matchedUidSet,
                            language = language,
                            onUnlike = { viewModel.unlikeProfile(it) }
                        )

                        DatingSection.LIKED_ME -> {
                            if (!PremiumAccessManager.checkFeatureAccess(PremiumFeatureId.WHO_LIKED_ME.id)) {
                                Box(
                                    modifier = Modifier.fillMaxSize().padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    androidx.compose.material3.Button(
                                        onClick = { onOpenLockedFeature(PremiumFeatureId.WHO_LIKED_ME) }
                                    ) {
                                        Text(strings.premiumUpgradeBtn)
                                    }
                                }
                            } else {
                                DatingLikedMeSection(
                                    likedMeProfiles = uiState.likedMeProfiles,
                                    allowVisibility = (uiState.ownDatingProfile?.showIncomingLikesConsent ?: true) &&
                                        (privateData?.allowIncomingLikesVisibility ?: true),
                                    isBusy = uiState.isBusy,
                                    language = language,
                                    onLikeBack = { viewModel.likeProfile(it) },
                                    onPass = { viewModel.passProfile(it) },
                                    onOpenSafetySettings = { viewModel.selectSection(DatingSection.SAFETY) }
                                )
                            }
                        }

                        DatingSection.MATCHES -> DatingMatchesSection(
                            matches = uiState.activeMatches,
                            currentUid = currentUid,
                            isBusy = uiState.isBusy,
                            onStartChat = onOpenChatWithMatch,
                            onInviteOnDate = { inviteTargetMatch = it },
                            onUnmatch = { unmatchTarget = it },
                            onReport = { uid, name ->
                                reportTarget = DatingReportTarget(
                                    uid = uid,
                                    displayName = name,
                                    reportSource = "DATING_PROFILE"
                                )
                            },
                            onBlock = { uid, name -> blockTarget = uid to name }
                        )

                        DatingSection.REQUESTS -> DatingRequestsSection(
                            incomingRequests = uiState.incomingPendingRequests,
                            sentRequests = uiState.sentRequests,
                            isBusy = uiState.isBusy,
                            onRespond = { req, accept -> viewModel.respondToDatingRequest(req, accept) },
                            onCancel = { viewModel.cancelDatingRequest(it) }
                        )

                        DatingSection.INVITATIONS -> DatingInvitationsSection(
                            invitations = uiState.dateInvitations,
                            currentUid = currentUid,
                            language = language,
                            isBusy = uiState.isBusy,
                            onAccept = { acceptSafetyInvitation = it },
                            onReject = { viewModel.rejectDateInvitation(it) },
                            onSuggestAlternative = { counterInvitation = it },
                            onCancel = { viewModel.cancelDateInvitation(it) },
                            onMarkCompleted = { viewModel.markDateCompleted(it) },
                            onReportInvitation = { inv ->
                                reportTarget = DatingReportTarget(
                                    uid = inv.otherParticipantId(currentUid),
                                    displayName = inv.otherDisplayName(currentUid),
                                    reportSource = "DATE_INVITATION",
                                    invitationId = inv.invitationId.ifBlank { inv.id }
                                )
                            }
                        )

                        DatingSection.PREFERENCES -> DatingPreferencesAndProfileSection(
                            ownDatingProfile = uiState.ownDatingProfile,
                            baseProfile = baseProfile,
                            latestVerification = uiState.latestVerification,
                            language = language,
                            isBusy = uiState.isBusy,
                            onSaveProfile = { input, uri ->
                                viewModel.saveDatingProfile(
                                    input = input,
                                    localPhotoUri = uri,
                                    context = context
                                )
                            },
                            onOpenVerificationDialog = { showSelfieVerificationDialog = true }
                        )

                        DatingSection.SAFETY -> DatingSafetySettingsSection(
                            ownProfile = uiState.ownDatingProfile,
                            privateData = privateData,
                            blockedUsers = uiState.blockedUsers,
                            isBusy = uiState.isBusy,
                            onToggleDatingActive = { viewModel.updateSafetySettings(datingActive = it) },
                            onToggleDiscoveryVisible = { viewModel.updateSafetySettings(discoveryEnabled = it) },
                            onToggleAllowRequests = { viewModel.updateSafetySettings(allowDatingRequests = it) },
                            onToggleLikesConsent = { enabled ->
                                viewModel.updateSafetySettings(
                                    showIncomingLikesConsent = enabled,
                                    allowIncomingLikesVisibility = enabled
                                )
                            },
                            onToggleDatingNotifications = {
                                viewModel.updateSafetySettings(datingNotificationsEnabled = it)
                            },
                            onUnblockUser = { viewModel.unblockUser(it) }
                        )
                    }
                }
            }
        }
    }

    // --- Modal Dialogs ---

    uiState.celebrationMatch?.let { match ->
        MatchSuccessDialog(
            match = match,
            currentUid = currentUid,
            ownPhotoUrl = uiState.ownDatingProfile?.profilePhotoUrl ?: baseProfile?.photoUri,
            ownDisplayName = uiState.ownDatingProfile?.displayName ?: baseProfile?.displayName ?: "You",
            onStartChat = {
                viewModel.dismissMatchCelebration()
                onOpenChatWithMatch(it)
            },
            onProposeDate = {
                viewModel.dismissMatchCelebration()
                inviteTargetMatch = it
            },
            onDismiss = { viewModel.dismissMatchCelebration() }
        )
    }

    if (showFiltersSheet) {
        DatingFiltersBottomSheet(
            currentFilters = uiState.filters,
            language = language,
            onApply = { viewModel.updateFilters(it) },
            onReset = { viewModel.resetFilters() },
            onDismiss = { showFiltersSheet = false }
        )
    }

    requestTargetProfile?.let { target ->
        SendDatingRequestDialog(
            targetProfile = target,
            onSend = { intro ->
                viewModel.sendDatingRequest(target, intro)
                requestTargetProfile = null
            },
            onDismiss = { requestTargetProfile = null }
        )
    }

    inviteTargetMatch?.let { match ->
        CreateDateInvitationDialog(
            match = match,
            currentUid = currentUid,
            defaultCity = uiState.ownDatingProfile?.city ?: baseProfile?.city.orEmpty(),
            defaultDistrict = uiState.ownDatingProfile?.district ?: baseProfile?.district ?: "Pune",
            language = language,
            onSend = { input ->
                viewModel.createDateInvitation(input) {
                    inviteTargetMatch = null
                    viewModel.selectSection(DatingSection.INVITATIONS)
                }
            },
            onDismiss = { inviteTargetMatch = null }
        )
    }

    acceptSafetyInvitation?.let { inv ->
        AcceptDateSafetyDialog(
            invitation = inv,
            currentUid = currentUid,
            onConfirmAccept = {
                viewModel.acceptDateInvitation(inv)
                acceptSafetyInvitation = null
            },
            onDismiss = { acceptSafetyInvitation = null }
        )
    }

    counterInvitation?.let { inv ->
        CounterProposalDialog(
            invitation = inv,
            onSubmit = { input ->
                viewModel.proposeAlternativeDate(inv, input) {
                    counterInvitation = null
                }
            },
            onDismiss = { counterInvitation = null }
        )
    }

    unmatchTarget?.let { match ->
        AlertDialog(
            onDismissRequest = { unmatchTarget = null },
            title = { Text(strings.datingUnmatchBtn, fontWeight = FontWeight.Bold) },
            text = { Text(strings.datingUnmatchConfirmBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.unmatchUser(match)
                        unmatchTarget = null
                    }
                ) {
                    Text(strings.datingUnmatchBtn, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { unmatchTarget = null }) { Text(strings.cancel) }
            }
        )
    }

    blockTarget?.let { (uid, name) ->
        AlertDialog(
            onDismissRequest = { blockTarget = null },
            title = { Text("${strings.discoverBlockConfirmTitle} ($name)", fontWeight = FontWeight.Bold) },
            text = { Text(strings.discoverBlockConfirmBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.blockUser(uid, name)
                        blockTarget = null
                    }
                ) {
                    Text(strings.discoverBlockUser, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { blockTarget = null }) { Text(strings.cancel) }
            }
        )
    }

    reportTarget?.let { target ->
        DatingReportDialog(
            targetName = target.displayName,
            language = language,
            onSubmit = { reason, details ->
                viewModel.reportDatingEntity(
                    reportedUid = target.uid,
                    reportedDisplayName = target.displayName,
                    reason = reason,
                    details = details,
                    reportSource = target.reportSource,
                    datingInvitationId = target.invitationId
                )
                reportTarget = null
            },
            onDismiss = { reportTarget = null }
        )
    }

    if (showSelfieVerificationDialog) {
        SelfieVerificationDialog(
            isBusy = uiState.isBusy,
            onSubmitSelfie = { uri ->
                viewModel.submitSelfieVerification(context, uri) {
                    showSelfieVerificationDialog = false
                }
            },
            onDismiss = { showSelfieVerificationDialog = false }
        )
    }
}

@Composable
private fun DatingSectionPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    badgeCount: Int,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (badgeCount > 0) {
                Badge(
                    containerColor = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.secondary,
                    contentColor = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSecondary
                ) {
                    Text(badgeCount.toString())
                }
            }
        }
    }
}
