package com.example.features.premium.subscription

import com.example.core.config.AppConstants
import com.example.data.model.AdminSettings
import com.example.data.model.PremiumEntitlement
import com.example.features.payment.models.PaymentPurpose
import com.example.features.premium.models.MembershipSummary

/**
 * Subscription lifecycle & plan configuration manager separated cleanly from Massage bookings.
 */
object SubscriptionManager {

    data class ActivePlanConfig(
        val planName: String,
        val amountInr: Long,
        val durationDays: Long,
        val paymentPurpose: PaymentPurpose = PaymentPurpose.PREMIUM_SUBSCRIPTION
    )

    fun resolvePlanConfig(adminSettings: AdminSettings): ActivePlanConfig =
        ActivePlanConfig(
            planName = AppConstants.PREMIUM_PLAN_NAME,
            amountInr = adminSettings.premiumPriceInr.takeIf { it > 0L }
                ?: AppConstants.DEFAULT_PREMIUM_PRICE_INR.toLong(),
            durationDays = adminSettings.premiumDurationDays.takeIf { it > 0L }
                ?: AppConstants.DEFAULT_PREMIUM_DURATION_DAYS.toLong(),
            paymentPurpose = PaymentPurpose.PREMIUM_SUBSCRIPTION
        )

    fun canRenewOrSubscribe(
        entitlement: PremiumEntitlement?,
        hasOpenPaymentRequest: Boolean,
        paymentRequestsEnabled: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (!paymentRequestsEnabled || hasOpenPaymentRequest) return false
        val summary = MembershipSummary.fromEntitlement(entitlement, isAccountSuspended = false, nowMillis)
        return !summary.isActive || summary.remainingDays <= 5L
    }
}
