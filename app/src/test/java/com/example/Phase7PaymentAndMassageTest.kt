package com.example

import com.example.core.config.AppConstants
import com.example.core.config.AppLanguage
import com.example.core.config.stringsFor
import com.example.data.model.AdminSettings
import com.example.data.model.PaymentRequestStatus
import com.example.data.model.PremiumEntitlement
import com.example.data.model.PremiumFeatureId
import com.example.data.model.PremiumPaymentRequest
import com.example.features.massage.booking.MassageBookingValidator
import com.example.features.massage.models.MassageGenderCombination
import com.example.features.massage.models.MassageProviderProfile
import com.example.features.massage.models.MassageVerificationStatus
import com.example.features.massage.provider.MassageProviderDirectoryHelper
import com.example.features.massage.safety.MassageSafetyRules
import com.example.features.massage.services.MassageCategoryCatalog
import com.example.features.payment.models.PaymentPurpose
import com.example.features.payment.models.Phase7PaymentStatus
import com.example.features.payment.verification.PaymentValidationResult
import com.example.features.payment.verification.PaymentValidator
import com.example.features.premium.entitlement.PremiumEntitlementChecker
import com.example.features.premium.expiry.ExpiryReminderWindow
import com.example.features.premium.expiry.PremiumExpiryManager
import com.example.features.premium.models.MembershipSummary
import com.example.features.premium.subscription.SubscriptionManager
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date
import java.util.concurrent.TimeUnit

/**
 * Phase 7 comprehensive verification test suite (20 mandatory test scenarios)
 * covering PhonePe payment validation, duplicate/repeat guards, Admin RBAC & analytics,
 * exact 30-day activation & downgrade, strict Premium locking, isolated Massage scaffolding,
 * and English/Marathi/Hindi localization.
 */
class Phase7PaymentAndMassageTest {

    @Test
    fun tc01_validPhonePeSubmissionWithUtrAndScreenshotPassesValidation() {
        val result = PaymentValidator.validatePremiumSubmission(
            utrNumberRaw = "T261128145901234567890",
            hasReceiptImage = true,
            submittedAmountInr = 199L,
            expectedPlanAmountInr = 199L,
            paymentPurpose = PaymentPurpose.PREMIUM_SUBSCRIPTION,
            userNotes = "Paid via PhonePe QR",
            existingUserRequests = emptyList(),
            isUtrAlreadyRegistered = false
        )
        assertTrue(result is PaymentValidationResult.Valid)
    }

    @Test
    fun tc02_emptyOrMalformedUtrIsRejected() {
        val result = PaymentValidator.validatePremiumSubmission(
            utrNumberRaw = "12",
            hasReceiptImage = true,
            submittedAmountInr = 199L,
            expectedPlanAmountInr = 199L,
            paymentPurpose = PaymentPurpose.PREMIUM_SUBSCRIPTION
        )
        assertTrue(result is PaymentValidationResult.Invalid)
        assertEquals(
            PaymentValidator.ERR_EMPTY_OR_INVALID_UTR,
            (result as PaymentValidationResult.Invalid).errorCode
        )
    }

    @Test
    fun tc03_missingPaymentScreenshotIsStrictlyBlocked() {
        val result = PaymentValidator.validatePremiumSubmission(
            utrNumberRaw = "T261128145901234567890",
            hasReceiptImage = false,
            submittedAmountInr = 199L,
            expectedPlanAmountInr = 199L,
            paymentPurpose = PaymentPurpose.PREMIUM_SUBSCRIPTION
        )
        assertTrue(result is PaymentValidationResult.Invalid)
        assertEquals(
            PaymentValidator.ERR_SCREENSHOT_REQUIRED,
            (result as PaymentValidationResult.Invalid).errorCode
        )
    }

    @Test
    fun tc04_duplicateUtrAcrossUsersOrPriorRequestsIsRejected() {
        val prior = PremiumPaymentRequest(
            requestId = "req1",
            utrNumber = "412398765432",
            status = Phase7PaymentStatus.REJECTED.code
        )
        val resultSameUser = PaymentValidator.validatePremiumSubmission(
            utrNumberRaw = "412398765432",
            hasReceiptImage = true,
            submittedAmountInr = 199L,
            expectedPlanAmountInr = 199L,
            paymentPurpose = PaymentPurpose.PREMIUM_SUBSCRIPTION,
            existingUserRequests = listOf(prior)
        )
        assertEquals(
            PaymentValidator.ERR_DUPLICATE_UTR,
            (resultSameUser as PaymentValidationResult.Invalid).errorCode
        )

        val resultGlobalDuplicate = PaymentValidator.validatePremiumSubmission(
            utrNumberRaw = "499999999999",
            hasReceiptImage = true,
            submittedAmountInr = 199L,
            expectedPlanAmountInr = 199L,
            paymentPurpose = PaymentPurpose.PREMIUM_SUBSCRIPTION,
            isUtrAlreadyRegistered = true
        )
        assertEquals(
            PaymentValidator.ERR_DUPLICATE_UTR,
            (resultGlobalDuplicate as PaymentValidationResult.Invalid).errorCode
        )
    }

