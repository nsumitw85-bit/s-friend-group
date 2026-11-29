package com.example.features.massage.booking

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.PublicProfile
import com.example.features.massage.models.MassageBookingModel
import com.example.features.massage.models.MassageProviderModel
import com.example.features.massage.models.MassageServiceModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MassageBookingViewModel(
    private val bookingRepository: MassageBookingRepository,
    private val currentUid: String
) : ViewModel() {

    val customerBookingsState: StateFlow<List<MassageBookingModel>> =
        bookingRepository.observeCustomerBookings(currentUid)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val providerBookingsState: StateFlow<List<MassageBookingModel>> =
        bookingRepository.observeProviderBookings(currentUid)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _banner = MutableStateFlow<String?>(null)
    val banner: StateFlow<String?> = _banner.asStateFlow()

    fun clearBanner() {
        _banner.value = null
    }

    fun observeProviderBookedSlots(providerId: String) = bookingRepository.observeProviderBookedSlots(providerId)

    fun createBooking(
        customer: PublicProfile,
        service: MassageServiceModel,
        provider: MassageProviderModel,
        bookingDate: String,
        bookingTime: String,
        serviceLocationType: String,
        consentAccepted: Boolean,
        onCreated: (MassageBookingModel) -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            bookingRepository.createBooking(
                customer = customer,
                service = service,
                provider = provider,
                bookingDate = bookingDate,
                bookingTime = bookingTime,
                serviceLocationType = serviceLocationType,
                consentAccepted = consentAccepted
            ).onSuccess { booking ->
                _banner.value = "Booking requested! Booking ID: ${booking.bookingId}"
                onCreated(booking)
            }.onFailure {
                _banner.value = it.message ?: "Unable to submit booking request."
            }
            _busy.value = false
        }
    }

    fun cancelBookingByCustomer(booking: MassageBookingModel, reason: String) {
        viewModelScope.launch {
            _busy.value = true
            bookingRepository.cancelBookingByCustomer(booking, reason)
                .onSuccess { _banner.value = "Booking cancelled." }
                .onFailure { _banner.value = it.message ?: "Unable to cancel booking." }
            _busy.value = false
        }
    }

    fun requestReschedule(booking: MassageBookingModel, newDate: String, newTime: String, note: String) {
        viewModelScope.launch {
            _busy.value = true
            bookingRepository.requestRescheduleByCustomer(booking, newDate, newTime, note)
                .onSuccess { _banner.value = "Reschedule request sent to provider." }
                .onFailure { _banner.value = it.message ?: "Could not reschedule booking." }
            _busy.value = false
        }
    }

    fun acceptBooking(booking: MassageBookingModel) {
        viewModelScope.launch {
            _busy.value = true
            bookingRepository.providerAcceptBooking(booking)
                .onSuccess { _banner.value = "Booking confirmed! Customer may now submit payment." }
                .onFailure { _banner.value = it.message ?: "Could not accept booking." }
            _busy.value = false
        }
    }

    fun rejectBooking(booking: MassageBookingModel, reason: String) {
        viewModelScope.launch {
            _busy.value = true
            bookingRepository.providerRejectBooking(booking, reason)
                .onSuccess { _banner.value = "Booking rejected." }
                .onFailure { _banner.value = it.message ?: "Could not reject booking." }
            _busy.value = false
        }
    }

    fun suggestAlternativeTime(booking: MassageBookingModel, suggestedDate: String, suggestedTime: String, note: String) {
        viewModelScope.launch {
            _busy.value = true
            bookingRepository.providerSuggestAlternativeTime(booking, suggestedDate, suggestedTime, note)
                .onSuccess { _banner.value = "Alternative time suggestion sent to customer." }
                .onFailure { _banner.value = it.message ?: "Could not suggest alternative time." }
            _busy.value = false
        }
    }

    fun markServiceStarted(booking: MassageBookingModel) {
        viewModelScope.launch {
            _busy.value = true
            bookingRepository.providerMarkStarted(booking)
                .onSuccess { _banner.value = "Session marked In Progress." }
                .onFailure { _banner.value = it.message ?: "Cannot start service yet." }
            _busy.value = false
        }
    }

    fun markServiceCompleted(booking: MassageBookingModel) {
        viewModelScope.launch {
            _busy.value = true
            bookingRepository.providerMarkCompleted(booking)
                .onSuccess { _banner.value = "Session marked Completed." }
                .onFailure { _banner.value = it.message ?: "Cannot complete service yet." }
            _busy.value = false
        }
    }

    class Factory(
        private val bookingRepository: MassageBookingRepository,
        private val currentUid: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MassageBookingViewModel(bookingRepository, currentUid) as T
        }
    }
}
