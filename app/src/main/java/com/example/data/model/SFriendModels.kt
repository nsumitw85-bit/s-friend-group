package com.example.data.model

import androidx.annotation.Keep
import com.example.core.config.AppConstants
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class GenderOption(val code: String, val labelMr: String, val labelHi: String, val labelEn: String) {
    MALE("MALE", "पुरुष", "पुरुष", "Male"),
    FEMALE("FEMALE", "स्त्री", "महिला", "Female"),
    OTHER("OTHER", "इतर", "अन्य", "Other");

    fun label(langCode: String): String = when (langCode) {
        "mr" -> labelMr
        "hi" -> labelHi
        else -> labelEn
    }

    companion object {
        fun fromCode(raw: String?): GenderOption =
            entries.firstOrNull { it.code == raw } ?: MALE
    }
}

enum class FriendshipPreference(val code: String, val labelMr: String, val labelHi: String, val labelEn: String) {
    FRIENDSHIP("FRIENDSHIP", "मैत्री", "मित्रता", "Friendship"),
    CASUAL_CONVERSATION("CASUAL_CONVERSATION", "सामान्य गप्पा", "सामान्य बातचीत", "Casual Conversation"),
    SERIOUS_RELATIONSHIP("SERIOUS_RELATIONSHIP", "गंभीर नातेसंबंध", "गंभीर रिश्ता", "Serious Relationship"),
    DATING("DATING", "डेटिंग", "डेटिंग", "Dating"),
    LIFE_PARTNER("LIFE_PARTNER", "जीवनसाथी", "जीवनसाथी", "Life Partner"),
    NEW_FRIENDS("NEW_FRIENDS", "नवीन मित्र बनवणे", "नए दोस्त बनाना", "Just Making New Friends");

    fun label(langCode: String): String = when (langCode) {
        "mr" -> labelMr
        "hi" -> labelHi
        else -> labelEn
    }

    companion object {
        fun fromCode(raw: String?): FriendshipPreference =
            entries.firstOrNull { it.code == raw } ?: FRIENDSHIP
    }
}

enum class ThemeModePreference(val code: String) {
    SYSTEM("SYSTEM"),
    LIGHT("LIGHT"),
    DARK("DARK");

    companion object {
        fun fromCode(raw: String?): ThemeModePreference =
            entries.firstOrNull { it.code == raw } ?: SYSTEM
    }
}

enum class DistanceFilterOption(
    val radiusKm: Int,
    val labelMr: String,
    val labelHi: String,
    val labelEn: String
) {
    KM_5(5, "५ किमी आत", "5 किमी के भीतर", "Within 5 km"),
    KM_10(10, "१० किमी आत", "10 किमी के भीतर", "Within 10 km"),
    KM_25(25, "२५ किमी आत", "25 किमी के भीतर", "Within 25 km"),
    KM_50(50, "५० किमी आत", "50 किमी के भीतर", "Within 50 km"),
    KM_100(100, "१०० किमी आत", "100 किमी के भीतर", "Within 100 km"),
    ENTIRE_MAHARASHTRA(0, "संपूर्ण महाराष्ट्र", "संपूर्ण महाराष्ट्र", "Entire Maharashtra");

    fun label(langCode: String): String = when (langCode) {
        "mr" -> labelMr
        "hi" -> labelHi
        else -> labelEn
    }

    companion object {
        fun fromRadiusKm(km: Int?): DistanceFilterOption =
            entries.firstOrNull { it.radiusKm == km } ?: ENTIRE_MAHARASHTRA
    }
}

enum class DiscoverTab {
    NEARBY,
    RECENTLY_JOINED,
    SUGGESTED
}

