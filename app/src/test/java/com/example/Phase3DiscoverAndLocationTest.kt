package com.example

import com.example.core.config.AppConstants
import com.example.core.location.ApproxPoint
import com.example.core.location.MaharashtraGeoHelper
import com.example.data.model.DiscoverFilterState
import com.example.data.model.DiscoverTab
import com.example.data.model.DistanceFilterOption
import com.example.data.model.FriendConnectionStatus
import com.example.data.model.FriendRequest
import com.example.data.model.FriendshipPreference
import com.example.data.model.GenderOption
import com.example.data.model.PublicProfile
import com.example.domain.DiscoverFilterEngine
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Automated JVM tests verifying all 10 Phase 3 GPS Location & Nearby Friend Discovery scenarios.
 */
class Phase3DiscoverAndLocationTest {

    private fun sampleMember(
        uid: String,
        name: String,
        age: Long = 26,
        gender: GenderOption = GenderOption.MALE,
        district: String = "Amravati",
        city: String = "Amravati",
        pref: FriendshipPreference = FriendshipPreference.FRIENDSHIP,
        approxLat: Double? = null,
        approxLng: Double? = null,
        discoveryEnabled: Boolean = true,
        accountActive: Boolean = true,
        state: String = AppConstants.TARGET_STATE,
        premiumActive: Boolean = false,
        createdSeconds: Long = 1_700_000_000L
    ): PublicProfile = PublicProfile(
        id = uid,
        userId = uid,
        internalUserId = "SFG-MH-${uid.takeLast(8).uppercase().padStart(8, '0')}",
        displayName = name,
        age = age,
        city = city,
        village = "",
        cityOrVillage = city,
        district = district,
        state = state,
        gender = gender.code,
        bio = "Maharashtra member from $city",
        friendshipPreference = pref.code,
        photoVisible = true,
        locationDiscoveryEnabled = discoveryEnabled,
        approxLat = approxLat,
        approxLng = approxLng,
        premiumActive = premiumActive,
        accountActive = accountActive,
        createdAt = Timestamp(createdSeconds, 0),
        updatedAt = Timestamp(createdSeconds, 0)
    )

    // Test 1: GPS permission granted -> privacy quantization & accurate approximate distance
    @Test
    fun scenario1_gpsGranted_quantizesCoordinatesForPrivacyAndCalculatesApproxDistance() {
        val exactLat = 20.9374123
        val exactLng = 77.7795432
        assertTrue(MaharashtraGeoHelper.isWithinMaharashtra(exactLat, exactLng))

        val quantized = MaharashtraGeoHelper.quantizeForPrivacy(exactLat, exactLng)
        assertNotEquals(exactLat, quantized.lat, 0.0001)
        assertTrue(MaharashtraGeoHelper.isWithinMaharashtra(quantized.lat, quantized.lng))
        assertEquals("Amravati", MaharashtraGeoHelper.nearestDistrict(quantized.lat, quantized.lng))

        val nagpurPoint = MaharashtraGeoHelper.districtCenter("Nagpur")!!
        val distKm = MaharashtraGeoHelper.approximateDistanceKm(quantized, nagpurPoint)
        assertTrue("Amravati to Nagpur should be ~140-155 km, got $distKm", distKm in 130..165)

        // Same bucket returns at least 1 km so exact coordinate is never leaked as 0 km
        assertEquals(1, MaharashtraGeoHelper.approximateDistanceKm(quantized, quantized))
    }

    // Test 2 & 3: GPS permission denied / GPS disabled -> graceful fallback to district center
    @Test
    fun scenario2and3_gpsDeniedOrDisabled_fallsBackGracefullyToDistrictCenter() {
        val currentNoGps = sampleMember(
            uid = "me",
            name = "Rahul",
            district = "Amravati",
            approxLat = null,
            approxLng = null
        )
        val nearbyWardha = sampleMember(
            uid = "u_wardha",
            name = "Sneha",
            district = "Wardha",
            city = "Wardha"
        )

        val resolvedPoint = MaharashtraGeoHelper.resolveProfileApproxPoint(currentNoGps)
        assertNotNull(resolvedPoint)

        val feed = DiscoverFilterEngine.buildDiscoveryFeed(
            currentUserProfile = currentNoGps,
            referencePoint = null, // Simulates GPS denied / GPS disabled
            referenceDistrict = "Amravati",
            allProfiles = listOf(currentNoGps, nearbyWardha),
            blockedUserIds = emptySet(),
            likedTargetIds = emptySet(),
            friendRequests = emptyList(),
            filter = DiscoverFilterState(distanceFilter = DistanceFilterOption.KM_100)
        )
        assertEquals(1, feed.size)
        assertEquals("u_wardha", feed.first().profile.userId)
        assertNotNull(feed.first().approxDistanceKm)
        assertTrue(feed.first().approxDistanceKm!! <= 100)
    }