    @Test
    fun tc05_repeatPendingPaymentRequestBySameUserIsBlocked() {
        val openRequest = PremiumPaymentRequest(
            requestId = "req_open",
            utrNumber = "T1111111111",
            status = Phase7PaymentStatus.PENDING_VERIFICATION.code
        )
        val result = PaymentValidator.validatePremiumSubmission(
            utrNumberRaw = "T2222222222",
            hasReceiptImage = true,
            submittedAmountInr = 199L,
            expectedPlanAmountInr = 199L,
            paymentPurpose = PaymentPurpose.PREMIUM_SUBSCRIPTION,
            existingUserRequests = listOf(openRequest)
        )
        assertTrue(result is PaymentValidationResult.Invalid)
        assertEquals(
            PaymentValidator.ERR_REPEAT_PENDING,
            (result as PaymentValidationResult.Invalid).errorCode
        )
    }

    @Test
    fun tc06_amountTamperingDoesNotPassValidation() {
        val result = PaymentValidator.validatePremiumSubmission(
            utrNumberRaw = "T3333333333",
            hasReceiptImage = true,
            submittedAmountInr = 1L,
            expectedPlanAmountInr = 199L,
            paymentPurpose = PaymentPurpose.PREMIUM_SUBSCRIPTION
        )
        assertEquals(
            PaymentValidator.ERR_AMOUNT_MISMATCH,
            (result as PaymentValidationResult.Invalid).errorCode
        )
    }

    @Test
    fun tc07_nonPremiumPurposeCannotSubmitToPremiumPaymentFlow() {
        val result = PaymentValidator.validatePremiumSubmission(
            utrNumberRaw = "T4444444444",
            hasReceiptImage = true,
            submittedAmountInr = 199L,
            expectedPlanAmountInr = 199L,
            paymentPurpose = PaymentPurpose.MASSAGE_BOOKING
        )
        assertEquals(
            PaymentValidator.ERR_PURPOSE_MISMATCH,
            (result as PaymentValidationResult.Invalid).errorCode
        )
    }

    @Test
    fun tc08_personalMobileNumberInPaymentNotesIsRejected() {
        val result = PaymentValidator.validatePremiumSubmission(
            utrNumberRaw = "T5555555555",
            hasReceiptImage = true,
            submittedAmountInr = 199L,
            expectedPlanAmountInr = 199L,
            paymentPurpose = PaymentPurpose.PREMIUM_SUBSCRIPTION,
            userNotes = "Call me on +91 9876543210"
        )
        assertEquals(
            PaymentValidator.ERR_MOBILE_IN_NOTES,
            (result as PaymentValidationResult.Invalid).errorCode
        )
    }

    @Test
    fun tc09_userCanOnlyCancelOpenUnreviewedRequestsAndLegacyStatusesMapCleanly() {
        assertTrue(Phase7PaymentStatus.SUBMITTED.isCancellableByUser())
        assertTrue(Phase7PaymentStatus.PENDING_VERIFICATION.isCancellableByUser())
        assertFalse(Phase7PaymentStatus.UNDER_REVIEW.isCancellableByUser())
        assertFalse(Phase7PaymentStatus.APPROVED.isCancellableByUser())
        assertFalse(Phase7PaymentStatus.REJECTED.isCancellableByUser())
        assertFalse(Phase7PaymentStatus.CANCELLED.isCancellableByUser())

        assertEquals(Phase7PaymentStatus.PENDING_VERIFICATION, Phase7PaymentStatus.fromLegacy("PENDING"))
        assertEquals(Phase7PaymentStatus.NOT_SUBMITTED, Phase7PaymentStatus.fromLegacy(""))
        assertEquals(Phase7PaymentStatus.CANCELLED, Phase7PaymentStatus.fromLegacy("CANCELLED"))
    }

