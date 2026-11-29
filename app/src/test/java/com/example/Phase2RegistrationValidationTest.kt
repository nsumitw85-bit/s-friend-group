package com.example

import com.example.core.config.AppConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class Phase2RegistrationValidationTest {

    @Test
    fun indianMobileValidation_acceptsValidNumbersAndRejectsInvalid() {
        assertTrue(AppConstants.isValidIndianMobile("9876543210"))
        assertTrue(AppConstants.isValidIndianMobile("+919876543210"))
        assertTrue(AppConstants.isValidIndianMobile("91 81234 56789"))
        assertTrue(AppConstants.isValidIndianMobile("06789012345"))

        assertFalse(AppConstants.isValidIndianMobile("5876543210"))
        assertFalse(AppConstants.isValidIndianMobile("12345"))
        assertFalse(AppConstants.isValidIndianMobile(""))
        assertFalse(AppConstants.isValidIndianMobile("abcdefghij"))
    }

    @Test
    fun indianMobileFormatting_normalizesToE164AndConsistentHash() {
        assertEquals("+919876543210", AppConstants.formatIndianE164("9876543210"))
        assertEquals("+919876543210", AppConstants.formatIndianE164("+91 98765-43210"))

        val hash1 = AppConstants.hashPhoneNumber("9876543210")
        val hash2 = AppConstants.hashPhoneNumber("+919876543210")
        val hashOther = AppConstants.hashPhoneNumber("+919123456789")

        assertEquals(hash1, hash2)
        assertNotEquals(hash1, hashOther)
        assertTrue(hash1.startsWith("ph_"))
        assertTrue(hash1.matches(Regex("^[a-zA-Z0-9_]{16,96}$")))
    }

    @Test
    fun internalUserId_generatesUniqueMaharashtraFormat() {
        val id1 = AppConstants.generateInternalUserId("firebase_uid_alpha")
        val id2 = AppConstants.generateInternalUserId("firebase_uid_beta")
        val id1Again = AppConstants.generateInternalUserId("firebase_uid_alpha")

        assertEquals(id1, id1Again)
        assertNotEquals(id1, id2)
        assertTrue(id1.matches(Regex("^SFG-MH-[A-Z0-9]{8}$")))
    }

    @Test
    fun ageCalculation_enforces18PlusAndRejectsFutureDates() {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val adultDob = "${currentYear - 22}-01-01"
        val minorDob = "${currentYear - 16}-12-31"
        val futureDob = "${currentYear + 2}-01-01"

        val adultAge = AppConstants.calculateAgeFromIsoDate(adultDob)
        val minorAge = AppConstants.calculateAgeFromIsoDate(minorDob)
        val futureAge = AppConstants.calculateAgeFromIsoDate(futureDob)

        assertNotNull(adultAge)
        assertTrue(adultAge!! >= AppConstants.MIN_ADULT_AGE)
        assertNotNull(minorAge)
        assertTrue(minorAge!! < AppConstants.MIN_ADULT_AGE)
        assertNull(futureAge)
        assertNull(AppConstants.calculateAgeFromIsoDate("not-a-date"))
    }

    @Test
    fun maharashtraDistricts_containsAll36OfficialDistricts() {
        assertEquals("Maharashtra", AppConstants.TARGET_STATE)
        assertEquals(36, AppConstants.MAHARASHTRA_DISTRICTS.size)
        assertTrue(AppConstants.MAHARASHTRA_DISTRICTS.contains("Amravati"))
        assertTrue(AppConstants.MAHARASHTRA_DISTRICTS.contains("Pune"))
        assertTrue(AppConstants.MAHARASHTRA_DISTRICTS.contains("Mumbai"))
        assertTrue(AppConstants.MAHARASHTRA_DISTRICTS.contains("Nagpur"))
        assertTrue(AppConstants.MAHARASHTRA_DISTRICTS.contains("Chhatrapati Sambhajinagar (Aurangabad)"))
        assertTrue(AppConstants.MAHARASHTRA_DISTRICTS.contains("Ahilyanagar (Ahmednagar)"))
        assertTrue(AppConstants.MAHARASHTRA_DISTRICTS.contains("Dharashiv (Osmanabad)"))
    }
}
