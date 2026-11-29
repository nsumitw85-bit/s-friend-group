package com.example.features.premium.expiry

import com.example.core.config.AppConstants
import com.example.data.model.PremiumEntitlement
import java.util.concurrent.TimeUnit

enum class ExpiryReminderWindow {
    NONE,
    THREE_DAYS_LEFT,
    ONE_DAY_LEFT,
    EXPIRED
}

data class DowngradedMembershipSnapshot(
    val isPremium: Boolean = false,
    val active: Boolean = false,
    val badgeRemoved: Boolean = true,
    val preservesProfileData: Boolean = true,
    val preservesChatHistory: Boolean = true,
    val preservesFriendsAndMatches: Boolean = true,
    val preservesPaymentHistory: Boolean = true
)

/**
 * Pure Kotlin membership duration, expiry window, and safe free-tier downgrade calculator.
 */
object PremiumExpiryManager {

    fun calculateExpiryMillis(
        startMillis: Long,
        durationDays: Long = AppConstants.DEFAULT_PREMIUM_DURATION_DAYS.toLong()
    ): Long {
        val safeDays = durationDays.coerceIn(1L, 365L)
        return startMillis + TimeUnit.DAYS.toMillis(safeDays)
    }

    fun evaluateReminderWindow(
        entitlement: PremiumEntitlement?,
        nowMillis: Long
    ): ExpiryReminderWindow {
        if (entitlement == null || !entitlement.approved) return ExpiryReminderWindow.NONE
        val expiryMillis = entitlement.expiryTimestamp?.toDate()?.time ?: return ExpiryReminderWindow.NONE
        val diff = expiryMillis - nowMillis
        val oneDayMs = TimeUnit.DAYS.toMillis(1L)
        val threeDaysMs = TimeUnit.DAYS.toMillis(3L)
        return when {
            diff <= 0L && !entitlement.expiredNotified -> ExpiryReminderWindow.EXPIRED
            diff in 1L..oneDayMs && !entitlement.reminder1dSent -> ExpiryReminderWindow.ONE_DAY_LEFT
            diff in (oneDayMs + 1L)..threeDaysMs && !entitlement.reminder3dSent -> ExpiryReminderWindow.THREE_DAYS_LEFT
            else -> ExpiryReminderWindow.NONE
        }
    }

    fun buildDowngradeSnapshot(
        entitlement: PremiumEntitlement?,
        nowMillis: Long
    ): DowngradedMembershipSnapshot {
        val expiryMillis = entitlement?.expiryTimestamp?.toDate()?.time ?: 0L
        val stillActive = entitlement != null &&
            entitlement.isPremium &&
            entitlement.approved &&
            entitlement.active &&
            !entitlement.suspended &&
            nowMillis < expiryMillis
        return DowngradedMembershipSnapshot(
            isPremium = stillActive,
            active = stillActive,
            badgeRemoved = !stillActive,
            preservesProfileData = true,
            preservesChatHistory = true,
            preservesFriendsAndMatches = true,
            preservesPaymentHistory = true
        )
    }
}