    // Test 4 & 5: Manual city selection & Maharashtra 36-district filtering
    @Test
    fun scenario4and5_manualCityAndMaharashtra36DistrictFiltering() {
        // Verify all 36 official Maharashtra districts have coordinate centers
        assertEquals(36, AppConstants.MAHARASHTRA_DISTRICTS.size)
        AppConstants.MAHARASHTRA_DISTRICTS.forEach { district ->
            val center = MaharashtraGeoHelper.districtCenter(district)
            assertNotNull("Missing center for $district", center)
            assertTrue("Center outside MH for $district", MaharashtraGeoHelper.isWithinMaharashtra(center!!.lat, center.lng))
        }
        assertFalse(MaharashtraGeoHelper.isWithinMaharashtra(28.6139, 77.2090)) // New Delhi rejected

        val me = sampleMember(uid = "me", name = "Me", district = "Pune", city = "Pune")
        val puneKothrud = sampleMember(uid = "u1", name = "Aarav", district = "Pune", city = "Kothrud")
        val nagpurUser = sampleMember(uid = "u2", name = "Priya", district = "Nagpur", city = "Nagpur")
        val nonMhUser = sampleMember(uid = "u3", name = "Invalid", district = "Jaipur", city = "Jaipur", state = "Rajasthan")

        val filtered = DiscoverFilterEngine.buildDiscoveryFeed(
            currentUserProfile = me,
            referencePoint = MaharashtraGeoHelper.districtCenter("Pune"),
            referenceDistrict = "Pune",
            allProfiles = listOf(me, puneKothrud, nagpurUser, nonMhUser),
            blockedUserIds = emptySet(),
            likedTargetIds = emptySet(),
            friendRequests = emptyList(),
            filter = DiscoverFilterState(
                selectedDistrict = "Pune",
                cityFilter = "Kothrud"
            )
        )
        assertEquals(1, filtered.size)
        assertEquals("u1", filtered.first().profile.userId)
    }

    // Test 6: Distance filtering across 5, 10, 25, 50, 100 km, Entire Maharashtra
    @Test
    fun scenario6_distanceFilteringAllSixTiers() {
        val amravatiBase = ApproxPoint(20.9320, 77.7523)
        val me = sampleMember(uid = "me", name = "Me", district = "Amravati", approxLat = amravatiBase.lat, approxLng = amravatiBase.lng)

        val user3km = sampleMember(uid = "u3km", name = "Near3", district = "Amravati", approxLat = 20.955, approxLng = 77.7523) // ~2.6 km
        val user8km = sampleMember(uid = "u8km", name = "Near8", district = "Amravati", approxLat = 21.005, approxLng = 77.7523) // ~8.1 km
        val user20km = sampleMember(uid = "u20km", name = "Near20", district = "Amravati", approxLat = 21.112, approxLng = 77.7523) // ~20 km
        val user45km = sampleMember(uid = "u45km", name = "Near45", district = "Amravati", approxLat = 21.337, approxLng = 77.7523) // ~45 km
        val user85km = sampleMember(uid = "u85km", name = "Near85", district = "Akola", approxLat = 20.7002, approxLng = 77.0082) // ~81 km
        val userMumbai = sampleMember(uid = "uMumbai", name = "FarMumbai", district = "Mumbai") // ~550+ km

        val all = listOf(me, user3km, user8km, user20km, user45km, user85km, userMumbai)

        fun countFor(option: DistanceFilterOption): Int = DiscoverFilterEngine.buildDiscoveryFeed(
            currentUserProfile = me,
            referencePoint = amravatiBase,
            referenceDistrict = "Amravati",
            allProfiles = all,
            blockedUserIds = emptySet(),
            likedTargetIds = emptySet(),
            friendRequests = emptyList(),
            filter = DiscoverFilterState(distanceFilter = option)
        ).size

        assertEquals(1, countFor(DistanceFilterOption.KM_5))
        assertEquals(2, countFor(DistanceFilterOption.KM_10))
        assertEquals(3, countFor(DistanceFilterOption.KM_25))
        assertEquals(4, countFor(DistanceFilterOption.KM_50))
        assertEquals(5, countFor(DistanceFilterOption.KM_100))
        assertEquals(6, countFor(DistanceFilterOption.ENTIRE_MAHARASHTRA))
    }

