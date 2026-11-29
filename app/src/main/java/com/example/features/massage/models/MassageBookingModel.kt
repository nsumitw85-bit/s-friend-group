package com.example.features.massage.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class MassageBookingStatus(val code: String) {
    REQUESTED("REQUESTED"),
    AWAITING_PROVIDER_CONFIRMATION("AWAITING_PROVIDER_CONFIRMATION"),
    CONFIRMED("CONFIRMED"),
    PAYMENT_PENDING("PAYMENT_PENDING"),
    PAID("PAID"),
    IN_PROGRESS("IN_PROGRESS"),
    COMPLETED("COMPLETED"),
    CANCELLED("CANCELLED"),
    REJECTED("REJECTED"),
    REFUND_REQUESTED("REFUND_REQUESTED"),
    REFUNDED("REFUNDED");

    companion object {
        fun fromCode(raw: String?): MassageBookingStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: REQUESTED
    }
}

enum class MassageBookingPaymentStatus(val code: String) {
    UNPAID("UNPAID"),
    PAYMENT_PENDING("PAYMENT_PENDING"),
    SUBMITTED("SUBMITTED"),
    UNDER_REVIEW("UNDER_REVIEW"),
    PAID("PAID"),
    REJECTED("REJECTED"),
    REFUND_REQUESTED("REFUND_REQUESTED"),
    REFUNDED("REFUNDED");

    companion object {
        fun fromCode(raw: String?): MassageBookingPaymentStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: UNPAID
    }
}

enum class ServiceLocationType(val code: String) {
    PROVIDER_BUSINESS_VENUE("PROVIDER_BUSINESS_VENUE"),
    PERMITTED_PARTNER_CENTER("PERMITTED_PARTNER_CENTER");

    companion object {
        fun fromCode(raw: String?): ServiceLocationType =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: PROVIDER_BUSINESS_VENUE
    }
}

@Keep
@IgnoreExtraProperties
data class MassageBookingModel(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val customerUid: String = "",
    val customerName: String = "",
    val customerInternalId: String = "",
    val providerId: String = "",
    val providerUid: String = "",
    val providerName: String = "",
    val serviceId: String = "",
    val serviceName: String = "",
    val categoryName: String = "",
    val bookingDate: String = "",
    val bookingTime: String = "",
    val durationMinutes: Int = 60,
    val serviceLocationType: String = ServiceLocationType.PROVIDER_BUSINESS_VENUE.code,
    val serviceArea: String = "",
    val confirmedLocationDetails: String = "",
    val servicePriceInr: Int = 0,
    val paymentPurpose: String = MassageBookingPaymentPurpose.MASSAGE_BOOKING.code,
    val paymentStatus: String = MassageBookingPaymentStatus.UNPAID.code,
    val bookingStatus: String = MassageBookingStatus.REQUESTED.code,
    val slotLockId: String = "",
    val suggestedDate: String = "",
    val suggestedTime: String = "",
    val cancellationPolicy: String = "",
    val cancellationReason: String = "",
    val rescheduleNote: String = "",
    val consentAccepted: Boolean = false,
    val reviewSubmitted: Boolean = false,
    val lastPaymentRequestId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
