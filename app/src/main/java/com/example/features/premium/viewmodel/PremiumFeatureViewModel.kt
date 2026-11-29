package com.example.features.premium.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.firebase.PremiumAccessManager
import com.example.data.model.PremiumEntitlement
import com.example.data.model.PremiumSubscription
import com.example.features.premium.models.MembershipSummary
import com.example.features.premium.repository.PremiumFeatureRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Modular ViewModel dedicated strictly to Premium Entitlement, Subscription state,
 * and Membership summary, separated cleanly from Payment submission & Massage flows.
 */
class PremiumFeatureViewModel(
    repository: PremiumFeatureRepository,
    uid: String
) : ViewModel() {

    val entitlementState: StateFlow<PremiumEntitlement?> = PremiumAccessManager.entitlementFlow
    val isPremiumState: StateFlow<Boolean> = PremiumAccessManager.isPremiumFlow

    val membershipSummaryState: StateFlow<MembershipSummary> =
        entitlementState
            .map { ent -> MembershipSummary.fromEntitlement(ent, isAccountSuspended = false) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MembershipSummary())

    val subscriptionsState: StateFlow<List<PremiumSubscription>> =
        repository.observeSubscriptions(uid)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    class Factory(
        private val repository: PremiumFeatureRepository,
        private val uid: String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PremiumFeatureViewModel(repository, uid) as T
        }
    }
}
