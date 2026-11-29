package com.example.domain

import com.example.core.config.AppConstants
import com.example.core.location.ApproxPoint
import com.example.core.location.MaharashtraGeoHelper
import com.example.data.model.DateInvitationInput
import com.example.data.model.DatingDiscoveryCardItem
import com.example.data.model.DatingFilterState
import com.example.data.model.DatingProfile
import com.example.data.model.DatingProfileFormInput
import com.example.data.model.PreferredGenderOption
import java.text.SimpleDateFormat
import java.util.Locale

sealed interface DatingValidationResult {
    data object Valid : DatingValidationResult
    data class Invalid(val message: String) : DatingValidationResult
}

/**
 * Pure Kotlin domain validation, discovery filtering, ranking, and anti-spam rate limiting
 * for S Friend Group Phase 5 Dating, Matching & Date Invitations.
 */
object DatingFilterAndValidationEngine {

    const val RECENTLY_JOINED_WINDOW_MS = 14L * 24L * 60L * 60L * 1000L
    const val MAX_INTERESTS = 12
    const val MIN_BIO_LENGTH = 0
    const val MAX_BIO_LENGTH = 400
    const val MAX_INVITATION_MESSAGE_LENGTH = 300
    const val MAX_INTRO_MESSAGE_LENGTH = 240

    private val ISO_DATE_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
    private val ALLOWED_DISTANCE_OPTIONS = setOf(0, 5, 10, 25, 50, 100)

    fun validateDatingProfileInput(input: DatingProfileFormInput): DatingValidationResult {
        val cleanName = input.displayName.trim()
        if (cleanName.length !in 2..40) {
            return DatingValidationResult.Invalid("Display name must be between 2 and 40 characters.")
        }
        if (ChatSecurityHelper.containsMobileNumber(cleanName)) {
            return DatingValidationResult.Invalid("Mobile numbers are not allowed in display names.")
        }
        if (input.age < AppConstants.MIN_ADULT_AGE || input.age > 100) {
            return DatingValidationResult.Invalid("Only adults aged 18 years or older can join Dating.")
        }
        if (input.district.trim() !in AppConstants.MAHARASHTRA_DISTRICTS) {
            return DatingValidationResult.Invalid("Please select a valid district in Maharashtra.")
        }
        if (input.city.trim().isEmpty() || input.city.trim().length > 60) {
            return DatingValidationResult.Invalid("Please enter your city or town in Maharashtra.")
        }
        val cleanBio = input.bio.trim()
        if (cleanBio.length > MAX_BIO_LENGTH) {
            return DatingValidationResult.Invalid("Bio must be $MAX_BIO_LENGTH characters or fewer.")
        }
        if (ChatSecurityHelper.containsMobileNumber(cleanBio)) {
            return DatingValidationResult.Invalid("Do not include phone numbers in your dating bio.")
        }
        val cleanOccupation = input.occupation.trim()
        if (cleanOccupation.length > 80) {
            return DatingValidationResult.Invalid("Occupation must be 80 characters or fewer.")
        }
        if (ChatSecurityHelper.containsMobileNumber(cleanOccupation)) {
            return DatingValidationResult.Invalid("Do not include phone numbers in your occupation.")
        }
        if (input.interests.size > MAX_INTERESTS) {
            return DatingValidationResult.Invalid("Select up to $MAX_INTERESTS interests.")
        }
        if (input.minimumAge < AppConstants.MIN_ADULT_AGE || input.minimumAge > 95) {
            return DatingValidationResult.Invalid("Minimum age preference must be at least 18.")
        }
        if (input.maximumAge < input.minimumAge || input.maximumAge > 100) {
            return DatingValidationResult.Invalid("Maximum age must be greater than or equal to minimum age.")
        }
        if (input.maximumDistanceKm !in ALLOWED_DISTANCE_OPTIONS) {
            return DatingValidationResult.Invalid("Please select a valid distance preference.")
        }
        return DatingValidationResult.Valid
    }

    fun validateDatingIntroMessage(introMessage: String): DatingValidationResult {
        val clean = introMessage.trim()
        if (clean.length > MAX_INTRO_MESSAGE_LENGTH) {
            return DatingValidationResult.Invalid("Intro message must be $MAX_INTRO_MESSAGE_LENGTH characters or fewer.")
        }
        if (ChatSecurityHelper.containsMobileNumber(clean)) {
            return DatingValidationResult.Invalid("For your safety, mobile numbers cannot be shared in dating requests.")
        }
        return DatingValidationResult.Valid
    }

