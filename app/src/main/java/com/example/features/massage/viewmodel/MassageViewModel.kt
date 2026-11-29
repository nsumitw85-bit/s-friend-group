package com.example.features.massage.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.features.massage.models.MassageCategoryModel
import com.example.features.massage.models.MassageGenderCombination
import com.example.features.massage.models.MassageProviderApplication
import com.example.features.massage.models.MassageProviderAvailability
import com.example.features.massage.models.MassageProviderDocument
import com.example.features.massage.models.MassageProviderModel
import com.example.features.massage.models.MassageReviewModel
import com.example.features.massage.models.MassageSafetyReportModel
import com.example.features.massage.models.MassageServiceModel
import com.example.features.massage.provider.ProviderRepository
import com.example.features.massage.reviews.MassageReviewRepository
import com.example.features.massage.safety.MassageReportRepository
import com.example.features.massage.services.MassageCategoryRepository
import com.example.features.massage.services.MassageSearchFilter
import com.example.features.massage.services.MassageSearchRepository
import com.example.features.massage.services.MassageServiceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MassageViewModel(
    private val categoryRepository: MassageCategoryRepository,
    private val serviceRepository: MassageServiceRepository,
    private val providerRepository: ProviderRepository,
    private val reviewRepository: MassageReviewRepository,
    private val reportRepository: MassageReportRepository,
    private val currentUid: String
) : ViewModel() {

    val categoriesState: StateFlow<List<MassageCategoryModel>> =
        categoryRepository.observeCategories(includeInactive = false)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val approvedServicesState: StateFlow<List<MassageServiceModel>> =
        serviceRepository.observeApprovedServices()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val verifiedProvidersState: StateFlow<List<MassageProviderModel>> =
        providerRepository.observeVerifiedProviders()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val blockedUidsState: StateFlow<Set<String>> =
        reportRepository.observeBlockedUids(currentUid)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val ownReportsState: StateFlow<List<MassageSafetyReportModel>> =
        reportRepository.observeOwnReports(currentUid)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ownProviderState: StateFlow<MassageProviderModel?> =
        providerRepository.observeOwnProviderProfile(currentUid)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val ownApplicationState: StateFlow<MassageProviderApplication?> =
        providerRepository.observeOwnApplication(currentUid)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val ownDocumentsState: StateFlow<List<MassageProviderDocument>> =
        providerRepository.observeOwnDocuments(currentUid)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ownProviderServicesState: StateFlow<List<MassageServiceModel>> =
        serviceRepository.observeProviderOwnServices(currentUid)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchFilter = MutableStateFlow(MassageSearchFilter())
    val searchFilter: StateFlow<MassageSearchFilter> = _searchFilter.asStateFlow()

    val filteredProvidersState: StateFlow<List<MassageProviderModel>> =
        combine(verifiedProvidersState, searchFilter, blockedUidsState) { providers, filter, blocked ->
            MassageSearchRepository.filterProviders(providers, filter, blocked)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredServicesState: StateFlow<List<MassageServiceModel>> =
        combine(approvedServicesState, verifiedProvidersState, searchFilter, blockedUidsState) { services, providers, filter, blocked ->
            MassageSearchRepository.filterServices(
                services = services,
                providersById = providers.associateBy { it.providerId.ifBlank { it.id } },
                filter = filter,
                blockedUids = blocked
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _banner = MutableStateFlow<String?>(null)
    val banner: StateFlow<String?> = _banner.asStateFlow()

    fun clearBanner() {
        _banner.value = null
    }

    fun updateSearchQuery(query: String) {
        _searchFilter.value = _searchFilter.value.copy(query = query)
    }

    fun updateCityFilter(city: String) {
        _searchFilter.value = _searchFilter.value.copy(selectedCity = city)
    }

    fun updateDistrictFilter(district: String) {
        _searchFilter.value = _searchFilter.value.copy(selectedDistrict = district)
    }

    fun updateCategoryFilter(categoryId: String, categoryName: String) {
        _searchFilter.value = _searchFilter.value.copy(
            selectedCategoryId = categoryId,
            selectedCategoryName = categoryName
        )
    }

    fun updateGenderCombination(combo: MassageGenderCombination) {
        _searchFilter.value = _searchFilter.value.copy(genderCombination = combo)
    }

    fun updateMaxPrice(maxPrice: Int?) {
        _searchFilter.value = _searchFilter.value.copy(maxPriceInr = maxPrice)
    }

    fun clearFilters() {
        _searchFilter.value = MassageSearchFilter()
    }

    fun observeProviderAvailability(providerId: String) = providerRepository.observeAvailability(providerId)

    fun observeProviderReviews(providerId: String) = reviewRepository.observeReviewsForProvider(providerId)

    fun observeServiceReviews(serviceId: String) = reviewRepository.observeReviewsForService(serviceId)

    fun uploadProviderPhoto(context: Context, uri: Uri, onUrl: (String) -> Unit) {
        viewModelScope.launch {
            _busy.value = true
            providerRepository.uploadProviderPhoto(context, uri)
                .onSuccess { url ->
                    onUrl(url)
                    _banner.value = "Profile photo uploaded."
                }
                .onFailure { _banner.value = it.message ?: "Photo upload failed." }
            _busy.value = false
        }
    }

    fun uploadQualificationDoc(
        context: Context,
        uri: Uri,
        applicationId: String,
        providerId: String,
        docType: String,
        title: String,
        onUploaded: (MassageProviderDocument) -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            providerRepository.uploadQualificationDocument(context, uri, applicationId, providerId, docType, title)
                .onSuccess { doc ->
                    onUploaded(doc)
                    _banner.value = "Qualification document uploaded securely for Admin review."
                }
                .onFailure { _banner.value = it.message ?: "Document upload failed." }
            _busy.value = false
        }
    }

    fun saveOrSubmitApplication(
        existingApplication: MassageProviderApplication?,
        fullName: String,
        displayName: String,
        photoUrl: String,
        mobileVerified: Boolean,
        email: String,
        city: String,
        district: String,
        serviceArea: String,
        providerGender: String,
        supportedClientGenders: List<String>,
        experienceYears: Int,
        qualifications: String,
        description: String,
        servicesOffered: List<String>,
        startingPriceInr: Int,
        availabilitySummary: String,
        documentUrls: List<String>,
        submitForReview: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            providerRepository.saveOrSubmitApplication(
                existingApplication = existingApplication,
                fullName = fullName,
                displayName = displayName,
                photoUrl = photoUrl,
                mobileVerified = mobileVerified,
                email = email,
                city = city,
                district = district,
                serviceArea = serviceArea,
                providerGender = providerGender,
                supportedClientGenders = supportedClientGenders,
                experienceYears = experienceYears,
                qualifications = qualifications,
                description = description,
                servicesOffered = servicesOffered,
                startingPriceInr = startingPriceInr,
                availabilitySummary = availabilitySummary,
                documentUrls = documentUrls,
                submitForReview = submitForReview
            ).onSuccess {
                _banner.value = if (submitForReview) {
                    "Provider application submitted for Admin verification."
                } else {
                    "Provider application draft saved."
                }
                onSuccess()
            }.onFailure {
                _banner.value = it.message ?: "Could not save provider application."
            }
            _busy.value = false
        }
    }

    fun updateProviderProfile(
        provider: MassageProviderModel,
        displayName: String,
        city: String,
        district: String,
        serviceArea: String,
        qualifications: String,
        bio: String,
        businessLocationLabel: String,
        startingFeeInr: Int,
        photoUrl: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            providerRepository.updateVerifiedProviderProfile(
                provider = provider,
                displayName = displayName,
                city = city,
                district = district,
                serviceArea = serviceArea,
                qualifications = qualifications,
                bio = bio,
                businessLocationLabel = businessLocationLabel,
                startingFeeInr = startingFeeInr,
                photoUrl = photoUrl
            ).onSuccess {
                _banner.value = "Provider profile updated."
                onSuccess()
            }.onFailure {
                _banner.value = it.message ?: "Unable to update provider profile."
            }
            _busy.value = false
        }
    }

    fun saveProviderService(
        existingServiceId: String?,
        provider: MassageProviderModel,
        categoryId: String,
        categoryName: String,
        title: String,
        description: String,
        durationMinutes: Int,
        priceInr: Int,
        serviceArea: String,
        serviceLocationTypes: List<String>,
        cancellationPolicy: String,
        active: Boolean = true,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            serviceRepository.saveProviderService(
                existingServiceId = existingServiceId,
                providerId = provider.providerId,
                providerName = provider.displayName,
                categoryId = categoryId,
                categoryName = categoryName,
                title = title,
                description = description,
                durationMinutes = durationMinutes,
                priceInr = priceInr,
                serviceArea = serviceArea,
                district = provider.district,
                city = provider.city,
                serviceLocationTypes = serviceLocationTypes,
                cancellationPolicy = cancellationPolicy,
                active = active
            ).onSuccess {
                _banner.value = "Massage service saved."
                onSuccess()
            }.onFailure {
                _banner.value = it.message ?: "Failed to save service."
            }
            _busy.value = false
        }
    }

    fun deleteProviderService(serviceId: String) {
        viewModelScope.launch {
            _busy.value = true
            serviceRepository.deleteService(serviceId)
                .onSuccess { _banner.value = "Service removed." }
                .onFailure { _banner.value = it.message ?: "Could not delete service." }
            _busy.value = false
        }
    }

    fun saveAvailability(
        providerId: String,
        workingDays: List<String>,
        timeSlots: List<String>,
        blockedDates: List<String>,
        slotDurationMinutes: Int,
        active: Boolean
    ) {
        viewModelScope.launch {
            _busy.value = true
            providerRepository.saveAvailability(providerId, workingDays, timeSlots, blockedDates, slotDurationMinutes, active)
                .onSuccess { _banner.value = "Availability schedule updated." }
                .onFailure { _banner.value = it.message ?: "Could not update availability." }
            _busy.value = false
        }
    }

    fun submitSafetyReport(
        reporterRole: String,
        targetUid: String,
        providerId: String,
        bookingId: String = "",
        reportType: String,
        reason: String,
        details: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            reportRepository.submitReport(reporterRole, targetUid, providerId, bookingId, reportType, reason, details)
                .onSuccess {
                    _banner.value = "Safety report submitted for Admin review."
                    onSuccess()
                }
                .onFailure { _banner.value = it.message ?: "Could not submit report." }
            _busy.value = false
        }
    }

    fun blockUser(blockedUid: String, label: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            reportRepository.blockUser(blockedUid, label)
                .onSuccess {
                    _banner.value = "$label blocked in Massage module."
                    onSuccess()
                }
                .onFailure { _banner.value = it.message ?: "Could not block user." }
            _busy.value = false
        }
    }

    fun unblockUser(blockedUid: String) {
        viewModelScope.launch {
            reportRepository.unblockUser(blockedUid)
                .onSuccess { _banner.value = "User unblocked." }
        }
    }

    fun submitReview(
        booking: com.example.features.massage.models.MassageBookingModel,
        reviewerName: String,
        rating: Int,
        reviewText: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _busy.value = true
            reviewRepository.submitReview(booking, reviewerName, rating, reviewText)
                .onSuccess {
                    _banner.value = "Thank you! Your verified review has been published."
                    onSuccess()
                }
                .onFailure { _banner.value = it.message ?: "Could not submit review." }
            _busy.value = false
        }
    }

    fun updateReview(review: MassageReviewModel, rating: Int, text: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _busy.value = true
            reviewRepository.updateOwnReview(review, rating, text)
                .onSuccess {
                    _banner.value = "Review updated."
                    onSuccess()
                }
                .onFailure { _banner.value = it.message ?: "Could not update review." }
            _busy.value = false
        }
    }

    fun deleteReview(review: MassageReviewModel) {
        viewModelScope.launch {
            _busy.value = true
            reviewRepository.deleteOwnReview(review)
                .onSuccess { _banner.value = "Review deleted." }
                .onFailure { _banner.value = it.message ?: "Could not delete review." }
            _busy.value = false
        }
    }

    class Factory(
        private val categoryRepository: MassageCategoryRepository,
        private val serviceRepository: MassageServiceRepository,
        private val providerRepository: ProviderRepository,
        private val reviewRepository: MassageReviewRepository,
        private val reportRepository: MassageReportRepository,
        private val currentUid: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MassageViewModel(
                categoryRepository,
                serviceRepository,
                providerRepository,
                reviewRepository,
                reportRepository,
                currentUid
            ) as T
        }
    }
}
