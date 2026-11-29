package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.config.AppLanguage
import com.example.core.config.LocalAppStrings
import com.example.core.config.SettingsPrefsStore
import com.example.core.config.stringsFor
import com.example.core.firebase.FcmTokenHelper
import com.example.core.firebase.PremiumAccessManager
import com.example.core.firebase.authStateFlow
import com.example.core.firebase.deleteAuthAccountAndSignOut
import com.example.core.firebase.isAuthorizedAdmin
import com.example.core.firebase.performSignOut
import com.example.data.model.AdminSettings
import com.example.data.model.DatingSection
import com.example.data.model.PremiumFeatureId
import com.example.data.model.PublicProfile
import com.example.data.model.ThemeModePreference
import com.example.data.model.UiState
import com.example.data.repository.ChatRepository
import com.example.data.repository.DatingRepository
import com.example.data.repository.PremiumRepository
import com.example.data.repository.SFriendRepository
import com.example.data.repository.SettingsRepository
import com.example.features.massage.navigation.MassageNavigationHost
import com.example.features.payment.history.PaymentHistoryScreen
import com.example.features.payment.repository.PaymentRepository
import com.example.features.payment.viewmodel.PaymentViewModel
import com.example.ui.admin.AdminFoundationScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.chat.ChatInboxScreen
import com.example.ui.chat.ChatRoomScreen
import com.example.ui.dashboard.DashboardModuleRoute
import com.example.ui.dashboard.HomeDashboardScreen
import com.example.ui.dating.DatingHomeScreen
import com.example.ui.dating.DatingViewModel
import com.example.ui.discover.DiscoverFriendsScreen
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.premium.PremiumCustomizationDialog
import com.example.ui.premium.PremiumLockedScreen
import com.example.ui.premium.PremiumMembershipScreen
import com.example.ui.premium.PremiumUpgradeScreen
import com.example.ui.premium.PremiumViewModel
import com.example.ui.premium.ProfileVisitorsScreen
import com.example.ui.premium.WhoLikedMeScreen
import com.example.ui.profile.ProfileScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.settings.SettingsHomeScreen
import com.example.ui.settings.SettingsViewModel
import com.example.ui.theme.SFriendGroupTheme
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private const val ROUTE_DISCOVER = "tab_discover"
private const val ROUTE_CHAT = "tab_chat"
private const val ROUTE_CHAT_ROOM = "chat_room/{conversationId}/{otherUid}"
private const val ROUTE_HOME = "tab_home"
private const val ROUTE_PROFILE = "tab_profile"
private const val ROUTE_NOTIFICATIONS = "tab_notifications"
private const val ROUTE_SETTINGS = "tab_settings"
private const val ROUTE_ADMIN = "tab_admin"
private const val ROUTE_WHO_LIKED_ME = "who_liked_me"
private const val ROUTE_PROFILE_VISITORS = "profile_visitors"
private const val ROUTE_PREMIUM_LOCKED = "premium_locked/{featureId}"
private const val ROUTE_PREMIUM_UPGRADE = "premium_upgrade"
private const val ROUTE_PAYMENT_HISTORY = "payment_history"

private fun chatRoomRoute(conversationId: String, otherUid: String): String =
    "chat_room/$conversationId/$otherUid"

private fun premiumLockedRoute(featureId: PremiumFeatureId): String =
    "premium_locked/${featureId.id}"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SFriendGroupAppRoot()
        }
    }
}