    fun validateDateInvitationInput(input: DateInvitationInput): DatingValidationResult {
        if (!input.safetyReminderAcknowledged) {
            return DatingValidationResult.Invalid("Please confirm the public-venue safety reminder before sending.")
        }
        val date = input.proposedDate.trim()
        if (!isValidIsoDate(date)) {
            return DatingValidationResult.Invalid("Please enter a valid date in YYYY-MM-DD format.")
        }
        val time = input.proposedTime.trim()
        if (time.length !in 3..32) {
            return DatingValidationResult.Invalid("Please specify a proposed meeting time (e.g. 05:30 PM).")
        }
        val place = input.meetingPlace.trim()
        if (place.length !in 2..120) {
            return DatingValidationResult.Invalid("Please name a public meeting venue (cafe, restaurant, mall, or park).")
        }
        if (ChatSecurityHelper.containsMobileNumber(place)) {
            return DatingValidationResult.Invalid("Do not put mobile numbers in the meeting venue.")
        }
        if (input.city.trim().isEmpty() || input.city.trim().length > 60) {
            return DatingValidationResult.Invalid("Please enter the Maharashtra city for the meeting.")
        }
        if (input.district.trim() !in AppConstants.MAHARASHTRA_DISTRICTS) {
            return DatingValidationResult.Invalid("Meetings must be in a valid Maharashtra district.")
        }
        val msg = input.message.trim()
        if (msg.length > MAX_INVITATION_MESSAGE_LENGTH) {
            return DatingValidationResult.Invalid("Invitation message must be $MAX_INVITATION_MESSAGE_LENGTH characters or fewer.")
        }
        if (ChatSecurityHelper.containsMobileNumber(msg)) {
            return DatingValidationResult.Invalid("Mobile numbers cannot be included in date invitation messages.")
        }
        return DatingValidationResult.Valid
    }

    fun validateCounterProposal(
        date: String,
        time: String,
        place: String,
        note: String
    ): DatingValidationResult {
        if (!isValidIsoDate(date.trim())) {
            return DatingValidationResult.Invalid("Please enter a valid date in YYYY-MM-DD format.")
        }
        if (time.trim().length !in 3..32) {
            return DatingValidationResult.Invalid("Please enter a valid meeting time.")
        }
        val cleanPlace = place.trim()
        if (cleanPlace.length !in 2..120) {
            return DatingValidationResult.Invalid("Please suggest a public meeting place.")
        }
        if (ChatSecurityHelper.containsMobileNumber(cleanPlace) || ChatSecurityHelper.containsMobileNumber(note)) {
            return DatingValidationResult.Invalid("Do not include phone numbers in counter-proposals.")
        }
        if (note.trim().length > 240) {
            return DatingValidationResult.Invalid("Note must be 240 characters or fewer.")
        }
        return DatingValidationResult.Valid
    }

