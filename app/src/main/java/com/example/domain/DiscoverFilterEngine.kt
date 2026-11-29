package com.example.domain

import com.example.core.config.AppConstants
import com.example.core.location.ApproxPoint
import com.example.core.location.MaharashtraGeoHelper
import com.example.data.model.DiscoverFilterState
import com.example.data.model.DiscoverMemberCardItem
import com.example.data.model.DiscoverTab
import com.example.data.model.DistanceFilterOption
import com.example.data.model.FriendConnectionStatus
import com.example.data.model.FriendRequest
import com.example.data.model.PublicProfile

/**
 * Pure Kotlin domain engine for Phase 3 Maharashtra Nearby Friend Discovery.
 * Enforces:
 * - Self exclusion, inactive/hidden profile exclusion, non-Maharashtra exclusion
 * - Blocked user exclusion
 * - Distance filtering (5 / 10 / 25 / 50 / 100 km / Entire Maharashtra)
 * - Gender, Age Range, District, City, Friendship Preference, and Search filtering
 * - Friend connection status resolution & Chat permission gating
 * - Sorting for Nearby Friends, Recently Joined, and Suggested Friends
 */
object DiscoverFilterEngine {

    fun buildDiscoveryFeed(
        currentUserProfile: PublicProfile,
        referencePoint: ApproxPoint?,
        referenceDistrict: String,
        allProfiles: List<PublicProfile>,
        blockedUserIds: Set<String>,
        likedTargetIds: Set<String>,
        friendRequests: List<FriendRequest>,
        filter: DiscoverFilterState
    ): List<DiscoverMemberCardItem> {
        val currentUid = currentUserProfile.userId
        val effectiveRefPoint = referencePoint
            ?: MaharashtraGeoHelper.resolveProfileApproxPoint(currentUserProfile)
            ?: MaharashtraGeoHelper.districtCenter(referenceDistrict)

        val queryLower = filter.searchQuery.trim().lowercase()
        val cityLower = filter.cityFilter.trim().lowercase()

        val candidates = allProfiles
            .asSequence()
            .filter { candidate ->
                candidate.userId.isNotBlank() &&
                    candidate.userId != currentUid &&
                    candidate.accountActive &&
                    candidate.locationDiscoveryEnabled &&
                    !candidate.profileVisibility.equals("HIDDEN", ignoreCase = true) &&
                    candidate.state == AppConstants.TARGET_STATE &&
                    candidate.district in AppConstants.MAHARASHTRA_DISTRICTS &&
                    candidate.age >= AppConstants.MIN_ADULT_AGE &&
                    candidate.userId !in blockedUserIds
            }
            .map { candidate ->
                val targetPoint = MaharashtraGeoHelper.resolveProfileApproxPoint(candidate)
                val approxDistKm = if (effectiveRefPoint != null && targetPoint != null) {
                    MaharashtraGeoHelper.approximateDistanceKm(effectiveRefPoint, targetPoint)
                } else {
                    null
                }

                val (status, activeReqId) = resolveConnectionStatus(
                    currentUid = currentUid,
                    targetUid = candidate.userId,
                    requests = friendRequests
                )

                val canChat = status == FriendConnectionStatus.FRIENDS || currentUserProfile.premiumActive

                DiscoverMemberCardItem(
                    profile = candidate,
                    approxDistanceKm = approxDistKm,
                    isLiked = candidate.userId in likedTargetIds,
                    connectionStatus = status,
                    activeRequestId = activeReqId,
                    canStartChat = canChat
                )
            }
            .filter { item ->
                val p = item.profile

                // Distance filter
                val passesDistance = when (filter.distanceFilter) {
                    DistanceFilterOption.ENTIRE_MAHARASHTRA -> true
                    else -> {
                        val dist = item.approxDistanceKm
                        dist != null && dist <= filter.distanceFilter.radiusKm
                    }
                }

                // District filter
                val passesDistrict = filter.selectedDistrict.isNullOrBlank() ||
                    p.district.equals(filter.selectedDistrict, ignoreCase = true)

                // City / village filter
                val passesCity = cityLower.isEmpty() ||
                    p.city.lowercase().contains(cityLower) ||
                    p.village.lowercase().contains(cityLower) ||
                    p.cityOrVillage.lowercase().contains(cityLower)

                // Gender filter
                val passesGender = filter.selectedGender == null ||
                    p.gender.equals(filter.selectedGender.code, ignoreCase = true)

                // Age range filter
                val passesAge = p.age in filter.minAge..filter.maxAge

                // Friendship preference filter
                val passesPreference = filter.selectedPreference == null ||
                    p.friendshipPreference.equals(filter.selectedPreference.code, ignoreCase = true)

                // Free-text search query
                val passesSearch = queryLower.isEmpty() ||
                    p.displayName.lowercase().contains(queryLower) ||
                    p.cityOrVillage.lowercase().contains(queryLower) ||
                    p.district.lowercase().contains(queryLower) ||
                    p.bio.lowercase().contains(queryLower)

                passesDistance && passesDistrict && passesCity && passesGender &&
                    passesAge && passesPreference && passesSearch
            }
            .toList()

        return when (filter.selectedTab) {
            DiscoverTab.NEARBY -> candidates.sortedWith(
                compareBy<DiscoverMemberCardItem> { it.approxDistanceKm ?: Int.MAX_VALUE }
                    .thenByDescending { it.profile.premiumActive }
                    .thenByDescending { it.profile.updatedAt?.seconds ?: 0L }
            )

            DiscoverTab.RECENTLY_JOINED -> candidates.sortedWith(
                compareByDescending<DiscoverMemberCardItem> { it.profile.createdAt?.seconds ?: 0L }
                    .thenByDescending { it.profile.premiumActive }
                    .thenBy { it.approxDistanceKm ?: Int.MAX_VALUE }
            )

            DiscoverTab.SUGGESTED -> candidates.sortedWith(
                compareByDescending<DiscoverMemberCardItem> { item ->
                    suggestionScore(
                        currentUser = currentUserProfile,
                        referenceDistrict = referenceDistrict,
                        item = item
                    )
                }.thenBy { it.approxDistanceKm ?: Int.MAX_VALUE }
            )
        }
    }

