package com.example.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.AppConstants
import com.example.core.firebase.isValidEmailAddress
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

enum class AuthLoginMethod {
    PHONE_OTP,
    EMAIL_PASSWORD
}

sealed interface PhoneAuthScreenStep {
    data object SendOtp : PhoneAuthScreenStep
    data class VerifyOtp(
        val e164Phone: String,
        val verificationId: String,
        val autoRetrievalTimedOut: Boolean = false
    ) : PhoneAuthScreenStep
}

data class PhoneAuthUiState(
    val step: PhoneAuthScreenStep = PhoneAuthScreenStep.SendOtp,
    val selectedMethod: AuthLoginMethod = AuthLoginMethod.EMAIL_PASSWORD,
    val mobileDigits: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isEmailSignUpMode: Boolean = false,
    val verificationId: String? = null,
    val otpCode: String = "",
    val isLoading: Boolean = false,
    val isGoogleSignInLoading: Boolean = false,
    val resendCountdownSeconds: Int = 0,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val isProviderDisabledError: Boolean = false,
    val isBillingNotEnabledError: Boolean = false
) {
    val isAnyLoading: Boolean
        get() = isLoading || isGoogleSignInLoading

    val canResendOtp: Boolean
        get() = !isAnyLoading && resendCountdownSeconds == 0

    val formattedCountdown: String
        get() {
            val mins = resendCountdownSeconds / 60
            val secs = resendCountdownSeconds % 60
            return String.format(Locale.US, "%02d:%02d", mins, secs)
        }

    val formattedDisplayPhone: String
        get() = if (mobileDigits.length == 10) {
            "+91 ${mobileDigits.substring(0, 5)} ${mobileDigits.substring(5)}"
        } else {
            "+91 $mobileDigits"
        }
}

/**
 * State holder for the multi-provider Firebase Authentication flow:
 * 1) Phone OTP (+91 Indian mobile number -> FirebaseAuth.verifyPhoneNumber -> OtpVerificationScreen)
 * 2) Email / Password (Sign In, Create Account, Password Reset)
 * 3) Google Sign-In via Jetpack Credential Manager (GetSignInWithGoogleOption)
 */
class PhoneAuthViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PhoneAuthUiState())
    val uiState: StateFlow<PhoneAuthUiState> = _uiState.asStateFlow()

    var resendToken: PhoneAuthProvider.ForceResendingToken? = null
        private set

    private var countdownJob: Job? = null

    fun onSelectAuthMethod(method: AuthLoginMethod) {
        _uiState.update {
            it.copy(
                selectedMethod = method,
                errorMessage = null,
                infoMessage = null,
                isProviderDisabledError = false,
                isBillingNotEnabledError = false
            )
        }
    }

    fun onMobileDigitsChanged(input: String) {
        val digits = input.filter { it.isDigit() }.take(10)
        _uiState.update {
            it.copy(
                mobileDigits = digits,
                errorMessage = null,
                infoMessage = null,
                isProviderDisabledError = false,
                isBillingNotEnabledError = false
            )
        }
    }

    fun onEmailChanged(input: String) {
        _uiState.update {
            it.copy(
                email = input.take(120),
                errorMessage = null,
                infoMessage = null,
                isProviderDisabledError = false
            )
        }
    }

    fun onPasswordChanged(input: String) {
        _uiState.update {
            it.copy(
                password = input.take(128),
                errorMessage = null
            )
        }
    }

    fun onConfirmPasswordChanged(input: String) {
        _uiState.update {
            it.copy(
                confirmPassword = input.take(128),
                errorMessage = null
            )
        }
    }

    fun onToggleEmailSignUpMode() {
        _uiState.update {
            it.copy(
                isEmailSignUpMode = !it.isEmailSignUpMode,
                confirmPassword = "",
                errorMessage = null,
                infoMessage = null
            )
        }
    }

    fun onOtpCodeChanged(input: String) {
        val digits = input.filter { it.isDigit() }.take(6)
        _uiState.update {
            it.copy(
                otpCode = digits,
                errorMessage = null
            )
        }
    }

    fun validateMobileForSend(invalidMobileError: String): Boolean {
        val valid = AppConstants.isValidIndianMobile(_uiState.value.mobileDigits)
        if (!valid) {
            _uiState.update { it.copy(errorMessage = invalidMobileError, isLoading = false) }
        }
        return valid
    }

    fun validateEmailAuthInput(
        invalidEmailError: String,
        weakPasswordError: String,
        passwordMismatchError: String
    ): Boolean {
        val state = _uiState.value
        val error = when {
            !isValidEmailAddress(state.email) -> invalidEmailError
            state.password.length < 6 -> weakPasswordError
            state.isEmailSignUpMode && state.password != state.confirmPassword -> passwordMismatchError
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(errorMessage = error, isLoading = false) }
            return false
        }
        return true
    }

    fun validateOtpForVerify(invalidOtpError: String): String? {
        val step = _uiState.value.step as? PhoneAuthScreenStep.VerifyOtp ?: return null
        val activeVerificationId = _uiState.value.verificationId?.takeIf { it.isNotBlank() }
            ?: step.verificationId.takeIf { it.isNotBlank() }
            ?: return null
        val cleanOtp = _uiState.value.otpCode.filter { it.isDigit() }
        if (cleanOtp.length != 6) {
            _uiState.update { it.copy(errorMessage = invalidOtpError, isLoading = false) }
            return null
        }
        return activeVerificationId
    }

    fun setLoading(loading: Boolean) {
        _uiState.update {
            it.copy(
                isLoading = loading,
                errorMessage = if (loading) null else it.errorMessage,
                infoMessage = if (loading) null else it.infoMessage,
                isProviderDisabledError = if (loading) false else it.isProviderDisabledError,
                isBillingNotEnabledError = if (loading) false else it.isBillingNotEnabledError
            )
        }
    }

    fun setGoogleSignInLoading(loading: Boolean) {
        _uiState.update {
            it.copy(
                isGoogleSignInLoading = loading,
                errorMessage = if (loading) null else it.errorMessage,
                infoMessage = if (loading) null else it.infoMessage,
                isProviderDisabledError = if (loading) false else it.isProviderDisabledError,
                isBillingNotEnabledError = if (loading) false else it.isBillingNotEnabledError
            )
        }
    }

    /**
     * Called strictly from Firebase PhoneAuthProvider onCodeSent callback.
     * Saves verificationId + ForceResendingToken, navigates to OtpVerificationScreen,
     * and starts the 60-second resend countdown timer.
     */
    fun onCodeSent(
        verificationId: String,
        token: PhoneAuthProvider.ForceResendingToken?
    ) {
        resendToken = token
        val e164 = AppConstants.formatIndianE164(_uiState.value.mobileDigits)
        _uiState.update {
            it.copy(
                step = PhoneAuthScreenStep.VerifyOtp(
                    e164Phone = e164,
                    verificationId = verificationId,
                    autoRetrievalTimedOut = false
                ),
                verificationId = verificationId,
                otpCode = "",
                isLoading = false,
                isGoogleSignInLoading = false,
                errorMessage = null,
                infoMessage = null
            )
        }
        startResendCountdown()
    }

    /**
     * Called from Firebase PhoneAuthProvider onCodeAutoRetrievalTimeOut callback.
     */
    fun onCodeAutoRetrievalTimeout(verificationId: String) {
        _uiState.update { state ->
            val currentStep = state.step
            val effectiveVerId = verificationId.ifBlank { state.verificationId.orEmpty() }
            val updatedStep = if (currentStep is PhoneAuthScreenStep.VerifyOtp) {
                currentStep.copy(
                    verificationId = effectiveVerId.ifBlank { currentStep.verificationId },
                    autoRetrievalTimedOut = true
                )
            } else {
                currentStep
            }
            state.copy(
                step = updatedStep,
                verificationId = effectiveVerId.ifBlank { state.verificationId },
                isLoading = false,
                infoMessage = "SMS auto-detection timed out. Enter the 6-digit OTP manually or tap Resend OTP."
            )
        }
    }

    /**
     * Called when Phone OTP, Google Sign-In, or Email/Password authentication succeeds.
     */
    fun onVerificationSucceeded() {
        countdownJob?.cancel()
        _uiState.update {
            it.copy(
                isLoading = false,
                isGoogleSignInLoading = false,
                errorMessage = null,
                infoMessage = null,
                isProviderDisabledError = false
            )
        }
    }

    /**
     * Called when any auth provider throws an error.
     */
    fun onAuthError(message: String) {
        _uiState.update {
            it.copy(
                isLoading = false,
                isGoogleSignInLoading = false,
                errorMessage = message
            )
        }
    }

    fun onInfoMessage(message: String) {
        _uiState.update {
            it.copy(
                isLoading = false,
                isGoogleSignInLoading = false,
                errorMessage = null,
                infoMessage = message
            )
        }
    }

    fun onProviderDisabledError() {
        _uiState.update {
            it.copy(isProviderDisabledError = true)
        }
    }

    fun onBillingNotEnabledError() {
        _uiState.update {
            it.copy(isBillingNotEnabledError = true)
        }
    }

    /**
     * Returns from OtpVerificationScreen back to PhoneAuthScreen to edit mobile number.
     */
    fun onChangeMobileNumber() {
        countdownJob?.cancel()
        resendToken = null
        _uiState.update {
            it.copy(
                step = PhoneAuthScreenStep.SendOtp,
                verificationId = null,
                otpCode = "",
                isLoading = false,
                isGoogleSignInLoading = false,
                resendCountdownSeconds = 0,
                errorMessage = null,
                infoMessage = null
            )
        }
    }

    private fun startResendCountdown(totalSeconds: Int = RESEND_TIMEOUT_SECONDS) {
        countdownJob?.cancel()
        _uiState.update { it.copy(resendCountdownSeconds = totalSeconds) }
        countdownJob = viewModelScope.launch {
            var remaining = totalSeconds
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
                _uiState.update { it.copy(resendCountdownSeconds = remaining) }
            }
        }
    }

    override fun onCleared() {
        countdownJob?.cancel()
        super.onCleared()
    }

    companion object {
        const val RESEND_TIMEOUT_SECONDS = 60
    }
}
