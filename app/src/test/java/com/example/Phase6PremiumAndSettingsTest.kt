package com.example

import com.example.core.config.AppConstants
import com.example.core.config.AppLanguage
import com.example.core.config.stringsFor
import com.example.core.firebase.PremiumAccessManager
import com.example.core.location.ApproxPoint
import com.example.data.model.DiscoverFilterState
import com.example.data.model.DiscoverTab
import com.example.data.model.DistanceFilterOption
import com.example.data.model.GenderOption
import com.example.data.model.NotificationPreferencesDoc
import com.example.data.model.PremiumEntitlement
import com.example.data.model.PremiumFeatureId
import com.example.data.model.PrivacyPreferencesDoc
import com.example.data.model.PublicProfile
import com.example.data.model.ThemeModePreference
import com.example.domain.DiscoverFilterEngine
import com.google.firebase.Timestamp
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class Phase6PremiumAndSettingsTest {

    @After
    fun tearDown() {
        PremiumAccessManager.clear()
    }

    @Test
    fun englishIsPrimaryDefaultAndLanguageOrderIsEnglishMarathiHindi() {
        assertEquals(
            listOf(AppLanguage.ENGLISH, AppLanguage.MARATHI, AppLanguage.HINDI),
            AppLanguage.entries
        )
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode(null))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode(""))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("unknown"))
        assertEquals(AppLanguage.MARATHI, AppLanguage.fromCode("mr"))
        assertEquals(AppLanguage.HINDI, AppLanguage.fromCode("hi"))
    }

    @Test
    fun themeModePreferencesMapAndDefaultToSystem() {
        assertEquals(ThemeModePreference.SYSTEM, ThemeModePreference.fromCode(null))
        assertEquals(ThemeModePreference.SYSTEM, ThemeModePreference.fromCode("SYSTEM"))
        assertEquals(ThemeModePreference.LIGHT, ThemeModePreference.fromCode("LIGHT"))
        assertEquals(ThemeModePreference.DARK, ThemeModePreference.fromCode("DARK"))
    }

    @Test
    fun premiumPlanPricingDurationAndFeatureCatalogMatchPhase6Spec() {
        assertEquals("S Friend Group Premium", AppConstants.PREMIUM_PLAN_NAME)
        assertEquals(199, AppConstants.DEFAULT_PREMIUM_PRICE_INR)
        assertEquals(30, AppConstants.DEFAULT_PREMIUM_DURATION_DAYS)
        assertEquals(10, PremiumFeatureId.entries.size)
        assertEquals(10, AppConstants.ALL_PREMIUM_FEATURE_IDS.size)
        PremiumFeatureId.entries.forEach { feature ->
            assertTrue(feature.id in AppConstants.ALL_PREMIUM_FEATURE_IDS)
        }
    }

    @Test
    fun utrValidationAndDuplicatePreventionHashWorkDeterministically() {
        assertTrue(AppConstants.isValidUtrNumber("412398765432"))
        assertTrue(AppConstants.isValidUtrNumber("t2411281990ab"))
        assertFalse(AppConstants.isValidUtrNumber("123"))
        assertFalse(AppConstants.isValidUtrNumber("invalid space$"))

        val h1 = AppConstants.hashUtrNumber("  4123 9876 abcd ")
        val h2 = AppConstants.hashUtrNumber("41239876ABCD")
        val h3 = AppConstants.hashUtrNumber("999999999999")
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
        assertTrue(h1.startsWith("utr_"))
    }

    @Test
    fun premiumEntitlementEvaluatorStrictlyEnforcesApprovalActiveStatusAndExpiry() {
        val now = 1_700_000_000_000L
        val futureTs = Timestamp(Date(now + 10L * 86_400_000L))
        val pastTs = Timestamp(Date(now - 60_000L))

        val validEntitlement = PremiumEntitlement(
            userId = "u1",
            isPremium = true,
            approved = true,
            active = true,
            suspended = false,
            expiryTimestamp = futureTs
        )

        assertTrue(PremiumAccessManager.evaluateEntitlement(validEntitlement, accountSuspended = false, nowMillis = now))
        assertFalse(PremiumAccessManager.evaluateEntitlement(null, accountSuspended = false, nowMillis = now))
        assertFalse(PremiumAccessManager.evaluateEntitlement(validEntitlement, accountSuspended = true, nowMillis = now))
        assertFalse(PremiumAccessManager.evaluateEntitlement(validEntitlement.copy(isPremium = false), accountSuspended = false, nowMillis = now))
        assertFalse(PremiumAccessManager.evaluateEntitlement(validEntitlement.copy(approved = false), accountSuspended = false, nowMillis = now))
        assertFalse(PremiumAccessManager.evaluateEntitlement(validEntitlement.copy(active = false), accountSuspended = false, nowMillis = now))
        assertFalse(PremiumAccessManager.evaluateEntitlement(validEntitlement.copy(suspended = true), accountSuspended = false, nowMillis = now))
        assertFalse(PremiumAccessManager.evaluateEntitlement(validEntitlement.copy(expiryTimestamp = null), accountSuspended = false, nowMillis = now))
        assertFalse(PremiumAccessManager.evaluateEntitlement(validEntitlement.copy(expiryTimestamp = pastTs), accountSuspended = false, nowMillis = now))
    }

    @Test
    fun premiumAccessManagerBlocksAllFeaturesWhenClearedOrUnverified() {
        PremiumAccessManager.clear()
        assertFalse(PremiumAccessManager.isPremium())
        PremiumFeatureId.entries.forEach { feature ->
            assertFalse("Feature ${feature.id} should be locked when free", PremiumAccessManager.checkFeatureAccess(feature.id))
        }
        assertFalse(PremiumAccessManager.checkFeatureAccess("UNKNOWN_FEATURE"))
    }

    @Test
    fun lockedFeatureCopyContainsExactRequiredMessageInEnglishAndLocalizationInMrHi() {
        val en = stringsFor(AppLanguage.ENGLISH)
        assertEquals(
            "This feature is available only to S Friend Group Premium members. Please purchase Premium Membership for ₹199 for 30 days to unlock and use this feature.",
            en.premiumLockedMessage
        )
        listOf(AppLanguage.ENGLISH, AppLanguage.MARATHI, AppLanguage.HINDI).forEach { lang ->
            val s = stringsFor(lang)
            assertTrue(s.premiumLockedMessage.contains("199"))
            assertTrue(s.premiumLockedMessage.contains("30"))
        }
    }

    @Test
    fun discoverFilterEngineHidesHiddenProfilesAndPrioritizesPremiumMembers() {
        val me = PublicProfile(
            userId = "me",
            displayName = "Me",
            age = 26,
            district = "Pune",
            city = "Pune",
            cityOrVillage = "Pune",
            approxLat = 18.5204,
            approxLng = 73.8567
        )
        val hiddenUser = PublicProfile(
            userId = "u_hidden",
            displayName = "Hidden",
            age = 25,
            district = "Pune",
            city = "Pune",
            cityOrVillage = "Pune",
            profileVisibility = "HIDDEN",
            approxLat = 18.5204,
            approxLng = 73.8567
        )
        val freeUser = PublicProfile(
            userId = "u_free",
            displayName = "Free Member",
            age = 25,
            gender = GenderOption.FEMALE.code,
            district = "Pune",
            city = "Pune",
            cityOrVillage = "Pune",
            premiumActive = false,
            approxLat = 18.5204,
            approxLng = 73.8567
        )
        val premiumUser = PublicProfile(
            userId = "u_prem",
            displayName = "Premium Member",
            age = 25,
            gender = GenderOption.FEMALE.code,
            district = "Pune",
            city = "Pune",
            cityOrVillage = "Pune",
            premiumActive = true,
            approxLat = 18.5204,
            approxLng = 73.8567
        )

        val results = DiscoverFilterEngine.buildDiscoveryFeed(
            currentUserProfile = me,
            referencePoint = ApproxPoint(18.5204, 73.8567),
            referenceDistrict = "Pune",
            allProfiles = listOf(hiddenUser, freeUser, premiumUser),
            blockedUserIds = emptySet(),
            likedTargetIds = emptySet(),
            friendRequests = emptyList(),
            filter = DiscoverFilterState(
                distanceFilter = DistanceFilterOption.ENTIRE_MAHARASHTRA,
                selectedTab = DiscoverTab.SUGGESTED
            )
        )

        assertEquals(listOf("u_prem", "u_free"), results.map { it.profile.userId })
    }

    @Test
    fun phase6StringsProvideCompleteTranslationsAcrossEnglishMarathiAndHindi() {
        val en = stringsFor(AppLanguage.ENGLISH).p6
        val mr = stringsFor(AppLanguage.MARATHI).p6
        val hi = stringsFor(AppLanguage.HINDI).p6

        listOf(en, mr, hi).forEach { s ->
            assertTrue(s.featBadgeTitle.isNotBlank())
            assertTrue(s.featSupportTitle.isNotBlank())
            assertTrue(s.settingsControlsHeader.isNotBlank())
            assertTrue(s.privacyShowLastSeenLabel.isNotBlank())
            assertTrue(s.privacyDatingVisibleLabel.isNotBlank())
            assertTrue(s.notifProfileActivity.isNotBlank())
            assertTrue(s.notifPromotional.isNotBlank())
            assertTrue(s.locationApproxVisibilityNote.isNotBlank())
            assertTrue(s.legalAboutBody.isNotBlank())
            assertTrue(s.legalSubscriptionBody.contains("199"))
            assertTrue(s.premiumUpgradeTitle.isNotBlank())
            assertTrue(s.featuredBenefitsTitle.isNotBlank())
            assertTrue(s.scanWithPhonePeLabel.isNotBlank())
            assertTrue(s.submitTransactionBtn.isNotBlank())
            assertTrue(s.adminPaymentSettingsTitle.isNotBlank())
            assertTrue(s.upiIdLabel.isNotBlank())
            assertTrue(s.copyUpiIdBtn.isNotBlank())
            assertTrue(s.uploadPaymentProofHeader.isNotBlank())
            assertTrue(s.uploadPaymentScreenshotBtn.isNotBlank())
        }
        assertEquals("Premium Upgrade", en.premiumUpgradeTitle)
        assertEquals("Submit Transaction", en.submitTransactionBtn)
        assertEquals("Admin Payment Settings", en.adminPaymentSettingsTitle)
        assertNotEquals(en.featBadgeTitle, mr.featBadgeTitle)
        assertNotEquals(en.featBadgeTitle, hi.featBadgeTitle)
        assertNotEquals(en.submitTransactionBtn, mr.submitTransactionBtn)
        assertNotEquals(en.submitTransactionBtn, hi.submitTransactionBtn)
        assertNotEquals(en.adminPaymentSettingsTitle, mr.adminPaymentSettingsTitle)
        assertNotEquals(en.adminPaymentSettingsTitle, hi.adminPaymentSettingsTitle)
        assertNotEquals(en.legalCommunityBody, mr.legalCommunityBody)
        assertNotEquals(en.legalCommunityBody, hi.legalCommunityBody)
    }

    @Test
    fun privacyAndNotificationDefaultsCoverAllPhase6CategoriesAndConsentProtection() {
        val privacy = PrivacyPreferencesDoc(userId = "u1")
        assertTrue(privacy.onlineStatusVisible)
        assertTrue(privacy.lastSeenVisible)
        assertTrue(privacy.datingProfileVisible)
        assertTrue(privacy.contactSharingConsentOnly)

        val notifs = NotificationPreferencesDoc(userId = "u1")
        assertTrue(notifs.notificationsEnabled)
        assertTrue(notifs.friendRequestAlerts)
        assertTrue(notifs.chatMessageAlerts)
        assertTrue(notifs.datingAlerts)
        assertTrue(notifs.matchAlerts)
        assertTrue(notifs.dateInvitationAlerts)
        assertTrue(notifs.profileActivityAlerts)
        assertTrue(notifs.premiumAlerts)
        assertTrue(notifs.securityAlerts)
        assertFalse(notifs.promotionalAlerts)
    }
}
