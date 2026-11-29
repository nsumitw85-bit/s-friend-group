package com.example.core.firebase

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import com.example.core.config.AppConstants
import com.example.core.config.AppLanguage
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthMissingActivityForRecaptchaException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

private const val AUTH_TAG = "PhoneAuth"

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun FirebaseUser?.isAuthorizedAdmin(): Boolean {
    if (this == null) return false
    return isEmailVerified && email?.equals(AppConstants.ADMIN_EMAIL, ignoreCase = true) == true
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Detects whether the app is running inside an Android emulator / cloud preview environment.
 */
fun isAndroidEmulator(): Boolean {
    val fingerprint = Build.FINGERPRINT.orEmpty().lowercase()
    val model = Build.MODEL.orEmpty().lowercase()
    val manufacturer = Build.MANUFACTURER.orEmpty().lowercase()
    val brand = Build.BRAND.orEmpty().lowercase()
    val device = Build.DEVICE.orEmpty().lowercase()
    val product = Build.PRODUCT.orEmpty().lowercase()
    val hardware = Build.HARDWARE.orEmpty().lowercase()

    return fingerprint.startsWith("generic") ||
        fingerprint.startsWith("unknown") ||
        fingerprint.contains("emulator") ||
        model.contains("google_sdk") ||
        model.contains("emulator") ||
        model.contains("android sdk built for") ||
        manufacturer.contains("genymotion") ||
        (brand.startsWith("generic") && device.startsWith("generic")) ||
        product.contains("sdk") ||
        product.contains("emulator") ||
        product.contains("simulator") ||
        hardware.contains("goldfish") ||
        hardware.contains("ranchu") ||
        hardware.contains("cutf_cvm")
}

fun isPlayStoreAvailable(context: Context): Boolean {
    return try {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getApplicationInfo(
                "com.android.vending",
                PackageManager.ApplicationInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getApplicationInfo("com.android.vending", 0)
        }
        info.enabled
    } catch (_: Exception) {
        false
    }
}

/**
 * Returns true ONLY in debug builds running on an emulator or preview container where Play Store
 * cannot bind Play Integrity. Always false on real physical phones and ALWAYS false in release builds.
 */
fun isEmulatorTestModeDefault(context: Context): Boolean {
    if (!BuildConfig.DEBUG) return false
    val playServicesOk = GoogleApiAvailability.getInstance()
        .isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
    return isAndroidEmulator() || !isPlayStoreAvailable(context) || !playServicesOk
}

/**
 * Checks whether Google Play Services and Google Play Store (required by Firebase Play Integrity)
 * are available on this device. Returns a localized non-blocking notice when running on an
 * emulator or device where Play Integrity binding (-9) will fail.
 */
fun checkPhoneAuthDeviceEnvironment(
    context: Context,
    language: AppLanguage = AppLanguage.ENGLISH
): String? {
    val emulator = isAndroidEmulator()
    val playStoreInstalled = isPlayStoreAvailable(context)
    val playServicesStatus = GoogleApiAvailability.getInstance()
        .isGooglePlayServicesAvailable(context)

    if (!emulator && playStoreInstalled && playServicesStatus == ConnectionResult.SUCCESS) {
        return null
    }

    return when (language) {
        AppLanguage.MARATHI ->
            "प्रिव्ह्यू एमुलेटरमध्ये सिम कार्ड व Play Integrity उपलब्ध नसल्याने Chrome न उघडता टेस्ट करण्यासाठी Firebase Console मधील Test Phone Number वापरा. खऱ्या Android फोनवर APK इन्स्टॉल केल्यास प्रत्यक्ष SMS OTP येईल."
        AppLanguage.HINDI ->
            "प्रीव्यू एमुलेटर में सिम कार्ड और Play Integrity उपलब्ध न होने के कारण Chrome खोले बिना टेस्ट करने के लिए Firebase Console का Test Phone Number उपयोग करें। वास्तविक Android फोन पर लाइव SMS OTP प्राप्त होगा।"
        AppLanguage.ENGLISH ->
            "Preview emulator has no SIM card or Play Store binding for Play Integrity. Use a Firebase Console Test Phone Number here (no Chrome redirect), or install the APK on a physical Android phone for real SMS OTP."
    }
}

/**
 * Native Firebase Android Phone Number Authentication (+91 India SMS OTP).
 * - Explicitly sets forceRecaptchaFlowForTesting(false) so production builds never force Chrome reCAPTCHA.
 * - Passes the exact Activity context to PhoneAuthOptions.Builder.setActivity(activity).
 * - In debug preview emulator mode ONLY (BuildConfig.DEBUG && useEmulatorTestPhoneMode), enables
 *   Firebase's official Test Phone Number path (setAppVerificationDisabledForTesting(true)) so Firebase
 *   Console Test Phone Numbers trigger instant onCodeSent without launching Chrome.
 * - In release builds or on physical devices, Play Integrity + native SMS OTP run with zero bypass.
 */
fun isPhoneProviderDisabledError(e: Exception): Boolean {
    val errorCode = (e as? FirebaseAuthException)?.errorCode.orEmpty()
    val rawMessage = e.message.orEmpty()
    return errorCode == "ERROR_OPERATION_NOT_ALLOWED" ||
        rawMessage.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ||
        rawMessage.contains("This operation is not allowed", ignoreCase = true) ||
        rawMessage.contains("17006")
}

fun isPhoneBillingNotEnabledError(e: Exception): Boolean {
    val errorCode = (e as? FirebaseAuthException)?.errorCode.orEmpty()
    val rawMessage = e.message.orEmpty()
    return errorCode == "ERROR_BILLING_NOT_ENABLED" ||
        rawMessage.contains("BILLING_NOT_ENABLED", ignoreCase = true) ||
        rawMessage.contains("17499")
}

fun FirebaseAuth.verifyPhoneNumber(
    context: Context,
    rawMobileNumber: String,
    language: AppLanguage = AppLanguage.ENGLISH,
    useEmulatorTestPhoneMode: Boolean = false,
    forceResendingToken: PhoneAuthProvider.ForceResendingToken? = null,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
    onAutoVerified: () -> Unit,
    onCodeAutoRetrievalTimeout: (verificationId: String) -> Unit,
    onError: (String) -> Unit,
    onProviderDisabled: () -> Unit = {},
    onBillingNotEnabled: () -> Unit = {},
    scope: CoroutineScope
) {
    if (!AppConstants.isValidIndianMobile(rawMobileNumber)) {
        onError(
            when (language) {
                AppLanguage.MARATHI -> "कृपया 6-9 ने सुरू होणारा वैध १० अंकी भारतीय मोबाईल नंबर टाका."
                AppLanguage.HINDI -> "कृपया 6-9 से शुरू होने वाला वैध 10 अंकों का भारतीय मोबाइल नंबर दर्ज करें।"
                AppLanguage.ENGLISH -> "Enter a valid 10-digit Indian mobile number starting with 6–9."
            }
        )
        return
    }

    val activity: Activity? = (context as? Activity) ?: context.findActivity()
    if (activity == null) {
        onError(
            when (language) {
                AppLanguage.MARATHI -> "सध्याच्या स्क्रीनवरून OTP पडताळणी सुरू करता आली नाही."
                AppLanguage.HINDI -> "वर्तमान स्क्रीन से OTP सत्यापन शुरू नहीं हो सका।"
                AppLanguage.ENGLISH -> "Unable to start Phone OTP verification from current Activity."
            }
        )
        return
    }

    val e164Phone = AppConstants.formatIndianE164(rawMobileNumber)
    val firebaseAuth = this

    // Always disable forced reCAPTCHA testing flow in production and debug alike
    firebaseAuth.firebaseAuthSettings.forceRecaptchaFlowForTesting(false)
    // Strictly allow Firebase Test Phone Number mode ONLY in debug builds when emulator mode is active
    val disableVerificationForTestNumbers = BuildConfig.DEBUG && useEmulatorTestPhoneMode
    firebaseAuth.firebaseAuthSettings.setAppVerificationDisabledForTesting(disableVerificationForTestNumbers)

    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            Log.i(AUTH_TAG, "Phone OTP instant/auto verification completed.")
            scope.launch(Dispatchers.Main) {
                try {
                    firebaseAuth.signInWithCredential(credential).await()
                    onAutoVerified()
                } catch (e: Exception) {
                    Log.e(AUTH_TAG, "Auto phone verification sign-in failed", e)
                    onError(mapPhoneAuthError(e, language, disableVerificationForTestNumbers))
                }
            }
        }

        override fun onVerificationFailed(e: FirebaseException) {
            val providerDisabled = isPhoneProviderDisabledError(e)
            val billingNotEnabled = isPhoneBillingNotEnabledError(e)
            when {
                providerDisabled -> Log.w(
                    AUTH_TAG,
                    "Firebase Phone Auth provider is disabled in Firebase Console (17006 / ERROR_OPERATION_NOT_ALLOWED). Enable Authentication -> Sign-in method -> Phone in project gen-lang-client-0038425554."
                )
                billingNotEnabled -> Log.w(
                    AUTH_TAG,
                    "Firebase Phone Auth live SMS requires Blaze billing (17499 / BILLING_NOT_ENABLED) in project gen-lang-client-0038425554. Use a Firebase Console Test Phone Number, Email/Password, or Google Sign-In on the free Spark plan."
                )
                else -> Log.e(AUTH_TAG, "Phone OTP verification failed", e)
            }
            scope.launch(Dispatchers.Main) {
                if (providerDisabled) {
                    onProviderDisabled()
                }
                if (billingNotEnabled) {
                    onBillingNotEnabled()
                }
                onError(mapPhoneAuthError(e, language, disableVerificationForTestNumbers))
            }
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            Log.i(AUTH_TAG, "SMS OTP sent to +91******${e164Phone.takeLast(4)}")
            scope.launch(Dispatchers.Main) {
                onCodeSent(verificationId, token)
            }
        }

        override fun onCodeAutoRetrievalTimeOut(verificationId: String) {
            Log.i(AUTH_TAG, "SMS auto-retrieval timed out; awaiting manual 6-digit OTP entry.")
            scope.launch(Dispatchers.Main) {
                onCodeAutoRetrievalTimeout(verificationId)
            }
        }
    }

    try {
        val optionsBuilder = PhoneAuthOptions.newBuilder(firebaseAuth)
            .setPhoneNumber(e164Phone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)

        if (forceResendingToken != null) {
            optionsBuilder.setForceResendingToken(forceResendingToken)
        }

        PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
    } catch (e: Exception) {
        Log.e(AUTH_TAG, "Failed to invoke PhoneAuthProvider.verifyPhoneNumber", e)
        onError(mapPhoneAuthError(e, language, disableVerificationForTestNumbers))
    }
}

