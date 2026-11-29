package com.example.features.payment.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminSettings
import com.example.data.model.PaymentRequestStatus
import com.example.data.model.PremiumPaymentHistory
import com.example.data.model.PremiumPaymentRequest
import com.example.data.model.PremiumSubscription
import com.example.data.model.PublicProfile
import com.example.features.payment.models.AdminPaymentAction
import com.example.features.payment.models.PaymentAnalyticsReport
import com.example.features.payment.models.PaymentAuditLog
import com.example.features.payment.models.Phase7PaymentStatus
import com.example.features.payment.repository.PaymentRepository
import com.example.features.payment.verification.PaymentValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Independent Payment ViewModel managing PhonePe submission state,
 * Payment History, cancellations, and Admin payment verification/reports.
 */
class PaymentViewModel(
    private val repository: PaymentRepository,
    private val uid: String,
    private val isAdmin: Boolean
) : ViewModel() {

    val ownPaymentRequestsState: StateFlow<List<PremiumPaymentRequest>> =
        repository.observeOwnPaymentRequests(uid)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val ownPaymentHistoryState: StateFlow<List<PremiumPaymentHistory>> =
        repository.observeOwnPaymentHistory(uid)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val currentPaymentStatusState: StateFlow<Phase7PaymentStatus> =
        ownPaymentRequestsState
            .map { list ->
                val latest = list.firstOrNull()
                if (latest == null) Phase7PaymentStatus.NOT_SUBMITTED
                else Phase7PaymentStatus.fromLegacy(latest.status)
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                Phase7PaymentStatus.NOT_SUBMITTED
            )

    val adminPaymentRequestsState: StateFlow<List<PremiumPaymentRequest>> =
        if (isAdmin) {
            repository.observeAllPaymentRequestsForAdmin(uid)
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
        } else {
            flowOf(emptyList<PremiumPaymentRequest>())
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
        }

    val adminSubscriptionsState: StateFlow<List<PremiumSubscription>> =
        if (isAdmin) {
            repository.observeAllSubscriptionsForAdmin(uid)
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
        } else {
            flowOf(emptyList<PremiumSubscription>())
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
        }

    val adminPaymentAuditLogsState: StateFlow<List<PaymentAuditLog>> =
        if (isAdmin) {
            repository.observePaymentAuditLogsForAdmin(uid)
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
        } else {
            flowOf(emptyList<PaymentAuditLog>())
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
        }

    val adminPaymentActionsState: StateFlow<List<AdminPaymentAction>> =
        if (isAdmin) {
            repository.observeAdminPaymentActions(uid)
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
        } else {
            flowOf(emptyList<AdminPaymentAction>())
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
        }

    val adminUserMobileMapState: StateFlow<Map<String, String>> =
        if (isAdmin) {
            repository.observeUserMobileMapForAdmin(uid)
                .catch { emit(emptyMap()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
        } else {
            flowOf(emptyMap<String, String>())
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
        }

    val adminAnalyticsReportState: StateFlow<PaymentAnalyticsReport> =
        if (isAdmin) {
            combine(adminPaymentRequestsState, adminSubscriptionsState) { requests, subs ->
                val now = System.currentTimeMillis()
                val activeCount = subs.count { sub ->
                    sub.status == "ACTIVE" && (sub.expiryTimestamp?.toDate()?.time ?: 0L) > now
                }
                val expiredCount = subs.count { sub ->
                    sub.status == "EXPIRED" || (sub.expiryTimestamp?.toDate()?.time ?: Long.MAX_VALUE) <= now
                }
                PaymentValidator.computeReport(
                    requests = requests,
                    activePremiumCount = activeCount,
                    expiredMembershipCount = expiredCount
                )
            }.stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                PaymentAnalyticsReport()
            )
        } else {
            flowOf(PaymentAnalyticsReport())
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PaymentAnalyticsReport())
        }

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _banner = MutableStateFlow<String?>(null)
    val banner: StateFlow<String?> = _banner.asStateFlow()

    fun clearBanner() {
        _banner.value = null
    }

    fun submitPayment(
        context: Context,
        currentProfile: PublicProfile,
        adminSettings: AdminSettings,
        utrNumber: String,
        payerName: String,
        userNotes: String,
        receiptImageUri: Uri?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.submitPremiumPayment(
                context = context,
                currentProfile = currentProfile,
                adminSettings = adminSettings,
                utrNumberRaw = utrNumber,
                payerName = payerName,
                userNotes = userNotes,
                receiptImageUri = receiptImageUri
            )
            _busy.value = false
            result.onSuccess {
                _banner.value = "Payment submitted! Status: Pending Verification."
                onSuccess()
            }.onFailure { err ->
                _banner.value = err.message ?: "Unable to submit payment request."
            }
        }
    }

    fun cancelPendingRequest(request: PremiumPaymentRequest) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.cancelOwnPendingRequest(request)
            _busy.value = false
            result.onSuccess {
                _banner.value = "Payment request cancelled."
            }.onFailure { err ->
                _banner.value = err.message ?: "Unable to cancel payment request."
            }
        }
    }

    fun adminDecidePayment(
        request: PremiumPaymentRequest,
        decision: PaymentRequestStatus,
        reasonOrNotes: String
    ) {
        if (!isAdmin) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.adminDecidePayment(request, decision, reasonOrNotes)
            _busy.value = false
            result.onSuccess {
                _banner.value = "Payment ${request.utrNumber} marked ${decision.code}."
            }.onFailure { err ->
                _banner.value = err.message ?: "Admin verification update failed."
            }
        }
    }

    class Factory(
        private val repository: PaymentRepository,
        private val uid: String,
        private val isAdmin: Boolean
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PaymentViewModel(repository, uid, isAdmin) as T
        }
    }
}