    fun resolveConnectionStatus(
        currentUid: String,
        targetUid: String,
        requests: List<FriendRequest>
    ): Pair<FriendConnectionStatus, String?> {
        val relevant = requests.filter {
            (it.senderUid == currentUid && it.receiverUid == targetUid) ||
                (it.senderUid == targetUid && it.receiverUid == currentUid)
        }
        val accepted = relevant.firstOrNull { it.status == "ACCEPTED" }
        if (accepted != null) return FriendConnectionStatus.FRIENDS to accepted.id

        val incomingPending = relevant.firstOrNull {
            it.senderUid == targetUid && it.receiverUid == currentUid && it.status == "PENDING"
        }
        if (incomingPending != null) return FriendConnectionStatus.REQUEST_RECEIVED to incomingPending.id

        val outgoingPending = relevant.firstOrNull {
            it.senderUid == currentUid && it.receiverUid == targetUid && it.status == "PENDING"
        }
        if (outgoingPending != null) return FriendConnectionStatus.REQUEST_SENT to outgoingPending.id

        return FriendConnectionStatus.NONE to null
    }

    private fun suggestionScore(
        currentUser: PublicProfile,
        referenceDistrict: String,
        item: DiscoverMemberCardItem
    ): Int {
        var score = 0
        val p = item.profile
        if (p.friendshipPreference == currentUser.friendshipPreference) score += 40
        if (p.district.equals(referenceDistrict, ignoreCase = true)) score += 30
        if (p.city.isNotBlank() && p.city.equals(currentUser.city, ignoreCase = true)) score += 15
        val dist = item.approxDistanceKm
        if (dist != null) {
            score += when {
                dist <= 10 -> 25
                dist <= 25 -> 18
                dist <= 50 -> 10
                dist <= 100 -> 5
                else -> 0
            }
        }
        if (p.bio.isNotBlank()) score += 5
        if (p.photoVisible && !p.photoUri.isNullOrBlank()) score += 5
        if (p.premiumActive) score += 15
        return score
    }
}
