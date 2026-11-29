package com.example.data.model

import androidx.annotation.Keep
import com.example.core.config.AppConstants
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

enum class PremiumFeatureId(val id: String) {
    PREMIUM_BADGE(AppConstants.PremiumFeatureIds.PREMIUM_BADGE),
    WHO_LIKED_ME(AppConstants.PremiumFeatureIds.WHO_LIKED_ME),
    ADVANCED_FRIEND_SEARCH(AppConstants.PremiumFeatureIds.ADVANCED_FRIEND_SEARCH),
    ADVANCED_DATING_FILTERS(AppConstants.PremiumFeatureIds.ADVANCED_DATING_FILTERS),
    PROFILE_VISITORS(AppConstants.PremiumFeatureIds.PROFILE_VISITORS),
    PRIORITY_DISCOVERY(AppConstants.PremiumFeatureIds.PRIORITY_DISCOVERY),
    ADDITIONAL_PHOTOS(AppConstants.PremiumFeatureIds.ADDITIONAL_PHOTOS),
    PROFILE_CUSTOMIZATION(AppConstants.PremiumFeatureIds.PROFILE_CUSTOMIZATION),
    CONTACT_SHARING_REQUEST(AppConstants.PremiumFeatureIds.CONTACT_SHARING_REQUEST),
    PREMIUM_SUPPORT(AppConstants.PremiumFeatureIds.PREMIUM_SUPPORT);

    companion object {
        fun fromId(raw: String): PremiumFeatureId? =
            entries.firstOrNull { it.id == raw }
    }
}

enum class PaymentRequestStatus(val code: String) {
    PENDING("PENDING"),
    SUBMITTED("SUBMITTED"),
    PENDING_VERIFICATION("PENDING_VERIFICATION"),
    UNDER_REVIEW("UNDER_REVIEW"),
    APPROVED("APPROVED"),
    REJECTED("REJECTED"),
    EXPIRED("EXPIRED"),
    CANCELLED("CANCELLED");

