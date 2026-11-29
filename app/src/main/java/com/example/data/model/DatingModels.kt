package com.example.data.model

import androidx.annotation.Keep
import com.example.core.config.AppConstants
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class DatingSection {
    DISCOVER,
    MY_LIKES,
    LIKED_ME,
    MATCHES,
    REQUESTS,
    INVITATIONS,
    PREFERENCES,
    SAFETY
}

enum class RelationshipPreference(
    val code: String,
    val labelMr: String,
    val labelHi: String,
    val labelEn: String
) {
    FRIENDSHIP("FRIENDSHIP", "मैत्री", "मित्रता", "Friendship"),
    CASUAL_DATING("CASUAL_DATING", "कॅज्युअल डेटिंग", "कैज़ुअल डेटिंग", "Casual Dating"),
    SERIOUS_RELATIONSHIP("SERIOUS_RELATIONSHIP", "गंभीर नातेसंबंध", "गंभीर रिश्ता", "Serious Relationship"),
    LONG_TERM_RELATIONSHIP("LONG_TERM_RELATIONSHIP", "दीर्घकालीन नाते", "दीर्घकालिक रिश्ता", "Long-Term Relationship"),
    LIFE_PARTNER("LIFE_PARTNER", "जीवनसाथी", "जीवनसाथी", "Life Partner"),
    GETTING_TO_KNOW("GETTING_TO_KNOW", "फक्त ओळख करून घेणे", "बस एक-दूसरे को जानना", "Just Getting to Know");

    fun label(langCode: String): String = when (langCode) {
        "mr" -> labelMr
        "hi" -> labelHi
        else -> labelEn
    }

    companion object {
        fun fromCode(raw: String?): RelationshipPreference =
            entries.firstOrNull { it.code == raw } ?: FRIENDSHIP
    }
}

enum class PreferredGenderOption(
    val code: String,
    val labelMr: String,
    val labelHi: String,
    val labelEn: String
) {
    ANY("ANY", "सर्व", "सभी", "Everyone"),
    MALE("MALE", "पुरुष", "पुरुष", "Male"),
    FEMALE("FEMALE", "स्त्री", "महिला", "Female"),
    OTHER("OTHER", "इतर", "अन्य", "Other");

    fun label(langCode: String): String = when (langCode) {
        "mr" -> labelMr
        "hi" -> labelHi
        else -> labelEn
    }

    companion object {
        fun fromCode(raw: String?): PreferredGenderOption =
            entries.firstOrNull { it.code == raw } ?: ANY
    }
}

enum class VenueCategory(
    val code: String,
    val labelMr: String,
    val labelHi: String,
    val labelEn: String
) {
    CAFE("CAFE", "कॅफे", "कैफ़े", "Cafe"),
    RESTAURANT("RESTAURANT", "रेस्टॉरंट", "रेस्टोरेंट", "Restaurant"),
    MALL("MALL", "शॉपिंग मॉल", "शॉपिंग मॉल", "Shopping Mall"),
    PUBLIC_PARK("PUBLIC_PARK", "सार्वजनिक उद्यान", "सार्वजनिक पार्क", "Public Park"),
    OTHER_PUBLIC("OTHER_PUBLIC", "इतर सुरक्षित सार्वजनिक ठिकाण", "अन्य सुरक्षित सार्वजनिक स्थान", "Other Public Place");

    fun label(langCode: String): String = when (langCode) {
        "mr" -> labelMr
        "hi" -> labelHi
        else -> labelEn
    }

    companion object {
        fun fromCode(raw: String?): VenueCategory =
            entries.firstOrNull { it.code == raw } ?: CAFE
    }
}

