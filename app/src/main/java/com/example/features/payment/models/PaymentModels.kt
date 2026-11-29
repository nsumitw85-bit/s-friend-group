package com.example.features.payment.models

import androidx.annotation.Keep
import com.example.core.config.Phase7Strings
import com.example.data.model.PaymentRequestStatus
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Strict payment purpose separation between ₹199 Premium Subscriptions
 * and the completely isolated Massage Services module.
 */
enum class PaymentPurpose(val code: String) {
    PREMIUM_SUBSCRIPTION("PREMIUM_SUBSCRIPTION"),
    MASSAGE_BOOKING("MASSAGE_BOOKING");

    companion object {
        fun fromCode(raw: String?): PaymentPurpose =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: PREMIUM_SUBSCRIPTION
    }
}

/**
 * Canonical Phase 7 user-facing payment status lifecycle.
 */
enum class Phase7PaymentStatus(val code: String) {
    NOT_SUBMITTED("NOT_SUBMITTED"),
    SUBMITTED("SUBMITTED"),
    PENDING_VERIFICATION("PENDING_VERIFICATION"),
    UNDER_REVIEW("UNDER_REVIEW"),
    APPROVED("APPROVED"),
    REJECTED("REJECTED"),
    CANCELLED("CANCELLED");

    fun label(strings: Phase7Strings): String = when (this) {
        NOT_SUBMITTED -> strings.statusNotSubmitted
        SUBMITTED -> strings.statusSubmitted
        PENDING_VERIFICATION -> strings.statusPendingVerification
        UNDER_REVIEW -> strings.statusUnderReview
        APPROVED -> strings.statusApproved
        REJECTED -> strings.statusRejected
        CANCELLED -> strings.statusCancelled
    }

    fun isOpenForReview(): Boolean =
        this == SUBMITTED || this == PENDING_VERIFICATION || this == UNDER_REVIEW

    fun isCancellableByUser(): Boolean =
        this == SUBMITTED || this == PENDING_VERIFICATION

    companion object {
        fun fromLegacy(raw: String?): Phase7PaymentStatus = when (raw?.uppercase()) {
            "PENDING", "PENDING_VERIFICATION" -> PENDING_VERIFICATION
            "SUBMITTED" -> SUBMITTED
            "UNDER_REVIEW" -> UNDER_REVIEW
            "APPROVED" -> APPROVED
            "REJECTED", "EXPIRED" -> REJECTED
            "CANCELLED" -> CANCELLED
            null, "" -> NOT_SUBMITTED
            else -> PENDING_VERIFICATION
        }

        fun toLegacy(status: Phase7PaymentStatus): PaymentRequestStatus = when (status) {
            NOT_SUBMITTED, SUBMITTED, PENDING_VERIFICATION -> PaymentRequestStatus.PENDING
            UNDER_REVIEW -> PaymentRequestStatus.UNDER_REVIEW
            APPROVED -> PaymentRequestStatus.APPROVED
            REJECTED -> PaymentRequestStatus.REJECTED
            CANCELLED -> PaymentRequestStatus.CANCELLED
        }
    }
}

@Keep
@IgnoreExtraProperties
data class PaymentAuditLog(
    @DocumentId val id: String = "",
    val logId: String = "",
    val requestId: String = "",
    val userId: String = "",
    val actorUid: String = "",
    val actorRole: String = "SYSTEM",
    val eventType: String = "",
    val paymentPurpose: String = PaymentPurpose.PREMIUM_SUBSCRIPTION.code,
    val utrNumber: String = "",
    val amountInr: Long = 199L,
    val previousStatus: String = "",
    val newStatus: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminPaymentAction(
    @DocumentId val id: String = "",
    val actionId: String = "",
    val adminUid: String = "",
    val requestId: String = "",
    val targetUserId: String = "",
    val decision: String = "",
    val rejectionReason: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class PaymentAnalyticsReport(
    val totalVerifiedRevenueInr: Long = 0L,
    val totalRequestsCount: Int = 0,
    val pendingCount: Int = 0,
    val underReviewCount: Int = 0,
    val approvedCount: Int = 0,
    val rejectedCount: Int = 0,
    val cancelledCount: Int = 0,
    val activePremiumCount: Int = 0,
    val expiredMembershipCount: Int = 0
)
