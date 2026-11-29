package com.example.ui.premium

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.config.SettingsPrefsStore
import com.example.core.firebase.PremiumAccessManager
import com.example.data.model.AdminSettings
import com.example.data.model.PaymentRequestStatus
import com.example.data.model.PremiumEntitlement
import com.example.data.model.PremiumPaymentHistory
import com.example.data.model.PremiumPaymentRequest
import com.example.data.model.PremiumSubscription
import com.example.data.model.ProfileVisitorRecord
import com.example.data.model.PublicProfile
import com.example.data.model.SupportTicket
import com.example.data.model.WhoLikedMeItem
import com.example.data.repository.PremiumRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PremiumViewModel(
    private val repository: PremiumRepository,
    private val uid: String,
    private val isAdmin: Boolean
) : ViewModel() {

    val entitlementState: StateFlow<PremiumEntitlement?> = PremiumAccessManager.entitlementFlow
    val isPremiumState: StateFlow<Boolean> = PremiumAccessManager.isPremiumFlow

    val paymentRequestsState: StateFlow<List<PremiumPaymentRequest>> =
        repository.observePaymentRequests(uid)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val paymentHistoryState: StateFlow<List<PremiumPaymentHistory>> =
        repository.observePaymentHistory(uid)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val subscriptionsState: StateFlow<List<PremiumSubscription>> =
        repository.observeSubscriptions(uid)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val whoLikedMeState: StateFlow<List<WhoLikedMeItem>> =
        PremiumAccessManager.isPremiumFlow
            .flatMapLatest { premium ->
                repository.observeWhoLikedMe(uid, premium)
            }
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val profileVisitorsState: StateFlow<List<ProfileVisitorRecord>> =
        PremiumAccessManager.isPremiumFlow
            .flatMapLatest { premium ->
                repository.observeProfileVisitors(uid, premium)
            }
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val ownSupportTicketsState: StateFlow<List<SupportTicket>> =
        PremiumAccessManager.isPremiumFlow
            .flatMapLatest { premium ->
                repository.observeOwnSupportTickets(uid, premium)
            }
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val adminPaymentRequestsState: StateFlow<List<PremiumPaymentRequest>> =
        if (isAdmin) {
            repository.observeAllPaymentRequestsForAdmin(uid)
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
        } else {
            flowOf(emptyList<PremiumPaymentRequest>())
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
        }

    val adminSupportTicketsState: StateFlow<List<SupportTicket>> =
        if (isAdmin) {
            repository.observeAllSupportTicketsForAdmin(uid)
                .catch { emit(emptyList()) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
        } else {
            flowOf(emptyList<SupportTicket>())
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
        }

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _banner = MutableStateFlow<String?>(null)
    val banner: StateFlow<String?> = _banner.asStateFlow()

    fun clearBanner() {
        _banner.value = null
    }

    fun refreshEntitlementAndCheckReminders(
        context: Context,
        db: FirebaseFirestore,
        notificationsEnabled: Boolean
    ) {
        viewModelScope.launch {
            PremiumAccessManager.refreshEntitlement(db, uid)
            val prefsStore = SettingsPrefsStore(context)
            val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            if (prefsStore.getLastExpiryReminderDayKey() != todayKey) {
                repository.checkExpiryReminders(
                    uid = uid,
                    entitlement = PremiumAccessManager.entitlementFlow.value,
                    notificationsEnabled = notificationsEnabled
                )
                prefsStore.setLastExpiryReminderDayKey(todayKey)
            }
        }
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
            val result = repository.submitPhonePePaymentRequest(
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
                _banner.value = "Payment submitted! Status: Pending Admin Verification."
                onSuccess()
            }.onFailure { err ->
                _banner.value = err.message ?: "Unable to submit payment request."
            }
        }
    }

    fun adminDecidePayment(
        request: PremiumPaymentRequest,
        newStatus: PaymentRequestStatus,
        adminNotes: String
    ) {
        if (!isAdmin) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.adminUpdatePaymentRequest(request, newStatus, adminNotes)
            _busy.value = false
            result.onSuccess {
                _banner.value = "Payment request ${request.utrNumber} marked ${newStatus.code}."
            }.onFailure { err ->
                _banner.value = err.message ?: "Admin payment update failed."
            }
        }
    }

    fun saveCustomization(
        context: Context,
        themeId: String,
        tags: List<String>,
        existingPhotoUrls: List<String>,
        newPhotoUris: List<Uri>,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.savePremiumProfileEnhancements(
                context = context,
                themeId = themeId,
                tags = tags,
                existingPhotoUrls = existingPhotoUrls,
                newPhotoUris = newPhotoUris
            )
            _busy.value = false
            result.onSuccess {
                _banner.value = "Premium profile customization & gallery saved."
                onSuccess()
            }.onFailure { err ->
                _banner.value = err.message ?: "Failed to update Premium customization."
            }
        }
    }

    fun submitSupportTicket(
        currentProfile: PublicProfile,
        isPremiumTicket: Boolean,
        category: String,
        subject: String,
        message: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            val result = repository.submitSupportTicket(
                currentProfile = currentProfile,
                isPremiumTicket = isPremiumTicket,
                category = category,
                subject = subject,
                message = message
            )
            _busy.value = false
            result.onSuccess {
                _banner.value = if (isPremiumTicket) {
                    "Priority Premium Support ticket submitted."
                } else {
                    "Support ticket submitted. Our team will respond shortly."
                }
                onSuccess()
            }.onFailure { err ->
                _banner.value = err.message ?: "Failed to submit support ticket."
            }
        }
    }

    fun adminRespondSupportTicket(
        ticket: SupportTicket,
        newStatus: String,
        reply: String
    ) {
        if (!isAdmin) return
        viewModelScope.launch {
            _busy.value = true
            val result = repository.adminRespondToSupportTicket(ticket, newStatus, reply)
            _busy.value = false
            result.onSuccess {
                _banner.value = "Support ticket updated ($newStatus)."
            }.onFailure { err ->
                _banner.value = err.message ?: "Failed to update support ticket."
            }
        }
    }

    fun recordProfileVisit(
        visitorProfile: PublicProfile,
        targetUid: String,
        visitorAllowsVisitorTracking: Boolean
    ) {
        viewModelScope.launch {
            repository.recordProfileVisit(
                visitorProfile = visitorProfile,
                targetUid = targetUid,
                visitorAllowsVisitorTracking = visitorAllowsVisitorTracking
            )
        }
    }

    class Factory(
        private val repository: PremiumRepository,
        private val uid: String,
        private val isAdmin: Boolean
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PremiumViewModel(repository, uid, isAdmin) as T
        }
    }
}