@Composable
fun SFriendGroupAppRoot() {
    val auth = Firebase.auth
    val context = LocalContext.current
    val prefsStore = remember(context) { SettingsPrefsStore(context) }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    var selectedLanguage by remember { mutableStateOf(prefsStore.getLanguage()) }
    var themePreference by remember { mutableStateOf(prefsStore.getThemeMode()) }

    val systemDark = isSystemInDarkTheme()
    val useDarkTheme = when (themePreference) {
        ThemeModePreference.SYSTEM -> systemDark
        ThemeModePreference.LIGHT -> false
        ThemeModePreference.DARK -> true
    }

    CompositionLocalProvider(LocalAppStrings provides stringsFor(selectedLanguage)) {
        SFriendGroupTheme(darkTheme = useDarkTheme) {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    selectedLanguage = selectedLanguage,
                    onLanguageChange = { lang ->
                        selectedLanguage = lang
                        prefsStore.setLanguage(lang)
                    },
                    onAuthSuccess = {}
                )
            } else {
                val uid = user.uid
                val isAdmin = user.isAuthorizedAdmin()
                key(uid) {
                    AuthenticatedShell(
                        currentUserId = uid,
                        initialDisplayName = user.displayName.orEmpty(),
                        verifiedPhoneNumber = user.phoneNumber,
                        isAdmin = isAdmin,
                        selectedLanguage = selectedLanguage,
                        themePreference = themePreference,
                        useDarkTheme = useDarkTheme,
                        onLanguageChange = { lang ->
                            selectedLanguage = lang
                            prefsStore.setLanguage(lang)
                        },
                        onThemePreferenceChange = { mode ->
                            themePreference = mode
                            prefsStore.setThemeMode(mode)
                        }
                    )
                }
            }
        }
    }
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String,
    val badgeCount: Int = 0
)

