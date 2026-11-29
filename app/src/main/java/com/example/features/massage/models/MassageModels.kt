package com.example.features.massage.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MassageVerificationStatus(val code: String) {
    PENDING_REVIEW("PENDING_REVIEW"),
    VERIFIED("VERIFIED"),
    REJECTED("REJECTED"),
    SUSPENDED("SUSPENDED");

    companion object {
        fun fromCode(raw: String?): MassageVerificationStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: PENDING_REVIEW
    }
}

enum class MassageGenderCombination(val code: String) {
    ALL("ALL"),
    MALE_CLIENT_FEMALE_PROVIDER("MALE_CLIENT_FEMALE_PROVIDER"),
    FEMALE_CLIENT_FEMALE_PROVIDER("FEMALE_CLIENT_FEMALE_PROVIDER"),
    MALE_CLIENT_MALE_PROVIDER("MALE_CLIENT_MALE_PROVIDER"),
    FEMALE_CLIENT_MALE_PROVIDER("FEMALE_CLIENT_MALE_PROVIDER");

    companion object {
        fun fromCode(raw: String?): MassageGenderCombination =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: ALL
    }
}

enum class MassageBookingPaymentPurpose(val code: String) {
    MASSAGE_BOOKING("MASSAGE_BOOKING")
}

@Keep
@IgnoreExtraProperties
data class MassageServiceCategory(
    @DocumentId val id: String = "",
    val serviceId: String = "",
    val title: String = "",
    val description: String = "",
    val durationMinutes: Int = 60,
    val startingPriceInr: Int = 999,
    val active: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class MassageProviderProfile(
    @DocumentId val id: String = "",
    val providerId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val providerGender: String = "FEMALE",
    val district: String = "",
    val city: String = "",
    val state: String = "Maharashtra",
    val bio: String = "",
    val serviceCategories: List<String> = emptyList(),
    val supportedClientGenders: List<String> = listOf("MALE", "FEMALE"),
    val experienceYears: Int = 1,
    val startingFeeInr: Int = 999,
    val verificationStatus: String = MassageVerificationStatus.PENDING_REVIEW.code,
    val ratingAverage: Double = 0.0,
    val reviewCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MassageBookingScaffold(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val customerUid: String = "",
    val providerId: String = "",
    val serviceCategoryId: String = "",
    val genderCombination: String = "",
    val paymentPurpose: String = MassageBookingPaymentPurpose.MASSAGE_BOOKING.code,
    val status: String = "SCAFFOLD_ONLY",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MassageReviewItem(
    @DocumentId val id: String = "",
    val reviewId: String = "",
    val providerId: String = "",
    val reviewerUid: String = "",
    val authorDisplayName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