enum class DateInvitationStatus(
    val code: String,
    val labelMr: String,
    val labelHi: String,
    val labelEn: String
) {
    PENDING("PENDING", "प्रलंबित", "लंबित", "Pending"),
    ACCEPTED("ACCEPTED", "स्वीकृत", "स्वीकृत", "Accepted"),
    REJECTED("REJECTED", "नाकारले", "अस्वीकृत", "Rejected"),
    COUNTER_PROPOSED("COUNTER_PROPOSED", "पर्यायी प्रस्ताव", "वैकल्पिक प्रस्ताव", "Alternative Proposed"),
    CANCELLED("CANCELLED", "रद्द केले", "रद्द", "Cancelled"),
    COMPLETED("COMPLETED", "पूर्ण झाले", "पूर्ण", "Completed");

    fun label(langCode: String): String = when (langCode) {
        "mr" -> labelMr
        "hi" -> labelHi
        else -> labelEn
    }

    companion object {
        fun fromCode(raw: String?): DateInvitationStatus =
            entries.firstOrNull { it.code == raw } ?: PENDING
    }
}

enum class VerificationStatus(
    val code: String,
    val labelMr: String,
    val labelHi: String,
    val labelEn: String
) {
    PENDING("PENDING", "पडताळणी प्रलंबित", "सत्यापन लंबित", "Pending Review"),
    APPROVED("APPROVED", "सत्यापित प्रोफाइल", "सत्यापित प्रोफ़ाइल", "Verified"),
    REJECTED("REJECTED", "नाकारले — पुन्हा प्रयत्न करा", "अस्वीकृत — पुनः प्रयास करें", "Rejected");

    fun label(langCode: String): String = when (langCode) {
        "mr" -> labelMr
        "hi" -> labelHi
        else -> labelEn
    }

    companion object {
        fun fromCode(raw: String?): VerificationStatus =
            entries.firstOrNull { it.code == raw } ?: PENDING
    }
}

val DATING_INTEREST_TAGS: List<String> = listOf(
    "Coffee & Cafes",
    "Marathi Cinema",
    "Music",
    "Travel & Forts",
    "Foodie",
    "Fitness & Yoga",
    "Reading",
    "Cricket",
    "Photography",
    "Art & Culture",
    "Long Drives",
    "Trekking",
    "Cooking",
    "Tech & Startups",
    "Nature & Parks",
    "Spirituality"
)

