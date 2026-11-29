package com.example.features.massage.payment

import com.example.core.config.AppConstants
import com.example.features.massage.models.MassageBookingPaymentPurpose
import com.example.features.massage.models.MassagePaymentRequestModel
import com.example.features.massage.models.MassagePaymentStatus

sealed class MassagePaymentValidationResult {
    data object Valid : MassagePaymentValidationResult()
    data class Invalid(val errorCode: String, val message: String) : MassagePaymentValidationResult()
}

/**
 * Strictly isolated Massage Services payment validator.
 * Never accepts PREMIUM_SUBSCRIPTION and never shares ₹199 Premium assumptions.
 */
object MassagePaymentVerification {

    const val ERR_PURPOSE_MISMATCH = "ERR_MASSAGE_PURPOSE_MISMATCH"
    const val ERR_INVALID_UTR = "ERR_MASSAGE_INVALID_UTR"
    const val ERR_SCREENSHOT_REQUIRED = "ERR_MASSAGE_SCREENSHOT_REQUIRED"
    const val ERR_AMOUNT_MISMATCH = "ERR_MASSAGE_AMOUNT_MISMATCH"
    const val ERR_DUPLICATE_UTR = "ERR_MASSAGE_DUPLICATE_UTR"
    const val ERR_REPEAT_PENDING = "ERR_MASSAGE_REPEAT_PENDING"
    const val ERR_MOBILE_IN_NOTES = "ERR_MASSAGE_MOBILE_IN_NOTES"
    const val ERR_UNAUTHORIZED = "ERR_MASSAGE_UNAUTHORIZED"
    const val ERR_REJECTION_REASON_REQUIRED = "ERR_MASSAGE_REJECTION_REASON_REQUIRED"

    private val PHONE_LIKE_REGEX = Regex("(?:\\+?91[\\s\\-]?)?[6-9][0-9]{9}")

    fun validateBookingPaymentSubmission(
        bookingId: String,
        utrNumberRaw: String,
        hasReceiptImage: Boolean,
        submittedAmountInr: Long,
        expectedServicePriceInr: Long,
        paymentPurposeCode: String,
        userNotes: String = "",
        existingBookingPayments: List<MassagePaymentRequestModel> = emptyList(),
        isUtrAlreadyRegistered: Boolean = false
    ): MassagePaymentValidationResult {
        if (bookingId.isBlank()) {
            return MassagePaymentValidationResult.Invalid("ERR_BOOKING_REQUIRED", "A valid Massage booking ID is required.")
        }
        if (paymentPurposeCode != MassageBookingPaymentPurpose.MASSAGE_BOOKING.code ||
            paymentPurposeCode == "PREMIUM_SUBSCRIPTION"
        ) {
            return MassagePaymentValidationResult.Invalid(
                ERR_PURPOSE_MISMATCH,
                "Massage payments must strictly use purpose MASSAGE_BOOKING (never PREMIUM_SUBSCRIPTION)."
            )
        }
        val normalizedUtr = AppConstants.normalizeUtrNumber(utrNumberRaw)
        if (!AppConstants.isValidUtrNumber(normalizedUtr)) {
            return MassagePaymentValidationResult.Invalid(
                ERR_INVALID_UTR,
                "Enter a valid PhonePe UTR / Transaction ID (6–32 letters or digits)."
            )
        }
        if (!hasReceiptImage) {
            return MassagePaymentValidationResult.Invalid(
                ERR_SCREENSHOT_REQUIRED,
                "Please upload your PhonePe payment receipt screenshot."
            )
        }
        if (expectedServicePriceInr <= 0L || submittedAmountInr != expectedServicePriceInr) {
            return MassagePaymentValidationResult.Invalid(
                ERR_AMOUNT_MISMATCH,
                "Payment amount (₹$submittedAmountInr) must match exact service price (₹$expectedServicePriceInr)."
            )
        }
        if (userNotes.isNotBlank() && PHONE_LIKE_REGEX.containsMatchIn(userNotes)) {
            return MassagePaymentValidationResult.Invalid(
                ERR_MOBILE_IN_NOTES,
                "Do not include personal phone numbers in payment notes."
            )
        }
        if (isUtrAlreadyRegistered || existingBookingPayments.any {
                AppConstants.normalizeUtrNumber(it.utrNumber) == normalizedUtr &&
                    MassagePaymentStatus.fromCode(it.status) != MassagePaymentStatus.CANCELLED
            }
        ) {
            return MassagePaymentValidationResult.Invalid(
                ERR_DUPLICATE_UTR,
                "This UTR / Transaction Reference has already been used."
            )
        }
        if (existingBookingPayments.any {
                it.bookingId == bookingId &&
                    MassagePaymentStatus.fromCode(it.status).isOpenForReview()
            }
        ) {
            return MassagePaymentValidationResult.Invalid(
                ERR_REPEAT_PENDING,
                "A payment request for this booking is already pending Admin verification."
            )
        }
        return MassagePaymentValidationResult.Valid
    }

    fun validateAdminDecision(
        request: MassagePaymentRequestModel,
        decision: MassagePaymentStatus,
        reasonOrNotes: String,
        isCallerAdmin: Boolean
    ): MassagePaymentValidationResult {
        if (!isCallerAdmin) {
            return MassagePaymentValidationResult.Invalid(
                ERR_UNAUTHORIZED,
                "Only authorized administrators can verify Massage payments."
            )
        }
        if (request.paymentPurpose != MassageBookingPaymentPurpose.MASSAGE_BOOKING.code) {
            return MassagePaymentValidationResult.Invalid(
                ERR_PURPOSE_MISMATCH,
                "Invalid payment purpose (${request.paymentPurpose})."
            )
        }
        val current = MassagePaymentStatus.fromCode(request.status)
        if (current == MassagePaymentStatus.APPROVED) {
            return MassagePaymentValidationResult.Invalid("ERR_ALREADY_APPROVED", "This booking payment is already approved.")
        }
        if (current == MassagePaymentStatus.CANCELLED) {
            return MassagePaymentValidationResult.Invalid("ERR_CANCELLED", "Cancelled payment requests cannot be verified.")
        }
        if (decision == MassagePaymentStatus.REJECTED && reasonOrNotes.trim().length < 4) {
            return MassagePaymentValidationResult.Invalid(
                ERR_REJECTION_REASON_REQUIRED,
                "Provide a clear rejection reason for the customer."
            )
        }
        return MassagePaymentValidationResult.Valid
    }
}
