package com.example.ui.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.BuildConfig
import com.example.core.config.AppLanguage
import com.example.core.config.LocalAppStrings
import com.example.core.firebase.isEmulatorTestModeDefault
import com.example.core.firebase.onGoogleSignInClicked
import com.example.core.firebase.registerWithEmailPassword
import com.example.core.firebase.sendEmailPasswordReset
import com.example.core.firebase.signInWithEmailPassword
import com.example.core.firebase.verifyPhoneNumber
import com.example.core.firebase.verifyPhoneOtpCode
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

/**
 * Coordinates all three Firebase Authentication options for S Friend Group:
 * 1) Phone OTP (+91 India SMS OTP via Firebase.auth.verifyPhoneNumber -> OtpVerificationScreen)
 * 2) Email / Password (Sign In, Create Account, and Password Reset)
 * 3) Google Sign-In via Jetpack Credential Manager (GetSignInWithGoogleOption)
 */
@Composable
fun AuthScreen(
    selectedLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onAuthSuccess: () -> Unit,
    phoneAuthViewModel: PhoneAuthViewModel = viewModel()
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val uiState by phoneAuthViewModel.uiState.collectAsStateWithLifecycle()

    val isEmulatorDebugEnvironment = remember(context) { isEmulatorTestModeDefault(context) }
    var useEmulatorTestPhoneMode by remember(context) {
        mutableStateOf(isEmulatorDebugEnvironment)
    }

    fun initiateSmsOtp(useResendToken: Boolean) {
        if (!phoneAuthViewModel.validateMobileForSend(strings.invalidIndianMobileError)) {
            return
        }
        phoneAuthViewModel.setLoading(true)
        Firebase.auth.verifyPhoneNumber(
            context = context,
            rawMobileNumber = uiState.mobileDigits,
            language = selectedLanguage,
            useEmulatorTestPhoneMode = BuildConfig.DEBUG && useEmulatorTestPhoneMode,
            forceResendingToken = if (useResendToken) phoneAuthViewModel.resendToken else null,
            onCodeSent = { verificationId, token ->
                phoneAuthViewModel.onCodeSent(verificationId, token)
            },
            onAutoVerified = {
                phoneAuthViewModel.onVerificationSucceeded()
                onAuthSuccess()
            },
            onCodeAutoRetrievalTimeout = { verificationId ->
                phoneAuthViewModel.onCodeAutoRetrievalTimeout(verificationId)
            },
            onError = { errorMsg ->
                phoneAuthViewModel.onAuthError(errorMsg)
            },
            onProviderDisabled = {
                phoneAuthViewModel.onProviderDisabledError()
            },
            onBillingNotEnabled = {
                phoneAuthViewModel.onBillingNotEnabledError()
            },
            scope = scope
        )
    }

    fun submitEmailPasswordAuth() {
        val valid = phoneAuthViewModel.validateEmailAuthInput(
            invalidEmailError = strings.invalidEmailError,
            weakPasswordError = strings.weakPasswordError,
            passwordMismatchError = strings.passwordMismatchError
        )
        if (!valid) return
        phoneAuthViewModel.setLoading(true)
        if (uiState.isEmailSignUpMode) {
            registerWithEmailPassword(
                email = uiState.email,
                password = uiState.password,
                language = selectedLanguage,
                onSuccess = {
                    phoneAuthViewModel.onVerificationSucceeded()
                    onAuthSuccess()
                },
                onError = { errorMsg ->
                    phoneAuthViewModel.onAuthError(errorMsg)
                },
                scope = scope
            )
        } else {
            signInWithEmailPassword(
                email = uiState.email,
                password = uiState.password,
                language = selectedLanguage,
                onSuccess = {
                    phoneAuthViewModel.onVerificationSucceeded()
                    onAuthSuccess()
                },
                onError = { errorMsg ->
                    phoneAuthViewModel.onAuthError(errorMsg)
                },
                scope = scope
            )
        }
    }

    fun triggerPasswordReset() {
        phoneAuthViewModel.setLoading(true)
        sendEmailPasswordReset(
            email = uiState.email,
            language = selectedLanguage,
            onSuccess = {
                phoneAuthViewModel.onInfoMessage(strings.passwordResetSentNotice)
            },
            onError = { errorMsg ->
                phoneAuthViewModel.onAuthError(errorMsg)
            },
            scope = scope
        )
    }

    fun triggerGoogleSignIn() {
        phoneAuthViewModel.setGoogleSignInLoading(true)
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            language = selectedLanguage,
            onAuthSuccess = {
                phoneAuthViewModel.onVerificationSucceeded()
                onAuthSuccess()
            },
            onAuthError = { errorMsg ->
                phoneAuthViewModel.onAuthError(errorMsg)
            },
            scope = scope,
            onAuthCancelled = {
                phoneAuthViewModel.setGoogleSignInLoading(false)
            }
        )
    }

    AnimatedContent(
        targetState = uiState.step,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        contentKey = { it::class },
        label = "phone_auth_step_transition"
    ) { step ->
        when (step) {
            is PhoneAuthScreenStep.SendOtp -> {
                PhoneAuthScreen(
                    uiState = uiState,
                    selectedLanguage = selectedLanguage,
                    showEmulatorTestToggle = isEmulatorDebugEnvironment,
                    useEmulatorTestPhoneMode = useEmulatorTestPhoneMode,
                    onToggleEmulatorTestPhoneMode = { enabled ->
                        useEmulatorTestPhoneMode = enabled
                    },
                    onLanguageChange = onLanguageChange,
                    onSelectAuthMethod = phoneAuthViewModel::onSelectAuthMethod,
                    onMobileDigitsChange = phoneAuthViewModel::onMobileDigitsChanged,
                    onSendOtpClick = { initiateSmsOtp(useResendToken = false) },
                    onEmailChange = phoneAuthViewModel::onEmailChanged,
                    onPasswordChange = phoneAuthViewModel::onPasswordChanged,
                    onConfirmPasswordChange = phoneAuthViewModel::onConfirmPasswordChanged,
                    onToggleEmailSignUpMode = phoneAuthViewModel::onToggleEmailSignUpMode,
                    onSubmitEmailAuth = ::submitEmailPasswordAuth,
                    onForgotPasswordClick = ::triggerPasswordReset,
                    onGoogleSignInClick = ::triggerGoogleSignIn
                )
            }

            is PhoneAuthScreenStep.VerifyOtp -> {
                OtpVerificationScreen(
                    uiState = uiState,
                    onOtpCodeChange = phoneAuthViewModel::onOtpCodeChanged,
                    onVerifyOtpClick = {
                        val verificationId = phoneAuthViewModel.validateOtpForVerify(strings.invalidOtpError)
                            ?: return@OtpVerificationScreen
                        phoneAuthViewModel.setLoading(true)
                        verifyPhoneOtpCode(
                            verificationId = verificationId,
                            smsCode = uiState.otpCode,
                            language = selectedLanguage,
                            onSuccess = {
                                phoneAuthViewModel.onVerificationSucceeded()
                                onAuthSuccess()
                            },
                            onError = { errorMsg ->
                                phoneAuthViewModel.onAuthError(errorMsg)
                            },
                            scope = scope
                        )
                    },
                    onResendOtpClick = { initiateSmsOtp(useResendToken = true) },
                    onChangeMobileNumberClick = phoneAuthViewModel::onChangeMobileNumber
                )
            }
        }
    }
}