    @Test
    fun tc10_nonAdminCallerCannotVerifyPayments() {
        val req = PremiumPaymentRequest(
            requestId = "r1",
            utrNumber = "T6666666666",
            status = Phase7PaymentStatus.PENDING_VERIFICATION.code
        )
        val result = PaymentValidator.validateAdminDecision(
            request = req,
            newStatus = PaymentRequestStatus.APPROVED,
            rejectionReasonOrNotes = "Tried self unlock",
            isCallerAdmin = false
        )
        assertEquals("ERR_UNAUTHORIZED", (result as PaymentValidationResult.Invalid).errorCode)
    }

    @Test
    fun tc11_adminRejectRequiresNonBlankRejectionReason() {
        val req = PremiumPaymentRequest(
            requestId = "r2",
            utrNumber = "T7777777777",
            status = Phase7PaymentStatus.UNDER_REVIEW.code
        )
        val blankReject = PaymentValidator.validateAdminDecision(
            request = req,
            newStatus = PaymentRequestStatus.REJECTED,
            rejectionReasonOrNotes = "  ",
            isCallerAdmin = true
        )
        assertEquals(
            PaymentValidator.ERR_REJECTION_REASON_REQUIRED,
            (blankReject as PaymentValidationResult.Invalid).errorCode
        )

        val validReject = PaymentValidator.validateAdminDecision(
            request = req,
            newStatus = PaymentRequestStatus.REJECTED,
            rejectionReasonOrNotes = "Screenshot amount mismatch",
            isCallerAdmin = true
        )
        assertTrue(validReject is PaymentValidationResult.Valid)
    }

    @Test
    fun tc12_alreadyApprovedPaymentCannotBeDoubleApproved() {
        val req = PremiumPaymentRequest(
            requestId = "r3",
            utrNumber = "T8888888888",
            status = Phase7PaymentStatus.APPROVED.code
        )
        val result = PaymentValidator.validateAdminDecision(
            request = req,
            newStatus = PaymentRequestStatus.APPROVED,
            rejectionReasonOrNotes = "Approve again",
            isCallerAdmin = true
        )
        assertEquals(
            PaymentValidator.ERR_ALREADY_APPROVED,
            (result as PaymentValidationResult.Invalid).errorCode
        )
    }

    @Test
    fun tc13_premiumActivationCalculatesExactThirtyDaysExpiry() {
        val startMillis = 1_760_000_000_000L
        val expiryMillis = PremiumExpiryManager.calculateExpiryMillis(startMillis, 30L)
        assertEquals(startMillis + TimeUnit.DAYS.toMillis(30L), expiryMillis)

        val plan = SubscriptionManager.resolvePlanConfig(AdminSettings())
        assertEquals(199L, plan.amountInr)
        assertEquals(30L, plan.durationDays)
        assertEquals(PaymentPurpose.PREMIUM_SUBSCRIPTION, plan.paymentPurpose)
    }

    @Test
    fun tc14_expiryRemindersTriggerAtThreeDaysOneDayAndExpiryWithoutDuplicates() {
        val now = 1_760_000_000_000L
        val twoDaysLater = Timestamp(Date(now + TimeUnit.DAYS.toMillis(2L)))
        val twelveHoursLater = Timestamp(Date(now + TimeUnit.HOURS.toMillis(12L)))
        val pastTime = Timestamp(Date(now - TimeUnit.MINUTES.toMillis(5L)))

        val ent3d = PremiumEntitlement(approved = true, expiryTimestamp = twoDaysLater, reminder3dSent = false)
        assertEquals(ExpiryReminderWindow.THREE_DAYS_LEFT, PremiumExpiryManager.evaluateReminderWindow(ent3d, now))
        assertEquals(ExpiryReminderWindow.NONE, PremiumExpiryManager.evaluateReminderWindow(ent3d.copy(reminder3dSent = true), now))

        val ent1d = PremiumEntitlement(approved = true, expiryTimestamp = twelveHoursLater, reminder1dSent = false)
        assertEquals(ExpiryReminderWindow.ONE_DAY_LEFT, PremiumExpiryManager.evaluateReminderWindow(ent1d, now))
        assertEquals(ExpiryReminderWindow.NONE, PremiumExpiryManager.evaluateReminderWindow(ent1d.copy(reminder1dSent = true), now))

        val entExpired = PremiumEntitlement(approved = true, expiryTimestamp = pastTime, expiredNotified = false)
        assertEquals(ExpiryReminderWindow.EXPIRED, PremiumExpiryManager.evaluateReminderWindow(entExpired, now))
        assertEquals(ExpiryReminderWindow.NONE, PremiumExpiryManager.evaluateReminderWindow(entExpired.copy(expiredNotified = true), now))
    }

