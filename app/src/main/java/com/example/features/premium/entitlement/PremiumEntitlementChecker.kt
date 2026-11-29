package com.example.features.premium.entitlement

import com.example.core.config.AppConstants
import com.example.core.firebase.PremiumAccessManager
import com.example.data.model.PremiumEntitlement
import com.example.data.model.PremiumFeatureId

/**
 * Pure & live entitlement verification helper for all 10 Premium features.
 * Ensures Free or Expired users cannot bypass locks on any Premium capability.
 */
object PremiumEntitlementChecker {

    fun isCurrentlyPremium(): Boolean = PremiumAccessManager.isPremium()

    fun hasFeatureAccess(featureId: PremiumFeatureId): Boolean =
        PremiumAccessManager.checkFeatureAccess(featureId.id)

    fun evaluateFeatureAccess(
        entitlement: PremiumEntitlement?,
        featureId: String,
        accountSuspended: Boolean,
        nowMillis: Long
    ): Boolean {
        if (featureId !in AppConstants.ALL_PREMIUM_FEATURE_IDS) return false
        return PremiumAccessManager.evaluateEntitlement(
            entitlement = entitlement,
            accountSuspended = accountSuspended,
            nowMillis = nowMillis
        )
    }

    fun getAllAccessibleFeatures(
        entitlement: PremiumEntitlement?,
        accountSuspended: Boolean,
        nowMillis: Long
    ): Set<PremiumFeatureId> {
        val active = PremiumAccessManager.evaluateEntitlement(
            entitlement = entitlement,
            accountSuspended = accountSuspended,
            nowMillis = nowMillis
        )
        return if (active) PremiumFeatureId.entries.toSet() else emptySet()
    }
}
