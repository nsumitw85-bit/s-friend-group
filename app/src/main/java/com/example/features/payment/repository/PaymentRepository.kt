package com.example.features.payment.repository

import android.content.Context
import android.net.Uri
import com.example.data.model.AdminSettings
import com.example.data.model.PaymentRequestStatus
import com.example.data.model.PremiumPaymentHistory
import com.example.data.model.PremiumPaymentRequest
import com.example.data.model.PremiumSubscription
import com.example.data.model.PublicProfile
import com.example.data.repository.PremiumRepository
import com.example.features.payment.models.AdminPaymentAction
import com.example.features.payment.models.PaymentAuditLog
import com.example.features.payment.models.PaymentPurpose
import kotlinx.coroutines.flow.Flow

/**
 * Clean modular Phase 7 repository facade dedicated strictly to Payment submissions,
 * user Payment History, cancellations, and Admin payment verification/audit logs.
 * Kept strictly separated from Massage module data.
 */
class PaymentRepository(
    private val delegate: PremiumRepository
) {
    fun observeOwnPaymentRequests(uid: String): Flow<List<PremiumPaymentRequest>> =
        delegate.observePaymentRequests(uid)

    fun observeOwnPaymentHistory(uid: String): Flow<List<PremiumPaymentHistory>> =
        delegate.observePaymentHistory(uid)

    fun observeAllPaymentRequestsForAdmin(adminUid: String): Flow<List<PremiumPaymentRequest>> =
        delegate.observeAllPaymentRequestsForAdmin(adminUid)

    fun observeAllSubscriptionsForAdmin(adminUid: String): Flow<List<PremiumSubscription>> =
        delegate.observeAllSubscriptionsForAdmin(adminUid)

    fun observePaymentAuditLogsForAdmin(adminUid: String): Flow<List<PaymentAuditLog>> =
        delegate.observePaymentAuditLogsForAdmin(adminUid)

    fun observeAdminPaymentActions(adminUid: String): Flow<List<AdminPaymentAction>> =
        delegate.observeAdminPaymentActions(adminUid)

    fun observeUserMobileMapForAdmin(adminUid: String): Flow<Map<String, String>> =
        delegate.observeUserMobileMapForAdmin(adminUid)

    suspend fun submitPremiumPayment(
        context: Context,
        currentProfile: PublicProfile,
        adminSettings: AdminSettings,
        utrNumberRaw: String,
        payerName: String,
        userNotes: String,
        receiptImageUri: Uri?
    ): Result<String> = delegate.submitPhonePePaymentRequest(
        context = context,
        currentProfile = currentProfile,
        adminSettings = adminSettings,
        utrNumberRaw = utrNumberRaw,
        payerName = payerName,
        userNotes = userNotes,
        receiptImageUri = receiptImageUri,
        paymentPurpose = PaymentPurpose.PREMIUM_SUBSCRIPTION
    )

    suspend fun cancelOwnPendingRequest(request: PremiumPaymentRequest): Result<Unit> =
        delegate.cancelPendingPaymentRequest(request)

    suspend fun adminDecidePayment(
        request: PremiumPaymentRequest,
        decision: PaymentRequestStatus,
        reasonOrNotes: String
    ): Result<Unit> = delegate.adminUpdatePaymentRequest(request, decision, reasonOrNotes)
}
