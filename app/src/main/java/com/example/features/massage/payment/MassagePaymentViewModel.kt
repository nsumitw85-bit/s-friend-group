package com.example.features.massage.payment

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.PublicProfile
import com.example.features.massage.models.MassageBookingModel
import com.example.features.massage.models.MassagePaymentHistoryModel
import com.example.features.massage.models.MassagePaymentRequestModel
import com.example.features.massage.models.MassageRefundRequestModel
import com.example.features.massage.models.MassageSettingsModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MassagePaymentViewModel(
    private val paymentRepository: MassagePaymentRepository,
    private val currentUid: String
) : ViewModel() {

    val massageSettingsState: StateFlow<MassageSettingsModel> =
        paymentRepository.observeMassageSettings()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MassageSettingsModel())

    val customerPaymentRequestsState: StateFlow<List<MassagePaymentRequestModel>> =
        paymentRepository.observeCustomerPaymentRequests(currentUid)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customerPaymentHistoryState: StateFlow<List<MassagePaymentHistoryModel>> =
        paymentRepository.observeCustomerPaymentHistory(currentUid)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val providerPaymentHistoryState: StateFlow<List<MassagePaymentHistoryModel>> =
        paymentRepository.observeProviderPaymentHistory(currentUid)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customerRefundRequestsState: StateFlow<List<MassageRefundRequestModel>> =
        paymentRepository.observeCustomerRefundRequests(currentUid)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _banner = MutableStateFlow<String?>(null)
    val banner: StateFlow<String?> = _banner.asStateFlow()

    fun clearBanner() {
        _banner.value = null
    }

    fun submitMassagePayment(
        context: Context,
        customer: PublicProfile,
        booking: MassageBookingModel,
        utrNumberRaw: String,
        payerName: String,
        userNotes: String,
        receiptImageUri: Uri?,
        onSubmitted: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            paymentRepository.submitMassageBookingPayment(
                context = context,
                customer = customer,
                booking = booking,
                utrNumberRaw = utrNumberRaw,
                payerName = payerName,
                userNotes = userNotes,
                receiptImageUri = receiptImageUri
            ).onSuccess { reqId ->
                _banner.value = "Massage payment proof submitted (Pending Admin Verification)."
                onSubmitted(reqId)
            }.onFailure {
                _banner.value = it.message ?: "Payment proof submission failed."
            }
            _busy.value = false
        }
    }

    fun cancelPendingPayment(request: MassagePaymentRequestModel) {
        viewModelScope.launch {
            _busy.value = true
            paymentRepository.cancelPendingPaymentRequest(request)
                .onSuccess { _banner.value = "Pending payment request cancelled." }
                .onFailure { _banner.value = it.message ?: "Unable to cancel payment request." }
            _busy.value = false
        }
    }

    fun submitRefundRequest(booking: MassageBookingModel, reason: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            paymentRepository.submitRefundRequest(booking, reason)
                .onSuccess {
                    _banner.value = "Refund request submitted for Admin review."
                    onSuccess()
                }
                .onFailure { _banner.value = it.message ?: "Unable to request refund." }
            _busy.value = false
        }
    }

    class Factory(
        private val paymentRepository: MassagePaymentRepository,
        private val currentUid: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MassagePaymentViewModel(paymentRepository, currentUid) as T
        }
    }
}