    // Test 7: Nearby user discovery tabs + Gender, Age range, Preference & Search filters
    @Test
    fun scenario7_nearbyRecentSuggestedTabsAndProfileFilters() {
        val me = sampleMember(
            uid = "me",
            name = "Rahul",
            district = "Amravati",
            pref = FriendshipPreference.DATING
        )
        val uCloseOld = sampleMember(
            uid = "u1",
            name = "Priya",
            age = 24,
            gender = GenderOption.FEMALE,
            district = "Amravati",
            pref = FriendshipPreference.DATING,
            createdSeconds = 1_700_000_100L
        )
        val uFarNew = sampleMember(
            uid = "u2",
            name = "Rohan",
            age = 31,
            gender = GenderOption.MALE,
            district = "Mumbai",
            pref = FriendshipPreference.FRIENDSHIP,
            createdSeconds = 1_700_009_999L
        )

        // Recently Joined puts newest first
        val recent = DiscoverFilterEngine.buildDiscoveryFeed(
            currentUserProfile = me,
            referencePoint = MaharashtraGeoHelper.districtCenter("Amravati"),
            referenceDistrict = "Amravati",
            allProfiles = listOf(me, uCloseOld, uFarNew),
            blockedUserIds = emptySet(),
            likedTargetIds = emptySet(),
            friendRequests = emptyList(),
            filter = DiscoverFilterState(selectedTab = DiscoverTab.RECENTLY_JOINED)
        )
        assertEquals(listOf("u2", "u1"), recent.map { it.profile.userId })

        // Suggested prioritizes same preference + same district
        val suggested = DiscoverFilterEngine.buildDiscoveryFeed(
            currentUserProfile = me,
            referencePoint = MaharashtraGeoHelper.districtCenter("Amravati"),
            referenceDistrict = "Amravati",
            allProfiles = listOf(me, uCloseOld, uFarNew),
            blockedUserIds = emptySet(),
            likedTargetIds = emptySet(),
            friendRequests = emptyList(),
            filter = DiscoverFilterState(selectedTab = DiscoverTab.SUGGESTED)
        )
        assertEquals(listOf("u1", "u2"), suggested.map { it.profile.userId })

        // Combined Gender + Age Range + Friendship Preference filter
        val filtered = DiscoverFilterEngine.buildDiscoveryFeed(
            currentUserProfile = me,
            referencePoint = MaharashtraGeoHelper.districtCenter("Amravati"),
            referenceDistrict = "Amravati",
            allProfiles = listOf(me, uCloseOld, uFarNew),
            blockedUserIds = emptySet(),
            likedTargetIds = emptySet(),
            friendRequests = emptyList(),
            filter = DiscoverFilterState(
                selectedGender = GenderOption.FEMALE,
                minAge = 20,
                maxAge = 28,
                selectedPreference = FriendshipPreference.DATING
            )
        )
        assertEquals(1, filtered.size)
        assertEquals("u1", filtered.first().profile.userId)
    }

    // Test 8, 9 & 10: Profile visibility, Blocked user exclusion, Chat permissions, & Account without location permission
    @Test
    fun scenario8_9_10_visibilityBlockedExclusionChatPermissionAndNoLocationAccount() {
        val meNoGps = sampleMember(
            uid = "me",
            name = "Amit",
            district = "Nashik",
            approxLat = null,
            approxLng = null,
            discoveryEnabled = false, // Even if own discovery is paused, browsing still works
            premiumActive = false
        )
        val visibleFriend = sampleMember(uid = "u_friend", name = "Meera", district = "Nashik")
        val visibleStranger = sampleMember(uid = "u_stranger", name = "Kiran", district = "Nashik")
        val blockedUser = sampleMember(uid = "u_blocked", name = "BlockedGuy", district = "Nashik")
        val hiddenDiscoveryUser = sampleMember(uid = "u_hidden", name = "PrivateUser", district = "Nashik", discoveryEnabled = false)
        val deactivatedUser = sampleMember(uid = "u_inactive", name = "InactiveUser", district = "Nashik", accountActive = false)
        val minorUser = sampleMember(uid = "u_minor", name = "Under18", age = 17, district = "Nashik")

        val requests = listOf(
            FriendRequest(
                id = "me__u_friend",
                senderUid = "me",
                receiverUid = "u_friend",
                senderDisplayName = "Amit",
                receiverDisplayName = "Meera",
                status = "ACCEPTED"
            ),
            FriendRequest(
                id = "me__u_stranger",
                senderUid = "me",
                receiverUid = "u_stranger",
                senderDisplayName = "Amit",
                receiverDisplayName = "Kiran",
                status = "PENDING"
            )
        )

        val feed = DiscoverFilterEngine.buildDiscoveryFeed(
            currentUserProfile = meNoGps,
            referencePoint = null,
            referenceDistrict = "Nashik",
            allProfiles = listOf(
                meNoGps,
                visibleFriend,
                visibleStranger,
                blockedUser,
                hiddenDiscoveryUser,
                deactivatedUser,
                minorUser
            ),
            blockedUserIds = setOf("u_blocked"),
            likedTargetIds = setOf("u_friend"),
            friendRequests = requests,
            filter = DiscoverFilterState(distanceFilter = DistanceFilterOption.ENTIRE_MAHARASHTRA)
        )

        // Only visibleFriend & visibleStranger appear; self, blocked, hidden, inactive, and under-18 are excluded
        assertEquals(setOf("u_friend", "u_stranger"), feed.map { it.profile.userId }.toSet())

        val friendCard = feed.first { it.profile.userId == "u_friend" }
        assertEquals(FriendConnectionStatus.FRIENDS, friendCard.connectionStatus)
        assertTrue(friendCard.isLiked)
        assertTrue("Accepted friend must unlock Start Chat", friendCard.canStartChat)

        val strangerCard = feed.first { it.profile.userId == "u_stranger" }
        assertEquals(FriendConnectionStatus.REQUEST_SENT, strangerCard.connectionStatus)
        assertFalse("Pending non-friend on Free tier must not unlock Start Chat", strangerCard.canStartChat)
    }
}