enum class ReportReason(
    val code: String,
    val labelMr: String,
    val labelHi: String,
    val labelEn: String
) {
    FAKE_PROFILE("FAKE_PROFILE", "बनावट प्रोफाइल", "नकली प्रोफ़ाइल", "Fake Profile"),
    HARASSMENT("HARASSMENT", "छळ किंवा गैरवर्तन", "उत्पीड़न या दुर्व्यवहार", "Harassment"),
    ABUSIVE_MESSAGES("ABUSIVE_MESSAGES", "अपमानास्पद संदेश", "अपमानजनक संदेश", "Abusive Messages"),
    ABUSIVE_BEHAVIOUR("ABUSIVE_BEHAVIOUR", "अपमानास्पद वर्तन", "अपमानजनक व्यवहार", "Abusive Behaviour"),
    THREATS("THREATS", "धमकी किंवा भीती दाखवणे", "धमकी देना", "Threats"),
    IMPERSONATION("IMPERSONATION", "इतरांचे सोंग / तोतयागिरी", "प्रतिरूपण / नकल", "Impersonation"),
    INAPPROPRIATE_IMAGES("INAPPROPRIATE_IMAGES", "अयोग्य फोटो", "अनुचित फ़ोटो", "Inappropriate Images"),
    INAPPROPRIATE_PHOTOGRAPHS("INAPPROPRIATE_PHOTOGRAPHS", "अयोग्य छायाचित्रे", "अनुचित तस्वीरें", "Inappropriate Photographs"),
    UNDERAGE("UNDERAGE", "१८ वर्षांखालील संशयित", "18 वर्ष से कम आयु", "Suspected Underage (<18)"),
    SPAM("SPAM", "स्पॅम किंवा फसवणूक", "स्पैम या धोखाधड़ी", "Spam"),
    INAPPROPRIATE_CONTENT("INAPPROPRIATE_CONTENT", "अयोग्य मजकूर / फोटो", "अनुचित सामग्री", "Inappropriate Content"),
    OUTSIDE_MAHARASHTRA("OUTSIDE_MAHARASHTRA", "महाराष्ट्राबाहेरील खाते", "महाराष्ट्र से बाहर का खाता", "Outside Maharashtra"),
    OTHER("OTHER", "इतर कारण", "अन्य कारण", "Other");

    fun label(langCode: String): String = when (langCode) {
        "mr" -> labelMr
        "hi" -> labelHi
        else -> labelEn
    }

    companion object {
        val CHAT_REPORT_REASONS = listOf(
            FAKE_PROFILE,
            HARASSMENT,
            ABUSIVE_MESSAGES,
            SPAM,
            THREATS,
            INAPPROPRIATE_IMAGES,
            OTHER
        )

        val DATING_REPORT_REASONS = listOf(
            FAKE_PROFILE,
            HARASSMENT,
            ABUSIVE_BEHAVIOUR,
            SPAM,
            IMPERSONATION,
            INAPPROPRIATE_PHOTOGRAPHS,
            UNDERAGE,
            OTHER
        )

        fun fromCode(code: String?): ReportReason =
            entries.firstOrNull { it.code == code } ?: OTHER
    }
}

