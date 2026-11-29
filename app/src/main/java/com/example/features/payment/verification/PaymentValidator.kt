package com.example.features.payment.verification

import com.example.core.config.AppConstants
import com.example.data.model.PaymentRequestStatus
import com.example.data.model.PremiumPaymentRequest
import com.example.features.payment.models.PaymentAnalyticsReport
import com.example.features.payment.models.PaymentPurpose
import com.example.features.payment.models.Phase7PaymentStatus

sealed class PaymentValidationResult {
    data object Valid : PaymentValidationResult()
    data class Invalid(val errorCode: String, val message: String) : PaymentValidationResult()
}

/**
 * Pure Kotlin payment verification validator (JVM unit-testable without Firebase runtime).
 * Enforces:
 * - Payment purpose separation (PREMIUM_SUBSCRIPTION only for ₹199 Premium upgrades)
 * - Valid UTR / Transaction Reference
 * - Mandatory receipt screenshot upload
 * - Plan amount integrity (₹199 or active Admin configured amount)
 * - Duplicate UTR rejection
 * - Repeat active pending request guard
 * - Mandatory rejection reason for Admin Reject decisions
 */
object PaymentValidator {

    const val ERR_EMPTY_OR_INVALID_UTR = "ERR_INVALID_UTR"
    const val ERR_SCREENSHOT_REQUIRED = "ERR_SCREENSHOT_REQUIRED"
    const val ERR_AMOUNT_MISMATCH = "ERR_AMOUNT_MISMATCH"
    const val ERR_PURPOSE_MISMATCH = "ERR_PURPOSE_MISMATCH"
    const val ERR_DUPLICATE_UTR = "ERR_DUPLICATE_UTR"
    const val ERR_REPEAT_PENDING = "ERR_REPEAT_PENDING"
    const val ERR_MOBILE_IN_NOTES = "ERR_MOBILE_IN_NOTES"
    const val ERR_REJECTION_REASON_REQUIRED = "ERR_REJECTION_REASON_REQUIRED"
    const val ERR_ALREADY_APPROVED = "ERR_ALREADY_APPROVED"
    const val ERR_REQUEST_CANCELLED = "ERR_REQUEST_CANCELLED"

    private val PHONE_LIKE_REGEX = Regex("(?:\\+?91[\\s\\-]?)?[6-9][0-9]{9}")

    fun validatePremiumSubmission(
        utrNumberRaw: String,
        hasReceiptImage: Boolean,
        submittedAmountInr: Long,
        expectedPlanAmountInr: Long,
        paymentPurpose: PaymentPurpose,
        userNotes: String = "",
        existingUserRequests: List<PremiumPaymentRequest> = emptyList(),
        isUtrAlreadyRegistered: Boolean = false
    ): PaymentValidationResult {
        if (paymentPurpose != PaymentPurpose.PREMIUM_SUBSCRIPTION) {
            return PaymentValidationResult.Invalid(
                ERR_PURPOSE_MISMATCH,
                "Invalid payment purpose. Use PREMIUM_SUBSCRIPTION for S Friend Group Premium."
            )
        }

        val normalizedUtr = AppConstants.normalizeUtrNumber(utrNumberRaw)
        if (!AppConstants.isValidUtrNumber(normalizedUtr)) {
            return PaymentValidationResult.Invalid(
                ERR_EMPTY_OR_INVALID_UTR,
                "Enter a valid PhonePe UTR / Transaction ID (6–32 letters or digits)."
            )
        }

        if (!hasReceiptImage) {
            return PaymentValidationResult.Invalid(
                ERR_SCREENSHOT_REQUIRED,
                "Please upload your PhonePe payment screenshot before submitting."
            )
        }

        val expected = expectedPlanAmountInr.takeIf { it > 0L }
            ?: AppConstants.DEFAULT_PREMIUM_PRICE_INR.toLong()
        if (submittedAmountInr != expected || submittedAmountInr <= 0L) {
            return PaymentValidationResult.Invalid(
                ERR_AMOUNT_MISMATCH,
                "Payment amount (₹$submittedAmountInr) must match the active ₹$expected plan."
            )
        }

        if (userNotes.isNotBlank() && PHONE_LIKE_REGEX.containsMatchIn(userNotes)) {
            return PaymentValidationResult.Invalid(
                ERR_MOBILE_IN_NOTES,
                "Do not include personal mobile numbers inside payment notes."
            )
        }

        if (isUtrAlreadyRegistered ||
            existingUserRequests.any {
                AppConstants.normalizeUtrNumber(it.utrNumber) == normalizedUtr &&
                    Phase7PaymentStatus.fromLegacy(it.status) != Phase7PaymentStatus.CANCELLED
            }
        ) {
            return PaymentValidationResult.Invalid(
                ERR_DUPLICATE_UTR,
                "This UTR / Transaction Reference has already been submitted."
            )
        }

        val hasOpenRequest = existingUserRequests.any {
            Phase7PaymentStatus.fromLegacy(it.status).isOpenForReview()
        }
        if (hasOpenRequest) {
            return PaymentValidationResult.Invalid(
                ERR_REPEAT_PENDING,
                "You already have a payment request awaiting verification. Check Payment History or cancel it first."
            )
        }

        return PaymentValidationResult.Valid
    }

