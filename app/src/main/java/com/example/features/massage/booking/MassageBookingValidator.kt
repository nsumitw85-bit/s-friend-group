package com.example.features.massage.booking

import com.example.features.massage.models.MassageBookingPaymentPurpose

/**
 * Phase 7 booking architecture guard:
 * Live Massage booking execution and booking payments remain strictly disabled until Phase 8+,
 * and are permanently separated from PREMIUM_SUBSCRIPTION.
 */
object MassageBookingValidator {

    const val LIVE_BOOKING_ENABLED_PHASE_7 = false
    const val REQUIRED_PAYMENT_PURPOSE = "MASSAGE_BOOKING"

    fun validateBookingPurpose(purposeCode: String): Boolean =
        purposeCode == MassageBookingPaymentPurpose.MASSAGE_BOOKING.code &&
            purposeCode != "PREMIUM_SUBSCRIPTION"

    fun attemptLiveBookingInPhase7(): Result<Unit> =
        Result.failure(
            IllegalStateException(
                "Live Massage booking & payment is scheduled for the next phase (Phase 7 architecture scaffold only)."
            )
        )
}
