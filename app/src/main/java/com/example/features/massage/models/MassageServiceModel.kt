package com.example.features.massage.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ServiceModerationStatus(val code: String) {
    APPROVED("APPROVED"),
    HIDDEN("HIDDEN"),
    REJECTED("REJECTED");

    companion object {
        fun fromCode(raw: String?): ServiceModerationStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: APPROVED
    }
}

@Keep
@IgnoreExtraProperties
data class MassageServiceModel(
    @DocumentId val id: String = "",
    val serviceId: String = "",
    val providerId: String = "",
    val providerUserId: String = "",
    val providerName: String = "",
    val providerVerified: Boolean = false,
    val categoryId: String = "",
    val categoryName: String = "",
    val title: String = "",
    val description: String = "",
    val durationMinutes: Int = 60,
    val priceInr: Int = 999,
    val serviceArea: String = "",
    val district: String = "",
    val city: String = "",
    val serviceLocationTypes: List<String> = listOf("PROVIDER_BUSINESS_VENUE"),
    val cancellationPolicy: String = "Free cancellation up to 6 hours before session. Refunds follow published Admin review policy.",
    val safetyInfo: String = "Strictly professional, non-sexual wellness service. Private contact numbers are never shown publicly.",
    val active: Boolean = true,
    val featured: Boolean = false,
    val popularScore: Int = 0,
    val moderatedStatus: String = ServiceModerationStatus.APPROVED.code,
    val moderationReason: String = "",
    val ratingAverage: Double = 0.0,
    val reviewCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
