package com.example.features.massage.safety

/**
 * Enforces explicit user consent, lawful non-sexual service acknowledgment,
 * and post-confirmation location disclosure boundaries.
 */
object MassageConsentManager {

    const val MANDATORY_CONSENT_SUMMARY =
        "By booking, I confirm I am 18+ in Maharashtra, this booking is strictly for lawful non-sexual wellness massage, " +
            "no personal contact details will be shared publicly, and I agree to the published cancellation and refund policy."

    fun validateBookingConsent(
        consentAccepted: Boolean,
        isAdultConfirmed: Boolean,
        isMaharashtraUser: Boolean
    ): Result<Unit> {
        if (!isAdultConfirmed) {
            return Result.failure(IllegalStateException("Massage Services are strictly restricted to 18+ adults."))
        }
        if (!isMaharashtraUser) {
            return Result.failure(IllegalStateException("Massage Services are currently restricted to Maharashtra."))
        }
        if (!consentAccepted) {
            return Result.failure(IllegalArgumentException("Please accept the safety, lawful conduct, and cancellation consent before booking."))
        }
        return Result.success(Unit)
    }

    fun canRevealConfirmedVenueDetails(bookingStatus: String, consentAccepted: Boolean): Boolean {
        if (!consentAccepted) return false
        return bookingStatus in setOf("CONFIRMED", "PAYMENT_PENDING", "PAID", "IN_PROGRESS", "COMPLETED")
    }
}