@Keep
@IgnoreExtraProperties
data class DatingProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayUserId: String = "",
    val displayName: String = "",
    val age: Long = 18L,
    val gender: String = GenderOption.MALE.code,
    val city: String = "",
    val district: String = "",
    val state: String = AppConstants.TARGET_STATE,
    val bio: String = "",
    val occupation: String = "",
    val interests: List<String> = emptyList(),
    val relationshipPreference: String = RelationshipPreference.FRIENDSHIP.code,
    val preferredGender: String = PreferredGenderOption.ANY.code,
    val minimumAge: Long = 18L,
    val maximumAge: Long = 50L,
    val maximumDistance: Long = 0L,
    val profilePhotoUrl: String? = null,
    val photoVisible: Boolean = true,
    val avatarColorIndex: Long = 0L,
    val approxLat: Double? = null,
    val approxLng: Double? = null,
    val datingActive: Boolean = true,
    val discoveryEnabled: Boolean = true,
    val allowDatingRequests: Boolean = true,
    val showIncomingLikesConsent: Boolean = true,
    val verified: Boolean = false,
    val accountSuspended: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DatingPass(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DatingRequest(
    @DocumentId val id: String = "",
    val requestId: String = "",
    val senderUid: String = "",
    val receiverUid: String = "",
    val participants: List<String> = emptyList(),
    val senderDisplayName: String = "",
    val receiverDisplayName: String = "",
    val senderPhotoUrl: String = "",
    val receiverPhotoUrl: String = "",
    val senderCity: String = "",
    val receiverCity: String = "",
    val senderAge: Long = 18L,
    val receiverAge: Long = 18L,
    val introMessage: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DateInvitation(
    @DocumentId val id: String = "",
    val invitationId: String = "",
    val matchId: String = "",
    val senderUid: String = "",
    val receiverUid: String = "",
    val participants: List<String> = emptyList(),
    val senderDisplayName: String = "",
    val receiverDisplayName: String = "",
    val proposedDate: String = "",
    val proposedTime: String = "",
    val venueCategory: String = VenueCategory.CAFE.code,
    val meetingPlace: String = "",
    val city: String = "",
    val district: String = "",
    val message: String = "",
    val status: String = DateInvitationStatus.PENDING.code,
    val safetyReminderAcknowledged: Boolean = false,
    val counterProposedByUid: String = "",
    val counterDate: String = "",
    val counterTime: String = "",
    val counterPlace: String = "",
    val counterNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun otherParticipantId(currentUid: String): String =
        if (senderUid == currentUid) receiverUid else senderUid

    fun otherDisplayName(currentUid: String): String =
        if (senderUid == currentUid) receiverDisplayName else senderDisplayName

    fun isAwaitingMyResponse(currentUid: String): Boolean = when (status) {
        DateInvitationStatus.PENDING.code -> receiverUid == currentUid
        DateInvitationStatus.COUNTER_PROPOSED.code -> counterProposedByUid.isNotBlank() && counterProposedByUid != currentUid
        else -> false
    }
}

@Keep
@IgnoreExtraProperties
data class ProfileVerificationRequest(
    @DocumentId val id: String = "",
    val requestId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val city: String = "",
    val district: String = "",
    val selfiePhotoUrl: String = "",
    val retentionNoticeAccepted: Boolean = false,
    val status: String = VerificationStatus.PENDING.code,
    val reviewedByAdminUid: String = "",
    val adminReviewNotes: String = "",
    val selfieDeletedAfterReview: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class DatingFilterState(
    val preferredGender: PreferredGenderOption = PreferredGenderOption.ANY,
    val minAge: Int = AppConstants.MIN_ADULT_AGE,
    val maxAge: Int = 55,
    val selectedDistrict: String? = null,
    val cityFilter: String = "",
    val distanceFilter: DistanceFilterOption = DistanceFilterOption.ENTIRE_MAHARASHTRA,
    val relationshipPreference: RelationshipPreference? = null,
    val selectedInterests: Set<String> = emptySet(),
    val recentlyJoinedOnly: Boolean = false,
    val verifiedOnly: Boolean = false
)

data class DatingDiscoveryCardItem(
    val profile: DatingProfile,
    val approxDistanceKm: Int?,
    val commonInterests: List<String>,
    val isLikedByMe: Boolean,
    val likedMe: Boolean,
    val isMatched: Boolean,
    val hasPendingRequest: Boolean,
    val isPremium: Boolean = false
)

data class DatingProfileFormInput(
    val displayName: String,
    val age: Int,
    val gender: GenderOption,
    val city: String,
    val district: String,
    val bio: String,
    val occupation: String,
    val interests: List<String>,
    val relationshipPreference: RelationshipPreference,
    val preferredGender: PreferredGenderOption,
    val minimumAge: Int,
    val maximumAge: Int,
    val maximumDistanceKm: Int,
    val profilePhotoUrl: String?,
    val photoVisible: Boolean,
    val datingActive: Boolean,
    val discoveryEnabled: Boolean,
    val allowDatingRequests: Boolean,
    val showIncomingLikesConsent: Boolean
)

data class DateInvitationInput(
    val match: DatingMatch,
    val proposedDate: String,
    val proposedTime: String,
    val venueCategory: VenueCategory,
    val meetingPlace: String,
    val city: String,
    val district: String,
    val message: String,
    val safetyReminderAcknowledged: Boolean
)

data class CounterProposalInput(
    val invitationId: String,
    val counterDate: String,
    val counterTime: String,
    val counterPlace: String,
    val counterNote: String
)

data class LikeOutcome(
    val matched: Boolean,
    val match: DatingMatch? = null,
    val alreadyLiked: Boolean = false
)

data class DatingAdminStats(
    val activeDatingProfiles: Int = 0,
    val verifiedDatingProfiles: Int = 0,
    val suspendedDatingProfiles: Int = 0,
    val totalMatches: Int = 0,
    val totalDateInvitations: Int = 0,
    val pendingVerifications: Int = 0,
    val todayMatches: Int = 0,
    val todayInvitations: Int = 0,
    val monthlyMatches: Int = 0,
    val monthlyInvitations: Int = 0
)
