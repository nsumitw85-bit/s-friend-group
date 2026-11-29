package com.example

import com.example.core.config.AppConstants
import com.example.core.firebase.mapPhoneAuthErrorByCodeAndMessage
import com.example.ui.auth.PhoneAuthScreenStep
import com.example.ui.auth.PhoneAuthViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PhoneAuthFlowTest {

    @Test
    fun scenario1_validIndianMobileFormattingAndDisplay() {
        val vm = PhoneAuthViewModel()
        vm.onMobileDigitsChanged("98765-43210 extra")

        val state = vm.uiState.value
        assertEquals("9876543210", state.mobileDigits)
        assertEquals("+91 98765 43210", state.formattedDisplayPhone)
        assertTrue(vm.validateMobileForSend("Invalid mobile"))
        assertEquals("+919876543210", AppConstants.formatIndianE164(state.mobileDigits))
        assertNull(vm.uiState.value.errorMessage)
    }

    @Test
    fun scenario2_invalidIndianMobileRejected_staysOnSendOtpScreen() {
        val vm = PhoneAuthViewModel()
        val invalidNumbers = listOf("", "12345", "5876543210", "0123456789")

        invalidNumbers.forEach { bad ->
            vm.onMobileDigitsChanged(bad)
            val valid = vm.validateMobileForSend("Enter valid +91 number")
            assertFalse("Expected $bad to be rejected", valid)
            assertEquals(PhoneAuthScreenStep.SendOtp, vm.uiState.value.step)
            assertEquals("Enter valid +91 number", vm.uiState.value.errorMessage)
        }
    }

    @Test
    fun scenario3_navigatesToVerifyOtpOnlyAfterOnCodeSent() {
        val vm = PhoneAuthViewModel()
        vm.onMobileDigitsChanged("9876543210")
        assertTrue(vm.validateMobileForSend("Invalid"))

        // While request is in flight before onCodeSent, must stay on SendOtp screen with null verificationId
        vm.setLoading(true)
        assertEquals(PhoneAuthScreenStep.SendOtp, vm.uiState.value.step)
        assertNull(vm.uiState.value.verificationId)
        assertTrue(vm.uiState.value.isLoading)

        // Firebase onCodeSent fires -> transitions to separate OtpVerificationScreen
        vm.onCodeSent(verificationId = "ver_id_12345", token = null)

        val verifyState = vm.uiState.value
        assertFalse(verifyState.isLoading)
        assertEquals("ver_id_12345", verifyState.verificationId)
        assertTrue(verifyState.step is PhoneAuthScreenStep.VerifyOtp)
        val verifyStep = verifyState.step as PhoneAuthScreenStep.VerifyOtp
        assertEquals("+919876543210", verifyStep.e164Phone)
        assertEquals("ver_id_12345", verifyStep.verificationId)
        assertFalse(verifyStep.autoRetrievalTimedOut)
        assertEquals(PhoneAuthViewModel.RESEND_TIMEOUT_SECONDS, verifyState.resendCountdownSeconds)
        assertEquals("01:00", verifyState.formattedCountdown)
        assertFalse(verifyState.canResendOtp)
    }

    @Test
    fun scenario4_autoRetrievalTimeoutPreservesVerificationIdAndShowsGuidance() {
        val vm = PhoneAuthViewModel()
        vm.onMobileDigitsChanged("9876543210")
        vm.onCodeSent(verificationId = "ver_id_abc", token = null)

        vm.onCodeAutoRetrievalTimeout("ver_id_abc")

        val state = vm.uiState.value
        val step = state.step as PhoneAuthScreenStep.VerifyOtp
        assertTrue(step.autoRetrievalTimedOut)
        assertEquals("ver_id_abc", state.verificationId)
        assertEquals("ver_id_abc", step.verificationId)
        assertNotNull(state.infoMessage)
        assertTrue(state.infoMessage!!.contains("6-digit OTP"))
    }

    @Test
    fun scenario5_otpValidationAndVerificationSuccessFlow() {
        val vm = PhoneAuthViewModel()
        vm.onMobileDigitsChanged("9876543210")
        vm.onCodeSent(verificationId = "ver_id_xyz", token = null)

        // Short OTP rejected
        vm.onOtpCodeChanged("1234")
        assertNull(vm.validateOtpForVerify("Enter 6-digit OTP"))
        assertEquals("Enter 6-digit OTP", vm.uiState.value.errorMessage)

        // Valid 6-digit OTP accepted (e.g. Firebase Test Phone OTP 123456)
        vm.onOtpCodeChanged("123456789")
        assertEquals("123456", vm.uiState.value.otpCode)
        val verId = vm.validateOtpForVerify("Enter 6-digit OTP")
        assertEquals("ver_id_xyz", verId)

        vm.setLoading(true)
        vm.onVerificationSucceeded()
        assertFalse(vm.uiState.value.isLoading)
        assertNull(vm.uiState.value.errorMessage)
    }

    @Test
    fun scenario6_resendOtpRefreshesVerificationSessionAndChangeNumberResetsFlow() {
        val vm = PhoneAuthViewModel()
        vm.onMobileDigitsChanged("9876543210")
        vm.onCodeSent(verificationId = "ver_id_initial", token = null)

        // Resend updates verificationId & clears old OTP input
        vm.onOtpCodeChanged("111111")
        vm.onCodeSent(verificationId = "ver_id_resent", token = null)

        val resentStep = vm.uiState.value.step as PhoneAuthScreenStep.VerifyOtp
        assertEquals("ver_id_resent", vm.uiState.value.verificationId)
        assertEquals("ver_id_resent", resentStep.verificationId)
        assertEquals("", vm.uiState.value.otpCode)
        assertEquals(60, vm.uiState.value.resendCountdownSeconds)

        // Change Mobile Number cleanly returns to PhoneAuthScreen and clears verificationId
        vm.onChangeMobileNumber()
        assertEquals(PhoneAuthScreenStep.SendOtp, vm.uiState.value.step)
        assertNull(vm.uiState.value.verificationId)
        assertEquals("", vm.uiState.value.otpCode)
        assertEquals(0, vm.uiState.value.resendCountdownSeconds)
        assertEquals("00:00", vm.uiState.value.formattedCountdown)
        assertNull(vm.uiState.value.errorMessage)
        assertNull(vm.resendToken)
    }

    @Test
    fun scenario7_errorMapping_incorrectOtpExpiredOtpAndNetworkFailure() {
        val incorrectOtpMsg = mapPhoneAuthErrorByCodeAndMessage(
            errorCode = "ERROR_INVALID_VERIFICATION_CODE",
            rawMessage = "The SMS verification code used to create the phone auth credential is invalid."
        )
        assertTrue(incorrectOtpMsg.contains("Incorrect 6-digit OTP", ignoreCase = true))

        val expiredOtpMsg = mapPhoneAuthErrorByCodeAndMessage(
            errorCode = "ERROR_SESSION_EXPIRED",
            rawMessage = "The sms code has expired. Please re-send the verification code."
        )
        assertTrue(expiredOtpMsg.contains("expired", ignoreCase = true))
        assertTrue(expiredOtpMsg.contains("Resend OTP", ignoreCase = true))

        val networkMsg = mapPhoneAuthErrorByCodeAndMessage(
            errorCode = "",
            rawMessage = "A network error has occurred.",
            isNetworkError = true
        )
        assertTrue(networkMsg.contains("Network connection unavailable", ignoreCase = true))

        val quotaMsg = mapPhoneAuthErrorByCodeAndMessage(
            errorCode = "ERROR_QUOTA_EXCEEDED",
            rawMessage = "TOO_MANY_REQUESTS",
            isTooManyRequests = true
        )
        assertTrue(quotaMsg.contains("Too many OTP requests", ignoreCase = true))
    }

    @Test
    fun scenario8_errorMapping_firebaseConsolePlayIntegrityAndMarathiLocalization() {
        val providerDisabledMsg = mapPhoneAuthErrorByCodeAndMessage(
            errorCode = "ERROR_OPERATION_NOT_ALLOWED",
            rawMessage = "This operation is not allowed.",
            language = com.example.core.config.AppLanguage.ENGLISH
        )
        assertTrue(providerDisabledMsg.contains("Phone Authentication is not enabled", ignoreCase = true))

        val shaMismatchMarathi = mapPhoneAuthErrorByCodeAndMessage(
            errorCode = "ERROR_APP_NOT_AUTHORIZED",
            rawMessage = "SHA-1 mismatch",
            language = com.example.core.config.AppLanguage.MARATHI
        )
        assertTrue(shaMismatchMarathi.contains("SHA-1"))

        val integrityEnglish = mapPhoneAuthErrorByCodeAndMessage(
            errorCode = "",
            rawMessage = "Integrity API error (-9): CANNOT_BIND_TO_SERVICE",
            language = com.example.core.config.AppLanguage.ENGLISH
        )
        assertTrue(integrityEnglish.contains("Play Integrity", ignoreCase = true))
        assertTrue(integrityEnglish.contains("SHA-1 + SHA-256", ignoreCase = true))

        val emulatorTestNumberMarathi = mapPhoneAuthErrorByCodeAndMessage(
            errorCode = "",
            rawMessage = "INVALID_APP_CREDENTIAL",
            language = com.example.core.config.AppLanguage.MARATHI,
            emulatorTestModeActive = true
        )
        assertTrue(emulatorTestNumberMarathi.contains("Test Phone Number"))
    }

    @Test
    fun scenario9_authErrorKeepsCurrentScreenAndShowsErrorBanner() {
        val vm = PhoneAuthViewModel()
        vm.onMobileDigitsChanged("9876543210")
        vm.onCodeSent(verificationId = "ver_id_1", token = null)

        vm.setLoading(true)
        vm.onAuthError("Incorrect 6-digit OTP code. Please check your SMS and try again.")

        assertFalse(vm.uiState.value.isLoading)
        assertTrue(vm.uiState.value.step is PhoneAuthScreenStep.VerifyOtp)
        assertEquals(
            "Incorrect 6-digit OTP code. Please check your SMS and try again.",
            vm.uiState.value.errorMessage
        )
    }
}
