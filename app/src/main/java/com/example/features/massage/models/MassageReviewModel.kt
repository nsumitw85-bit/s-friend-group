package com.example.features.massage.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class MassageReviewModel(
    @DocumentId val id: String = "",
    val reviewId: String = "",
    val bookingId: String = "",
    val providerId: String = "",
    val serviceId: String = "",
    val reviewerUid: String = "",
    val reviewerName: String = "",
    val rating: Int = 5,
    val reviewText: String = "",
    val moderatedStatus: String = "VISIBLE",
    val moderationNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MassageSafetyReportModel(
    @DocumentId val id: String = "",
    val reportId: String = "",
    val reporterUid: String = "",
    val reporterRole: String = "CUSTOMER",
    val targetUid: String = "",
    val providerId: String = "",
    val bookingId: String = "",
    val reportType: String = "PROVIDER_CONCERN",
    val reason: String = "",
    val details: String = "",
    val status: String = "OPEN",
    val adminNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MassageAdminAuditLogModel(
    @DocumentId val id: String = "",
    val logId: String = "",
    val adminUid: String = "",
    val actionType: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
