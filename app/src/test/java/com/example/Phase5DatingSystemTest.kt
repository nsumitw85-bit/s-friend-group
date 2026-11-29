package com.example

import com.example.core.config.AppLanguage
import com.example.core.config.stringsFor
import com.example.core.location.MaharashtraGeoHelper
import com.example.data.model.DateInvitation
import com.example.data.model.DateInvitationInput
import com.example.data.model.DateInvitationStatus
import com.example.data.model.DatingFilterState
import com.example.data.model.DatingMatch
import com.example.data.model.DatingProfile
import com.example.data.model.DatingProfileFormInput
import com.example.data.model.DistanceFilterOption
import com.example.data.model.GenderOption
import com.example.data.model.PreferredGenderOption
import com.example.data.model.RelationshipPreference
import com.example.data.model.ReportReason
import com.example.data.model.VenueCategory
import com.example.domain.DatingActionRateLimiter
import com.example.domain.DatingFilterAndValidationEngine
import com.example.domain.DatingValidationResult
import com.example.domain.RateLimitDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase5DatingSystemTest {

    private fun validProfileInput() = DatingProfileFormInput(
        displayName = "Aarav Pune",
        age = 26,
        gender = GenderOption.MALE,
        city = "Pune",
        district = "Pune",
        bio = "Love coffee, Sahyadri treks, and Marathi cinema.",
        occupation = "Software Engineer",
        interests = listOf("Coffee & Cafes", "Trekking", "Music"),
        relationshipPreference = RelationshipPreference.SERIOUS_RELATIONSHIP,
        preferredGender = PreferredGenderOption.FEMALE,
        minimumAge = 22,
        maximumAge = 32,
        maximumDistanceKm = 50,
        profilePhotoUrl = null,
        photoVisible = true,
        datingActive = true,
        discoveryEnabled = true,
        allowDatingRequests = true,
        showIncomingLikesConsent = true
    )

    @Test
    fun datingProfileValidation_rejectsUnder18AndOutsideMaharashtraAndPhoneLeaks() {
        assertTrue(
            DatingFilterAndValidationEngine.validateDatingProfileInput(validProfileInput()) is DatingValidationResult.Valid
        )

        val underage = validProfileInput().copy(age = 17)
        assertTrue(
            DatingFilterAndValidationEngine.validateDatingProfileInput(underage) is DatingValidationResult.Invalid
        )

        val outsideMh = validProfileInput().copy(district = "Jaipur")
        assertTrue(
            DatingFilterAndValidationEngine.validateDatingProfileInput(outsideMh) is DatingValidationResult.Invalid
        )

        val phoneInBio = validProfileInput().copy(bio = "Ping me on +91 9876543210 anytime")
        assertTrue(
            DatingFilterAndValidationEngine.validateDatingProfileInput(phoneInBio) is DatingValidationResult.Invalid
        )

        val phoneInName = validProfileInput().copy(displayName = "Call 9123456789")
        assertTrue(
            DatingFilterAndValidationEngine.validateDatingProfileInput(phoneInName) is DatingValidationResult.Invalid
        )

        val badAgeRange = validProfileInput().copy(minimumAge = 35, maximumAge = 25)
        assertTrue(
            DatingFilterAndValidationEngine.validateDatingProfileInput(badAgeRange) is DatingValidationResult.Invalid
        )
    }

    @Test
    fun discoveryFeed_excludesBlockedPassedInactiveSuspendedAndAppliesAllFilters() {
        val own = DatingProfile(
            id = "u_self",
            userId = "u_self",
            displayName = "Self",
            age = 26,
            gender = GenderOption.MALE.code,
            city = "Pune",
            district = "Pune",
            state = "Maharashtra",
            interests = listOf("Coffee & Cafes", "Music"),
            approxLat = 18.52,
            approxLng = 73.86
        )

        val puneVerified = DatingProfile(
            id = "u_pune_v",
            userId = "u_pune_v",
            displayName = "Meera",
            age = 25,
            gender = GenderOption.FEMALE.code,
            city = "Kothrud",
            district = "Pune",
            state = "Maharashtra",
            interests = listOf("Coffee & Cafes", "Trekking"),
            relationshipPreference = RelationshipPreference.SERIOUS_RELATIONSHIP.code,
            approxLat = 18.51,
            approxLng = 73.81,
            verified = true,
            datingActive = true,
            discoveryEnabled = true
        )

        val nagpurFar = DatingProfile(
            id = "u_nagpur",
            userId = "u_nagpur",
            displayName = "Priya",
            age = 27,
            gender = GenderOption.FEMALE.code,
            city = "Nagpur",
            district = "Nagpur",
            state = "Maharashtra",
            interests = listOf("Music"),
            relationshipPreference = RelationshipPreference.SERIOUS_RELATIONSHIP.code,
            verified = false,
            datingActive = true,
            discoveryEnabled = true
        )

        val blockedUser = puneVerified.copy(id = "u_blocked", userId = "u_blocked", displayName = "Blocked")
        val passedUser = puneVerified.copy(id = "u_passed", userId = "u_passed", displayName = "Passed")
        val pausedUser = puneVerified.copy(id = "u_paused", userId = "u_paused", discoveryEnabled = false)
        val suspendedUser = puneVerified.copy(id = "u_susp", userId = "u_susp", accountSuspended = true)
        val outsideMh = puneVerified.copy(id = "u_out", userId = "u_out", state = "Gujarat", district = "Surat")

        val all = listOf(own, puneVerified, nagpurFar, blockedUser, passedUser, pausedUser, suspendedUser, outsideMh)
        val refPoint = MaharashtraGeoHelper.districtCenter("Pune")

        val nearbyFiltered = DatingFilterAndValidationEngine.buildDiscoveryFeed(
            candidates = all,
            currentUid = "u_self",
            ownDatingProfile = own,
            referencePoint = refPoint,
            filters = DatingFilterState(
                preferredGender = PreferredGenderOption.FEMALE,
                minAge = 22,
                maxAge = 30,
                distanceFilter = DistanceFilterOption.KM_25,
                relationshipPreference = RelationshipPreference.SERIOUS_RELATIONSHIP,
                verifiedOnly = true
            ),
            blockedUids = setOf("u_blocked"),
            passedUids = setOf("u_passed"),
            likedUids = emptySet(),
            likedMeUids = setOf("u_pune_v"),
            matchedUids = emptySet(),
            pendingRequestUids = emptySet()
        )

        assertEquals(1, nearbyFiltered.size)
        assertEquals("u_pune_v", nearbyFiltered.first().profile.userId)
        assertTrue(nearbyFiltered.first().likedMe)
        assertEquals(listOf("Coffee & Cafes"), nearbyFiltered.first().commonInterests)

        // Entire Maharashtra filter includes Nagpur too
        val allMh = DatingFilterAndValidationEngine.buildDiscoveryFeed(
            candidates = all,
            currentUid = "u_self",
            ownDatingProfile = own,
            referencePoint = refPoint,
            filters = DatingFilterState(
                preferredGender = PreferredGenderOption.FEMALE,
                distanceFilter = DistanceFilterOption.ENTIRE_MAHARASHTRA
            ),
            blockedUids = setOf("u_blocked"),
            passedUids = setOf("u_passed"),
            likedUids = emptySet(),
            likedMeUids = emptySet(),
            matchedUids = emptySet(),
            pendingRequestUids = emptySet()
        )
        assertEquals(listOf("u_pune_v", "u_nagpur"), allMh.map { it.profile.userId })
    }

    @Test
    fun dateInvitationAndCounterProposalValidation_enforcesSafetyAndPublicVenueAndNoPhones() {
        val match = DatingMatch(
            id = "u1__u2",
            matchId = "u1__u2",
            participants = listOf("u1", "u2"),
            status = "MATCHED",
            participantNames = mapOf("u1" to "Aarav", "u2" to "Meera"),
            participantCities = mapOf("u1" to "Pune", "u2" to "Pune"),
            participantAges = mapOf("u1" to 26L, "u2" to 25L)
        )

        assertEquals("u2", match.otherParticipantId("u1"))
        assertEquals("Meera", match.otherName("u1"))
        assertEquals(25, match.otherAge("u1"))

        val validInvite = DateInvitationInput(
            match = match,
            proposedDate = "2027-01-15",
            proposedTime = "05:30 PM",
            venueCategory = VenueCategory.CAFE,
            meetingPlace = "Cafe Goodluck, FC Road",
            city = "Pune",
            district = "Pune",
            message = "Would love to meet for coffee in a public cafe.",
            safetyReminderAcknowledged = true
        )
        assertTrue(DatingFilterAndValidationEngine.validateDateInvitationInput(validInvite) is DatingValidationResult.Valid)

        // Safety acknowledgement required
        assertTrue(
            DatingFilterAndValidationEngine.validateDateInvitationInput(
                validInvite.copy(safetyReminderAcknowledged = false)
            ) is DatingValidationResult.Invalid
        )

        // Phone number in message rejected
        assertTrue(
            DatingFilterAndValidationEngine.validateDateInvitationInput(
                validInvite.copy(message = "Call me on 9876543210 before coming")
            ) is DatingValidationResult.Invalid
        )

        // Invalid date format rejected
        assertTrue(
            DatingFilterAndValidationEngine.validateDateInvitationInput(
                validInvite.copy(proposedDate = "15-01-2027")
            ) is DatingValidationResult.Invalid
        )

        // Counter-proposal check
        assertTrue(
            DatingFilterAndValidationEngine.validateCounterProposal(
                date = "2027-01-18",
                time = "06:00 PM",
                place = "Phoenix Marketcity Mall",
                note = "Evening works better for me"
            ) is DatingValidationResult.Valid
        )
        assertTrue(
            DatingFilterAndValidationEngine.validateCounterProposal(
                date = "2027-01-18",
                time = "06:00 PM",
                place = "Call 9876501234",
                note = ""
            ) is DatingValidationResult.Invalid
        )
    }

    @Test
    fun dateInvitationAwaitingResponse_respectsConsentTurnTaking() {
        val pending = DateInvitation(
            senderUid = "u1",
            receiverUid = "u2",
            status = DateInvitationStatus.PENDING.code
        )
        assertFalse(pending.isAwaitingMyResponse("u1"))
        assertTrue(pending.isAwaitingMyResponse("u2"))

        val counteredByReceiver = pending.copy(
            status = DateInvitationStatus.COUNTER_PROPOSED.code,
            counterProposedByUid = "u2"
        )
        assertTrue(counteredByReceiver.isAwaitingMyResponse("u1"))
        assertFalse(counteredByReceiver.isAwaitingMyResponse("u2"))
    }

    @Test
    fun rateLimiterAndDatingReportCategories_workCorrectly() {
        val limiter = DatingActionRateLimiter(maxActionsPerWindow = 3, windowMillis = 10_000L)
        assertEquals(RateLimitDecision.Allowed, limiter.checkAndRecord(1_000L))
        assertEquals(RateLimitDecision.Allowed, limiter.checkAndRecord(2_000L))
        assertEquals(RateLimitDecision.Allowed, limiter.checkAndRecord(3_000L))
        assertTrue(limiter.checkAndRecord(4_000L) is RateLimitDecision.Blocked)
        assertEquals(RateLimitDecision.Allowed, limiter.checkAndRecord(12_000L))

        assertEquals(8, ReportReason.DATING_REPORT_REASONS.size)
        assertTrue(ReportReason.IMPERSONATION in ReportReason.DATING_REPORT_REASONS)
        assertTrue(ReportReason.UNDERAGE in ReportReason.DATING_REPORT_REASONS)
    }

    @Test
    fun appStrings_resolvesAllLanguagesWithoutLargeConstructor() {
        AppLanguage.entries.forEach { lang ->
            val strings = stringsFor(lang)
            assertEquals("S Friend Group", strings.appName)
            assertTrue(strings.datingHubTitle.isNotBlank())
            assertTrue(strings.adminRejectVerificationBtn.isNotBlank())
        }
    }
}