    fun validateAdminDecision(
        request: PremiumPaymentRequest,
        newStatus: PaymentRequestStatus,
        rejectionReasonOrNotes: String,
        isCallerAdmin: Boolean
    ): PaymentValidationResult {
        if (!isCallerAdmin) {
            return PaymentValidationResult.Invalid(
                "ERR_UNAUTHORIZED",
                "Only authorized administrators can verify payments."
            )
        }
        if (request.paymentPurpose.isNotBlank() &&
            PaymentPurpose.fromCode(request.paymentPurpose) != PaymentPurpose.PREMIUM_SUBSCRIPTION
        ) {
            return PaymentValidationResult.Invalid(
                ERR_PURPOSE_MISMATCH,
                "Cannot activate Premium from non-Premium payment purpose (${request.paymentPurpose})."
            )
        }
        val current = Phase7PaymentStatus.fromLegacy(request.status)
        if (current == Phase7PaymentStatus.APPROVED) {
            return PaymentValidationResult.Invalid(
                ERR_ALREADY_APPROVED,
                "This payment request has already been approved."
            )
        }
        if (current == Phase7PaymentStatus.CANCELLED) {
            return PaymentValidationResult.Invalid(
                ERR_REQUEST_CANCELLED,
                "Cancelled payment requests cannot be verified."
            )
        }
        if (newStatus == PaymentRequestStatus.REJECTED && rejectionReasonOrNotes.trim().length < 4) {
            return PaymentValidationResult.Invalid(
                ERR_REJECTION_REASON_REQUIRED,
                "Please enter a clear rejection reason for the user."
            )
        }
        return PaymentValidationResult.Valid
    }

    /**
     * Computes live analytics exclusively from real Firestore records.
     * Unverified, Pending, Rejected, and Cancelled requests NEVER contribute to Verified Revenue.
     */
    fun computeReport(
        requests: List<PremiumPaymentRequest>,
        activePremiumCount: Int,
        expiredMembershipCount: Int
    ): PaymentAnalyticsReport {
        var verifiedRevenue = 0L
        var pending = 0
        var underReview = 0
        var approved = 0
        var rejected = 0
        var cancelled = 0

        for (req in requests) {
            when (Phase7PaymentStatus.fromLegacy(req.status)) {
                Phase7PaymentStatus.SUBMITTED,
                Phase7PaymentStatus.PENDING_VERIFICATION -> pending++
                Phase7PaymentStatus.UNDER_REVIEW -> underReview++
                Phase7PaymentStatus.APPROVED -> {
                    approved++
                    if (PaymentPurpose.fromCode(req.paymentPurpose) == PaymentPurpose.PREMIUM_SUBSCRIPTION) {
                        verifiedRevenue += req.amountInr.coerceAtLeast(0L)
                    }
                }
                Phase7PaymentStatus.REJECTED -> rejected++
                Phase7PaymentStatus.CANCELLED -> cancelled++
                Phase7PaymentStatus.NOT_SUBMITTED -> Unit
            }
        }

        return PaymentAnalyticsReport(
            totalVerifiedRevenueInr = verifiedRevenue,
            totalRequestsCount = requests.size,
            pendingCount = pending,
            underReviewCount = underReview,
            approvedCount = approved,
            rejectedCount = rejected,
            cancelledCount = cancelled,
            activePremiumCount = activePremiumCount,
            expiredMembershipCount = expiredMembershipCount
        )
    }
}