    companion object {
        fun fromCode(raw: String?): PaymentRequestStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class ProfileVisibilityOption(
    val code: String,
    val labelEn: String,
    val labelMr: String,
    val labelHi: String
) {
    PUBLIC("PUBLIC", "Public (Visible in Discovery)", "सार्वजनिक (शोधामध्ये दृश्यमान)", "सार्वजनिक (खोज में दृश्यमान)"),
    LIMITED("LIMITED", "Limited (District & Matches Only)", "मर्यादित (फक्त जिल्हा व मॅचेस)", "सीमित (केवल जिला और मैच)"),
    HIDDEN("HIDDEN", "Hidden (Not Listed in Discovery)", "लपवलेले (शोधामध्ये दिसणार नाही)", "छिपा हुआ (खोज में नहीं दिखेगा)");

    fun label(langCode: String): String = when (langCode) {
        "mr" -> labelMr
        "hi" -> labelHi
        else -> labelEn
    }

    companion object {
        fun fromCode(raw: String?): ProfileVisibilityOption =
            entries.firstOrNull { it.code == raw } ?: PUBLIC
    }
}

enum class PremiumProfileTheme(
    val id: String,
    val labelEn: String,
    val labelMr: String,
    val labelHi: String
) {
    CLASSIC("CLASSIC", "Classic Standard", "क्लासिक स्टँडर्ड", "क्लासिक स्टैंडर्ड"),
    ROYAL_SAFFRON("ROYAL_SAFFRON", "Royal Saffron Glow", "रॉयल केशरी ग्लो", "रॉयल केसरिया ग्लो"),
    MIDNIGHT_GOLD("MIDNIGHT_GOLD", "Midnight Gold Crest", "मिडनाईट गोल्ड क्रेस्ट", "मिडनाइट गोल्ड क्रेस्ट"),
    SAHYADRI_EMERALD("SAHYADRI_EMERALD", "Sahyadri Emerald", "सह्याद्री एमराल्ड", "सह्याद्री एमराल्ड"),
    ROSE_VELVET("ROSE_VELVET", "Rose Velvet Aura", "रोझ वेल्वेट ऑरा", "रोज़ वेल्वेट ऑरा");

    fun label(langCode: String): String = when (langCode) {
        "mr" -> labelMr
        "hi" -> labelHi
        else -> labelEn
    }

    companion object {
        fun fromId(raw: String?): PremiumProfileTheme =
            entries.firstOrNull { it.id == raw } ?: CLASSIC
    }
}

@Keep
@IgnoreExtraProperties
data class PremiumEntitlement(
    @DocumentId val id: String = "",
    val userId: String = "",
    @get:PropertyName("isPremium")
    @PropertyName("isPremium")
    val isPremium: Boolean = false,
    val approved: Boolean = false,
    val active: Boolean = false,
    val suspended: Boolean = false,
    val planName: String = AppConstants.PREMIUM_PLAN_NAME,
    val amountInr: Long = AppConstants.DEFAULT_PREMIUM_PRICE_INR.toLong(),
    val durationDays: Long = AppConstants.DEFAULT_PREMIUM_DURATION_DAYS.toLong(),
    val startTimestamp: Timestamp? = null,
    val expiryTimestamp: Timestamp? = null,
    val subscriptionId: String = "",
    val lastPaymentRequestId: String = "",
    val reminder3dSent: Boolean = false,
    val reminder1dSent: Boolean = false,
    val expiredNotified: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        fun fromSnapshot(doc: DocumentSnapshot): PremiumEntitlement? {
            if (!doc.exists()) return null
            return PremiumEntitlement(
                id = doc.id,
                userId = doc.getString("userId") ?: doc.id,
                isPremium = doc.getBoolean("isPremium") ?: false,
                approved = doc.getBoolean("approved") ?: false,
                active = doc.getBoolean("active") ?: false,
                suspended = doc.getBoolean("suspended") ?: false,
                planName = doc.getString("planName") ?: AppConstants.PREMIUM_PLAN_NAME,
                amountInr = (doc.get("amountInr") as? Number)?.toLong()
                    ?: AppConstants.DEFAULT_PREMIUM_PRICE_INR.toLong(),
                durationDays = (doc.get("durationDays") as? Number)?.toLong()
                    ?: AppConstants.DEFAULT_PREMIUM_DURATION_DAYS.toLong(),
                startTimestamp = doc.getTimestamp("startTimestamp"),
                expiryTimestamp = doc.getTimestamp("expiryTimestamp"),
                subscriptionId = doc.getString("subscriptionId").orEmpty(),
                lastPaymentRequestId = doc.getString("lastPaymentRequestId").orEmpty(),
                reminder3dSent = doc.getBoolean("reminder3dSent") ?: false,
                reminder1dSent = doc.getBoolean("reminder1dSent") ?: false,
                expiredNotified = doc.getBoolean("expiredNotified") ?: false,
                updatedAt = doc.getTimestamp("updatedAt")
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class PremiumSubscription(
    @DocumentId val id: String = "",
    val subscriptionId: String = "",
    val userId: String = "",
    val planName: String = AppConstants.PREMIUM_PLAN_NAME,
    val amountInr: Long = AppConstants.DEFAULT_PREMIUM_PRICE_INR.toLong(),
    val durationDays: Long = AppConstants.DEFAULT_PREMIUM_DURATION_DAYS.toLong(),
    val paymentRequestId: String = "",
    val utrNumber: String = "",
    val status: String = "ACTIVE",
    val startTimestamp: Timestamp? = null,
    val expiryTimestamp: Timestamp? = null,
    val approvedByAdminUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PremiumPaymentRequest(
    @DocumentId val id: String = "",
    val requestId: String = "",
    val userId: String = "",
    val displayUserId: String = "",
    val displayName: String = "",
    val planName: String = AppConstants.PREMIUM_PLAN_NAME,
    val amountInr: Long = AppConstants.DEFAULT_PREMIUM_PRICE_INR.toLong(),
    val durationDays: Long = AppConstants.DEFAULT_PREMIUM_DURATION_DAYS.toLong(),
    val utrNumber: String = "",
    val utrHash: String = "",
    val payerName: String = "",
    val receiptImageUrl: String = "",
    val paymentMethod: String = "PHONEPE_QR",
    val paymentPurpose: String = "PREMIUM_SUBSCRIPTION",
    val status: String = PaymentRequestStatus.PENDING.code,
    val userNotes: String = "",
    val adminNotes: String = "",
    val rejectionReason: String = "",
    val reviewedByAdminUid: String = "",
    val subscriptionId: String = "",
    val verifiedAt: Timestamp? = null,
    val cancelledAt: Timestamp? = null,
    val cancelledByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PremiumPaymentHistory(
    @DocumentId val id: String = "",
    val historyId: String = "",
    val userId: String = "",
    val planName: String = AppConstants.PREMIUM_PLAN_NAME,
    val amountInr: Long = AppConstants.DEFAULT_PREMIUM_PRICE_INR.toLong(),
    val utrNumber: String = "",
    val paymentMethod: String = "PHONEPE_QR",
    val paymentPurpose: String = "PREMIUM_SUBSCRIPTION",
    val receiptImageUrl: String = "",
    val status: String = PaymentRequestStatus.PENDING.code,
    val adminNotes: String = "",
    val verifiedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProfileVisitorRecord(
    @DocumentId val id: String = "",
    val visitId: String = "",
    val targetUid: String = "",
    val visitorUid: String = "",
    val visitorDisplayName: String = "",
    val visitorAge: Long = 18L,
    val visitorCity: String = "",
    val visitorDistrict: String = "",
    val visitorPhotoUrl: String = "",
    val visitorVerified: Boolean = false,
    val visitorPremium: Boolean = false,
    @ServerTimestamp val visitedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val ticketId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val category: String = "GENERAL_HELP",
    val ticketType: String = "GENERAL_HELP",
    val subject: String = "",
    val message: String = "",
    val priority: String = "NORMAL",
    val status: String = "OPEN",
    val adminReply: String = "",
    val respondedByAdminUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserSettingsDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val languageCode: String = "en",
    val themeMode: String = ThemeModePreference.SYSTEM.code,
    val readReceiptsEnabled: Boolean = true,
    val typingIndicatorsEnabled: Boolean = true,
    val mediaAutoDownloadWifiOnly: Boolean = true,
    val securityAlertsEnabled: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PrivacyPreferencesDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileVisibility: String = ProfileVisibilityOption.PUBLIC.code,
    val onlineStatusVisible: Boolean = true,
    val lastSeenVisible: Boolean = true,
    val profileVisitorsVisible: Boolean = true,
    val allowIncomingLikesVisibility: Boolean = true,
    val datingProfileVisible: Boolean = true,
    val locationDiscoveryEnabled: Boolean = true,
    val contactSharingConsentOnly: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationPreferencesDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val notificationsEnabled: Boolean = true,
    val hideNotificationPreviews: Boolean = false,
    val friendRequestAlerts: Boolean = true,
    val chatMessageAlerts: Boolean = true,
    val datingAlerts: Boolean = true,
    val matchAlerts: Boolean = true,
    val dateInvitationAlerts: Boolean = true,
    val profileActivityAlerts: Boolean = true,
    val premiumAlerts: Boolean = true,
    val securityAlerts: Boolean = true,
    val promotionalAlerts: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class WhoLikedMeItem(
    val likeId: String,
    val likerProfile: PublicProfile,
    val source: String,
    val likedAt: Timestamp?
)
