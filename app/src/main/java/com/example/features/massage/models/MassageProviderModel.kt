package com.example.features.massage.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ProviderApplicationStatus(val code: String) {
    DRAFT("DRAFT"),
    SUBMITTED("SUBMITTED"),
    UNDER_REVIEW("UNDER_REVIEW"),
    APPROVED("APPROVED"),
    REJECTED("REJECTED"),
    SUSPENDED("SUSPENDED");

    companion object {
        fun fromCode(raw: String?): ProviderApplicationStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: DRAFT
    }
}

@Keep
@IgnoreExtraProperties
data class MassageProviderApplication(
    @DocumentId val id: String = "",
    val applicationId: String = "",
    val userId: String = "",
    val providerId: String = "",
    val fullName: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val mobileVerified: Boolean = false,
    val email: String = "",
    val city: String = "",
    val district: String = "",
    val serviceArea: String = "",
    val state: String = "Maharashtra",
    val providerGender: String = "FEMALE",
    val supportedClientGenders: List<String> = listOf("MALE", "FEMALE"),
    val experienceYears: Int = 1,
    val qualifications: String = "",
    val description: String = "",
    val servicesOffered: List<String> = emptyList(),
    val servicePricingSummary: String = "",
    val startingPriceInr: Int = 999,
    val availabilitySummary: String = "10:00 AM - 07:00 PM (Mon - Sat)",
    val documentUrls: List<String> = emptyList(),
    val status: String = ProviderApplicationStatus.DRAFT.code,
    val rejectionReason: String = "",
    val reviewedByAdminUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MassageProviderDocument(
    @DocumentId val id: String = "",
    val docId: String = "",
    val applicationId: String = "",
    val providerId: String = "",
    val userId: String = "",
    val docType: String = "TRAINING_CERTIFICATE",
    val title: String = "",
    val storageUrl: String = "",
    val verificationStatus: String = "PENDING",
    val adminNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MassageProviderAvailability(
    @DocumentId val id: String = "",
    val availabilityId: String = "",
    val providerId: String = "",
    val userId: String = "",
    val workingDays: List<String> = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT"),
    val timeSlots: List<String> = listOf(
        "09:00 AM", "10:30 AM", "12:00 PM", "02:00 PM", "04:00 PM", "06:00 PM"
    ),
    val blockedDates: List<String> = emptyList(),
    val slotDurationMinutes: Int = 60,
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MassageProviderModel(
    @DocumentId val id: String = "",
    val providerId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String = "",
    val mobileVerified: Boolean = false,
    val providerGender: String = "FEMALE",
    val district: String = "",
    val city: String = "",
    val serviceArea: String = "",
    val state: String = "Maharashtra",
    val experienceYears: Int = 1,
    val qualifications: String = "",
    val bio: String = "",
    val serviceCategories: List<String> = emptyList(),
    val supportedClientGenders: List<String> = listOf("MALE", "FEMALE"),
    val businessLocationLabel: String = "Approved Wellness Center",
    val startingFeeInr: Int = 999,
    val verificationStatus: String = MassageVerificationStatus.PENDING_REVIEW.code,
    val accountActive: Boolean = true,
    val rejectionReason: String = "",
    val ratingAverage: Double = 0.0,
    val reviewCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toLegacyProfile(): MassageProviderProfile = MassageProviderProfile(
        id = id,
        providerId = providerId,
        userId = userId,
        displayName = displayName,
        providerGender = providerGender,
        district = district,
        city = city,
        state = state,
        bio = bio,
        serviceCategories = serviceCategories,
        supportedClientGenders = supportedClientGenders,
        experienceYears = experienceYears,
        startingFeeInr = startingFeeInr,
        verificationStatus = verificationStatus,
        ratingAverage = ratingAverage,
        reviewCount = reviewCount,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
