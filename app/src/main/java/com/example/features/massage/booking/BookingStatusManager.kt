package com.example.features.massage.booking

import com.example.features.massage.models.MassageBookingStatus

enum class BookingActorRole {
    CUSTOMER,
    PROVIDER,
    ADMIN
}

/**
 * Authoritative booking status transition guard matching Firestore security rules and Cloud Functions.
 */
object BookingStatusManager {

    fun canTransition(
        currentStatus: MassageBookingStatus,
        targetStatus: MassageBookingStatus,
        actor: BookingActorRole,
        paymentStatus: String
    ): Result<Unit> {
        if (actor == BookingActorRole.ADMIN) {
            return Result.success(Unit)
        }

        if (actor == BookingActorRole.CUSTOMER) {
            if (targetStatus == MassageBookingStatus.PAID || targetStatus == MassageBookingStatus.REFUNDED) {
                return Result.failure(SecurityException("Only verified Admin payment confirmation can mark a booking Paid or Refunded."))
            }
            if (targetStatus == MassageBookingStatus.COMPLETED || targetStatus == MassageBookingStatus.IN_PROGRESS) {
                return Result.failure(SecurityException("Customers cannot mark a booking In Progress or Completed."))
            }
            if (targetStatus == MassageBookingStatus.CONFIRMED) {
                return Result.failure(SecurityException("Only the assigned verified provider or Admin can confirm a booking."))
            }
            return when (targetStatus) {
                MassageBookingStatus.CANCELLED -> {
                    if (currentStatus in setOf(
                            MassageBookingStatus.REQUESTED,
                            MassageBookingStatus.AWAITING_PROVIDER_CONFIRMATION,
                            MassageBookingStatus.CONFIRMED,
                            MassageBookingStatus.PAYMENT_PENDING
                        )
                    ) {
                        Result.success(Unit)
                    } else {
                        Result.failure(IllegalStateException("This booking cannot be cancelled in its current status (${currentStatus.code})."))
                    }
                }
                MassageBookingStatus.REFUND_REQUESTED -> {
                    if (paymentStatus == "PAID" && currentStatus in setOf(MassageBookingStatus.PAID, MassageBookingStatus.CANCELLED)) {
                        Result.success(Unit)
                    } else {
                        Result.failure(IllegalStateException("Refund requests are eligible only for verified Paid bookings."))
                    }
                }
                MassageBookingStatus.PAYMENT_PENDING -> {
                    if (currentStatus == MassageBookingStatus.CONFIRMED || currentStatus == MassageBookingStatus.PAYMENT_PENDING) {
                        Result.success(Unit)
                    } else {
                        Result.failure(IllegalStateException("Booking must be confirmed before payment submission."))
                    }
                }
                else -> Result.failure(SecurityException("Customer is not authorized for transition to ${targetStatus.code}."))
            }
        }

        // Provider role
        if (targetStatus == MassageBookingStatus.PAID || targetStatus == MassageBookingStatus.REFUNDED) {
            return Result.failure(SecurityException("Providers cannot mark a booking Paid without Admin-verified payment."))
        }
        return when (targetStatus) {
            MassageBookingStatus.CONFIRMED,
            MassageBookingStatus.REJECTED -> {
                if (currentStatus in setOf(MassageBookingStatus.REQUESTED, MassageBookingStatus.AWAITING_PROVIDER_CONFIRMATION)) {
                    Result.success(Unit)
                } else {
                    Result.failure(IllegalStateException("Only requested/awaiting bookings can be accepted or rejected."))
                }
            }
            MassageBookingStatus.IN_PROGRESS -> {
                if (paymentStatus != "PAID") {
                    Result.failure(IllegalStateException("Cannot start service until Admin verifies customer payment (Paid)."))
                } else if (currentStatus == MassageBookingStatus.PAID || currentStatus == MassageBookingStatus.CONFIRMED) {
                    Result.success(Unit)
                } else {
                    Result.failure(IllegalStateException("Invalid status transition to IN_PROGRESS."))
                }
            }
            MassageBookingStatus.COMPLETED -> {
                if (paymentStatus != "PAID") {
                    Result.failure(IllegalStateException("Cannot complete booking without verified Paid status."))
                } else if (currentStatus == MassageBookingStatus.IN_PROGRESS || currentStatus == MassageBookingStatus.PAID) {
                    Result.success(Unit)
                } else {
                    Result.failure(IllegalStateException("Booking must be Paid or In Progress before completion."))
                }
            }
            MassageBookingStatus.CANCELLED -> {
                if (currentStatus in setOf(MassageBookingStatus.CONFIRMED, MassageBookingStatus.AWAITING_PROVIDER_CONFIRMATION)) {
                    Result.success(Unit)
                } else {
                    Result.failure(IllegalStateException("Cannot cancel booking in status ${currentStatus.code}."))
                }
            }
            else -> Result.failure(SecurityException("Provider is not authorized for transition to ${targetStatus.code}."))
        }
    }
}
