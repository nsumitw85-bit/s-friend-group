package com.example.features.premium.repository

import android.content.Context
import android.net.Uri
import com.example.data.model.PremiumEntitlement
import com.example.data.model.PremiumSubscription
import com.example.data.model.ProfileVisitorRecord
import com.example.data.model.PublicProfile
import com.example.data.model.SupportTicket
import com.example.data.model.WhoLikedMeItem
import com.example.data.repository.PremiumRepository
import kotlinx.coroutines.flow.Flow

/**
 * Modular Premium Feature Repository handling subscriptions, entitlements,
 * Who Liked Me, Profile Visitors, customization, and priority support tickets.
 */
class PremiumFeatureRepository(
    private val delegate: PremiumRepository
) {
    fun observeSubscriptions(uid: String): Flow<List<PremiumSubscription>> =
        delegate.observeSubscriptions(uid)

    fun observeWhoLikedMe(uid: String, isPremium: Boolean): Flow<List<WhoLikedMeItem>> =
        delegate.observeWhoLikedMe(uid, isPremium)

    fun observeProfileVisitors(uid: String, isPremium: Boolean): Flow<List<ProfileVisitorRecord>> =
        delegate.observeProfileVisitors(uid, isPremium)

    fun observeOwnSupportTickets(uid: String, isPremium: Boolean): Flow<List<SupportTicket>> =
        delegate.observeOwnSupportTickets(uid, isPremium)

    suspend fun checkExpiryReminders(
        uid: String,
        entitlement: PremiumEntitlement?,
        notificationsEnabled: Boolean
    ) = delegate.checkExpiryReminders(uid, entitlement, notificationsEnabled)

    suspend fun saveCustomization(
        context: Context,
        themeId: String,
        tags: List<String>,
        existingPhotoUrls: List<String>,
        newPhotoUris: List<Uri>
    ): Result<Unit> = delegate.savePremiumProfileEnhancements(
        context = context,
        themeId = themeId,
        tags = tags,
        existingPhotoUrls = existingPhotoUrls,
        newPhotoUris = newPhotoUris
    )

    suspend fun recordProfileVisit(
        visitorProfile: PublicProfile,
        targetUid: String,
        visitorAllowsVisitorTracking: Boolean
    ) = delegate.recordProfileVisit(visitorProfile, targetUid, visitorAllowsVisitorTracking)
}
