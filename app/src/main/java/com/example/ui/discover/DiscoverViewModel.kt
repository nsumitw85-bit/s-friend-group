package com.example.ui.discover

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.AppConstants
import com.example.core.location.ApproxPoint
import com.example.core.location.GpsLocationResult
import com.example.core.location.LocationHelper
import com.example.core.location.MaharashtraGeoHelper
import com.example.data.model.DiscoverFilterState
import com.example.data.model.DiscoverTab
import com.example.data.model.DistanceFilterOption
import com.example.data.model.FriendRequest
import com.example.data.model.FriendshipPreference
import com.example.data.model.GenderOption
import com.example.data.model.PublicProfile
import com.example.data.model.ReportReason
import com.example.data.model.UiState
import com.example.data.repository.DiscoverRepository
import com.example.ui.viewmodel.ActionBanner
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DiscoverLocationUiState(
    val hasPermission: Boolean = false,
    val isGpsEnabled: Boolean = true,
    val isFetchingLocation: Boolean = false,
    val usingGpsApprox: Boolean = false,
    val referenceDistrict: String = "Pune",
    val referenceCity: String = "",
    val referencePoint: ApproxPoint? = null,
    val outsideMaharashtraDetected: Boolean = false,
    val locationMessage: String? = null
)

class DiscoverViewModel(
    private val repository: DiscoverRepository,
    val currentUserId: String
) : ViewModel() {

    private val _manualRefreshProfiles = MutableStateFlow<List<PublicProfile>?>(null)

    val discoverableProfilesState: StateFlow<UiState<List<PublicProfile>>> =
        repository.observeDiscoverableProfiles(currentUserId)
            .toUiStateFlow("Unable to load nearby Maharashtra profiles.")

    val manualRefreshProfiles: StateFlow<List<PublicProfile>?> = _manualRefreshProfiles.asStateFlow()

    val blockedUserIds: StateFlow<Set<String>> =
        repository.observeBlockedUserIds(currentUserId)
            .catch { emit(emptySet()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val likedTargetIds: StateFlow<Set<String>> =
        repository.observeLikedTargetIds(currentUserId)
            .catch { emit(emptySet()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val friendRequests: StateFlow<List<FriendRequest>> =
        repository.observeFriendRequests(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private val _filterState = MutableStateFlow(DiscoverFilterState())
    val filterState: StateFlow<DiscoverFilterState> = _filterState.asStateFlow()

    private val _locationState = MutableStateFlow(DiscoverLocationUiState())
    val locationState: StateFlow<DiscoverLocationUiState> = _locationState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _busyTargetUid = MutableStateFlow<String?>(null)
    val busyTargetUid: StateFlow<String?> = _busyTargetUid.asStateFlow()

    private val _banner = MutableStateFlow<ActionBanner?>(null)
    val banner: StateFlow<ActionBanner?> = _banner.asStateFlow()

    private var savedDistanceSynced = false

    fun clearBanner() {
        _banner.value = null
    }

    fun syncSavedDistancePreference(savedDistanceKm: Int) {
        if (!savedDistanceSynced) {
            savedDistanceSynced = true
            _filterState.update {
                it.copy(distanceFilter = DistanceFilterOption.fromRadiusKm(savedDistanceKm))
            }
        }
    }

    fun initializeLocationState(
        hasPermission: Boolean,
        isGpsEnabled: Boolean,
        profile: PublicProfile
    ) {
        val fallbackDistrict = profile.district.takeIf { it in AppConstants.MAHARASHTRA_DISTRICTS } ?: "Pune"
        val fallbackPoint = MaharashtraGeoHelper.resolveProfileApproxPoint(profile)
            ?: MaharashtraGeoHelper.districtCenter(fallbackDistrict)

        _locationState.update { prev ->
            prev.copy(
                hasPermission = hasPermission,
                isGpsEnabled = isGpsEnabled,
                referenceDistrict = if (prev.usingGpsApprox) prev.referenceDistrict else fallbackDistrict,
                referenceCity = if (prev.referenceCity.isBlank()) profile.cityOrVillage else prev.referenceCity,
                referencePoint = prev.referencePoint ?: fallbackPoint
            )
        }
    }

    fun fetchAndApplyApproximateGps(
        context: Context,
        currentProfile: PublicProfile
    ) {
        viewModelScope.launch {
            val hasPerm = LocationHelper.hasLocationPermission(context)
            val gpsOn = LocationHelper.isLocationServiceEnabled(context)
            _locationState.update {
                it.copy(
                    hasPermission = hasPerm,
                    isGpsEnabled = gpsOn,
                    isFetchingLocation = true,
                    locationMessage = null
                )
            }

            when (val result = LocationHelper.fetchSingleApproximateLocation(context)) {
                is GpsLocationResult.PermissionDenied -> {
                    val fallbackPoint = MaharashtraGeoHelper.districtCenter(currentProfile.district)
                    _locationState.update {
                        it.copy(
                            hasPermission = false,
                            isFetchingLocation = false,
                            usingGpsApprox = false,
                            referenceDistrict = currentProfile.district,
                            referencePoint = fallbackPoint
                        )
                    }
                }

                is GpsLocationResult.GpsDisabled -> {
                    val fallbackPoint = MaharashtraGeoHelper.districtCenter(currentProfile.district)
                    _locationState.update {
                        it.copy(
                            hasPermission = true,
                            isGpsEnabled = false,
                            isFetchingLocation = false,
                            usingGpsApprox = false,
                            referenceDistrict = currentProfile.district,
                            referencePoint = fallbackPoint
                        )
                    }
                }

                is GpsLocationResult.Unavailable -> {
                    val fallbackPoint = MaharashtraGeoHelper.districtCenter(currentProfile.district)
                    _locationState.update {
                        it.copy(
                            isFetchingLocation = false,
                            usingGpsApprox = false,
                            referencePoint = fallbackPoint,
                            locationMessage = result.reason
                        )
                    }
                }

                is GpsLocationResult.Success -> {
                    if (!result.isWithinMaharashtra) {
                        val fallbackPoint = MaharashtraGeoHelper.districtCenter(currentProfile.district)
                        _locationState.update {
                            it.copy(
                                hasPermission = true,
                                isGpsEnabled = true,
                                isFetchingLocation = false,
                                usingGpsApprox = false,
                                outsideMaharashtraDetected = true,
                                referenceDistrict = currentProfile.district,
                                referencePoint = fallbackPoint
                            )
                        }
                        if (currentProfile.locationDiscoveryEnabled && fallbackPoint != null) {
                            repository.saveApproxLocation(
                                point = fallbackPoint,
                                locationSource = "DISTRICT_MANUAL",
                                discoveryEnabled = true,
                                gpsConsentGranted = true
                            )
                        }
                    } else {
                        _locationState.update {
                            it.copy(
                                hasPermission = true,
                                isGpsEnabled = true,
                                isFetchingLocation = false,
                                usingGpsApprox = true,
                                outsideMaharashtraDetected = false,
                                referenceDistrict = result.nearestDistrict,
                                referencePoint = result.approxPoint
                            )
                        }
                        if (currentProfile.locationDiscoveryEnabled) {
                            repository.saveApproxLocation(
                                point = result.approxPoint,
                                locationSource = "GPS_APPROX",
                                discoveryEnabled = true,
                                gpsConsentGranted = true
                            )
                        }
                    }
                }
            }
        }
    }

    fun toggleLocationDiscovery(enabled: Boolean, currentProfile: PublicProfile) {
        viewModelScope.launch {
            val point = if (enabled) {
                _locationState.value.referencePoint ?: MaharashtraGeoHelper.districtCenter(currentProfile.district)
            } else {
                null
            }
            val source = when {
                !enabled -> "NONE"
                _locationState.value.usingGpsApprox -> "GPS_APPROX"
                else -> "DISTRICT_MANUAL"
            }
            val res = repository.saveApproxLocation(
                point = point,
                locationSource = source,
                discoveryEnabled = enabled,
                gpsConsentGranted = enabled && _locationState.value.hasPermission
            )
            res.fold(
                onSuccess = {
                    _banner.value = ActionBanner(
                        if (enabled) "Location discovery enabled (approximate only)" else "Location discovery paused"
                    )
                },
                onFailure = { e ->
                    _banner.value = ActionBanner(e.localizedMessage ?: "Failed to update discovery setting", isError = true)
                }
            )
        }
    }

    fun applyManualLocation(
        district: String,
        city: String,
        village: String,
        discoveryEnabled: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.updateManualMaharashtraLocation(
                district = district,
                city = city,
                village = village,
                discoveryEnabled = discoveryEnabled
            )
            res.fold(
                onSuccess = {
                    val approx = MaharashtraGeoHelper.districtCenter(district)
                    _locationState.update {
                        it.copy(
                            usingGpsApprox = false,
                            outsideMaharashtraDetected = false,
                            referenceDistrict = district,
                            referenceCity = listOf(village, city).filter { p -> p.isNotBlank() }
                                .joinToString(", ")
                                .ifBlank { district },
                            referencePoint = approx
                        )
                    }
                    _banner.value = ActionBanner("Location updated to $district, Maharashtra")
                },
                onFailure = { e ->
                    _banner.value = ActionBanner(e.localizedMessage ?: "Could not update manual location", isError = true)
                }
            )
        }
    }

    fun refreshNearbyProfiles(context: Context, currentProfile: PublicProfile) {
        viewModelScope.launch {
            _isRefreshing.value = true
            if (LocationHelper.hasLocationPermission(context) &&
                LocationHelper.isLocationServiceEnabled(context) &&
                currentProfile.locationDiscoveryEnabled
            ) {
                fetchAndApplyApproximateGps(context, currentProfile)
            }
            val result = repository.fetchDiscoverableProfilesOnce()
            _isRefreshing.value = false
            result.fold(
                onSuccess = { fresh ->
                    _manualRefreshProfiles.value = fresh
                    _banner.value = ActionBanner("Nearby profiles refreshed")
                },
                onFailure = { e ->
                    _banner.value = ActionBanner(e.localizedMessage ?: "Refresh failed", isError = true)
                }
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _filterState.update { it.copy(searchQuery = query) }
    }

    fun selectTab(tab: DiscoverTab) {
        _filterState.update { it.copy(selectedTab = tab) }
    }

    fun selectDistanceFilter(option: DistanceFilterOption) {
        _filterState.update { it.copy(distanceFilter = option) }
        viewModelScope.launch {
            repository.savePreferredDistanceKm(option.radiusKm)
        }
    }

    fun selectDistrictFilter(district: String?) {
        _filterState.update { it.copy(selectedDistrict = district) }
    }

    fun applyAdvancedFilters(
        gender: GenderOption?,
        minAge: Int,
        maxAge: Int,
        cityFilter: String,
        district: String?,
        preference: FriendshipPreference?
    ) {
        _filterState.update {
            it.copy(
                selectedGender = gender,
                minAge = minAge.coerceIn(AppConstants.MIN_ADULT_AGE, 80),
                maxAge = maxAge.coerceIn(minAge.coerceAtLeast(AppConstants.MIN_ADULT_AGE), 80),
                cityFilter = cityFilter.trim(),
                selectedDistrict = district,
                selectedPreference = preference
            )
        }
    }

    fun resetFilters() {
        _filterState.update {
            DiscoverFilterState(selectedTab = it.selectedTab)
        }
        viewModelScope.launch {
            repository.savePreferredDistanceKm(DistanceFilterOption.ENTIRE_MAHARASHTRA.radiusKm)
        }
    }

    fun sendFriendRequest(senderDisplayName: String, target: PublicProfile) {
        viewModelScope.launch {
            _busyTargetUid.value = target.userId
            val res = repository.sendFriendRequest(senderDisplayName, target)
            _busyTargetUid.value = null
            res.fold(
                onSuccess = {
                    _banner.value = ActionBanner("Friend request sent to ${target.displayName}")
                },
                onFailure = { e ->
                    _banner.value = ActionBanner(e.localizedMessage ?: "Could not send friend request", isError = true)
                }
            )
        }
    }

    fun acceptFriendRequest(requestId: String, memberName: String) {
        viewModelScope.launch {
            val res = repository.acceptFriendRequest(requestId)
            res.fold(
                onSuccess = {
                    _banner.value = ActionBanner("You are now friends with $memberName")
                },
                onFailure = { e ->
                    _banner.value = ActionBanner(e.localizedMessage ?: "Could not accept request", isError = true)
                }
            )
        }
    }

    fun cancelFriendRequest(requestId: String) {
        viewModelScope.launch {
            val res = repository.cancelFriendRequest(requestId)
            res.fold(
                onSuccess = { _banner.value = ActionBanner("Friend request cancelled") },
                onFailure = { e ->
                    _banner.value = ActionBanner(e.localizedMessage ?: "Could not cancel request", isError = true)
                }
            )
        }
    }

    fun toggleLike(target: PublicProfile, currentlyLiked: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleProfileLike(target.userId, currentlyLiked)
            res.fold(
                onSuccess = { nowLiked ->
                    _banner.value = ActionBanner(
                        if (nowLiked) "Liked ${target.displayName}'s profile" else "Removed like"
                    )
                },
                onFailure = { e ->
                    _banner.value = ActionBanner(e.localizedMessage ?: "Failed to update like", isError = true)
                }
            )
        }
    }

    fun blockUser(target: PublicProfile) {
        viewModelScope.launch {
            _busyTargetUid.value = target.userId
            val res = repository.blockUser(target)
            _busyTargetUid.value = null
            res.fold(
                onSuccess = {
                    _banner.value = ActionBanner("${target.displayName} has been blocked and hidden.")
                },
                onFailure = { e ->
                    _banner.value = ActionBanner(e.localizedMessage ?: "Failed to block user", isError = true)
                }
            )
        }
    }

    fun reportUser(target: PublicProfile, reason: ReportReason, details: String) {
        viewModelScope.launch {
            _busyTargetUid.value = target.userId
            val res = repository.reportUser(target, reason, details)
            _busyTargetUid.value = null
            res.fold(
                onSuccess = {
                    _banner.value = ActionBanner("Report submitted to Admin for safety review.")
                },
                onFailure = { e ->
                    _banner.value = ActionBanner(e.localizedMessage ?: "Failed to submit report", isError = true)
                }
            )
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackMessage: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackMessage, rootError)
                emit(UiState.Error(rootError.message ?: fallbackMessage))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private companion object {
        const val TAG = "DiscoverViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
