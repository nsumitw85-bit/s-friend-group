package com.example

import com.example.core.config.AppConstants
import com.example.core.config.AppLanguage
import com.example.core.firebase.isValidEmailAddress
import com.example.core.firebase.mapEmailAuthErrorByCode
import com.example.data.model.GenderOption
import com.example.data.model.UserDirectoryProfile
import com.example.ui.auth.AuthLoginMethod
import com.example.ui.auth.PhoneAuthViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase4ProfileSetupAndUsersTest {

    @Test
    fun estimateIsoDobFromAge_roundTripsExactAdultAge() {
        listOf(18, 21, 26, 35, 50, 65).forEach { expectedAge ->
            val isoDob = AppConstants.estimateIsoDobFromAge(expectedAge)
            val calculated = AppConstants.calculateAgeFromIsoDate(isoDob)
            assertNotNull("Expected valid ISO DOB for age $expectedAge", calculated)
            assertEquals("Round-tripped age should match input age", expectedAge, calculated)
        }
    }

    @Test
    fun estimateIsoDobFromAge_clampsUnder18ToMinimumAdultAge() {
        val isoDob = AppConstants.estimateIsoDobFromAge(15)
        val calculated = AppConstants.calculateAgeFromIsoDate(isoDob)
        assertEquals(AppConstants.MIN_ADULT_AGE, calculated)
    }

    @Test
    fun userDirectoryProfile_mapsCleanlyToPublicProfileWithoutPii() {
        val dirDoc = UserDirectoryProfile(
            id = "uid_phase4_01",
            userId = "uid_phase4_01",
            internalUserId = "SFG-MH-9F1A2B3C",
            fullName = "Rahul Patil",
            displayName = "Rahul",
            age = 26L,
            gender = GenderOption.MALE.code,
            district = "Amravati",
            cityOrVillage = "Amravati",
            state = AppConstants.TARGET_STATE,
            bio = "From Amravati, loves trekking and coffee.",
            photoVisible = true,
            avatarColorIndex = 3L,
            verified18Plus = true,
            accountActive = true
        )

        val publicProfile = dirDoc.toPublicProfile()
        assertEquals("uid_phase4_01", publicProfile.userId)
        assertEquals("Rahul", publicProfile.displayName)
        assertEquals(26L, publicProfile.age)
        assertEquals("Amravati", publicProfile.district)
        assertEquals("Maharashtra", publicProfile.state)
        assertEquals("From Amravati, loves trekking and coffee.", publicProfile.bio)
        assertTrue(publicProfile.accountActive)
        assertTrue(publicProfile.locationDiscoveryEnabled)
    }

    @Test
    fun maharashtraDistrictValidation_acceptsAll36OfficialDistrictsAndRejectsOutside() {
        assertEquals(36, AppConstants.MAHARASHTRA_DISTRICTS.size)
        assertTrue("Amravati" in AppConstants.MAHARASHTRA_DISTRICTS)
        assertTrue("Nagpur" in AppConstants.MAHARASHTRA_DISTRICTS)
        assertTrue("Pune" in AppConstants.MAHARASHTRA_DISTRICTS)
        assertTrue("Mumbai" in AppConstants.MAHARASHTRA_DISTRICTS)
        assertTrue("Nashik" in AppConstants.MAHARASHTRA_DISTRICTS)
        assertFalse("Indore" in AppConstants.MAHARASHTRA_DISTRICTS)
        assertFalse("Surat" in AppConstants.MAHARASHTRA_DISTRICTS)
    }

    @Test
    fun multiProviderAuth_emailValidationAndMethodSwitchingWorkCleanly() {
        assertTrue(isValidEmailAddress("member.mh@example.com"))
        assertFalse(isValidEmailAddress("invalid-email"))
        assertFalse(isValidEmailAddress("missing@domain"))

        val vm = PhoneAuthViewModel()
        assertEquals(AuthLoginMethod.EMAIL_PASSWORD, vm.uiState.value.selectedMethod)

        vm.onSelectAuthMethod(AuthLoginMethod.PHONE_OTP)
        assertEquals(AuthLoginMethod.PHONE_OTP, vm.uiState.value.selectedMethod)

        vm.onSelectAuthMethod(AuthLoginMethod.EMAIL_PASSWORD)
        assertEquals(AuthLoginMethod.EMAIL_PASSWORD, vm.uiState.value.selectedMethod)

        vm.onEmailChanged("amravati.user@example.com")
        vm.onPasswordChanged("123")
        assertFalse(
            vm.validateEmailAuthInput("Invalid email", "Weak password", "Mismatch")
        )
        assertEquals("Weak password", vm.uiState.value.errorMessage)

        vm.onPasswordChanged("SecurePass18")
        assertTrue(
            vm.validateEmailAuthInput("Invalid email", "Weak password", "Mismatch")
        )

        vm.onToggleEmailSignUpMode()
        vm.onConfirmPasswordChanged("DifferentPass")
        assertFalse(
            vm.validateEmailAuthInput("Invalid email", "Weak password", "Mismatch")
        )
        assertEquals("Mismatch", vm.uiState.value.errorMessage)

        vm.onConfirmPasswordChanged("SecurePass18")
        assertTrue(
            vm.validateEmailAuthInput("Invalid email", "Weak password", "Mismatch")
        )

        val errMr = mapEmailAuthErrorByCode("ERROR_EMAIL_ALREADY_IN_USE", "", language = AppLanguage.MARATHI)
        val errEn = mapEmailAuthErrorByCode("ERROR_INVALID_CREDENTIAL", "", language = AppLanguage.ENGLISH)
        assertTrue(errMr.isNotBlank())
        assertTrue(errEn.contains("Incorrect email or password"))
    }
}