    @Test
    fun tc15_expiredMembershipDowngradesToFreeWhilePreservingUserDataAndHistory() {
        val now = 1_760_000_000_000L
        val expiredEnt = PremiumEntitlement(
            userId = "u1",
            isPremium = true,
            approved = true,
            active = true,
            expiryTimestamp = Timestamp(Date(now - 10_000L))
        )
        val snapshot = PremiumExpiryManager.buildDowngradeSnapshot(expiredEnt, now)
        assertFalse(snapshot.isPremium)
        assertFalse(snapshot.active)
        assertTrue(snapshot.badgeRemoved)
        assertTrue(snapshot.preservesProfileData)
        assertTrue(snapshot.preservesChatHistory)
        assertTrue(snapshot.preservesFriendsAndMatches)
        assertTrue(snapshot.preservesPaymentHistory)

        val summary = MembershipSummary.fromEntitlement(expiredEnt, isAccountSuspended = false, nowMillis = now)
        assertFalse(summary.isActive)
        assertTrue(summary.isExpired)
    }

    @Test
    fun tc16_adminAnalyticsReportCountsOnlyVerifiedApprovedPremiumRevenue() {
        val requests = listOf(
            PremiumPaymentRequest(requestId = "1", amountInr = 199L, status = "APPROVED", paymentPurpose = "PREMIUM_SUBSCRIPTION"),
            PremiumPaymentRequest(requestId = "2", amountInr = 199L, status = "APPROVED", paymentPurpose = "PREMIUM_SUBSCRIPTION"),
            PremiumPaymentRequest(requestId = "3", amountInr = 199L, status = "PENDING_VERIFICATION", paymentPurpose = "PREMIUM_SUBSCRIPTION"),
            PremiumPaymentRequest(requestId = "4", amountInr = 199L, status = "UNDER_REVIEW", paymentPurpose = "PREMIUM_SUBSCRIPTION"),
            PremiumPaymentRequest(requestId = "5", amountInr = 199L, status = "REJECTED", paymentPurpose = "PREMIUM_SUBSCRIPTION"),
            PremiumPaymentRequest(requestId = "6", amountInr = 199L, status = "CANCELLED", paymentPurpose = "PREMIUM_SUBSCRIPTION"),
            PremiumPaymentRequest(requestId = "7", amountInr = 999L, status = "APPROVED", paymentPurpose = "MASSAGE_BOOKING")
        )
        val report = PaymentValidator.computeReport(requests, activePremiumCount = 2, expiredMembershipCount = 1)
        assertEquals(398L, report.totalVerifiedRevenueInr)
        assertEquals(7, report.totalRequestsCount)
        assertEquals(3, report.approvedCount)
        assertEquals(1, report.pendingCount)
        assertEquals(1, report.underReviewCount)
        assertEquals(1, report.rejectedCount)
        assertEquals(1, report.cancelledCount)
        assertEquals(2, report.activePremiumCount)
        assertEquals(1, report.expiredMembershipCount)
    }

    @Test
    fun tc17_allTenPremiumFeaturesStayStrictlyLockedForFreeAndExpiredUsers() {
        val now = 1_760_000_000_000L
        val valid = PremiumEntitlement(
            userId = "u1",
            isPremium = true,
            approved = true,
            active = true,
            expiryTimestamp = Timestamp(Date(now + TimeUnit.DAYS.toMillis(15L)))
        )
        val expired = valid.copy(expiryTimestamp = Timestamp(Date(now - 5_000L)))

        assertEquals(10, PremiumEntitlementChecker.getAllAccessibleFeatures(valid, accountSuspended = false, nowMillis = now).size)
        assertEquals(0, PremiumEntitlementChecker.getAllAccessibleFeatures(expired, accountSuspended = false, nowMillis = now).size)
        assertEquals(0, PremiumEntitlementChecker.getAllAccessibleFeatures(null, accountSuspended = false, nowMillis = now).size)

        PremiumFeatureId.entries.forEach { feature ->
            assertTrue(PremiumEntitlementChecker.evaluateFeatureAccess(valid, feature.id, false, now))
            assertFalse(PremiumEntitlementChecker.evaluateFeatureAccess(expired, feature.id, false, now))
            assertFalse(PremiumEntitlementChecker.evaluateFeatureAccess(valid, feature.id, true, now))
        }
    }