enum class FriendConnectionStatus {
    NONE,
    REQUEST_SENT,
    REQUEST_RECEIVED,
    FRIENDS
}

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val internalUserId: String = "",
    val displayUserId: String = "",
    val displayName: String = "",
    val age: Long = 18L,
    val city: String = "",
    val village: String = "",
    val cityOrVillage: String = "",
    val district: String = "",
    val state: String = AppConstants.TARGET_STATE,
    val gender: String = GenderOption.MALE.code,
    val bio: String = "",
    val friendshipPreference: String = FriendshipPreference.FRIENDSHIP.code,
    val photoVisible: Boolean = true,
    val photoUri: String? = null,
    val avatarColorIndex: Long = 0L,
    val locationDiscoveryEnabled: Boolean = true,
    val approxLat: Double? = null,
    val approxLng: Double? = null,
    val locationSource: String = "DISTRICT_MANUAL",
    val onlineStatusVisible: Boolean = true,
    val premiumActive: Boolean = false,
    val premiumExpiryAt: Timestamp? = null,
    val accountActive: Boolean = true,
    val profileVisibility: String = "PUBLIC",
    val additionalPhotoUrls: List<String> = emptyList(),
    val profileThemeId: String = "CLASSIC",
    val profileTags: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserDirectoryProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val internalUserId: String = "",
    val displayUserId: String = "",
    val fullName: String = "",
    val displayName: String = "",
    val age: Long = 18L,
    val gender: String = GenderOption.MALE.code,
    val district: String = "",
    val cityOrVillage: String = "",
    val state: String = AppConstants.TARGET_STATE,
    val bio: String = "",
    val photoUri: String? = null,
    val photoVisible: Boolean = true,
    val avatarColorIndex: Long = 0L,
    val verified18Plus: Boolean = true,
    val accountActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toPublicProfile(): PublicProfile = PublicProfile(
        id = id.ifBlank { userId },
        userId = userId.ifBlank { id },
        internalUserId = internalUserId,
        displayUserId = displayUserId,
        displayName = displayName.ifBlank { fullName },
        age = age,
        city = cityOrVillage,
        village = "",
        cityOrVillage = cityOrVillage.ifBlank { district },
        district = district,
        state = state.ifBlank { AppConstants.TARGET_STATE },
        gender = gender,
        bio = bio,
        friendshipPreference = FriendshipPreference.FRIENDSHIP.code,
        photoVisible = photoVisible,
        photoUri = photoUri,
        avatarColorIndex = avatarColorIndex,
        locationDiscoveryEnabled = true,
        locationSource = "DISTRICT_MANUAL",
        onlineStatusVisible = true,
        premiumActive = false,
        accountActive = accountActive,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Keep
@IgnoreExtraProperties
data class PrivateUserData(
    @DocumentId val id: String = "",
    val userId: String = "",
    val internalUserId: String = "",
    val fullName: String = "",
    val mobileNumber: String = "",
    val mobileHash: String = "",
    val mobileVerified: Boolean = false,
    val dateOfBirth: String = "",
    val occupation: String = "",
    val state: String = AppConstants.TARGET_STATE,
    val district: String = "",
    val city: String = "",
    val village: String = "",
    val cityOrVillage: String = "",
    val termsAccepted: Boolean = false,
    val privacyAccepted: Boolean = false,
    val gpsConsentGranted: Boolean = false,
    val preferredDistanceKm: Long = 0L,
    val languageCode: String = "en",
    val themeMode: String = ThemeModePreference.SYSTEM.code,
    val notificationsEnabled: Boolean = true,
    val hideNotificationPreviews: Boolean = false,
    val datingNotificationsEnabled: Boolean = true,
    val allowIncomingLikesVisibility: Boolean = true,
    val fcmToken: String = "",
    val accountStatus: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendRequest(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val receiverUid: String = "",
    val senderDisplayName: String = "",
    val receiverDisplayName: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProfileLike(
    @DocumentId val id: String = "",
    val likerUid: String = "",
    val targetUid: String = "",
    val source: String = "DISCOVER",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserBlock(
    @DocumentId val id: String = "",
    val blockerUid: String = "",
    val blockedUid: String = "",
    val blockedDisplayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserReport(
    @DocumentId val id: String = "",
    val reporterUid: String = "",
    val reportedUid: String = "",
    val reportedDisplayName: String = "",
    val reason: String = ReportReason.OTHER.code,
    val details: String = "",
    val status: String = "OPEN",
    val conversationId: String = "",
    val reportedMessageId: String = "",
    val reportedMessageSnippet: String = "",
    val reportedMediaUrl: String = "",
    val datingInvitationId: String = "",
    val reportSource: String = "PROFILE",
    val adminNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "SYSTEM",
    val read: Boolean = false,
    val senderUid: String = "",
    val conversationId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminSettings(
    @DocumentId val id: String = "",
    val appName: String = AppConstants.APP_NAME,
    val premiumPriceInr: Long = AppConstants.DEFAULT_PREMIUM_PRICE_INR.toLong(),
    val premiumDurationDays: Long = AppConstants.DEFAULT_PREMIUM_DURATION_DAYS.toLong(),
    val paymentRequestsEnabled: Boolean = true,
    val maharashtraOnlyEnforced: Boolean = true,
    val phonePeDisplayLabel: String = "S Friend Group — Sumit Wankhade",
    val phonePeQrNote: String = "Scan PhonePe QR, pay ₹199 for 30 Days, and submit your UTR / Transaction ID for manual admin verification.",
    val phonePeUpiId: String = "",
    val phonePeQrImageUrl: String = "",
    val updatedByUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val action: String = "",
    val targetUserId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class RegistrationFormInput(
    val fullName: String,
    val displayName: String,
    val mobileNumber: String,
    val dateOfBirth: String,
    val age: Int,
    val gender: GenderOption,
    val district: String,
    val city: String,
    val village: String,
    val occupation: String,
    val friendshipPreference: FriendshipPreference,
    val bio: String,
    val photoUri: String?,
    val photoVisible: Boolean,
    val termsAccepted: Boolean,
    val privacyAccepted: Boolean,
    val gpsConsentGranted: Boolean,
    val languageCode: String
)

data class ProfileEditInput(
    val fullName: String,
    val displayName: String,
    val dateOfBirth: String,
    val age: Int,
    val gender: GenderOption,
    val district: String,
    val city: String,
    val village: String,
    val occupation: String,
    val friendshipPreference: FriendshipPreference,
    val bio: String,
    val photoUri: String?,
    val photoVisible: Boolean,
    val locationDiscoveryEnabled: Boolean,
    val onlineStatusVisible: Boolean
)

data class DiscoverFilterState(
    val searchQuery: String = "",
    val selectedTab: DiscoverTab = DiscoverTab.NEARBY,
    val distanceFilter: DistanceFilterOption = DistanceFilterOption.ENTIRE_MAHARASHTRA,
    val selectedDistrict: String? = null,
    val cityFilter: String = "",
    val selectedGender: GenderOption? = null,
    val minAge: Int = AppConstants.MIN_ADULT_AGE,
    val maxAge: Int = 65,
    val selectedPreference: FriendshipPreference? = null
)

data class DiscoverMemberCardItem(
    val profile: PublicProfile,
    val approxDistanceKm: Int?,
    val isLiked: Boolean,
    val connectionStatus: FriendConnectionStatus,
    val activeRequestId: String?,
    val canStartChat: Boolean
)