fun startPhoneNumberVerification(
    context: Context,
    rawMobileNumber: String,
    language: AppLanguage = AppLanguage.ENGLISH,
    useEmulatorTestPhoneMode: Boolean = false,
    forceResendingToken: PhoneAuthProvider.ForceResendingToken? = null,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
    onAutoVerified: () -> Unit,
    onCodeAutoRetrievalTimeout: (verificationId: String) -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope
) {
    Firebase.auth.verifyPhoneNumber(
        context = context,
        rawMobileNumber = rawMobileNumber,
        language = language,
        useEmulatorTestPhoneMode = useEmulatorTestPhoneMode,
        forceResendingToken = forceResendingToken,
        onCodeSent = onCodeSent,
        onAutoVerified = onAutoVerified,
        onCodeAutoRetrievalTimeout = onCodeAutoRetrievalTimeout,
        onError = onError,
        scope = scope
    )
}

/**
 * Verifies the user-entered 6-digit SMS OTP code using PhoneAuthProvider.getCredential
 * and FirebaseAuth.signInWithCredential.
 */
fun verifyPhoneOtpCode(
    verificationId: String,
    smsCode: String,
    language: AppLanguage = AppLanguage.ENGLISH,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope
) {
    if (verificationId.isBlank()) {
        onError(
            when (language) {
                AppLanguage.MARATHI -> "OTP सत्र कालबाह्य झाले आहे. कृपया नवीन OTP मागवा."
                AppLanguage.HINDI -> "OTP सत्र समाप्त हो गया है। कृपया नया OTP अनुरोध करें।"
                AppLanguage.ENGLISH -> "Verification session expired. Please request a new OTP."
            }
        )
        return
    }
    val cleanCode = smsCode.filter { it.isDigit() }
    if (cleanCode.length != 6) {
        onError(
            when (language) {
                AppLanguage.MARATHI -> "कृपया ६ अंकी OTP कोड टाका."
                AppLanguage.HINDI -> "कृपया 6 अंकों का OTP कोड दर्ज करें।"
                AppLanguage.ENGLISH -> "Please enter the 6-digit OTP code."
            }
        )
        return
    }
    scope.launch(Dispatchers.Main) {
        try {
            val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
            Firebase.auth.signInWithCredential(credential).await()
            onSuccess()
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "OTP verification failed", e)
            onError(mapPhoneAuthError(e, language))
        }
    }
}