@Composable
private fun AuthenticatedShell(
    currentUserId: String,
    initialDisplayName: String,
    verifiedPhoneNumber: String?,
    isAdmin: Boolean,
    selectedLanguage: AppLanguage,
    themePreference: ThemeModePreference,
    useDarkTheme: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemePreferenceChange: (ThemeModePreference) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val db = remember(currentUserId) {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }

    val chatRepository = remember(currentUserId, db) { ChatRepository(db) }
    val datingRepository = remember(currentUserId, db) { DatingRepository(db) }
    val premiumRepository = remember(currentUserId, db) { PremiumRepository(db) }
    val paymentRepository = remember(currentUserId, premiumRepository) { PaymentRepository(premiumRepository) }
    val settingsRepository = remember(currentUserId, db) { SettingsRepository(db) }

    val datingViewModel: DatingViewModel = viewModel(
        key = "dating_$currentUserId",
        factory = DatingViewModel.Factory(datingRepository)
    )

    val premiumViewModel: PremiumViewModel = viewModel(
        key = "premium_$currentUserId",
        factory = PremiumViewModel.Factory(premiumRepository, currentUserId, isAdmin)
    )

    val paymentViewModel: PaymentViewModel = viewModel(
        key = "payment_$currentUserId",
        factory = PaymentViewModel.Factory(paymentRepository, currentUserId, isAdmin)
    )

    val settingsViewModel: SettingsViewModel = viewModel(
        key = "settings_$currentUserId",
        factory = SettingsViewModel.Factory(
            repository = settingsRepository,
            prefsStore = SettingsPrefsStore(context),
            uid = currentUserId
        )
    )

    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val mainDb = FirebaseFirestore.getInstance(databaseId)
                MainViewModel(
                    repository = SFriendRepository(mainDb),
                    chatRepository = ChatRepository(mainDb),
                    currentUserId = currentUserId,
                    isAdmin = isAdmin
                )
            }
        }
    )

    val profileState by viewModel.ownProfileState.collectAsStateWithLifecycle()
    val privateDataState by viewModel.privateDataState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val unreadChatCount by viewModel.unreadChatCountState.collectAsStateWithLifecycle()
    val adminSettingsState by viewModel.adminSettingsState.collectAsStateWithLifecycle()
    val auditLogsState by viewModel.adminAuditLogsState.collectAsStateWithLifecycle()
    val allProfilesState by viewModel.adminAllProfilesState.collectAsStateWithLifecycle()
    val safetyReportsState by viewModel.adminSafetyReportsState.collectAsStateWithLifecycle()
    val adminDatingProfilesState by viewModel.adminDatingProfilesState.collectAsStateWithLifecycle()
    val adminDatingMatchesState by viewModel.adminDatingMatchesState.collectAsStateWithLifecycle()
    val adminDateInvitationsState by viewModel.adminDateInvitationsState.collectAsStateWithLifecycle()
    val adminVerificationRequestsState by viewModel.adminVerificationRequestsState.collectAsStateWithLifecycle()
    val inspectedReportChat by viewModel.inspectedReportChatMessages.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val banner by viewModel.banner.collectAsStateWithLifecycle()

    val isPremiumState by premiumViewModel.isPremiumState.collectAsStateWithLifecycle()
    val adminPaymentRequests by premiumViewModel.adminPaymentRequestsState.collectAsStateWithLifecycle()
    val adminSubscriptions by paymentViewModel.adminSubscriptionsState.collectAsStateWithLifecycle()
    val adminPaymentAuditLogs by paymentViewModel.adminPaymentAuditLogsState.collectAsStateWithLifecycle()
    val adminPaymentAnalyticsReport by paymentViewModel.adminAnalyticsReportState.collectAsStateWithLifecycle()
    val adminUserMobileMap by paymentViewModel.adminUserMobileMapState.collectAsStateWithLifecycle()
    val adminSupportTickets by premiumViewModel.adminSupportTicketsState.collectAsStateWithLifecycle()
    val ownSupportTickets by premiumViewModel.ownSupportTicketsState.collectAsStateWithLifecycle()
    val premiumBusy by premiumViewModel.busy.collectAsStateWithLifecycle()
    val paymentBusy by paymentViewModel.busy.collectAsStateWithLifecycle()
    val premiumBanner by premiumViewModel.banner.collectAsStateWithLifecycle()
    val paymentBanner by paymentViewModel.banner.collectAsStateWithLifecycle()
    val privacyPreferences by settingsViewModel.privacyPreferencesState.collectAsStateWithLifecycle()

    LaunchedEffect(banner) {
        banner?.let {
            snackbarHostState.showSnackbar(it.message)
            viewModel.clearBanner()
        }
    }

    LaunchedEffect(premiumBanner) {
        premiumBanner?.let {
            snackbarHostState.showSnackbar(it)
            premiumViewModel.clearBanner()
        }
    }

    LaunchedEffect(paymentBanner) {
        paymentBanner?.let {
            snackbarHostState.showSnackbar(it)
            paymentViewModel.clearBanner()
        }
    }

    // Sync FCM device token for private chat notifications
    LaunchedEffect(currentUserId) {
        FcmTokenHelper.syncCurrentFcmToken(context)
    }

    // Bind PremiumAccessManager singleton to Firestore premium_entitlements/{uid}
    val privateData = (privateDataState as? UiState.Success)?.data
    DisposableEffect(currentUserId, privateData?.accountStatus) {
        PremiumAccessManager.bindUser(
            db = db,
            uid = currentUserId,
            isAccountSuspended = privateData?.accountStatus == "SUSPENDED"
        )
        onDispose {}
    }

    LaunchedEffect(currentUserId) {
        premiumViewModel.refreshEntitlementAndCheckReminders(
            context = context,
            db = db,
            notificationsEnabled = privateData?.notificationsEnabled ?: true
        )
    }

    // Sync saved user language & theme preferences once loaded from Firestore
    LaunchedEffect(privateData?.languageCode, privateData?.themeMode) {
        privateData?.languageCode?.takeIf { it.isNotBlank() }?.let { onLanguageChange(AppLanguage.fromCode(it)) }
        privateData?.themeMode?.takeIf { it.isNotBlank() }?.let { onThemePreferenceChange(ThemeModePreference.fromCode(it)) }
    }

    when (val state = profileState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.checkingProfileMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = state.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }

        is UiState.Success -> {
            val profile = state.data
            if (profile == null) {
                OnboardingScreen(
                    initialName = initialDisplayName,
                    verifiedPhoneNumber = verifiedPhoneNumber,
                    selectedLanguage = selectedLanguage,
                    onLanguageChange = onLanguageChange,
                    busy = busy,
                    errorMessage = banner?.takeIf { it.isError }?.message,
                    onSubmit = { input -> viewModel.registerProfile(input) },
                    onSignOut = {
                        PremiumAccessManager.clear()
                        performSignOut(context, scope)
                    }
                )
            } else {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route
                var showProfileCustomizationDialog by remember { mutableStateOf(false) }

                // Track online/offline presence respecting user's onlineStatusVisible privacy preference
                DisposableEffect(lifecycleOwner, currentUserId, profile.onlineStatusVisible) {
                    scope.launch {
                        chatRepository.updateOwnPresence(
                            online = true,
                            onlineStatusVisible = profile.onlineStatusVisible
                        )
                    }
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> scope.launch {
                                chatRepository.updateOwnPresence(
                                    online = true,
                                    onlineStatusVisible = profile.onlineStatusVisible
                                )
                            }
                            Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> scope.launch {
                                chatRepository.updateOwnPresence(
                                    online = false,
                                    onlineStatusVisible = profile.onlineStatusVisible
                                )
                            }
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        scope.launch {
                            chatRepository.updateOwnPresence(
                                online = false,
                                onlineStatusVisible = profile.onlineStatusVisible
                            )
                        }
                    }
                }

                val openChatForMember: (PublicProfile) -> Unit = { targetProfile ->
                    val targetUid = targetProfile.userId.ifBlank { targetProfile.id }
                    scope.launch {
                        val result = chatRepository.openOrCreateConversation(profile, targetProfile)
                        result.fold(
                            onSuccess = { conv ->
                                val cid = conv.id
                                if (cid.isNotBlank() && targetUid.isNotBlank()) {
                                    navController.navigate(chatRoomRoute(cid, targetUid)) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onFailure = { error ->
                                snackbarHostState.showSnackbar(
                                    error.localizedMessage ?: "Unable to start private chat with this member."
                                )
                            }
                        )
                    }
                }

                val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
                val unreadCount = notifications.count { !it.read }
                val adminSettings = (adminSettingsState as? UiState.Success)?.data ?: AdminSettings()
                val auditLogs = (auditLogsState as? UiState.Success)?.data.orEmpty()
                val allProfiles = (allProfilesState as? UiState.Success)?.data.orEmpty()
                val safetyReports = (safetyReportsState as? UiState.Success)?.data.orEmpty()
                val adminDatingProfiles = (adminDatingProfilesState as? UiState.Success)?.data.orEmpty()
                val adminDatingMatches = (adminDatingMatchesState as? UiState.Success)?.data.orEmpty()
                val adminDateInvitations = (adminDateInvitationsState as? UiState.Success)?.data.orEmpty()
                val adminVerificationRequests = (adminVerificationRequestsState as? UiState.Success)?.data.orEmpty()

                val openLockedFeature: (PremiumFeatureId) -> Unit = { feature ->
                    navController.navigate(premiumLockedRoute(feature)) {
                        launchSingleTop = true
                    }
                }
                val openWhoLikedMe: () -> Unit = {
                    if (PremiumAccessManager.checkFeatureAccess(PremiumFeatureId.WHO_LIKED_ME.id)) {
                        navController.navigate(ROUTE_WHO_LIKED_ME) { launchSingleTop = true }
                    } else {
                        openLockedFeature(PremiumFeatureId.WHO_LIKED_ME)
                    }
                }
                val openVisitors: () -> Unit = {
                    if (PremiumAccessManager.checkFeatureAccess(PremiumFeatureId.PROFILE_VISITORS.id)) {
                        navController.navigate(ROUTE_PROFILE_VISITORS) { launchSingleTop = true }
                    } else {
                        openLockedFeature(PremiumFeatureId.PROFILE_VISITORS)
                    }
                }
                val openUnlockedFeature: (PremiumFeatureId) -> Unit = { feature ->
                    when (feature) {
                        PremiumFeatureId.WHO_LIKED_ME -> openWhoLikedMe()
                        PremiumFeatureId.PROFILE_VISITORS -> openVisitors()
                        PremiumFeatureId.ADVANCED_FRIEND_SEARCH,
                        PremiumFeatureId.PRIORITY_DISCOVERY -> navController.navigate(ROUTE_DISCOVER) { launchSingleTop = true }
                        PremiumFeatureId.ADVANCED_DATING_FILTERS -> navController.navigate(DashboardModuleRoute.DATING.route) { launchSingleTop = true }
                        PremiumFeatureId.ADDITIONAL_PHOTOS,
                        PremiumFeatureId.PROFILE_CUSTOMIZATION -> showProfileCustomizationDialog = true
                        PremiumFeatureId.CONTACT_SHARING_REQUEST -> navController.navigate(ROUTE_CHAT) { launchSingleTop = true }
                        PremiumFeatureId.PREMIUM_SUPPORT -> navController.navigate(ROUTE_SETTINGS) { launchSingleTop = true }
                        PremiumFeatureId.PREMIUM_BADGE -> navController.navigate(ROUTE_PROFILE) { launchSingleTop = true }
                    }
                }

                val tabs = buildList {
                    add(BottomNavTab(ROUTE_DISCOVER, strings.navDiscover, Icons.Filled.Explore, "nav_tab_discover"))
                    add(
                        BottomNavTab(
                            ROUTE_CHAT,
                            strings.navChat,
                            Icons.Filled.ChatBubble,
                            "nav_tab_chat",
                            badgeCount = unreadChatCount
                        )
                    )
                    add(BottomNavTab(ROUTE_PROFILE, strings.navProfile, Icons.Filled.Person, "nav_tab_profile"))
                    add(BottomNavTab(ROUTE_HOME, strings.navHome, Icons.Filled.Home, "nav_tab_home"))
                    add(BottomNavTab(ROUTE_SETTINGS, strings.navSettings, Icons.Filled.Settings, "nav_tab_settings"))
                }

                val showBottomBar = tabs.any { it.route == currentRoute }

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (showBottomBar) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                tabs.forEach { tab ->
                                    NavigationBarItem(
                                        selected = currentRoute == tab.route,
                                        onClick = {
                                            navController.navigate(tab.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = {
                                            if (tab.badgeCount > 0) {
                                                BadgedBox(badge = { Badge { Text(tab.badgeCount.toString()) } }) {
                                                    Icon(tab.icon, contentDescription = tab.label)
                                                }
                                            } else {
                                                Icon(tab.icon, contentDescription = tab.label)
                                            }
                                        },
                                        label = { Text(tab.label, maxLines = 1) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DISCOVER,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        composable(ROUTE_DISCOVER) {
                            DiscoverFriendsScreen(
                                currentProfile = profile,
                                privateData = privateData,
                                selectedLanguage = selectedLanguage,
                                isTopLevelTab = true,
                                onBack = {
                                    navController.navigate(ROUTE_HOME) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenChatForMember = openChatForMember,
                                onOpenPremium = {
                                    navController.navigate(DashboardModuleRoute.PREMIUM.route) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenLockedFeature = openLockedFeature,
                                onMemberViewed = { targetUid ->
                                    premiumViewModel.recordProfileVisit(
                                        visitorProfile = profile,
                                        targetUid = targetUid,
                                        visitorAllowsVisitorTracking = privacyPreferences.profileVisitorsVisible
                                    )
                                }
                            )
                        }

                        composable(ROUTE_CHAT) {
                            ChatInboxScreen(
                                currentProfile = profile,
                                onOpenConversation = { cid, otherUid ->
                                    navController.navigate(chatRoomRoute(cid, otherUid)) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToDiscover = {
                                    navController.navigate(ROUTE_DISCOVER) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable(DashboardModuleRoute.CHAT.route) {
                            ChatInboxScreen(
                                currentProfile = profile,
                                onOpenConversation = { cid, otherUid ->
                                    navController.navigate(chatRoomRoute(cid, otherUid)) {
                                        launchSingleTop = true
                                    }
                                },
                                onNavigateToDiscover = {
                                    navController.navigate(ROUTE_DISCOVER) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable(
                            route = ROUTE_CHAT_ROOM,
                            arguments = listOf(
                                navArgument("conversationId") { type = NavType.StringType },
                                navArgument("otherUid") { type = NavType.StringType }
                            )
                        ) { entry ->
                            val cid = entry.arguments?.getString("conversationId").orEmpty()
                            val otherUid = entry.arguments?.getString("otherUid").orEmpty()
                            ChatRoomScreen(
                                conversationId = cid,
                                otherUserId = otherUid,
                                currentProfile = profile,
                                privateData = privateData,
                                selectedLanguage = selectedLanguage,
                                onBack = { navController.popBackStack() },
                                onOpenPremium = {
                                    navController.navigate(DashboardModuleRoute.PREMIUM.route) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenLockedFeature = openLockedFeature
                            )
                        }

                        composable(ROUTE_HOME) {
                            HomeDashboardScreen(
                                profile = profile,
                                adminSettings = adminSettings,
                                unreadNotifications = unreadCount,
                                unreadChatCount = unreadChatCount,
                                selectedLanguage = selectedLanguage,
                                isDarkTheme = useDarkTheme,
                                isAdmin = isAdmin,
                                onLanguageChange = { lang ->
                                    onLanguageChange(lang)
                                    viewModel.updatePreferences(languageCode = lang.code)
                                },
                                onToggleTheme = {
                                    val next = if (useDarkTheme) ThemeModePreference.LIGHT else ThemeModePreference.DARK
                                    onThemePreferenceChange(next)
                                    viewModel.updatePreferences(themeMode = next.code)
                                },
                                onNavigate = { module ->
                                    val target = if (module == DashboardModuleRoute.CHAT) ROUTE_CHAT else module.route
                                    navController.navigate(target) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable(ROUTE_PROFILE) {
                            ProfileScreen(
                                profile = profile,
                                privateData = privateData,
                                selectedLanguage = selectedLanguage,
                                busy = busy,
                                isPremium = isPremiumState,
                                adminSettings = adminSettings,
                                onOpenPremium = {
                                    navController.navigate(DashboardModuleRoute.PREMIUM.route) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenLockedFeature = openLockedFeature,
                                onOpenWhoLikedMe = openWhoLikedMe,
                                onOpenVisitors = openVisitors,
                                onOpenCustomizationDialog = { showProfileCustomizationDialog = true },
                                onSaveProfile = { editInput, onSaved ->
                                    viewModel.updateProfile(editInput, onSaved)
                                },
                                onSignOut = {
                                    scope.launch {
                                        chatRepository.updateOwnPresence(online = false, onlineStatusVisible = false)
                                    }
                                    PremiumAccessManager.clear()
                                    performSignOut(context, scope)
                                },
                                onDeactivateAccount = {
                                    viewModel.deactivateAccount {
                                        PremiumAccessManager.clear()
                                        performSignOut(context, scope)
                                    }
                                },
                                onDeleteAccount = {
                                    viewModel.deleteAccount(privateData?.mobileHash) {
                                        PremiumAccessManager.clear()
                                        deleteAuthAccountAndSignOut(context = context, scope = scope)
                                    }
                                }
                            )
                        }

                        composable(ROUTE_NOTIFICATIONS) {
                            NotificationsScreen(
                                notifications = notifications,
                                onMarkRead = { id -> viewModel.markNotificationRead(id) },
                                onMarkAllRead = { viewModel.markAllNotificationsRead(notifications) }
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            SettingsHomeScreen(
                                profile = profile,
                                privateData = privateData,
                                adminSettings = adminSettings,
                                selectedLanguage = selectedLanguage,
                                selectedTheme = themePreference,
                                settingsViewModel = settingsViewModel,
                                supportTickets = ownSupportTickets,
                                supportBusy = premiumBusy,
                                onLanguageChange = { lang ->
                                    onLanguageChange(lang)
                                    settingsViewModel.saveLanguage(lang)
                                },
                                onThemeChange = { mode ->
                                    onThemePreferenceChange(mode)
                                    settingsViewModel.saveTheme(mode)
                                },
                                onUpdateDistrict = { district ->
                                    viewModel.updateDistrict(district)
                                },
                                onSyncNotificationSummary = { enabled, hidePreviews ->
                                    viewModel.updatePreferences(
                                        notificationsEnabled = enabled,
                                        hideNotificationPreviews = hidePreviews
                                    )
                                },
                                onOpenProfile = {
                                    navController.navigate(ROUTE_PROFILE) { launchSingleTop = true }
                                },
                                onOpenPremium = {
                                    navController.navigate(DashboardModuleRoute.PREMIUM.route) { launchSingleTop = true }
                                },
                                onOpenLockedFeature = openLockedFeature,
                                onOpenDatingPreferences = {
                                    datingViewModel.selectSection(DatingSection.PREFERENCES)
                                    navController.navigate(DashboardModuleRoute.DATING.route) {
                                        launchSingleTop = true
                                    }
                                },
                                onSubmitSupportTicket = { isPrem, category, subject, message ->
                                    premiumViewModel.submitSupportTicket(
                                        currentProfile = profile,
                                        isPremiumTicket = isPrem,
                                        category = category,
                                        subject = subject,
                                        message = message
                                    )
                                },
                                onDeactivateAccount = {
                                    viewModel.deactivateAccount {
                                        PremiumAccessManager.clear()
                                        performSignOut(context, scope)
                                    }
                                },
                                onDeleteAccount = {
                                    viewModel.deleteAccount(privateData?.mobileHash) {
                                        PremiumAccessManager.clear()
                                        deleteAuthAccountAndSignOut(context = context, scope = scope)
                                    }
                                },
                                onSignOut = {
                                    scope.launch {
                                        chatRepository.updateOwnPresence(online = false, onlineStatusVisible = false)
                                    }
                                    PremiumAccessManager.clear()
                                    performSignOut(context, scope)
                                }
                            )
                        }

                        if (isAdmin) {
                            composable(ROUTE_ADMIN) {
                                AdminFoundationScreen(
                                    adminSettings = adminSettings,
                                    allProfiles = allProfiles,
                                    auditLogs = auditLogs,
                                    safetyReports = safetyReports,
                                    datingProfiles = adminDatingProfiles,
                                    datingMatches = adminDatingMatches,
                                    dateInvitations = adminDateInvitations,
                                    verificationRequests = adminVerificationRequests,
                                    paymentRequests = adminPaymentRequests,
                                    adminSubscriptions = adminSubscriptions,
                                    paymentAuditLogs = adminPaymentAuditLogs,
                                    paymentAnalyticsReport = adminPaymentAnalyticsReport,
                                    mobileByUid = adminUserMobileMap,
                                    supportTickets = adminSupportTickets,
                                    inspectedReportChat = inspectedReportChat,
                                    busy = busy || premiumBusy || paymentBusy,
                                    onSaveSettings = { price, days, payEnabled, mhOnly, label, note, upiId, qrUrl, newQrUri, onSaved ->
                                        viewModel.saveAdminSettings(
                                            premiumPriceInr = price,
                                            premiumDurationDays = days,
                                            paymentRequestsEnabled = payEnabled,
                                            maharashtraOnlyEnforced = mhOnly,
                                            phonePeDisplayLabel = label,
                                            phonePeQrNote = note,
                                            phonePeUpiId = upiId,
                                            phonePeQrImageUrl = qrUrl,
                                            newQrImageUri = newQrUri,
                                            context = context,
                                            onSaved = onSaved
                                        )
                                    },
                                    onInspectReportedChat = { cid ->
                                        viewModel.inspectReportedConversation(cid)
                                    },
                                    onDismissInspectedChat = {
                                        viewModel.clearInspectedReportChat()
                                    },
                                    onModerateReport = { reportId, status, notes ->
                                        viewModel.moderateReportStatus(reportId, status, notes)
                                    },
                                    onSuspendUser = { targetUid, displayName, reason ->
                                        viewModel.suspendReportedUser(targetUid, displayName, reason)
                                    },
                                    onReviewVerification = { req, approve, notes ->
                                        viewModel.reviewVerificationRequest(req, approve, notes)
                                    },
                                    onReviewPaymentRequest = { req, decision, notes ->
                                        paymentViewModel.adminDecidePayment(req, decision, notes)
                                    },
                                    onRespondSupportTicket = { ticket, newStatus, reply ->
                                        premiumViewModel.adminRespondSupportTicket(ticket, newStatus, reply)
                                    }
                                )
                            }
                        }

                        composable(DashboardModuleRoute.DISCOVER.route) {
                            DiscoverFriendsScreen(
                                currentProfile = profile,
                                privateData = privateData,
                                selectedLanguage = selectedLanguage,
                                onBack = { navController.popBackStack() },
                                onOpenChatForMember = openChatForMember,
                                onOpenPremium = {
                                    navController.navigate(DashboardModuleRoute.PREMIUM.route) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenLockedFeature = openLockedFeature,
                                onMemberViewed = { targetUid ->
                                    premiumViewModel.recordProfileVisit(
                                        visitorProfile = profile,
                                        targetUid = targetUid,
                                        visitorAllowsVisitorTracking = privacyPreferences.profileVisitorsVisible
                                    )
                                }
                            )
                        }

                        composable(DashboardModuleRoute.DATING.route) {
                            DatingHomeScreen(
                                viewModel = datingViewModel,
                                currentUid = currentUserId,
                                baseProfile = profile,
                                privateData = privateData,
                                language = selectedLanguage,
                                onBack = { navController.popBackStack() },
                                onOpenChatWithMatch = { match ->
                                    val otherUid = match.otherParticipantId(currentUserId)
                                    if (otherUid.isNotBlank()) {
                                        val matchProfile = PublicProfile(
                                            id = otherUid,
                                            userId = otherUid,
                                            displayName = match.otherName(currentUserId),
                                            age = match.otherAge(currentUserId).toLong(),
                                            city = match.otherCity(currentUserId),
                                            cityOrVillage = match.otherCity(currentUserId),
                                            photoUri = match.otherPhoto(currentUserId),
                                            photoVisible = !match.otherPhoto(currentUserId).isNullOrBlank()
                                        )
                                        openChatForMember(matchProfile)
                                    }
                                },
                                onOpenLockedFeature = openLockedFeature
                            )
                        }

                        composable(DashboardModuleRoute.PREMIUM.route) {
                            PremiumMembershipScreen(
                                currentProfile = profile,
                                adminSettings = adminSettings,
                                viewModel = premiumViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenLockedFeature = openLockedFeature,
                                onOpenUnlockedFeature = openUnlockedFeature,
                                onOpenUpgradeScreen = {
                                    navController.navigate(ROUTE_PREMIUM_UPGRADE) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenPaymentHistory = {
                                    navController.navigate(ROUTE_PAYMENT_HISTORY) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable(ROUTE_PREMIUM_UPGRADE) {
                            PremiumUpgradeScreen(
                                currentProfile = profile,
                                adminSettings = adminSettings,
                                viewModel = premiumViewModel,
                                onBack = { navController.popBackStack() },
                                onOpenMembershipDetails = {
                                    navController.navigate(DashboardModuleRoute.PREMIUM.route) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenPaymentHistory = {
                                    navController.navigate(ROUTE_PAYMENT_HISTORY) {
                                        launchSingleTop = true
                                    }
                                },
                                onCancelPendingRequest = { req ->
                                    paymentViewModel.cancelPendingRequest(req)
                                }
                            )
                        }

                        composable(ROUTE_PAYMENT_HISTORY) {
                            PaymentHistoryScreen(
                                paymentViewModel = paymentViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_WHO_LIKED_ME) {
                            WhoLikedMeScreen(
                                adminSettings = adminSettings,
                                viewModel = premiumViewModel,
                                onUpgradeToPremium = {
                                    navController.navigate(ROUTE_PREMIUM_UPGRADE) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenDiscover = {
                                    navController.navigate(ROUTE_DISCOVER) { launchSingleTop = true }
                                },
                                onOpenDating = {
                                    navController.navigate(DashboardModuleRoute.DATING.route) { launchSingleTop = true }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_PROFILE_VISITORS) {
                            ProfileVisitorsScreen(
                                adminSettings = adminSettings,
                                viewModel = premiumViewModel,
                                onUpgradeToPremium = {
                                    navController.navigate(ROUTE_PREMIUM_UPGRADE) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenDiscover = {
                                    navController.navigate(ROUTE_DISCOVER) { launchSingleTop = true }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = ROUTE_PREMIUM_LOCKED,
                            arguments = listOf(navArgument("featureId") { type = NavType.StringType })
                        ) { entry ->
                            val rawFeatureId = entry.arguments?.getString("featureId").orEmpty()
                            val feature = PremiumFeatureId.fromId(rawFeatureId) ?: PremiumFeatureId.PREMIUM_BADGE
                            PremiumLockedScreen(
                                featureId = feature,
                                adminSettings = adminSettings,
                                onUpgradeToPremium = {
                                    navController.navigate(ROUTE_PREMIUM_UPGRADE) {
                                        launchSingleTop = true
                                    }
                                },
                                onNotNow = { navController.popBackStack() }
                            )
                        }

                        composable(DashboardModuleRoute.MASSAGE.route) {
                            MassageNavigationHost(
                                db = db,
                                currentProfile = profile,
                                onExitMassage = { navController.popBackStack() }
                            )
                        }
                    }

                    if (showProfileCustomizationDialog) {
                        PremiumCustomizationDialog(
                            profile = profile,
                            adminSettings = adminSettings,
                            languageCode = selectedLanguage.code,
                            busy = premiumBusy,
                            onSave = { themeId, tags, existingUrls, newUris ->
                                premiumViewModel.saveCustomization(
                                    context = context,
                                    themeId = themeId,
                                    tags = tags,
                                    existingPhotoUrls = existingUrls,
                                    newPhotoUris = newUris
                                ) {
                                    showProfileCustomizationDialog = false
                                }
                            },
                            onUpgradeToPremium = {
                                showProfileCustomizationDialog = false
                                navController.navigate(ROUTE_PREMIUM_UPGRADE) {
                                    launchSingleTop = true
                                }
                            },
                            onDismiss = { showProfileCustomizationDialog = false }
                        )
                    }
                }
            }
        }
    }
}
