package com.example.ui.onboarding

import android.Manifest
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.config.AppConstants
import com.example.core.config.AppLanguage
import com.example.core.config.LocalAppStrings
import com.example.data.model.FriendshipPreference
import com.example.data.model.GenderOption
import com.example.data.model.RegistrationFormInput
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.LanguageSelectorRow
import com.example.ui.components.MaharashtraDistrictPickerSheet
import com.example.ui.components.MemberAvatar
import com.example.ui.components.PolicyModalDialog
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    initialName: String,
    verifiedPhoneNumber: String?,
    selectedLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    busy: Boolean,
    errorMessage: String?,
    onSubmit: (RegistrationFormInput) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    val initialPhoneDigits = remember(verifiedPhoneNumber) {
        verifiedPhoneNumber?.let { AppConstants.extractIndianTenDigits(it) }.orEmpty()
    }
    val hasVerifiedPhone = !verifiedPhoneNumber.isNullOrBlank() && AppConstants.isValidIndianMobile(verifiedPhoneNumber)

    var fullName by remember { mutableStateOf(initialName) }
    var displayName by remember { mutableStateOf(initialName.split(" ").firstOrNull().orEmpty()) }
    var mobileDigits by remember { mutableStateOf(initialPhoneDigits) }
    var ageText by remember { mutableStateOf("") }
    var dobText by remember { mutableStateOf("") }
    var showDobPicker by remember { mutableStateOf(false) }
    var gender by remember { mutableStateOf(GenderOption.MALE) }
    var district by remember { mutableStateOf("Amravati") }
    var city by remember { mutableStateOf("") }
    var village by remember { mutableStateOf("") }
    var occupation by remember { mutableStateOf("") }
    var preference by remember { mutableStateOf(FriendshipPreference.FRIENDSHIP) }
    var bio by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<String?>(null) }
    var photoVisible by remember { mutableStateOf(true) }
    var termsAccepted by remember { mutableStateOf(true) }
    var privacyAccepted by remember { mutableStateOf(true) }
    var gpsConsentGranted by remember { mutableStateOf(true) }
    var showOptionalDetails by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var showDistrictPicker by remember { mutableStateOf(false) }
    var policyDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    val dobComputedAge = remember(dobText) { AppConstants.calculateAgeFromIsoDate(dobText) }
    val typedAge = remember(ageText) { ageText.trim().toIntOrNull() }
    val resolvedAge = dobComputedAge ?: typedAge
    val isAdult = resolvedAge != null && resolvedAge in AppConstants.MIN_ADULT_AGE..100

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Persistable permission is optional depending on provider
            }
            photoUri = uri.toString()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        gpsConsentGranted = granted
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.TopCenter)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        BrandLogoBadge(size = 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = strings.completeProfileHeader,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.createProfileSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("onboarding_signout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = strings.signOut
                        )
                    }
                }

                LanguageSelectorRow(
                    selected = selectedLanguage,
                    onSelect = onLanguageChange
                )

                // Profile Photo & Maharashtra 18+ Status Banner
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            MemberAvatar(
                                displayName = displayName.ifBlank { fullName },
                                photoUri = photoUri,
                                photoVisible = photoVisible,
                                colorIndex = 0,
                                size = 66.dp
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = SaffronGold.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = strings.regionBadge,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.testTag("onboarding_pick_photo_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (photoUri == null) strings.pickPhoto else strings.changePhoto)
                                }
                            }
                        }

                        if (hasVerifiedPhone) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SuccessGreen.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = strings.otpVerifiedBadge,
                                        tint = SuccessGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "${strings.otpVerifiedBadge} • +91 $initialPhoneDigits (${strings.privateLockBadge})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SuccessGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                // Core Profile Setup Card (Full Name, Gender, Age 18+, District/City, Bio)
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // 1. Full Name (Required)
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = {
                                fullName = it.take(80)
                                localError = null
                            },
                            label = { Text("${strings.fullNameLabel} *") },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_full_name_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )

                        // Mobile input only shown if Firebase Auth didn't attach a phoneNumber (e.g. emulator test fallback)
                        if (!hasVerifiedPhone) {
                            OutlinedTextField(
                                value = mobileDigits,
                                onValueChange = {
                                    mobileDigits = it.filter { ch -> ch.isDigit() }.take(10)
                                    localError = null
                                },
                                label = { Text("${strings.mobileNumberLabel} *") },
                                leadingIcon = {
                                    Text(
                                        text = "+91",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(start = 12.dp)
                                    )
                                },
                                supportingText = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.mobilePrivateHint)
                                    }
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_mobile_input"),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )
                        }

                        // 2. Gender (Male / Female / Other)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${strings.genderLabel} *",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GenderOption.entries.forEach { option ->
                                    FilterChip(
                                        selected = gender == option,
                                        onClick = { gender = option },
                                        label = { Text(option.label(selectedLanguage.code)) },
                                        modifier = Modifier.testTag("gender_chip_${option.code}")
                                    )
                                }
                            }
                        }

                        // 3. Age (Must be 18+) with Optional DOB Calendar Picker
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                OutlinedTextField(
                                    value = ageText,
                                    onValueChange = { raw ->
                                        val digits = raw.filter { it.isDigit() }.take(3)
                                        ageText = digits
                                        val parsed = digits.toIntOrNull()
                                        dobText = if (parsed != null && parsed in AppConstants.MIN_ADULT_AGE..100) {
                                            AppConstants.estimateIsoDobFromAge(parsed)
                                        } else {
                                            ""
                                        }
                                        localError = null
                                    },
                                    label = { Text("${strings.ageLabel} *") },
                                    placeholder = { Text(strings.ageHint) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    isError = ageText.isNotEmpty() && !isAdult,
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { showDobPicker = true },
                                            modifier = Modifier.testTag("onboarding_dob_calendar_button")
                                        ) {
                                            Icon(Icons.Filled.CalendarMonth, contentDescription = strings.pickDobButton)
                                        }
                                    },
                                    supportingText = {
                                        if (isAdult) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    Icons.Filled.CheckCircle,
                                                    contentDescription = null,
                                                    tint = SuccessGreen,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = "${strings.ageVerifiedBadge} ($resolvedAge yrs)",
                                                    color = SuccessGreen,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        } else if (ageText.isNotEmpty() || dobText.length == 10) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    Icons.Filled.Warning,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = strings.ageUnder18Error,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        } else {
                                            Text(strings.dobHint)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_age_input"),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp)
                                )
                            }
                        }

                        // 4. City / District in Maharashtra (Locked to Maharashtra, India)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = strings.stateLockedLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        OutlinedTextField(
                            value = district,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("${strings.districtLabel} *") },
                            trailingIcon = { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDistrictPicker = true }
                                .testTag("onboarding_district_picker"),
                            enabled = false,
                            shape = RoundedCornerShape(14.dp)
                        )

                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it.take(60) },
                            label = { Text(strings.cityLabel) },
                            placeholder = { Text(district) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_city_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )

                        // 5. Bio / About Me
                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it.take(300) },
                            label = { Text(strings.bioLabel) },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("onboarding_bio_input"),
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }

                // Optional Details Accordion (Public Nickname, Village, Occupation, Preference, Photo Toggle)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showOptionalDetails = !showOptionalDetails }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.optionalDetailsLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = if (showOptionalDetails) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null
                            )
                        }

                        if (showOptionalDetails) {
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedTextField(
                                    value = displayName,
                                    onValueChange = { displayName = it.take(40) },
                                    label = { Text(strings.displayNameLabel) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_display_name_input"),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                OutlinedTextField(
                                    value = village,
                                    onValueChange = { village = it.take(60) },
                                    label = { Text(strings.villageLabel) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_village_input"),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                OutlinedTextField(
                                    value = occupation,
                                    onValueChange = { occupation = it.take(80) },
                                    label = { Text(strings.occupationLabel) },
                                    supportingText = { Text(strings.occupationPrivateHint) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_occupation_input"),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                Text(
                                    text = strings.preferenceLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FriendshipPreference.entries.forEach { pref ->
                                        FilterChip(
                                            selected = preference == pref,
                                            onClick = { preference = pref },
                                            label = { Text(pref.label(selectedLanguage.code)) },
                                            modifier = Modifier.testTag("pref_chip_${pref.code}")
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = strings.photoVisibleLabel,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Switch(
                                        checked = photoVisible,
                                        onCheckedChange = { photoVisible = it },
                                        modifier = Modifier.testTag("onboarding_photo_visible_switch")
                                    )
                                }
                            }
                        }
                    }
                }

                // Consents Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = termsAccepted,
                                onCheckedChange = { termsAccepted = it },
                                modifier = Modifier.testTag("onboarding_terms_checkbox")
                            )
                            Text(
                                text = strings.acceptTermsLabel,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { policyDialog = strings.termsTitle to strings.termsContent }) {
                                Text(strings.termsTitle, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = privacyAccepted,
                                onCheckedChange = { privacyAccepted = it },
                                modifier = Modifier.testTag("onboarding_privacy_checkbox")
                            )
                            Text(
                                text = strings.acceptPrivacyLabel,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { policyDialog = strings.privacyTitle to strings.privacyContent }) {
                                Text(strings.privacyTitle, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = gpsConsentGranted,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                    } else {
                                        gpsConsentGranted = false
                                    }
                                },
                                modifier = Modifier.testTag("onboarding_gps_checkbox")
                            )
                            Text(
                                text = strings.gpsConsentLabel,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                val displayError = localError ?: errorMessage
                if (!displayError.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = displayError,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                // Save Profile Button
                Button(
                    onClick = {
                        val effectiveAge = resolvedAge
                        val effectiveDisplayName = displayName.trim().ifBlank { fullName.trim() }
                        val effectivePhone = if (hasVerifiedPhone) {
                            AppConstants.formatIndianE164(verifiedPhoneNumber.orEmpty())
                        } else {
                            AppConstants.formatIndianE164(mobileDigits)
                        }
                        val validationErr = when {
                            fullName.trim().length < 2 -> "Please enter your full name (min 2 characters)."
                            !hasVerifiedPhone && !AppConstants.isValidIndianMobile(mobileDigits) -> strings.invalidIndianMobileError
                            effectiveAge == null || effectiveAge !in AppConstants.MIN_ADULT_AGE..100 -> strings.ageUnder18Error
                            district !in AppConstants.MAHARASHTRA_DISTRICTS -> "Please select a valid district in Maharashtra."
                            !termsAccepted || !privacyAccepted -> "Please accept the Terms & Conditions and Privacy Policy."
                            else -> null
                        }
                        localError = validationErr
                        if (validationErr == null && effectiveAge != null) {
                            val effectiveDob = dobText.trim()
                                .takeIf { AppConstants.calculateAgeFromIsoDate(it) != null }
                                ?: AppConstants.estimateIsoDobFromAge(effectiveAge)
                            onSubmit(
                                RegistrationFormInput(
                                    fullName = fullName.trim(),
                                    displayName = effectiveDisplayName.take(40),
                                    mobileNumber = effectivePhone,
                                    dateOfBirth = effectiveDob,
                                    age = effectiveAge,
                                    gender = gender,
                                    district = district,
                                    city = city.trim().ifBlank { district },
                                    village = village.trim(),
                                    occupation = occupation.trim().ifBlank { "Member" },
                                    friendshipPreference = preference,
                                    bio = bio.trim(),
                                    photoUri = photoUri,
                                    photoVisible = photoVisible,
                                    termsAccepted = termsAccepted,
                                    privacyAccepted = privacyAccepted,
                                    gpsConsentGranted = gpsConsentGranted,
                                    languageCode = selectedLanguage.code
                                )
                            )
                        }
                    },
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_submit_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(strings.saving)
                    } else {
                        Text(
                            text = strings.completeRegistration,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showDobPicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDobPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val pickedDob = AppConstants.formatIsoDateFromMillis(millis)
                            dobText = pickedDob
                            val calculated = AppConstants.calculateAgeFromIsoDate(pickedDob)
                            if (calculated != null) {
                                ageText = calculated.toString()
                            }
                        }
                        showDobPicker = false
                    },
                    modifier = Modifier.testTag("dob_picker_confirm_button")
                ) {
                    Text(strings.saveChanges)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDobPicker = false }) {
                    Text(strings.cancel)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDistrictPicker) {
        MaharashtraDistrictPickerSheet(
            selectedDistrict = district,
            onSelect = { district = it },
            onDismiss = { showDistrictPicker = false }
        )
    }

    policyDialog?.let { (title, body) ->
        PolicyModalDialog(
            title = title,
            body = body,
            onDismiss = { policyDialog = null }
        )
    }
}