/**
 * Maps Firebase Phone Authentication exceptions to clear Marathi / Hindi / English messages
 * without crashing or hanging on external browser redirects.
 */
fun mapPhoneAuthError(
    e: Exception,
    language: AppLanguage = AppLanguage.ENGLISH,
    emulatorTestModeActive: Boolean = false
): String {
    val errorCode = (e as? FirebaseAuthException)?.errorCode.orEmpty()
    val rawMessage = e.message.orEmpty()
    return mapPhoneAuthErrorByCodeAndMessage(
        errorCode = errorCode,
        rawMessage = rawMessage,
        isNetworkError = e is FirebaseNetworkException,
        isInvalidCredentials = e is FirebaseAuthInvalidCredentialsException,
        isTooManyRequests = e is FirebaseTooManyRequestsException,
        isMissingRecaptchaActivity = e is FirebaseAuthMissingActivityForRecaptchaException,
        language = language,
        emulatorTestModeActive = emulatorTestModeActive
    )
}

internal fun mapPhoneAuthErrorByCodeAndMessage(
    errorCode: String,
    rawMessage: String,
    isNetworkError: Boolean = false,
    isInvalidCredentials: Boolean = false,
    isTooManyRequests: Boolean = false,
    isMissingRecaptchaActivity: Boolean = false,
    language: AppLanguage = AppLanguage.ENGLISH,
    emulatorTestModeActive: Boolean = false
): String {
    val isShaOrAppAuthIssue = errorCode == "ERROR_APP_NOT_AUTHORIZED" ||
        rawMessage.contains("APP_NOT_AUTHORIZED", ignoreCase = true) ||
        rawMessage.contains("SHA-1", ignoreCase = true) ||
        rawMessage.contains("SHA-256", ignoreCase = true)

    val isEmulatorOrIntegrityIssue = isMissingRecaptchaActivity ||
        rawMessage.contains("CANNOT_BIND_TO_SERVICE", ignoreCase = true) ||
        rawMessage.contains("Integrity API error", ignoreCase = true) ||
        rawMessage.contains("Play Integrity", ignoreCase = true) ||
        rawMessage.contains("siteKey", ignoreCase = true) ||
        rawMessage.contains("reCAPTCHA", ignoreCase = true) ||
        rawMessage.contains("Recaptcha", ignoreCase = true) ||
        rawMessage.contains("MISSING_CLIENT_IDENTIFIER", ignoreCase = true) ||
        rawMessage.contains("INVALID_APP_CREDENTIAL", ignoreCase = true) ||
        rawMessage.contains("app verification", ignoreCase = true)

    return when {
        isNetworkError || rawMessage.contains("network error", ignoreCase = true) ||
            rawMessage.contains("Unable to resolve host", ignoreCase = true) -> when (language) {
            AppLanguage.MARATHI -> "इंटरनेट कनेक्शन उपलब्ध नाही. कृपया नेटवर्क तपासा आणि पुन्हा प्रयत्न करा."
            AppLanguage.HINDI -> "इंटरनेट कनेक्शन उपलब्ध नहीं है। कृपया नेटवर्क जांचें और पुनः प्रयास करें।"
            AppLanguage.ENGLISH -> "Network connection unavailable. Please check your internet connection and try again."
        }

        errorCode == "ERROR_SESSION_EXPIRED" ||
            rawMessage.contains("SESSION_EXPIRED", ignoreCase = true) ||
            rawMessage.contains("sms code has expired", ignoreCase = true) -> when (language) {
            AppLanguage.MARATHI -> "हा OTP कालबाह्य झाला आहे. नवीन ६ अंकी SMS कोडसाठी 'OTP पुन्हा पाठवा' दाबा."
            AppLanguage.HINDI -> "यह OTP समाप्त हो गया है। नया 6 अंकों का SMS कोड पाने के लिए 'OTP फिर से भेजें' दबाएं।"
            AppLanguage.ENGLISH -> "This OTP has expired. Please tap Resend OTP to receive a new 6-digit SMS code."
        }

        errorCode == "ERROR_INVALID_VERIFICATION_CODE" ||
            rawMessage.contains("INVALID_VERIFICATION_CODE", ignoreCase = true) -> when (language) {
            AppLanguage.MARATHI -> "चुकीचा ६ अंकी OTP कोड. कृपया तुमचा SMS तपासा आणि पुन्हा प्रयत्न करा."
            AppLanguage.HINDI -> "गलत 6 अंकों का OTP कोड। कृपया अपना SMS जांचें और पुनः प्रयास करें।"
            AppLanguage.ENGLISH -> "Incorrect 6-digit OTP code. Please check your SMS and try again."
        }

        errorCode == "ERROR_INVALID_PHONE_NUMBER" ||
            rawMessage.contains("INVALID_PHONE_NUMBER", ignoreCase = true) -> when (language) {
            AppLanguage.MARATHI -> "अवैध भारतीय मोबाईल नंबर. कृपया वैध १० अंकी +91 नंबर टाका."
            AppLanguage.HINDI -> "अमान्य भारतीय मोबाइल नंबर। कृपया वैध 10 अंकों का +91 नंबर दर्ज करें।"
            AppLanguage.ENGLISH -> "Invalid Indian mobile number. Please enter a valid 10-digit +91 number."
        }

        isTooManyRequests || errorCode == "ERROR_QUOTA_EXCEEDED" ||
            rawMessage.contains("TOO_MANY_REQUESTS", ignoreCase = true) -> when (language) {
            AppLanguage.MARATHI -> "या डिव्हाइसवरून खूप वेळा OTP मागवला आहे किंवा SMS कोटा पूर्ण झाला आहे. काही मिनिटांनी पुन्हा प्रयत्न करा."
            AppLanguage.HINDI -> "इस डिवाइस से बहुत अधिक OTP अनुरोध किए गए हैं या SMS कोटा पूरा हो गया है। कुछ मिनट बाद प्रयास करें।"
            AppLanguage.ENGLISH -> "Too many OTP requests from this device or SMS quota reached. Please wait a few minutes and try again."
        }

        errorCode == "ERROR_BILLING_NOT_ENABLED" ||
            rawMessage.contains("BILLING_NOT_ENABLED", ignoreCase = true) ||
            rawMessage.contains("17499") -> when (language) {
            AppLanguage.MARATHI -> "खऱ्या SMS OTP साठी Firebase प्रकल्पावर Blaze प्लॅन आवश्यक आहे (BILLING_NOT_ENABLED). तुम्ही मोफत टेस्टसाठी खालील ईमेल किंवा Google लॉगिन वापरू शकता, किंवा Firebase Console मध्ये Test Phone Number जोडू शकता."
            AppLanguage.HINDI -> "लाइव SMS OTP भेजने के लिए Firebase प्रोजेक्ट पर Blaze बिलिंग आवश्यक है (BILLING_NOT_ENABLED)। आप अभी ईमेल या Google लॉगिन का उपयोग कर सकते हैं, या Firebase Console में Test Phone Number जोड़ सकते हैं।"
            AppLanguage.ENGLISH -> "Live SMS OTP requires Firebase Blaze billing (BILLING_NOT_ENABLED). You can sign in immediately with Email or Google below (free on Spark), add a Test Phone Number in Firebase Console, or upgrade project gen-lang-client-0038425554 to Blaze."
        }

        errorCode == "ERROR_OPERATION_NOT_ALLOWED" ||
            rawMessage.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ||
            rawMessage.contains("This operation is not allowed", ignoreCase = true) ||
            rawMessage.contains("17006") -> when (language) {
            AppLanguage.MARATHI -> "Firebase Console मध्ये Phone Authentication सुरू नाही. कृपया Authentication → Sign-in method → Phone व India (+91) SMS सुरू करा."
            AppLanguage.HINDI -> "Firebase Console में Phone Authentication सक्षम नहीं है। कृपया Authentication → Sign-in method → Phone और India (+91) SMS चालू करें।"
            AppLanguage.ENGLISH -> "Phone Authentication is not enabled in Firebase Console yet. Enable Authentication → Sign-in method → Phone (and allow India +91 SMS region) in project gen-lang-client-0038425554."
        }

        isShaOrAppAuthIssue -> when (language) {
            AppLanguage.MARATHI -> "अॅप पडताळणी (SHA-1/SHA-256) जुळली नाही. Firebase Console मध्ये com.aistudio.sfriendgroup.mhqxvk चे SHA-1 व SHA-256 जोडा."
            AppLanguage.HINDI -> "ऐप सत्यापन (SHA-1/SHA-256) मेल नहीं खाया। Firebase Console में com.aistudio.sfriendgroup.mhqxvk के SHA-1 और SHA-256 जोड़ें।"
            AppLanguage.ENGLISH -> "App verification failed (SHA-1/SHA-256 mismatch). Ensure both SHA-1 and SHA-256 fingerprints for com.aistudio.sfriendgroup.mhqxvk are registered in Firebase Console."
        }

        isEmulatorOrIntegrityIssue && emulatorTestModeActive -> when (language) {
            AppLanguage.MARATHI -> "एमुलेटर टेस्ट मोडमध्ये हा नंबर Firebase Console मध्ये 'Test Phone Number' म्हणून नोंदवलेला नाही. Authentication → Sign-in method → Phone → Phone numbers for testing मध्ये हा +91 नंबर जोडा किंवा खऱ्या Android फोनवर APK चालवा."
            AppLanguage.HINDI -> "एमुलेटर टेस्ट मोड में यह नंबर Firebase Console के 'Test Phone Number' में नहीं जुड़ा है। Authentication → Phone → Phone numbers for testing में यह +91 नंबर जोड़ें या वास्तविक Android फोन पर APK चलाएं।"
            AppLanguage.ENGLISH -> "This number is not registered as a Firebase Console Test Phone Number for emulator mode. Add it under Authentication → Sign-in method → Phone → Phone numbers for testing (e.g. +91 9876543210 / OTP 123456), or install the APK on a real Android phone for live SMS."
        }

        isEmulatorOrIntegrityIssue -> when (language) {
            AppLanguage.MARATHI -> "या डिव्हाइस/एमुलेटरवर Play Services / Play Integrity उपलब्ध नाही. एमुलेटरवर टेस्ट करण्यासाठी Firebase Test Phone Number वापरा किंवा Google Play Store असलेल्या खऱ्या Android फोनवर APK तपासा."
            AppLanguage.HINDI -> "इस डिवाइस/एमुलेटर पर Play Services / Play Integrity उपलब्ध नहीं है। एमुलेटर पर टेस्ट करने के लिए Firebase Test Phone Number का उपयोग करें या Play Store वाले वास्तविक Android फोन पर जांचें।"
            AppLanguage.ENGLISH -> "Play Services / Play Integrity verification is unavailable on this emulator or device (error -9). Use a Firebase Console Test Phone Number on the preview emulator, or install the APK on a real Android phone with SHA-1 + SHA-256 registered."
        }

        isInvalidCredentials -> when (language) {
            AppLanguage.MARATHI -> "अवैध मोबाईल नंबर किंवा चुकीचा OTP कोड. कृपया तपासा आणि पुन्हा प्रयत्न करा."
            AppLanguage.HINDI -> "अमान्य मोबाइल नंबर या गलत OTP कोड। कृपया जांचें और पुनः प्रयास करें।"
            AppLanguage.ENGLISH -> "Invalid mobile number or incorrect OTP code. Please verify and try again."
        }

        else -> rawMessage.ifBlank {
            when (language) {
                AppLanguage.MARATHI -> "मोबाईल OTP पडताळणी अयशस्वी झाली. कृपया पुन्हा प्रयत्न करा."
                AppLanguage.HINDI -> "मोबाइल OTP सत्यापन विफल रहा। कृपया पुनः प्रयास करें।"
                AppLanguage.ENGLISH -> "Phone OTP verification failed. Please try again."
            }
        }
    }
}

/**
 * Signs out the authenticated Firebase session cleanly and clears Credential Manager state when Context is provided.
 */
fun performSignOut(
    context: Context,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            clearGoogleCredentialState(context)
            Firebase.auth.signOut()
            onSignOutComplete()
        }
    }
}

fun performSignOut(
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            Firebase.auth.signOut()
            onSignOutComplete()
        }
    }
}

/**
 * Deletes the Firebase Auth account after Firestore records are removed, clears credentials, then signs out cleanly.
 */
fun deleteAuthAccountAndSignOut(
    context: Context? = null,
    scope: CoroutineScope,
    onComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                Firebase.auth.currentUser?.delete()?.await()
            } catch (e: FirebaseAuthRecentLoginRequiredException) {
                Log.w(AUTH_TAG, "Auth account deletion requires recent login; signing out after Firestore data wipe.", e)
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Auth delete failed; proceeding with sign-out: ${e.message}")
            } finally {
                if (context != null) {
                    clearGoogleCredentialState(context)
                }
                Firebase.auth.signOut()
                onComplete()
            }
        }
    }
}
