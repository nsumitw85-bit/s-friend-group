package com.example.features.massage.payment

import com.example.features.massage.models.MassageBookingModel
import com.example.features.massage.models.MassageBookingPaymentStatus
import com.example.features.massage.models.MassageBookingStatus
import com.example.features.massage.models.MassageRefundStatus

/**
 * Policy-driven Massage refund eligibility and status transition guard.
 * Never marks a refund as REFUNDED until Admin/payment provider confirmation.
 */
object MassageRefundManager {

    fun isBookingEligibleForRefundRequest(booking: MassageBookingModel): Boolean {
        val payStatus = MassageBookingPaymentStatus.fromCode(booking.paymentStatus)
        val bkStatus = MassageBookingStatus.fromCode(booking.bookingStatus)
        return payStatus == MassageBookingPaymentStatus.PAID &&
            bkStatus in setOf(MassageBookingStatus.PAID, MassageBookingStatus.CONFIRMED, MassageBookingStatus.CANCELLED)
    }

    fun validateAdminRefundTransition(
        targetStatus: MassageRefundStatus,
        providerReference: String,
        adminNotes: String,
        isCallerAdmin: Boolean
    ): Result<Unit> {
        if (!isCallerAdmin) {
            return Result.failure(SecurityException("Only authorized administrators can manage refunds."))
        }
        if (targetStatus == MassageRefundStatus.REFUNDED && providerReference.trim().length < 4) {
            return Result.failure(IllegalArgumentException("Enter the payment provider refund reference before marking Refunded."))
        }
        if (targetStatus == MassageRefundStatus.REJECTED && adminNotes.trim().length < 4) {
            return Result.failure(IllegalArgumentException("Provide a reason when rejecting a refund request."))
        }
        return Result.success(Unit)
    }
}
