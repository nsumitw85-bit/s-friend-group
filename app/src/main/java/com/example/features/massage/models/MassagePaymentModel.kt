package com.example.features.massage.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MassagePaymentStatus(val code: String) {
    SUBMITTED("SUBMITTED"),
    PENDING_VERIFICATION("PENDING_VERIFICATION"),
    UNDER_REVIEW("UNDER_REVIEW"),
    APPROVED("APPROVED"),
    REJECTED("REJECTED"),
    CANCELLED("CANCELLED");

    fun isOpenForReview(): Boolean =
        this == SUBMITTED || this == PENDING_VERIFICATION || this == UNDER_REVIEW

    fun isCancellableByCustomer(): Boolean =
        this == SUBMITTED || this == PENDING_VERIFICATION

    companion object {
        fun fromCode(raw: String?): MassagePaymentStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: SUBMITTED
    }
}

enum class MassageRefundStatus(val code: String) {
    REQUESTED("REQUESTED"),
    UNDER_REVIEW("UNDER_REVIEW"),
    APPROVED("APPROVED"),
    PROCESSING("PROCESSING"),
    REFUNDED("REFUNDED"),
    REJECTED("REJECTED");

    companion object {
        fun fromCode(raw: String?): MassageRefundStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: REQUESTED
    }
}

@Keep
@IgnoreExtraProperties
data class MassagePaymentRequestModel(
    @DocumentId val id: String = "",
    val requestId: String = "",
    val bookingId: String = "",
    val customerUid: String = "",
    val customerName: String = "",
    val customerDisplayId: String = "",
    val providerId: String = "",
    val providerUid: String = "",
    val providerName: String = "",
    val serviceId: String = "",
    val serviceName: String = "",
    val amountInr: Long = 0L,
    val utrNumber: String = "",
    val utrHash: String = "",
    val payerName: String = "",
    val receiptImageUrl: String = "",
    val paymentMethod: String = "PHONEPE_QR",
    val paymentPurpose: String = MassageBookingPaymentPurpose.MASSAGE_BOOKING.code,
    val status: String = MassagePaymentStatus.SUBMITTED.code,
    val userNotes: String = "",
    val adminNotes: String = "",
    val rejectionReason: String = "",
    val reviewedByAdminUid: String = "",
    val verifiedAt: Timestamp? = null,
    val cancelledAt: Timestamp? = null,
    val cancelledByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MassagePaymentHistoryModel(
    @DocumentId val id: String = "",
    val historyId: String = "",
    val requestId: String = "",
    val bookingId: String = "",
    val customerUid: String = "",
    val providerUid: String = "",
    val providerId: String = "",
    val serviceName: String = "",
    val amountInr: Long = 0L,
    val utrNumber: String = "",
    val paymentMethod: String = "PHONEPE_QR",
    val paymentPurpose: String = MassageBookingPaymentPurpose.MASSAGE_BOOKING.code,
    val status: String = MassagePaymentStatus.SUBMITTED.code,
    val adminNotes: String = "",
    val verifiedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MassageRefundRequestModel(
    @DocumentId val id: String = "",
    val refundId: String = "",
    val bookingId: String = "",
    val paymentRequestId: String = "",
    val customerUid: String = "",
    val providerId: String = "",
    val providerUid: String = "",
    val amountInr: Long = 0L,
    val reason: String = "",
    val status: String = MassageRefundStatus.REQUESTED.code,
    val adminNotes: String = "",
    val providerReference: String = "",
    val reviewedByAdminUid: String = "",
    val processedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MassageSettingsModel(
    @DocumentId val id: String = "config",
    val bookingsEnabled: Boolean = true,
    val phonePeUpiId: String = "",
    val phonePeQrImageUrl: String = "",
    val phonePeReceiverLabel: String = "S Friend Group Wellness",
    val paymentInstructions: String = "Scan the official PhonePe QR code for the exact Massage Service price, enter your UTR reference, and upload your receipt.",
    val cancellationPolicyText: String = "Free cancellation at least 6 hours before your scheduled time slot. Late cancellations may incur a review under refund policy.",
    val refundPolicyText: String = "Approved refunds are marked Refunded only after payment provider confirmation.",
    @ServerTimestamp val updatedAt: Timestamp? = null
)
