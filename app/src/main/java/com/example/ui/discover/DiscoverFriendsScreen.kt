package com.example.ui.discover

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.config.AppConstants
import com.example.core.config.AppLanguage
import com.example.core.config.LocalAppStrings
import com.example.core.firebase.PremiumAccessManager
import com.example.core.location.LocationHelper
import com.example.core.location.MaharashtraGeoHelper
import com.example.data.model.DiscoverMemberCardItem
import com.example.data.model.DiscoverTab
import com.example.data.model.DistanceFilterOption
import com.example.data.model.FriendConnectionStatus
import com.example.data.model.FriendshipPreference
import com.example.data.model.GenderOption
import com.example.data.model.PremiumFeatureId
import com.example.data.model.PrivateUserData
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.data.repository.DiscoverRepository
import com.example.domain.DiscoverFilterEngine
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.MemberAvatar
import com.example.ui.premium.PremiumBadgeChip
import com.example.ui.theme.CoralRose
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WellnessSage
import com.google.firebase.firestore.FirebaseFirestore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverFriendsScreen(
    currentProfile: PublicProfile,
    privateData: PrivateUserData?,
    selectedLanguage: AppLanguage,
    isTopLevelTab: Boolean = false,
    onBack: () -> Unit,
    onOpenChatForMember: (PublicProfile) -> Unit,
    onOpenPremium: () -> Unit,
    onOpenLockedFeature: (PremiumFeatureId) -> Unit = { onOpenPremium() },
    onMemberViewed: (String) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val discoverViewModel: DiscoverViewModel = viewModel(
        key = "discover_${currentProfile.userId}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                DiscoverViewModel(
                    repository = DiscoverRepository(db),
                    currentUserId = currentProfile.userId
                )
            }
        }
    )

    val profilesState by discoverViewModel.discoverableProfilesState.collectAsStateWithLifecycle()
    val manualRefreshProfiles by discoverViewModel.manualRefreshProfiles.collectAsStateWithLifecycle()
    val blockedIds by discoverViewModel.blockedUserIds.collectAsStateWithLifecycle()
    val likedIds by discoverViewModel.likedTargetIds.collectAsStateWithLifecycle()
    val friendRequests by discoverViewModel.friendRequests.collectAsStateWithLifecycle()
    val filterState by discoverViewModel.filterState.collectAsStateWithLifecycle()
    val locationState by discoverViewModel.locationState.collectAsStateWithLifecycle()
    val isRefreshing by discoverViewModel.isRefreshing.collectAsStateWithLifecycle()
    val banner by discoverViewModel.banner.collectAsStateWithLifecycle()

    var hasShownFirstPermissionPrompt by rememberSaveable { mutableStateOf(false) }
    var isGridView by rememberSaveable { mutableStateOf(false) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var showManualLocationDialog by remember { mutableStateOf(false) }
    var showFiltersSheet by remember { mutableStateOf(false) }
    var districtDropdownOpen by remember { mutableStateOf(false) }
    var viewingMember by remember { mutableStateOf<DiscoverMemberCardItem?>(null) }
    var reportingMember by remember { mutableStateOf<PublicProfile?>(null) }
    var blockingMember by remember { mutableStateOf<PublicProfile?>(null) }
    var chatPermissionBlockedTarget by remember { mutableStateOf<DiscoverMemberCardItem?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants.values.any { it }
        if (granted) {
            discoverViewModel.fetchAndApplyApproximateGps(context, currentProfile)
        } else {
            discoverViewModel.initializeLocationState(
                hasPermission = false,
                isGpsEnabled = LocationHelper.isLocationServiceEnabled(context),
                profile = currentProfile
            )
        }
    }

    LaunchedEffect(banner) {
        banner?.let {
            snackbarHostState.showSnackbar(it.message)
            discoverViewModel.clearBanner()
        }
    }

    LaunchedEffect(privateData?.preferredDistanceKm) {
        privateData?.preferredDistanceKm?.let {
            discoverViewModel.syncSavedDistancePreference(it.toInt())
        }
    }

    LaunchedEffect(currentProfile.userId) {
        val hasPerm = LocationHelper.hasLocationPermission(context)
        val gpsEnabled = LocationHelper.isLocationServiceEnabled(context)
        discoverViewModel.initializeLocationState(hasPerm, gpsEnabled, currentProfile)
        if (hasPerm) {
            discoverViewModel.fetchAndApplyApproximateGps(context, currentProfile)
        } else if (!hasShownFirstPermissionPrompt) {
            hasShownFirstPermissionPrompt = true
            showPermissionDialog = true
        }
    }

    val rawProfiles = remember(profilesState, manualRefreshProfiles) {
        when (val st = profilesState) {
            is UiState.Success -> st.data
            else -> manualRefreshProfiles.orEmpty()
        }
    }

    val feedItems = remember(
        currentProfile,
        locationState.referencePoint,
        locationState.referenceDistrict,
        rawProfiles,
        blockedIds,
        likedIds,
        friendRequests,
        filterState
    ) {
        DiscoverFilterEngine.buildDiscoveryFeed(
            currentUserProfile = currentProfile,
            referencePoint = locationState.referencePoint,
            referenceDistrict = locationState.referenceDistrict,
            allProfiles = rawProfiles,
            blockedUserIds = blockedIds,
            likedTargetIds = likedIds,
            friendRequests = friendRequests,
            filter = filterState
        )
    }

    val activeFilterCount = remember(filterState) {
        var count = 0
        if (filterState.selectedGender != null) count++
        if (filterState.selectedDistrict != null) count++
        if (filterState.cityFilter.isNotBlank()) count++
        if (filterState.selectedPreference != null) count++
        if (filterState.minAge != AppConstants.MIN_ADULT_AGE || filterState.maxAge != 65) count++
        count
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = strings.sectionDiscoverFriends,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { showManualLocationDialog = true }
                        ) {
                            Icon(
                                imageVector = if (locationState.usingGpsApprox) Icons.Filled.GpsFixed else Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = SaffronGold,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${locationState.referenceDistrict}, Maharashtra",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    if (isTopLevelTab) {
                        Box(modifier = Modifier.padding(start = 12.dp, end = 4.dp)) {
                            BrandLogoBadge(size = 34.dp)
                        }
                    } else {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("discover_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = strings.back
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { isGridView = !isGridView },
                        modifier = Modifier.testTag("discover_toggle_layout_button")
                    ) {
                        Icon(
                            imageVector = if (isGridView) Icons.Filled.ViewAgenda else Icons.Filled.GridView,
                            contentDescription = if (isGridView) strings.viewAsList else strings.viewAsGrid
                        )
                    }
                    IconButton(
                        onClick = {
                            if (PremiumAccessManager.checkFeatureAccess(PremiumFeatureId.ADVANCED_FRIEND_SEARCH.id)) {
                                showFiltersSheet = true
                            } else {
                                onOpenLockedFeature(PremiumFeatureId.ADVANCED_FRIEND_SEARCH)
                            }
                        },
                        modifier = Modifier.testTag("discover_open_filters_button")
                    ) {
                        if (activeFilterCount > 0) {
                            BadgedBox(badge = { Badge { Text(activeFilterCount.toString()) } }) {
                                Icon(Icons.Filled.FilterList, contentDescription = strings.discoverFilters)
                            }
                        } else {
                            Icon(Icons.Filled.FilterList, contentDescription = strings.discoverFilters)
                        }
                    }
                    IconButton(
                        onClick = { discoverViewModel.refreshNearbyProfiles(context, currentProfile) },
                        enabled = !isRefreshing && !locationState.isFetchingLocation,
                        modifier = Modifier.testTag("discover_refresh_button")
                    ) {
                        if (isRefreshing || locationState.isFetchingLocation) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.Refresh, contentDescription = strings.discoverRefresh)
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Search Bar
            item {
                OutlinedTextField(
                    value = filterState.searchQuery,
                    onValueChange = { discoverViewModel.updateSearchQuery(it) },
                    placeholder = { Text(strings.discoverSearchPlaceholder) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filterState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { discoverViewModel.updateSearchQuery("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = strings.cancel)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("discover_search_bar")
                )
            }

            // Location Discovery Privacy Switch + Manual District Control
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.locationDiscoveryLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = strings.discoverPrivacyFootnote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = currentProfile.locationDiscoveryEnabled,
                                onCheckedChange = { enabled ->
                                    discoverViewModel.toggleLocationDiscovery(enabled, currentProfile)
                                },
                                modifier = Modifier.testTag("discover_location_toggle")
                            )
                        }

                        if (!currentProfile.locationDiscoveryEnabled) {
                            Text(
                                text = strings.discoverDiscoveryPausedBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        // GPS Permission / GPS Disabled / Outside MH Banner
                        if (!locationState.hasPermission) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { showPermissionDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("discover_request_gps_banner_btn"),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.Filled.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.discoverAllowLocation, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = { showManualLocationDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("discover_manual_location_btn"),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text(strings.discoverManualDistrictAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        } else if (!locationState.isGpsEnabled) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.GpsOff,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = strings.discoverGpsDisabledTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = strings.discoverGpsDisabledBody,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { LocationHelper.openLocationSettings(context) },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(strings.discoverOpenGpsSettings)
                                        }
                                        OutlinedButton(
                                            onClick = { showManualLocationDialog = true },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(strings.discoverManualDistrictAction)
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (locationState.outsideMaharashtraDetected) {
                                        strings.discoverOutsideMhNotice
                                    } else {
                                        "${locationState.referenceCity.ifBlank { locationState.referenceDistrict }}, ${locationState.referenceDistrict}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { showManualLocationDialog = true }) {
                                    Text(strings.discoverManualDistrictAction)
                                }
                            }
                        }
                    }
                }
            }

            // 3 Discovery Category Tabs: Nearby Friends | Recently Joined | Suggested
            item {
                val tabs = listOf(
                    DiscoverTab.NEARBY to strings.discoverTabNearby,
                    DiscoverTab.RECENTLY_JOINED to strings.discoverTabRecent,
                    DiscoverTab.SUGGESTED to strings.discoverTabSuggested
                )
                val selectedIdx = tabs.indexOfFirst { it.first == filterState.selectedTab }.coerceAtLeast(0)
                TabRow(selectedTabIndex = selectedIdx) {
                    tabs.forEachIndexed { idx, (tab, title) ->
                        Tab(
                            selected = selectedIdx == idx,
                            onClick = { discoverViewModel.selectTab(tab) },
                            text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("discover_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            // Distance Filter Chips (5 km, 10 km, 25 km, 50 km, 100 km, Entire Maharashtra) + District Quick Selector
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(DistanceFilterOption.entries) { option ->
                            FilterChip(
                                selected = filterState.distanceFilter == option,
                                onClick = { discoverViewModel.selectDistanceFilter(option) },
                                label = { Text(option.label(selectedLanguage.code)) },
                                modifier = Modifier.testTag("distance_chip_${option.radiusKm}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            FilterChip(
                                selected = filterState.selectedDistrict != null,
                                onClick = { districtDropdownOpen = true },
                                leadingIcon = {
                                    Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = {
                                    Text(
                                        text = filterState.selectedDistrict ?: strings.discoverAllDistricts,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("discover_district_chip")
                            )
                            DropdownMenu(
                                expanded = districtDropdownOpen,
                                onDismissRequest = { districtDropdownOpen = false },
                                modifier = Modifier.height(320.dp)
                            ) {
                                DropdownMenuItem(
                                    text = { Text(strings.discoverAllDistricts, fontWeight = FontWeight.SemiBold) },
                                    onClick = {
                                        discoverViewModel.selectDistrictFilter(null)
                                        districtDropdownOpen = false
                                    }
                                )
                                AppConstants.MAHARASHTRA_DISTRICTS.forEach { d ->
                                    DropdownMenuItem(
                                        text = { Text(d) },
                                        onClick = {
                                            discoverViewModel.selectDistrictFilter(d)
                                            districtDropdownOpen = false
                                        }
                                    )
                                }
                            }
                        }

                        if (activeFilterCount > 0 || filterState.distanceFilter != DistanceFilterOption.ENTIRE_MAHARASHTRA || filterState.searchQuery.isNotBlank()) {
                            TextButton(onClick = { discoverViewModel.resetFilters() }) {
                                Text(strings.discoverResetFilters)
                            }
                        }
                    }
                }
            }

            // Content States: Loading / Error / Empty / Live Member Cards
            when (val state = profilesState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator()
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = strings.sectionDiscoverFriends,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = { discoverViewModel.refreshNearbyProfiles(context, currentProfile) }
                                ) {
                                    Text(strings.discoverRefresh)
                                }
                            }
                        }
                    }
                }

                is UiState.Success -> {
                    if (feedItems.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Explore,
                                        contentDescription = null,
                                        tint = SaffronGold,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(
                                        text = strings.discoverEmptyTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = strings.discoverEmptyBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedButton(onClick = { discoverViewModel.resetFilters() }) {
                                            Text(strings.discoverResetFilters)
                                        }
                                        Button(
                                            onClick = { discoverViewModel.refreshNearbyProfiles(context, currentProfile) }
                                        ) {
                                            Text(strings.discoverRefresh)
                                        }
                                    }
                                }
                            }
                        }
                    } else if (isGridView) {
                        val rows = feedItems.chunked(2)
                        items(rows, key = { pair -> pair.joinToString("_") { it.profile.userId } }) { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { item ->
                                    DiscoverMemberGridCard(
                                        item = item,
                                        selectedLanguage = selectedLanguage,
                                        onViewProfile = { viewingMember = item },
                                        onLikeToggle = { discoverViewModel.toggleLike(item.profile, item.isLiked) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(feedItems, key = { it.profile.userId }) { item ->
                            DiscoverMemberCard(
                                item = item,
                                selectedLanguage = selectedLanguage,
                                onViewProfile = { viewingMember = item },
                                onLikeToggle = { discoverViewModel.toggleLike(item.profile, item.isLiked) },
                                onFriendAction = {
                                    when (item.connectionStatus) {
                                        FriendConnectionStatus.NONE -> {
                                            discoverViewModel.sendFriendRequest(currentProfile.displayName, item.profile)
                                        }
                                        FriendConnectionStatus.REQUEST_RECEIVED -> {
                                            item.activeRequestId?.let { reqId ->
                                                discoverViewModel.acceptFriendRequest(reqId, item.profile.displayName)
                                            }
                                        }
                                        FriendConnectionStatus.REQUEST_SENT -> {
                                            item.activeRequestId?.let { reqId ->
                                                discoverViewModel.cancelFriendRequest(reqId)
                                            }
                                        }
                                        FriendConnectionStatus.FRIENDS -> Unit
                                    }
                                },
                                onStartChat = {
                                    if (item.canStartChat) {
                                        onOpenChatForMember(item.profile)
                                    } else {
                                        chatPermissionBlockedTarget = item
                                    }
                                },
                                onReport = { reportingMember = item.profile },
                                onBlock = { blockingMember = item.profile }
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showPermissionDialog) {
        LocationPermissionRationaleDialog(
            onAllowGps = {
                showPermissionDialog = false
                locationPermissionLauncher.launch(LocationHelper.REQUIRED_LOCATION_PERMISSIONS)
            },
            onSelectManualDistrict = {
                showPermissionDialog = false
                showManualLocationDialog = true
            },
            onDismiss = { showPermissionDialog = false }
        )
    }

    if (showManualLocationDialog) {
        ManualMaharashtraLocationDialog(
            initialDistrict = locationState.referenceDistrict,
            initialCity = currentProfile.city,
            initialVillage = currentProfile.village,
            onConfirm = { dist, city, village ->
                showManualLocationDialog = false
                discoverViewModel.applyManualLocation(
                    district = dist,
                    city = city,
                    village = village,
                    discoveryEnabled = currentProfile.locationDiscoveryEnabled
                )
            },
            onDismiss = { showManualLocationDialog = false }
        )
    }

    if (showFiltersSheet) {
        DiscoverFiltersBottomSheet(
            currentFilter = filterState,
            selectedLanguage = selectedLanguage,
            onApply = { gender, minAge, maxAge, city, dist, pref ->
                discoverViewModel.applyAdvancedFilters(gender, minAge, maxAge, city, dist, pref)
            },
            onReset = { discoverViewModel.resetFilters() },
            onDismiss = { showFiltersSheet = false }
        )
    }

    viewingMember?.let { selected ->
        val latest = feedItems.firstOrNull { it.profile.userId == selected.profile.userId } ?: selected
        LaunchedEffect(latest.profile.userId) {
            if (latest.profile.userId.isNotBlank()) {
                onMemberViewed(latest.profile.userId)
            }
        }
        MemberProfileDetailDialog(
            item = latest,
            selectedLanguage = selectedLanguage,
            onLikeToggle = { discoverViewModel.toggleLike(latest.profile, latest.isLiked) },
            onFriendAction = {
                when (latest.connectionStatus) {
                    FriendConnectionStatus.NONE -> discoverViewModel.sendFriendRequest(currentProfile.displayName, latest.profile)
                    FriendConnectionStatus.REQUEST_RECEIVED -> latest.activeRequestId?.let {
                        discoverViewModel.acceptFriendRequest(it, latest.profile.displayName)
                    }
                    FriendConnectionStatus.REQUEST_SENT -> latest.activeRequestId?.let {
                        discoverViewModel.cancelFriendRequest(it)
                    }
                    FriendConnectionStatus.FRIENDS -> Unit
                }
            },
            onStartChat = {
                viewingMember = null
                if (latest.canStartChat) {
                    onOpenChatForMember(latest.profile)
                } else {
                    chatPermissionBlockedTarget = latest
                }
            },
            onReport = {
                viewingMember = null
                reportingMember = latest.profile
            },
            onBlock = {
                viewingMember = null
                blockingMember = latest.profile
            },
            onDismiss = { viewingMember = null }
        )
    }

    reportingMember?.let { target ->
        ReportMemberDialog(
            target = target,
            selectedLanguage = selectedLanguage,
            onSubmit = { reason, details ->
                reportingMember = null
                discoverViewModel.reportUser(target, reason, details)
            },
            onDismiss = { reportingMember = null }
        )
    }

    blockingMember?.let { target ->
        BlockMemberConfirmDialog(
            target = target,
            onConfirm = {
                blockingMember = null
                discoverViewModel.blockUser(target)
            },
            onDismiss = { blockingMember = null }
        )
    }

    chatPermissionBlockedTarget?.let { targetItem ->
        ChatPermissionInfoDialog(
            target = targetItem.profile,
            connectionStatus = targetItem.connectionStatus,
            onSendFriendRequest = {
                chatPermissionBlockedTarget = null
                discoverViewModel.sendFriendRequest(currentProfile.displayName, targetItem.profile)
            },
            onGoToPremium = {
                chatPermissionBlockedTarget = null
                onOpenPremium()
            },
            onDismiss = { chatPermissionBlockedTarget = null }
        )
    }
}

@Composable
private fun DiscoverMemberCard(
    item: DiscoverMemberCardItem,
    selectedLanguage: AppLanguage,
    onViewProfile: () -> Unit,
    onLikeToggle: () -> Unit,
    onFriendAction: () -> Unit,
    onStartChat: () -> Unit,
    onReport: () -> Unit,
    onBlock: () -> Unit
) {
    val strings = LocalAppStrings.current
    val p = item.profile
    val genderLabel = GenderOption.fromCode(p.gender).label(selectedLanguage.code)
    val prefLabel = FriendshipPreference.fromCode(p.friendshipPreference).label(selectedLanguage.code)
    val distanceLabel = MaharashtraGeoHelper.formatApproxDistanceLabel(item.approxDistanceKm, selectedLanguage.code)
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("discover_member_card_${p.userId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MemberAvatar(
                    displayName = p.displayName,
                    photoUri = p.photoUri,
                    photoVisible = p.photoVisible,
                    colorIndex = p.avatarColorIndex.toInt(),
                    size = 60.dp
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${p.displayName}, ${p.age}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (p.premiumActive) {
                            PremiumBadgeChip(compact = true)
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = genderLabel,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Spacer(Modifier.height(3.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = SaffronGold,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${p.cityOrVillage}, ${p.district}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }

                    Spacer(Modifier.height(5.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = SaffronGold.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = distanceLabel,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = prefLabel,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("member_overflow_${p.userId}")
                    ) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(strings.discoverViewProfile) },
                            leadingIcon = { Icon(Icons.Filled.Visibility, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onViewProfile()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(strings.discoverReportUser) },
                            leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onReport()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(strings.discoverBlockUser, color = MaterialTheme.colorScheme.error) },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Block,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onBlock()
                            }
                        )
                    }
                }
            }

            if (p.bio.isNotBlank()) {
                Text(
                    text = p.bio,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Action Buttons Row: View Profile, Like, Add Friend, Start Chat
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onViewProfile,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("view_profile_btn_${p.userId}")
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.discoverViewProfile, style = MaterialTheme.typography.labelMedium)
                }

                Button(
                    onClick = onFriendAction,
                    enabled = item.connectionStatus != FriendConnectionStatus.FRIENDS,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when (item.connectionStatus) {
                            FriendConnectionStatus.FRIENDS -> WellnessSage
                            FriendConnectionStatus.REQUEST_SENT -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.primary
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("friend_request_btn_${p.userId}")
                ) {
                    Icon(
                        imageVector = if (item.connectionStatus == FriendConnectionStatus.FRIENDS) {
                            Icons.Filled.Check
                        } else {
                            Icons.Filled.PersonAdd
                        },
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = when (item.connectionStatus) {
                            FriendConnectionStatus.NONE -> strings.discoverAddFriend
                            FriendConnectionStatus.REQUEST_SENT -> strings.discoverRequestSent
                            FriendConnectionStatus.REQUEST_RECEIVED -> strings.discoverAcceptFriend
                            FriendConnectionStatus.FRIENDS -> strings.discoverFriendsBadge
                        },
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onLikeToggle,
                    modifier = Modifier.testTag("like_profile_btn_${p.userId}")
                ) {
                    Icon(
                        imageVector = if (item.isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (item.isLiked) strings.discoverLiked else strings.discoverLike,
                        tint = if (item.isLiked) CoralRose else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onStartChat,
                    modifier = Modifier.testTag("start_chat_btn_${p.userId}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ChatBubble,
                        contentDescription = strings.discoverStartChat,
                        tint = if (item.canStartChat) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscoverMemberGridCard(
    item: DiscoverMemberCardItem,
    selectedLanguage: AppLanguage,
    onViewProfile: () -> Unit,
    onLikeToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val p = item.profile
    val distanceLabel = MaharashtraGeoHelper.formatApproxDistanceLabel(item.approxDistanceKm, selectedLanguage.code)

    Card(
        onClick = onViewProfile,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.testTag("discover_grid_card_${p.userId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                MemberAvatar(
                    displayName = p.displayName,
                    photoUri = p.photoUri,
                    photoVisible = p.photoVisible,
                    colorIndex = p.avatarColorIndex.toInt(),
                    size = 52.dp
                )
                IconButton(
                    onClick = onLikeToggle,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (item.isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (item.isLiked) strings.discoverLiked else strings.discoverLike,
                        tint = if (item.isLiked) CoralRose else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${p.displayName}, ${p.age}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (p.premiumActive) {
                    PremiumBadgeChip(compact = true)
                }
                Icon(
                    imageVector = Icons.Filled.Verified,
                    contentDescription = strings.verified18Badge,
                    tint = SuccessGreen,
                    modifier = Modifier.size(14.dp)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = SaffronGold,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = p.district,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = SaffronGold.copy(alpha = 0.16f)
            ) {
                Text(
                    text = distanceLabel,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = p.bio.ifBlank { "${p.cityOrVillage}, Maharashtra" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
