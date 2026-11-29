package com.example.features.premium.models

import com.example.core.config.AppConstants
import com.example.data.model.PremiumEntitlement
import com.example.data.model.PremiumFeatureId
import com.example.data.model.PremiumSubscription

data class MembershipSummary(
    val isActive: Boolean = false,
    val isExpired: Boolean = false,
    val isSuspended: Boolean = false,
    val planName: String = AppConstants.PREMIUM_PLAN_NAME,
    val amountInr: Long = AppConstants.DEFAULT_PREMIUM_PRICE_INR.toLong(),
    val durationDays: Long = AppConstants.DEFAULT_PREMIUM_DURATION_DAYS.toLong(),
    val startMillis: Long? = null,
    val expiryMillis: Long? = null,
    val remainingDays: Long = 0L,
    val subscriptionId: String = "",
    val lastPaymentRequestId: String = ""
) {
    companion object {
        fun fromEntitlement(
            entitlement: PremiumEntitlement?,
            isAccountSuspended: Boolean,
            nowMillis: Long = System.currentTimeMillis()
        ): MembershipSummary {
            if (entitlement == null) {
                return MembershipSummary(isSuspended = isAccountSuspended)
            }
            val expiryMs = entitlement.expiryTimestamp?.toDate()?.time
            val startMs = entitlement.startTimestamp?.toDate()?.time
            val active = !isAccountSuspended &&
                entitlement.isPremium &&
                entitlement.approved &&
                entitlement.active &&
                !entitlement.suspended &&
                expiryMs != null &&
                nowMillis < expiryMs
            val expired = entitlement.approved && expiryMs != null && expiryMs <= nowMillis
            val dayMs = 24L * 60L * 60L * 1000L
            val remDays = if (active && expiryMs != null) {
                ((expiryMs - nowMillis + dayMs - 1L) / dayMs).coerceAtLeast(1L)
            } else {
                0L
            }
            return MembershipSummary(
                isActive = active,
                isExpired = expired,
                isSuspended = isAccountSuspended || entitlement.suspended,
                planName = entitlement.planName.ifBlank { AppConstants.PREMIUM_PLAN_NAME },
                amountInr = entitlement.amountInr,
                durationDays = entitlement.durationDays,
                startMillis = startMs,
                expiryMillis = expiryMs,
                remainingDays = remDays,
                subscriptionId = entitlement.subscriptionId,
                lastPaymentRequestId = entitlement.lastPaymentRequestId
            )
        }
    }
}

typealias FeatureEntitlementId = PremiumFeatureId
typealias SubscriptionRecord = PremiumSubscription