    @Test
    fun tc18_massageCatalogHasSevenLawfulCategoriesAndSafetyGuardsBlockAbuse() {
        assertEquals(7, MassageCategoryCatalog.OFFICIAL_CATEGORIES.size)
        assertEquals(AppConstants.MASSAGE_SERVICE_CATEGORIES.size, MassageCategoryCatalog.OFFICIAL_CATEGORIES.size)

        val badContent = MassageSafetyRules.validateProviderApplicationText(
            displayName = "Wellness Spa",
            bio = "Private sensual erotic service",
            district = "Pune",
            state = "Maharashtra"
        )
        assertTrue(badContent.isFailure)

        val phoneInBio = MassageSafetyRules.validateProviderApplicationText(
            displayName = "Asha Wellness",
            bio = "Call 9876543210 directly",
            district = "Pune",
            state = "Maharashtra"
        )
        assertTrue(phoneInBio.isFailure)

        val cleanApp = MassageSafetyRules.validateProviderApplicationText(
            displayName = "Asha Wellness",
            bio = "Certified Thai and Ayurvedic Head Massage therapist in Pune.",
            district = "Pune",
            state = "Maharashtra"
        )
        assertTrue(cleanApp.isSuccess)
    }

    @Test
    fun tc19_massageDirectorySupportsAllFourGenderCombinationsAndVerifiedBadgeGate() {
        val verifiedFemale = MassageProviderProfile(
            providerId = "mp1",
            displayName = "Meera Wellness",
            providerGender = "FEMALE",
            district = "Pune",
            supportedClientGenders = listOf("MALE", "FEMALE"),
            serviceCategories = listOf("Head Massage", "Thai Massage"),
            verificationStatus = MassageVerificationStatus.VERIFIED.code
        )
        val pendingMale = MassageProviderProfile(
            providerId = "mp2",
            displayName = "Rohan Therapy",
            providerGender = "MALE",
            district = "Mumbai",
            supportedClientGenders = listOf("MALE", "FEMALE"),
            serviceCategories = listOf("Back Massage"),
            verificationStatus = MassageVerificationStatus.PENDING_REVIEW.code
        )
        val list = listOf(verifiedFemale, pendingMale)

        assertTrue(MassageProviderDirectoryHelper.isVerifiedProvider(verifiedFemale))
        assertFalse(MassageProviderDirectoryHelper.isVerifiedProvider(pendingMale))

        assertEquals(listOf(verifiedFemale), MassageProviderDirectoryHelper.filterProviders(list, MassageGenderCombination.MALE_CLIENT_FEMALE_PROVIDER, null, null))
        assertEquals(listOf(verifiedFemale), MassageProviderDirectoryHelper.filterProviders(list, MassageGenderCombination.FEMALE_CLIENT_FEMALE_PROVIDER, null, null))
        assertEquals(listOf(pendingMale), MassageProviderDirectoryHelper.filterProviders(list, MassageGenderCombination.MALE_CLIENT_MALE_PROVIDER, null, null))
        assertEquals(listOf(pendingMale), MassageProviderDirectoryHelper.filterProviders(list, MassageGenderCombination.FEMALE_CLIENT_MALE_PROVIDER, null, null))
    }

    @Test
    fun tc20_massageLiveBookingDisabledInPhase7AndMultiLanguageStringsComplete() {
        assertFalse(MassageBookingValidator.LIVE_BOOKING_ENABLED_PHASE_7)
        assertTrue(MassageBookingValidator.attemptLiveBookingInPhase7().isFailure)
        assertTrue(MassageBookingValidator.validateBookingPurpose("MASSAGE_BOOKING"))
        assertFalse(MassageBookingValidator.validateBookingPurpose("PREMIUM_SUBSCRIPTION"))

        val en = stringsFor(AppLanguage.ENGLISH).p7
        val mr = stringsFor(AppLanguage.MARATHI).p7
        val hi = stringsFor(AppLanguage.HINDI).p7

        listOf(en, mr, hi).forEach { p7 ->
            assertTrue(p7.paymentStep1.isNotBlank())
            assertTrue(p7.paymentStep7.isNotBlank())
            assertTrue(p7.statusNotSubmitted.isNotBlank())
            assertTrue(p7.statusCancelled.isNotBlank())
            assertTrue(p7.paymentHistoryScreenTitle.isNotBlank())
            assertTrue(p7.adminPaymentHubTitle.isNotBlank())
            assertTrue(p7.massageModuleTitle.isNotBlank())
            assertTrue(p7.massageSafetyPolicyRules.isNotBlank())
        }
        assertNotEquals(en.paymentHistoryScreenTitle, mr.paymentHistoryScreenTitle)
        assertNotEquals(en.paymentHistoryScreenTitle, hi.paymentHistoryScreenTitle)
        assertNotEquals(en.massageModuleTitle, mr.massageModuleTitle)
        assertNotEquals(en.massageModuleTitle, hi.massageModuleTitle)
    }
}
