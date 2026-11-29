package com.example.core.firebase

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.core.config.AppLanguage
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val MULTI_AUTH_TAG = "Auth"

private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

fun isValidEmailAddress(email: String): Boolean = EMAIL_REGEX.matches(email.trim())

/**
 * Interactive Google Sign-In via Jetpack Credential Manager (GetSignInWithGoogleOption).
 * Uses strictly one credential option per GetCredentialRequest and resolves default_web_client_id
 * from google-services.json via R.string.default_web_client_id.
 */
fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    language: AppLanguage = AppLanguage.ENGLISH,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (e: Exception) {
        Log.e(MULTI_AUTH_TAG, "Google Sign-In configuration missing: default_web_client_id not found", e)
        onAuthError(
            when (language) {
                AppLanguage.MARATHI -> "Google Sign-In कॉन्फिगरेशन उपलब्ध नाही (default_web_client_id)."
                AppLanguage.HINDI -> "Google Sign-In कॉन्फ़िगरेशन उपलब्ध नहीं है (default_web_client_id)।"
                AppLanguage.ENGLISH -> "Google Sign-In configuration missing: default_web_client_id not found."
            }
        )
        return
    }

    val activity: Activity? = (context as? Activity) ?: context.findActivity()
    if (activity == null) {
        onAuthError(
            when (language) {
                AppLanguage.MARATHI -> "सध्याच्या स्क्रीनवरून Google लॉगिन सुरू करता आले नाही."
                AppLanguage.HINDI -> "वर्तमान स्क्रीन से Google लॉगिन शुरू नहीं हो सका।"
                AppLanguage.ENGLISH -> "Unable to launch Google Sign-In from current Activity."
            }
        )
        return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch(Dispatchers.Main) {
        try {
            val result = credentialManager.getCredential(activity, request)
            val cred = result.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(cred.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                Firebase.auth.signInWithCredential(firebaseCredential).await()
                onAuthSuccess()
            } else {
                onAuthError(
                    when (language) {
                        AppLanguage.MARATHI -> "अनपेक्षित Google क्रेडेन्शियल प्रकार."
                        AppLanguage.HINDI -> "अप्रत्याशित Google क्रेडेंशियल प्रकार।"
                        AppLanguage.ENGLISH -> "Unexpected credential type returned from Google Sign-In."
                    }
                )
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(MULTI_AUTH_TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: NoCredentialException) {
            Log.w(MULTI_AUTH_TAG, "No Google credentials available on device: ${e.message}", e)
            onAuthError(
                when (language) {
                    AppLanguage.MARATHI -> "या डिव्हाइसवर Google खाते जोडलेले नाही. कृपया सेटिंग्जमध्ये Google खाते जोडा किंवा फोन OTP / ईमेल लॉगिन वापरा."
                    AppLanguage.HINDI -> "इस डिवाइस पर कोई Google खाता नहीं जुड़ा है। कृपया Google खाता जोड़ें या फ़ोन OTP / ईमेल लॉगिन का उपयोग करें।"
                    AppLanguage.ENGLISH -> "No Google account found on this device. Add a Google account in device settings or sign in with Phone OTP or Email."
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(MULTI_AUTH_TAG, "Google Sign-In failed", e)
            onAuthError(mapGoogleSignInError(e, language))
        }
    }
}

internal suspend fun clearGoogleCredentialState(context: Context) {
    try {
        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
    } catch (e: Exception) {
        Log.w(MULTI_AUTH_TAG, "Failed to clear credential state: ${e.message}")
    }
}

/**
 * Signs in an existing user using Firebase Email & Password authentication.
 */
fun signInWithEmailPassword(
    email: String,
    password: String,
    language: AppLanguage = AppLanguage.ENGLISH,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope
) {
    val cleanEmail = email.trim()
    if (!isValidEmailAddress(cleanEmail)) {
        onError(
            when (language) {
                AppLanguage.MARATHI -> "कृपया वैध ईमेल पत्ता टाका."
                AppLanguage.HINDI -> "कृपया एक वैध ईमेल पता दर्ज करें।"
                AppLanguage.ENGLISH -> "Please enter a valid email address."
            }
        )
        return
    }
    if (password.length < 6) {
        onError(
            when (language) {
                AppLanguage.MARATHI -> "पासवर्ड किमान ६ अक्षरांचा असावा."
                AppLanguage.HINDI -> "पासवर्ड कम से कम 6 अक्षरों का होना चाहिए।"
                AppLanguage.ENGLISH -> "Password must be at least 6 characters."
            }
        )
        return
    }

    scope.launch(Dispatchers.Main) {
        try {
            Firebase.auth.signInWithEmailAndPassword(cleanEmail, password).await()
            onSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(MULTI_AUTH_TAG, "Email sign-in failed: ${e.message}")
            onError(mapEmailAuthError(e, language))
        }
    }
}

/**
 * Registers a new user account using Firebase Email & Password authentication.
 */
fun registerWithEmailPassword(
    email: String,
    password: String,
    language: AppLanguage = AppLanguage.ENGLISH,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope
) {
    val cleanEmail = email.trim()
    if (!isValidEmailAddress(cleanEmail)) {
        onError(
            when (language) {
                AppLanguage.MARATHI -> "कृपया वैध ईमेल पत्ता टाका."
                AppLanguage.HINDI -> "कृपया एक वैध ईमेल पता दर्ज करें।"
                AppLanguage.ENGLISH -> "Please enter a valid email address."
            }
        )
        return
    }
    if (password.length < 6) {
        onError(
            when (language) {
                AppLanguage.MARATHI -> "पासवर्ड किमान ६ अक्षरांचा असावा."
                AppLanguage.HINDI -> "पासवर्ड कम से कम 6 अक्षरों का होना चाहिए।"
                AppLanguage.ENGLISH -> "Password must be at least 6 characters."
            }
        )
        return
    }

    scope.launch(Dispatchers.Main) {
        try {
            Firebase.auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            onSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(MULTI_AUTH_TAG, "Email registration failed: ${e.message}")
            onError(mapEmailAuthError(e, language))
        }
    }
}

/**
 * Sends a Firebase password reset email.
 */
fun sendEmailPasswordReset(
    email: String,
    language: AppLanguage = AppLanguage.ENGLISH,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
    scope: CoroutineScope
) {
    val cleanEmail = email.trim()
    if (!isValidEmailAddress(cleanEmail)) {
        onError(
            when (language) {
                AppLanguage.MARATHI -> "पासवर्ड रीसेटसाठी कृपया वैध ईमेल पत्ता टाका."
                AppLanguage.HINDI -> "पासवर्ड रीसेट के लिए कृपया वैध ईमेल पता दर्ज करें।"
                AppLanguage.ENGLISH -> "Enter your email address above to receive a password reset link."
            }
        )
        return
    }

    scope.launch(Dispatchers.Main) {
        try {
            Firebase.auth.sendPasswordResetEmail(cleanEmail).await()
            onSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(MULTI_AUTH_TAG, "Password reset failed: ${e.message}")
            onError(mapEmailAuthError(e, language))
        }
    }
}

internal fun mapGoogleSignInError(e: Exception, language: AppLanguage): String {
    val errorCode = (e as? FirebaseAuthException)?.errorCode.orEmpty()
    val raw = e.message.orEmpty()
    return when {
        e is FirebaseNetworkException || raw.contains("network", ignoreCase = true) -> when (language) {
            AppLanguage.MARATHI -> "इंटरनेट कनेक्शन उपलब्ध नाही. कृपया नेटवर्क तपासा."
            AppLanguage.HINDI -> "इंटरनेट कनेक्शन उपलब्ध नहीं है। कृपया नेटवर्क जांचें।"
            AppLanguage.ENGLISH -> "Network error. Please check your internet connection and try again."
        }
        errorCode == "ERROR_OPERATION_NOT_ALLOWED" || raw.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) -> when (language) {
            AppLanguage.MARATHI -> "Firebase Console मध्ये Google Sign-In सुरू नाही."
            AppLanguage.HINDI -> "Firebase Console में Google Sign-In सक्षम नहीं है।"
            AppLanguage.ENGLISH -> "Google Sign-In is disabled in Firebase Console. Enable it under Authentication → Sign-in method."
        }
        errorCode == "ERROR_USER_DISABLED" -> when (language) {
            AppLanguage.MARATHI -> "हे खाते प्रशासकाद्वारे निलंबित केले आहे."
            AppLanguage.HINDI -> "यह खाता व्यवस्थापक द्वारा निलंबित किया गया है।"
            AppLanguage.ENGLISH -> "This account has been disabled."
        }
        else -> raw.ifBlank {
            when (language) {
                AppLanguage.MARATHI -> "Google लॉगिन अयशस्वी झाले. कृपया पुन्हा प्रयत्न करा."
                AppLanguage.HINDI -> "Google लॉगिन विफल रहा। कृपया पुनः प्रयास करें।"
                AppLanguage.ENGLISH -> "Google Sign-In failed. Please try again."
            }
        }
    }
}

internal fun mapEmailAuthError(e: Exception, language: AppLanguage): String {
    val errorCode = (e as? FirebaseAuthException)?.errorCode.orEmpty()
    val raw = e.message.orEmpty()
    return mapEmailAuthErrorByCode(
        errorCode = errorCode,
        rawMessage = raw,
        isNetworkError = e is FirebaseNetworkException,
        isTooManyRequests = e is FirebaseTooManyRequestsException,
        language = language
    )
}

internal fun mapEmailAuthErrorByCode(
    errorCode: String,
    rawMessage: String,
    isNetworkError: Boolean = false,
    isTooManyRequests: Boolean = false,
    language: AppLanguage = AppLanguage.ENGLISH
): String = when {
    isNetworkError || rawMessage.contains("network", ignoreCase = true) -> when (language) {
        AppLanguage.MARATHI -> "इंटरनेट कनेक्शन उपलब्ध नाही. कृपया नेटवर्क तपासा."
        AppLanguage.HINDI -> "इंटरनेट कनेक्शन उपलब्ध नहीं है। कृपया नेटवर्क जांचें।"
        AppLanguage.ENGLISH -> "Network connection unavailable. Please check your internet and try again."
    }
    isTooManyRequests || errorCode == "ERROR_TOO_MANY_REQUESTS" -> when (language) {
        AppLanguage.MARATHI -> "खूप वेळा प्रयत्न केले गेले. कृपया काही मिनिटांनी पुन्हा प्रयत्न करा."
        AppLanguage.HINDI -> "बहुत अधिक प्रयास किए गए। कृपया कुछ मिनट बाद पुनः प्रयास करें।"
        AppLanguage.ENGLISH -> "Too many attempts. Please wait a few minutes and try again."
    }
    errorCode == "ERROR_INVALID_EMAIL" -> when (language) {
        AppLanguage.MARATHI -> "कृपया वैध ईमेल पत्ता टाका."
        AppLanguage.HINDI -> "कृपया एक वैध ईमेल पता दर्ज करें।"
        AppLanguage.ENGLISH -> "Please enter a valid email address."
    }
    errorCode == "ERROR_WEAK_PASSWORD" -> when (language) {
        AppLanguage.MARATHI -> "पासवर्ड खूप साधा आहे. किमान ६ अक्षरांचा मजबूत पासवर्ड निवडा."
        AppLanguage.HINDI -> "पासवर्ड बहुत कमजोर है। कम से कम 6 अक्षरों का मजबूत पासवर्ड चुनें।"
        AppLanguage.ENGLISH -> "Password is too weak. Please choose at least 6 characters."
    }
    errorCode == "ERROR_EMAIL_ALREADY_IN_USE" -> when (language) {
        AppLanguage.MARATHI -> "हा ईमेल पत्ता आधीपासून नोंदणीकृत आहे. कृपया लॉगिन करा."
        AppLanguage.HINDI -> "यह ईमेल पता पहले से पंजीकृत है। कृपया लॉगिन करें।"
        AppLanguage.ENGLISH -> "An account already exists with this email. Switch to Sign In."
    }
    errorCode == "ERROR_INVALID_CREDENTIAL" ||
        errorCode == "ERROR_WRONG_PASSWORD" ||
        errorCode == "ERROR_USER_NOT_FOUND" -> when (language) {
        AppLanguage.MARATHI -> "ईमेल पत्ता किंवा पासवर्ड चुकीचा आहे. कृपया तपासा."
        AppLanguage.HINDI -> "ईमेल पता या पासवर्ड गलत है। कृपया जाँचें।"
        AppLanguage.ENGLISH -> "Incorrect email or password. Please verify and try again."
    }
    errorCode == "ERROR_OPERATION_NOT_ALLOWED" -> when (language) {
        AppLanguage.MARATHI -> "Firebase Console मध्ये Email/Password लॉगिन सुरू नाही."
        AppLanguage.HINDI -> "Firebase Console में Email/Password लॉगिन सक्षम नहीं है।"
        AppLanguage.ENGLISH -> "Email/Password sign-in is disabled in Firebase Console."
    }
    errorCode == "ERROR_USER_DISABLED" -> when (language) {
        AppLanguage.MARATHI -> "हे खाते निलंबित केले आहे."
        AppLanguage.HINDI -> "यह खाता निलंबित कर दिया गया है।"
        AppLanguage.ENGLISH -> "This account has been disabled."
    }
    else -> rawMessage.ifBlank {
        when (language) {
            AppLanguage.MARATHI -> "ईमेल लॉगिन अयशस्वी झाले. कृपया पुन्हा प्रयत्न करा."
            AppLanguage.HINDI -> "ईमेल लॉगिन विफल रहा। कृपया पुनः प्रयास करें।"
            AppLanguage.ENGLISH -> "Email authentication failed. Please try again."
        }
    }
}
