package com.example.features.massage.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.features.massage.models.MassageAdminAuditLogModel
import com.example.features.massage.models.MassageBookingModel
import com.example.features.massage.models.MassageBookingStatus
import com.example.features.massage.models.MassageCategoryModel
import com.example.features.massage.models.MassagePaymentRequestModel
import com.example.features.massage.models.MassagePaymentStatus
import com.example.features.massage.models.MassageProviderApplication
import com.example.features.massage.models.MassageProviderDocument
import com.example.features.massage.models.MassageProviderModel
import com.example.features.massage.models.MassageRefundRequestModel
import com.example.features.massage.models.MassageRefundStatus
import com.example.features.massage.models.MassageReviewModel
import com.example.features.massage.models.MassageSafetyReportModel
import com.example.features.massage.models.MassageServiceModel
import com.example.features.massage.models.MassageSettingsModel
import com.example.features.massage.models.ProviderApplicationStatus
import com.example.features.massage.models.ServiceModerationStatus
import com.example.features.massage.payment.MassagePaymentRepository
import com.example.features.massage.repository.MassageAdminRepository
import com.example.features.massage.services.MassageCategoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MassageAdminViewModel(
    private val adminRepo: MassageAdminRepository,
    private val categoryRepo: MassageCategoryRepository,
    private val paymentRepo: MassagePaymentRepository,
    private val isAdmin: Boolean
) : ViewModel() {

    val applicationsState: StateFlow<List<MassageProviderApplication>> =
        (if (isAdmin) adminRepo.observeAllApplications() else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val providersState: StateFlow<List<MassageProviderModel>> =
        (if (isAdmin) adminRepo.observeAllProviders() else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val documentsState: StateFlow<List<MassageProviderDocument>> =
        (if (isAdmin) adminRepo.observeAllDocuments() else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categoriesState: StateFlow<List<MassageCategoryModel>> =
        categoryRepo.observeCategories(includeInactive = true)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val servicesState: StateFlow<List<MassageServiceModel>> =
        (if (isAdmin) adminRepo.observeAllServices() else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bookingsState: StateFlow<List<MassageBookingModel>> =
        (if (isAdmin) adminRepo.observeAllBookings() else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val paymentsState: StateFlow<List<MassagePaymentRequestModel>> =
        (if (isAdmin) adminRepo.observeAllPayments() else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val refundsState: StateFlow<List<MassageRefundRequestModel>> =
        (if (isAdmin) adminRepo.observeAllRefunds() else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reportsState: StateFlow<List<MassageSafetyReportModel>> =
        (if (isAdmin) adminRepo.observeAllReports() else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reviewsState: StateFlow<List<MassageReviewModel>> =
        (if (isAdmin) adminRepo.observeAllReviews() else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val auditLogsState: StateFlow<List<MassageAdminAuditLogModel>> =
        (if (isAdmin) adminRepo.observeAuditLogs() else flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settingsState: StateFlow<MassageSettingsModel> =
        paymentRepo.observeMassageSettings()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MassageSettingsModel())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _banner = MutableStateFlow<String?>(null)
    val banner: StateFlow<String?> = _banner.asStateFlow()

    fun clearBanner() {
        _banner.value = null
    }

    fun seedDefaultCategories() {
        if (!isAdmin) return
        viewModelScope.launch {
            _busy.value = true
            categoryRepo.seedDefaultCategoriesIfEmpty()
                .onSuccess { _banner.value = "Default Massage categories initialized." }
                .onFailure { _banner.value = it.message ?: "Seed failed." }
            _busy.value = false
        }
    }

    fun reviewApplication(app: MassageProviderApplication, decision: ProviderApplicationStatus, reason: String) {
        viewModelScope.launch {
            _busy.value = true
            adminRepo.reviewProviderApplication(app, decision, reason, isAdmin)
                .onSuccess { _banner.value = "Provider ${app.displayName} updated to ${decision.code}." }
                .onFailure { _banner.value = it.message ?: "Provider review failed." }
            _busy.value = false
        }
    }

    fun reviewDocument(doc: MassageProviderDocument, verified: Boolean, notes: String) {
        viewModelScope.launch {
            _busy.value = true
            adminRepo.reviewProviderDocument(doc, verified, notes)
                .onSuccess { _banner.value = "Document ${doc.title} updated." }
                .onFailure { _banner.value = it.message ?: "Document review failed." }
            _busy.value = false
        }
    }

    fun toggleProviderSuspension(provider: MassageProviderModel, suspend: Boolean, reason: String) {
        viewModelScope.launch {
            _busy.value = true
            adminRepo.toggleProviderSuspension(provider, suspend, reason)
                .onSuccess { _banner.value = if (suspend) "Provider suspended." else "Provider reinstated." }
                .onFailure { _banner.value = it.message ?: "Action failed." }
            _busy.value = false
        }
    }

    fun saveCategory(category: MassageCategoryModel) {
        viewModelScope.launch {
            _busy.value = true
            adminRepo.saveCategory(category)
                .onSuccess { _banner.value = "Category '${category.name}' saved." }
                .onFailure { _banner.value = it.message ?: "Category save failed." }
            _busy.value = false
        }
    }

    fun moderateService(service: MassageServiceModel, status: ServiceModerationStatus, featured: Boolean, reason: String) {
        viewModelScope.launch {
            _busy.value = true
            adminRepo.moderateService(service, status, featured, reason)
                .onSuccess { _banner.value = "Service moderation saved." }
                .onFailure { _banner.value = it.message ?: "Service moderation failed." }
            _busy.value = false
        }
    }

    fun verifyPayment(request: MassagePaymentRequestModel, decision: MassagePaymentStatus, notes: String) {
        viewModelScope.launch {
            _busy.value = true
            adminRepo.verifyBookingPayment(request, decision, notes, isAdmin)
                .onSuccess { _banner.value = "Massage payment ${decision.code} & booking updated." }
                .onFailure { _banner.value = it.message ?: "Payment verification failed." }
            _busy.value = false
        }
    }

    fun processRefund(refund: MassageRefundRequestModel, target: MassageRefundStatus, refId: String, notes: String) {
        viewModelScope.launch {
            _busy.value = true
            adminRepo.processRefundRequest(refund, target, refId, notes, isAdmin)
                .onSuccess { _banner.value = "Refund updated to ${target.code}." }
                .onFailure { _banner.value = it.message ?: "Refund update failed." }
            _busy.value = false
        }
    }

    fun moderateReport(report: MassageSafetyReportModel, status: String, notes: String) {
        viewModelScope.launch {
            _busy.value = true
            adminRepo.moderateReport(report, status, notes)
                .onSuccess { _banner.value = "Safety report marked $status." }
                .onFailure { _banner.value = it.message ?: "Report update failed." }
            _busy.value = false
        }
    }

    fun moderateReview(review: MassageReviewModel, visible: Boolean, notes: String) {
        viewModelScope.launch {
            _busy.value = true
            adminRepo.moderateReview(review, visible, notes)
                .onSuccess { _banner.value = if (visible) "Review shown." else "Review hidden." }
                .onFailure { _banner.value = it.message ?: "Review moderation failed." }
            _busy.value = false
        }
    }

    fun adminCancelBooking(booking: MassageBookingModel, reason: String) {
        viewModelScope.launch {
            _busy.value = true
            adminRepo.adminCancelOrUpdateBooking(booking, MassageBookingStatus.CANCELLED, reason)
                .onSuccess { _banner.value = "Booking ${booking.bookingId} cancelled." }
                .onFailure { _banner.value = it.message ?: "Failed to update booking." }
            _busy.value = false
        }
    }

    fun saveMassageSettings(settings: MassageSettingsModel, newQrUri: Uri?, context: Context?) {
        viewModelScope.launch {
            _busy.value = true
            adminRepo.saveMassageSettings(settings, newQrUri, context)
                .onSuccess { _banner.value = "Massage marketplace settings saved." }
                .onFailure { _banner.value = it.message ?: "Failed to save settings." }
            _busy.value = false
        }
    }

    class Factory(
        private val adminRepo: MassageAdminRepository,
        private val categoryRepo: MassageCategoryRepository,
        private val paymentRepo: MassagePaymentRepository,
        private val isAdmin: Boolean
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MassageAdminViewModel(adminRepo, categoryRepo, paymentRepo, isAdmin) as T
        }
    }
}
