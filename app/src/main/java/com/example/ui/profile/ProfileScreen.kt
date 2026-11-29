package com.example.ui.profile

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.config.AppConstants
import com.example.core.config.AppLanguage
import com.example.core.config.LocalAppStrings
import com.example.core.firebase.PremiumAccessManager
import com.example.data.model.AdminSettings
import com.example.data.model.FriendshipPreference
import com.example.data.model.GenderOption
import com.example.data.model.PremiumFeatureId
import com.example.data.model.PremiumProfileTheme
import com.example.data.model.PrivateUserData
import com.example.data.model.ProfileEditInput
import com.example.data.model.PublicProfile
import com.example.ui.components.MaharashtraDistrictPickerSheet
import com.example.ui.components.MemberAvatar
import com.example.ui.premium.PremiumBadgeChip
import com.example.ui.theme.CoralRose
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WellnessSage

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    profile: PublicProfile,
    privateData: PrivateUserData?,
    selectedLanguage: AppLanguage,
    busy: Boolean,
    isPremium: Boolean = false,
    adminSettings: AdminSettings = AdminSettings(),
    onOpenPremium: () -> Unit = {},
    onOpenLockedFeature: (PremiumFeatureId) -> Unit = {},
    onOpenWhoLikedMe: () -> Unit = {},
    onOpenVisitors: () -> Unit = {},
    onOpenCustomizationDialog: () -> Unit = {},
    onSaveProfile: (ProfileEditInput, onSaved: () -> Unit) -> Unit,
    onSignOut: () -> Unit,
    onDeactivateAccount: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var isEditing by remember { mutableStateOf(false) }
    var showDistrictPicker by remember { mutableStateOf(false) }
    var showDobPicker by remember { mutableStateOf(false) }
    var showDeactivateDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var editError by remember { mutableStateOf<String?>(null) }

    var editFullName by remember(privateData) { mutableStateOf(privateData?.fullName.orEmpty()) }
    var editDisplayName by remember(profile) { mutableStateOf(profile.displayName) }
    var editDob by remember(privateData) { mutableStateOf(privateData?.dateOfBirth.orEmpty()) }
    var editGender by remember(profile) { mutableStateOf(GenderOption.fromCode(profile.gender)) }
    var editDistrict by remember(profile) { mutableStateOf(profile.district) }
    var editCity by remember(profile) { mutableStateOf(profile.city.ifBlank { profile.cityOrVillage }) }
    var editVillage by remember(profile) { mutableStateOf(profile.village) }
    var editBio by remember(profile) { mutableStateOf(profile.bio) }
    var editPref by remember(profile) { mutableStateOf(FriendshipPreference.fromCode(profile.friendshipPreference)) }
    var editOccupation by remember(privateData) { mutableStateOf(privateData?.occupation.orEmpty()) }
    var editPhotoUri by remember(profile) { mutableStateOf(profile.photoUri) }
    var editPhotoVisible by remember(profile) { mutableStateOf(profile.photoVisible) }
    var editLocationDiscovery by remember(profile) { mutableStateOf(profile.locationDiscoveryEnabled) }
    var editOnlineStatus by remember(profile) { mutableStateOf(profile.onlineStatusVisible) }

    val editedAge = remember(editDob) { AppConstants.calculateAgeFromIsoDate(editDob) }
    val memberIdDisplay = profile.internalUserId.ifBlank { AppConstants.generateInternalUserId(profile.userId) }
    val displayUserId = profile.displayUserId.ifBlank { AppConstants.generateDisplayUserId(profile.userId) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            editPhotoUri = uri.toString()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.sectionMyProfile,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                if (!isEditing) {
                    OutlinedButton(
                        onClick = {
                            editError = null
                            isEditing = true
                        },
                        modifier = Modifier.testTag("profile_edit_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.editProfile)
                    }
                }
            }
        }

        // Public Profile Card
        item {
            val activeTheme = if (isPremium) {
                PremiumProfileTheme.fromId(profile.profileThemeId)
            } else {
                PremiumProfileTheme.CLASSIC
            }
            val themedBorder = when (activeTheme) {
                PremiumProfileTheme.CLASSIC -> null
                PremiumProfileTheme.ROYAL_SAFFRON -> BorderStroke(1.5.dp, SaffronGold)
                PremiumProfileTheme.MIDNIGHT_GOLD -> BorderStroke(1.5.dp, WarmAmber)
                PremiumProfileTheme.SAHYADRI_EMERALD -> BorderStroke(1.5.dp, WellnessSage)
                PremiumProfileTheme.ROSE_VELVET -> BorderStroke(1.5.dp, CoralRose)
            }
            val cardBg = when (activeTheme) {
                PremiumProfileTheme.CLASSIC -> MaterialTheme.colorScheme.surface
                PremiumProfileTheme.ROYAL_SAFFRON -> SaffronGold.copy(alpha = 0.08f)
                PremiumProfileTheme.MIDNIGHT_GOLD -> WarmAmber.copy(alpha = 0.08f)
                PremiumProfileTheme.SAHYADRI_EMERALD -> WellnessSage.copy(alpha = 0.08f)
                PremiumProfileTheme.ROSE_VELVET -> CoralRose.copy(alpha = 0.08f)
            }
            Card(
                shape = RoundedCornerShape(22.dp),
                border = themedBorder,
                colors = CardDefaults.cardColors(containerColor = cardBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.publicProfileSection,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        MemberAvatar(
                            displayName = if (isEditing) editDisplayName else profile.displayName,
                            photoUri = if (isEditing) editPhotoUri else profile.photoUri,
                            photoVisible = if (isEditing) editPhotoVisible else profile.photoVisible,
                            colorIndex = profile.avatarColorIndex.toInt(),
                            size = 72.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = profile.displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = SuccessGreen.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = SuccessGreen,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = strings.verified18Badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SuccessGreen,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                if (isPremium) {
                                    PremiumBadgeChip(label = strings.premiumBadgeLabel, compact = true)
                                }
                            }
                            Text(
                                text = "${profile.age} yrs • ${GenderOption.fromCode(profile.gender).label(selectedLanguage.code)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${profile.cityOrVillage}, ${profile.district}, ${profile.state}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.testTag("profile_sfg_display_id_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Badge,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "${strings.chatMySfgIdLabel}: $displayUserId",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                ) {
                                    Text(
                                        text = "${strings.internalIdLabel}: $memberIdDisplay",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    if (isEditing) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("profile_change_photo_button")
                        ) {
                            Icon(Icons.Filled.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.changePhoto)
                        }

                        OutlinedTextField(
                            value = editFullName,
                            onValueChange = { editFullName = it.take(80) },
                            label = { Text(strings.fullNameLabel) },
                            modifier = Modifier.fillMaxWidth().testTag("profile_edit_full_name"),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )

                        OutlinedTextField(
                            value = editDisplayName,
                            onValueChange = { editDisplayName = it.take(40) },
                            label = { Text(strings.displayNameLabel) },
                            modifier = Modifier.fillMaxWidth().testTag("profile_edit_display_name"),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )

                        OutlinedTextField(
                            value = editDob,
                            onValueChange = { editDob = it.take(10) },
                            label = { Text(strings.dobLabel) },
                            trailingIcon = {
                                IconButton(onClick = { showDobPicker = true }) {
                                    Icon(Icons.Filled.CalendarMonth, contentDescription = strings.pickDobButton)
                                }
                            },
                            isError = editDob.length == 10 && (editedAge == null || editedAge < AppConstants.MIN_ADULT_AGE),
                            modifier = Modifier.fillMaxWidth().testTag("profile_edit_dob"),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )

                        Text(text = strings.genderLabel, style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GenderOption.entries.forEach { option ->
                                FilterChip(
                                    selected = editGender == option,
                                    onClick = { editGender = option },
                                    label = { Text(option.label(selectedLanguage.code)) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = editDistrict,
                            onValueChange = {},
                            readOnly = true,
                            enabled = false,
                            label = { Text(strings.districtLabel) },
                            trailingIcon = { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDistrictPicker = true }
                                .testTag("profile_edit_district_picker"),
                            shape = RoundedCornerShape(14.dp)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = editCity,
                                onValueChange = { editCity = it.take(60) },
                                label = { Text(strings.cityLabel) },
                                modifier = Modifier.weight(1f).testTag("profile_edit_city"),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )
                            OutlinedTextField(
                                value = editVillage,
                                onValueChange = { editVillage = it.take(60) },
                                label = { Text(strings.villageLabel) },
                                modifier = Modifier.weight(1f).testTag("profile_edit_village"),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )
                        }

                        OutlinedTextField(
                            value = editOccupation,
                            onValueChange = { editOccupation = it.take(80) },
                            label = { Text(strings.occupationLabel) },
                            modifier = Modifier.fillMaxWidth().testTag("profile_edit_occupation"),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )

                        Text(
                            text = strings.preferenceLabel,
                            style = MaterialTheme.typography.labelLarge
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FriendshipPreference.entries.forEach { pref ->
                                FilterChip(
                                    selected = editPref == pref,
                                    onClick = { editPref = pref },
                                    label = { Text(pref.label(selectedLanguage.code)) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = editBio,
                            onValueChange = { editBio = it.take(300) },
                            label = { Text(strings.bioLabel) },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("profile_edit_bio"),
                            shape = RoundedCornerShape(14.dp)
                        )

                        ToggleRow(strings.photoVisibleLabel, editPhotoVisible) { editPhotoVisible = it }
                        ToggleRow(strings.locationDiscoveryLabel, editLocationDiscovery) { editLocationDiscovery = it }
                        ToggleRow(strings.onlineStatusLabel, editOnlineStatus) { editOnlineStatus = it }

                        if (!editError.isNullOrBlank()) {
                            Text(
                                text = editError!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { isEditing = false },
                                modifier = Modifier.weight(1f).testTag("profile_cancel_edit_button")
                            ) {
                                Text(strings.cancel)
                            }
                            Button(
                                onClick = {
                                    val validAge = editedAge ?: profile.age.toInt()
                                    editError = when {
                                        editFullName.trim().length < 2 -> "Full name must be at least 2 characters."
                                        editDisplayName.trim().length < 2 -> "Display name must be at least 2 characters."
                                        validAge < AppConstants.MIN_ADULT_AGE -> strings.ageUnder18Error
                                        editDistrict !in AppConstants.MAHARASHTRA_DISTRICTS -> "Please select a valid district in Maharashtra."
                                        else -> null
                                    }
                                    if (editError == null) {
                                        onSaveProfile(
                                            ProfileEditInput(
                                                fullName = editFullName.trim(),
                                                displayName = editDisplayName.trim(),
                                                dateOfBirth = editDob.ifBlank { privateData?.dateOfBirth ?: AppConstants.estimateIsoDobFromAge(validAge) },
                                                age = validAge,
                                                gender = editGender,
                                                district = editDistrict,
                                                city = editCity.trim().ifBlank { editDistrict },
                                                village = editVillage.trim(),
                                                occupation = editOccupation.trim().ifBlank { "Member" },
                                                friendshipPreference = editPref,
                                                bio = editBio.trim(),
                                                photoUri = editPhotoUri,
                                                photoVisible = editPhotoVisible,
                                                locationDiscoveryEnabled = editLocationDiscovery,
                                                onlineStatusVisible = editOnlineStatus
                                            )
                                        ) {
                                            isEditing = false
                                        }
                                    }
                                },
                                enabled = !busy,
                                modifier = Modifier.weight(1f).testTag("profile_save_button")
                            ) {
                                Text(if (busy) strings.saving else strings.saveChanges)
                            }
                        }
                    } else {
                        ProfileInfoRow(
                            label = strings.preferenceLabel,
                            value = FriendshipPreference.fromCode(profile.friendshipPreference).label(selectedLanguage.code)
                        )
                        if (profile.bio.isNotBlank()) {
                            ProfileInfoRow(label = strings.bioLabel, value = profile.bio)
                        }
                        if (profile.city.isNotBlank()) {
                            ProfileInfoRow(label = strings.cityLabel, value = profile.city)
                        }
                        if (profile.village.isNotBlank()) {
                            ProfileInfoRow(label = strings.villageLabel, value = profile.village)
                        }
                        ProfileInfoRow(
                            label = strings.locationDiscoveryLabel,
                            value = if (profile.locationDiscoveryEnabled) strings.p6.statusOn else strings.p6.statusOff
                        )
                        ProfileInfoRow(
                            label = strings.onlineStatusLabel,
                            value = if (profile.onlineStatusVisible) strings.p6.statusOn else strings.p6.statusOff
                        )
                        if (profile.profileTags.isNotEmpty()) {
                            Text(
                                text = strings.p6.highlightTagsLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                profile.profileTags.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                    ) {
                                        Text(
                                            text = tag,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                        if (profile.additionalPhotoUrls.isNotEmpty()) {
                            Text(
                                text = "${strings.p6.galleryPhotosLabel} (${profile.additionalPhotoUrls.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(profile.additionalPhotoUrls) { url ->
                                    AsyncImage(
                                        model = url,
                                        contentDescription = "Profile gallery photo",
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Private PII Isolated Card
        if (privateData != null) {
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.privateDetailsSection,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = strings.privateLockBadge,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (privateData.mobileVerified) SuccessGreen.copy(alpha = 0.15f)
                                else MaterialTheme.colorScheme.surface
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (privateData.mobileVerified) {
                                        Icon(
                                            imageVector = Icons.Filled.Verified,
                                            contentDescription = null,
                                            tint = SuccessGreen,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = if (privateData.mobileVerified) strings.otpVerifiedBadge else strings.otpNotVerifiedBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (privateData.mobileVerified) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        ProfileInfoRow(strings.fullNameLabel, privateData.fullName)
                        ProfileInfoRow(strings.mobileNumberLabel, privateData.mobileNumber)
                        ProfileInfoRow(strings.dobLabel, privateData.dateOfBirth)
                        ProfileInfoRow(strings.occupationLabel, privateData.occupation)
                        ProfileInfoRow(strings.p6.accountStatusLabel, privateData.accountStatus)
                    }
                }
            }
        }

        // Premium Membership & Profile Tools Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = null,
                                tint = WarmAmber,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = strings.premiumPlanName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isPremium) {
                                        "${strings.p6.badgeActive} • ${PremiumAccessManager.remainingDays()} ${strings.p6.daysLeftSuffix}"
                                    } else {
                                        "₹${adminSettings.premiumPriceInr} / ${adminSettings.premiumDurationDays} ${strings.p6.daysUnit}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Button(
                            onClick = onOpenPremium,
                            modifier = Modifier.testTag("profile_open_premium_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (isPremium) strings.p6.manageBtn else strings.premiumSubscribeNowBtn)
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (PremiumAccessManager.checkFeatureAccess(PremiumFeatureId.PROFILE_CUSTOMIZATION.id)) {
                                    onOpenCustomizationDialog()
                                } else {
                                    onOpenLockedFeature(PremiumFeatureId.PROFILE_CUSTOMIZATION)
                                }
                            },
                            modifier = Modifier.testTag("profile_customize_button")
                        ) {
                            Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.p6.customizeAndPhotosBtn)
                        }
                        OutlinedButton(
                            onClick = {
                                if (PremiumAccessManager.checkFeatureAccess(PremiumFeatureId.WHO_LIKED_ME.id)) {
                                    onOpenWhoLikedMe()
                                } else {
                                    onOpenLockedFeature(PremiumFeatureId.WHO_LIKED_ME)
                                }
                            },
                            modifier = Modifier.testTag("profile_who_liked_me_button")
                        ) {
                            Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.whoLikedMeTitle)
                        }
                        OutlinedButton(
                            onClick = {
                                if (PremiumAccessManager.checkFeatureAccess(PremiumFeatureId.PROFILE_VISITORS.id)) {
                                    onOpenVisitors()
                                } else {
                                    onOpenLockedFeature(PremiumFeatureId.PROFILE_VISITORS)
                                }
                            },
                            modifier = Modifier.testTag("profile_visitors_button")
                        ) {
                            Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.profileVisitorsTitle)
                        }
                    }
                }
            }
        }

        // Account Lifecycle Controls (Logout, Deactivate, Delete)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("profile_logout_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.signOut,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = { showDeactivateDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("profile_deactivate_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.PauseCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.deactivateAccount)
                    }
                    Button(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.fillMaxWidth().testTag("profile_delete_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.deleteAccount)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    if (showDobPicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDobPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            editDob = AppConstants.formatIsoDateFromMillis(millis)
                        }
                        showDobPicker = false
                    }
                ) {
                    Text(strings.saveChanges)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDobPicker = false }) { Text(strings.cancel) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDistrictPicker) {
        MaharashtraDistrictPickerSheet(
            selectedDistrict = editDistrict,
            onSelect = { editDistrict = it },
            onDismiss = { showDistrictPicker = false }
        )
    }

    if (showDeactivateDialog) {
        AlertDialog(
            onDismissRequest = { showDeactivateDialog = false },
            title = { Text(strings.deactivateAccount) },
            text = { Text(strings.p6.deactivateDialogBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeactivateDialog = false
                        onDeactivateAccount()
                    },
                    modifier = Modifier.testTag("confirm_deactivate_button")
                ) {
                    Text(strings.deactivateAccount)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeactivateDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(strings.deleteAccount) },
            text = { Text(strings.deleteAccountConfirm) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAccount()
                    },
                    modifier = Modifier.testTag("confirm_delete_button")
                ) {
                    Text(strings.deleteAccount, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(4.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