    fun isValidIsoDate(raw: String): Boolean {
        if (!ISO_DATE_REGEX.matches(raw)) return false
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
            sdf.parse(raw) != null
        } catch (_: Exception) {
            false
        }
    }

    fun resolveDatingApproxPoint(profile: DatingProfile): ApproxPoint? {
        val lat = profile.approxLat
        val lng = profile.approxLng
        if (lat != null && lng != null && MaharashtraGeoHelper.isWithinMaharashtra(lat, lng)) {
            return ApproxPoint(lat, lng)
        }
        return MaharashtraGeoHelper.districtCenter(profile.district)
    }

    /**
     * Filters and ranks candidate dating profiles for the Discover card stack.
     * Excludes self, inactive, discovery-paused, suspended, non-Maharashtra, underage,
     * blocked, passed, already-matched, and already-liked profiles.
     */
    fun buildDiscoveryFeed(
        candidates: List<DatingProfile>,
        currentUid: String,
        ownDatingProfile: DatingProfile?,
        referencePoint: ApproxPoint?,
        filters: DatingFilterState,
        blockedUids: Set<String>,
        passedUids: Set<String>,
        likedUids: Set<String>,
        likedMeUids: Set<String>,
        matchedUids: Set<String>,
        pendingRequestUids: Set<String>,
        premiumUids: Set<String> = emptySet(),
        nowMillis: Long = System.currentTimeMillis()
    ): List<DatingDiscoveryCardItem> {
        val ownInterests = ownDatingProfile?.interests?.map { it.lowercase(Locale.US) }?.toSet().orEmpty()
        val cityNeedle = filters.cityFilter.trim().lowercase(Locale.US)
        val filterInterestsLower = filters.selectedInterests.map { it.lowercase(Locale.US) }.toSet()

        return candidates.asSequence()
            .filter { candidate ->
                val targetUid = candidate.userId.ifBlank { candidate.id }
                targetUid.isNotBlank() &&
                    targetUid != currentUid &&
                    targetUid !in blockedUids &&
                    targetUid !in passedUids &&
                    targetUid !in matchedUids &&
                    targetUid !in likedUids &&
                    candidate.datingActive &&
                    candidate.discoveryEnabled &&
                    !candidate.accountSuspended &&
                    candidate.age >= AppConstants.MIN_ADULT_AGE &&
                    candidate.state.equals(AppConstants.TARGET_STATE, ignoreCase = true) &&
                    candidate.district in AppConstants.MAHARASHTRA_DISTRICTS
            }
            .filter { candidate ->
                val genderMatch = filters.preferredGender == PreferredGenderOption.ANY ||
                    candidate.gender.equals(filters.preferredGender.code, ignoreCase = true)
                val ageMatch = candidate.age.toInt() in filters.minAge..filters.maxAge
                val districtMatch = filters.selectedDistrict.isNullOrBlank() ||
                    candidate.district.equals(filters.selectedDistrict, ignoreCase = true)
                val cityMatch = cityNeedle.isBlank() ||
                    candidate.city.lowercase(Locale.US).contains(cityNeedle) ||
                    candidate.district.lowercase(Locale.US).contains(cityNeedle)
                val prefMatch = filters.relationshipPreference == null ||
                    candidate.relationshipPreference.equals(filters.relationshipPreference.code, ignoreCase = true)
                val interestMatch = filterInterestsLower.isEmpty() ||
                    candidate.interests.any { it.lowercase(Locale.US) in filterInterestsLower }
                val verifiedMatch = !filters.verifiedOnly || candidate.verified
                val recentMatch = !filters.recentlyJoinedOnly || run {
                    val createdMs = candidate.createdAt?.toDate()?.time
                    createdMs == null || (nowMillis - createdMs) <= RECENTLY_JOINED_WINDOW_MS
                }
                genderMatch && ageMatch && districtMatch && cityMatch && prefMatch && interestMatch && verifiedMatch && recentMatch
            }
            .mapNotNull { candidate ->
                val targetUid = candidate.userId.ifBlank { candidate.id }
                val candidatePoint = resolveDatingApproxPoint(candidate)
                val distKm = if (referencePoint != null && candidatePoint != null) {
                    MaharashtraGeoHelper.approximateDistanceKm(referencePoint, candidatePoint)
                } else {
                    null
                }
                val radiusLimit = filters.distanceFilter.radiusKm
                if (radiusLimit > 0 && (distKm == null || distKm > radiusLimit)) {
                    return@mapNotNull null
                }
                val common = candidate.interests.filter { it.lowercase(Locale.US) in ownInterests }
                DatingDiscoveryCardItem(
                    profile = candidate,
                    approxDistanceKm = distKm,
                    commonInterests = common,
                    isLikedByMe = targetUid in likedUids,
                    likedMe = targetUid in likedMeUids,
                    isMatched = targetUid in matchedUids,
                    hasPendingRequest = targetUid in pendingRequestUids,
                    isPremium = targetUid in premiumUids
                )
            }
            .sortedWith(
                compareByDescending<DatingDiscoveryCardItem> { it.likedMe }
                    .thenByDescending { it.profile.verified }
                    .thenByDescending { it.isPremium }
                    .thenByDescending { it.commonInterests.size }
                    .thenBy { it.approxDistanceKm ?: Int.MAX_VALUE }
                    .thenByDescending { it.profile.createdAt?.toDate()?.time ?: 0L }
            )
            .toList()
    }
}

/**
 * Sliding-window client-side anti-spam guard for dating likes, dating requests, and date invitations.
 */
class DatingActionRateLimiter(
    private val maxActionsPerWindow: Int = 20,
    private val windowMillis: Long = 60_000L
) {
    private val timestamps = ArrayDeque<Long>()

    @Synchronized
    fun checkAndRecord(nowMillis: Long = System.currentTimeMillis()): RateLimitDecision {
        while (timestamps.isNotEmpty() && nowMillis - timestamps.first() > windowMillis) {
            timestamps.removeFirst()
        }
        if (timestamps.size >= maxActionsPerWindow) {
            return RateLimitDecision.Blocked(
                "Too many dating actions in a short time. Please pause for a minute to keep the community spam-free."
            )
        }
        timestamps.addLast(nowMillis)
        return RateLimitDecision.Allowed
    }
}
