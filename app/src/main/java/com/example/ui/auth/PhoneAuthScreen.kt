package com.example.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.config.AppConstants
import com.example.core.config.AppLanguage
import com.example.core.config.LocalAppStrings
import com.example.core.firebase.checkPhoneAuthDeviceEnvironment
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.LanguageSelectorRow
import com.example.ui.components.PolicyModalDialog
import com.example.ui.theme.CoralRose
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.WarmAmber

/**
 * Native Firebase Phone Authentication Screen (Step 1: Enter +91 Mobile Number & Send SMS OTP).
 * Uses exclusively phone-based SMS OTP verification via FirebaseAuth.verifyPhoneNumber().
 */
@Composable
fun PhoneAuthScreen(
    uiState: PhoneAuthUiState,
    selectedLanguage: AppLanguage,
    showEmulatorTestToggle: Boolean = false,
    useEmulatorTestPhoneMode: Boolean = false,
    onToggleEmulatorTestPhoneMode: (Boolean) -> Unit = {},
    onLanguageChange: (AppLanguage) -> Unit,
    onSelectAuthMethod: (AuthLoginMethod) -> Unit = {},
    onMobileDigitsChange: (String) -> Unit,
    onSendOtpClick: () -> Unit,
    onEmailChange: (String) -> Unit = {},
    onPasswordChange: (String) -> Unit = {},
    onConfirmPasswordChange: (String) -> Unit = {},
    onToggleEmailSignUpMode: () -> Unit = {},
    onSubmitEmailAuth: () -> Unit = {},
    onForgotPasswordClick: () -> Unit = {},
    onGoogleSignInClick: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val deviceEnvironmentNotice = remember(context, selectedLanguage) {
        checkPhoneAuthDeviceEnvironment(context, selectedLanguage)
    }
    var activePolicyDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    val hasCompleteInvalidMobile = uiState.mobileDigits.length == 10 &&
        !AppConstants.isValidIndianMobile(uiState.mobileDigits)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Brand Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BrandLogoBadge(size = 42.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            LanguageSelectorRow(
                selected = selectedLanguage,
                onSelect = onLanguageChange
            )

            Spacer(Modifier.height(14.dp))

            // Maharashtra 18+ Hero Artwork Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                colors = CardDefaults.cardColors(containerColor = DeepPlum)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_maharashtra_1795793976989),
                        contentDescription = strings.appName,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp),
                        shape = RoundedCornerShape(50),
                        color = DeepPlum.copy(alpha = 0.86f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = WarmAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.regionBadge,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(listOf(DeepPlum, Color(0xFF2B1852)))
                        )
                        .padding(16.dp)
                ) {
                    Text(
                        text = strings.tagline,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Native Firebase Phone OTP Card (+91)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phone_auth_screen_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AuthMethodSelectorRow(
                        selectedMethod = uiState.selectedMethod,
                        enabled = !uiState.isAnyLoading,
                        onSelectMethod = onSelectAuthMethod
                    )

                    if (uiState.selectedMethod == AuthLoginMethod.PHONE_OTP) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.PhoneAndroid,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = strings.phoneAuthTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.phoneAuthSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        OutlinedTextField(
                            value = uiState.mobileDigits,
                            onValueChange = onMobileDigitsChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("phone_auth_mobile_input"),
                            leadingIcon = {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.padding(start = 8.dp)
                                ) {
                                    Text(
                                        text = "IN ${AppConstants.INDIA_COUNTRY_CODE}",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            },
                            trailingIcon = {
                                if (uiState.mobileDigits.isNotEmpty() && !uiState.isAnyLoading) {
                                    IconButton(
                                        onClick = { onMobileDigitsChange("") },
                                        modifier = Modifier.testTag("phone_auth_clear_mobile_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = strings.cancel,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            },
                            supportingText = {
                                Text(
                                    text = if (hasCompleteInvalidMobile) {
                                        strings.invalidIndianMobileError
                                    } else {
                                        "${uiState.mobileDigits.length} / 10"
                                    }
                                )
                            },
                            placeholder = { Text(strings.enterMobilePlaceholder) },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Phone,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (!uiState.isAnyLoading) onSendOtpClick()
                                }
                            ),
                            singleLine = true,
                            enabled = !uiState.isAnyLoading,
                            isError = hasCompleteInvalidMobile,
                            shape = RoundedCornerShape(14.dp)
                        )

                        Button(
                            onClick = onSendOtpClick,
                            enabled = !uiState.isAnyLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("phone_auth_send_otp_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            if (uiState.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.5.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = strings.sendingOtp,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Sms,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = strings.sendOtpButton,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        EmailPasswordAuthSection(
                            uiState = uiState,
                            onEmailChange = onEmailChange,
                            onPasswordChange = onPasswordChange,
                            onConfirmPasswordChange = onConfirmPasswordChange,
                            onToggleSignUpMode = onToggleEmailSignUpMode,
                            onSubmitEmailAuth = onSubmitEmailAuth,
                            onForgotPasswordClick = onForgotPasswordClick
                        )
                    }

                    if (!uiState.infoMessage.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("phone_auth_info_banner"),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = uiState.infoMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    if (!uiState.errorMessage.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("phone_auth_error_banner"),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = uiState.errorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                                if (uiState.isProviderDisabledError) {
                                    Text(
                                        text = when (selectedLanguage) {
                                            AppLanguage.MARATHI ->
                                                "Firebase Console (gen-lang-client-0038425554) मध्ये खालील ३ पावले पूर्ण करा:\n1. Authentication → Sign-in method → Phone सुरू (Enable) करा.\n2. Authentication → Settings → SMS region policy मध्ये India (+91) परवानगी द्या.\n3. एमुलेटर टेस्टसाठी Phone → Phone numbers for testing मध्ये +91 टेस्ट नंबर (उदा. +91 9876543210, OTP 123456) जोडा."
                                            AppLanguage.HINDI ->
                                                "Firebase Console (gen-lang-client-0038425554) में ये 3 चरण पूरे करें:\n1. Authentication → Sign-in method → Phone को Enable करें।\n2. Authentication → Settings → SMS region policy में India (+91) को अनुमति दें।\n3. एमुलेटर टेस्ट के लिए Phone → Phone numbers for testing में टेस्ट नंबर (उदा. +91 9876543210, OTP 123456) जोड़ें।"
                                            AppLanguage.ENGLISH ->
                                                "Complete these 3 steps in Firebase Console (gen-lang-client-0038425554):\n1. Open Authentication → Sign-in method → Enable Phone.\n2. Under Authentication → Settings → SMS region policy, allow India (+91).\n3. For preview emulator testing, add a test number under Phone → Phone numbers for testing (e.g., +91 9876543210 / OTP 123456)."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (uiState.isBillingNotEnabledError) {
                                    TextButton(
                                        onClick = { onSelectAuthMethod(AuthLoginMethod.EMAIL_PASSWORD) },
                                        modifier = Modifier.testTag("switch_to_email_from_billing_error")
                                    ) {
                                        Text(
                                            text = when (selectedLanguage) {
                                                AppLanguage.MARATHI -> "ईमेल लॉगिन वापरा (मोफत Spark प्लॅनवर लगेच चालते) →"
                                                AppLanguage.HINDI -> "ईमेल लॉगिन पर जाएँ (Spark प्लान पर तुरंत चलता है) →"
                                                AppLanguage.ENGLISH -> "Switch to Email Login (works free on Spark) →"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Interactive Google Sign-In via Jetpack Credential Manager
                    GoogleSignInSection(
                        isLoading = uiState.isGoogleSignInLoading,
                        enabled = !uiState.isAnyLoading,
                        onGoogleSignInClick = onGoogleSignInClick
                    )

                    // Shown ONLY in Debug Preview Emulator environments when on Phone OTP tab
                    if (uiState.selectedMethod == AuthLoginMethod.PHONE_OTP &&
                        (showEmulatorTestToggle || !deviceEnvironmentNotice.isNullOrBlank())
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("phone_auth_device_notice_banner"),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (showEmulatorTestToggle) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = when (selectedLanguage) {
                                                    AppLanguage.MARATHI -> "एमुलेटर टेस्ट नंबर मोड (Chrome शिवाय)"
                                                    AppLanguage.HINDI -> "एमुलेटर टेस्ट नंबर मोड (बिना Chrome)"
                                                    AppLanguage.ENGLISH -> "Emulator Test Phone Mode (No Chrome)"
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                            Text(
                                                text = when (selectedLanguage) {
                                                    AppLanguage.MARATHI -> "Firebase Console मधील Test Phone Number साठी थेट OTP"
                                                    AppLanguage.HINDI -> "Firebase Console के Test Phone Number के लिए सीधा OTP"
                                                    AppLanguage.ENGLISH -> "Instant onCodeSent for Firebase Console Test Numbers"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Switch(
                                            checked = useEmulatorTestPhoneMode,
                                            onCheckedChange = onToggleEmulatorTestPhoneMode,
                                            enabled = !uiState.isAnyLoading,
                                            modifier = Modifier.testTag("emulator_test_phone_mode_switch")
                                        )
                                    }
                                }
                                if (!deviceEnvironmentNotice.isNullOrBlank()) {
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = Icons.Filled.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = deviceEnvironmentNotice,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Privacy & Safety Assurance Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CoralRose.copy(alpha = 0.14f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = CoralRose,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.privacyAssuranceTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = strings.privacyAssuranceBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = strings.adultOnlyNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            // Legal Policy Links
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { activePolicyDialog = strings.termsTitle to strings.termsContent },
                    modifier = Modifier.testTag("auth_terms_button")
                ) {
                    Text(strings.termsTitle, style = MaterialTheme.typography.labelMedium)
                }
                Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(
                    onClick = { activePolicyDialog = strings.privacyTitle to strings.privacyContent },
                    modifier = Modifier.testTag("auth_privacy_button")
                ) {
                    Text(strings.privacyTitle, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }

    activePolicyDialog?.let { (title, body) ->
        PolicyModalDialog(
            title = title,
            body = body,
            onDismiss = { activePolicyDialog = null }
        )
    }
}
