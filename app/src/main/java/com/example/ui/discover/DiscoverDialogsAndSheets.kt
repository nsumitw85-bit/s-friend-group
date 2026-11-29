package com.example.ui.discover

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.config.AppConstants
import com.example.core.config.AppLanguage
import com.example.core.config.LocalAppStrings
import com.example.core.location.MaharashtraGeoHelper
import com.example.data.model.DiscoverFilterState
import com.example.data.model.DiscoverMemberCardItem
import com.example.data.model.FriendConnectionStatus
import com.example.data.model.FriendshipPreference
import com.example.data.model.GenderOption
import com.example.data.model.PublicProfile
import com.example.data.model.ReportReason
import com.example.ui.components.MemberAvatar
import com.example.ui.premium.PremiumBadgeChip
import com.example.ui.theme.CoralRose
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.WellnessSage
import kotlin.math.roundToInt

@Composable
fun LocationPermissionRationaleDialog(
    onAllowGps: () -> Unit,
    onSelectManualDistrict: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.LocationOn,
                contentDescription = null,
                tint = SaffronGold,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = strings.discoverGpsPromptTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.discoverGpsPromptBody,
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.discoverPrivacyFootnote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onAllowGps,
                modifier = Modifier.testTag("discover_allow_gps_button")
            ) {
                Text(strings.discoverAllowLocation)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onSelectManualDistrict,
                modifier = Modifier.testTag("discover_manual_district_button")
            ) {
                Text(strings.discoverManualDistrictAction)
            }
        }
    )
}

@Composable
fun ManualMaharashtraLocationDialog(
    initialDistrict: String,
    initialCity: String,
    initialVillage: String,
    onConfirm: (district: String, city: String, village: String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedDistrict by remember {
        mutableStateOf(
            initialDistrict.takeIf { it in AppConstants.MAHARASHTRA_DISTRICTS } ?: "Pune"
        )
    }
    var city by remember { mutableStateOf(initialCity) }
    var village by remember { mutableStateOf(initialVillage) }
    var districtMenuExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.discoverManualLocationTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.stateLockedLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Box {
                    OutlinedTextField(
                        value = selectedDistrict,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(strings.districtLabel) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_district_selector")
                            .clickable { districtMenuExpanded = true },
                        trailingIcon = {
                            TextButton(onClick = { districtMenuExpanded = true }) {
                                Text("36")
                            }
                        }
                    )
                    DropdownMenu(
                        expanded = districtMenuExpanded,
                        onDismissRequest = { districtMenuExpanded = false },
                        modifier = Modifier.height(320.dp)
                    ) {
                        AppConstants.MAHARASHTRA_DISTRICTS.forEach { dist ->
                            DropdownMenuItem(
                                text = { Text(dist) },
                                onClick = {
                                    selectedDistrict = dist
                                    districtMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it.take(60) },
                    label = { Text(strings.cityLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_city_input")
                )

                OutlinedTextField(
                    value = village,
                    onValueChange = { village = it.take(60) },
                    label = { Text(strings.villageLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_village_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedDistrict, city, village) },
                modifier = Modifier.testTag("manual_location_save_button")
            ) {
                Text(strings.saveChanges)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DiscoverFiltersBottomSheet(
    currentFilter: DiscoverFilterState,
    selectedLanguage: AppLanguage,
    onApply: (
        gender: GenderOption?,
        minAge: Int,
        maxAge: Int,
        cityFilter: String,
        district: String?,
        preference: FriendshipPreference?
    ) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var gender by remember { mutableStateOf(currentFilter.selectedGender) }
    var ageRange by remember {
        mutableStateOf(currentFilter.minAge.toFloat()..currentFilter.maxAge.toFloat())
    }
    var cityFilter by remember { mutableStateOf(currentFilter.cityFilter) }
    var district by remember { mutableStateOf(currentFilter.selectedDistrict) }
    var preference by remember { mutableStateOf(currentFilter.selectedPreference) }
    var districtMenuOpen by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.discoverFilters,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    onClick = {
                        onReset()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("discover_reset_filters_button")
                ) {
                    Text(strings.discoverResetFilters)
                }
            }

            // Gender Filter
            Text(
                text = strings.genderLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = gender == null,
                    onClick = { gender = null },
                    label = { Text(strings.discoverAllGenders) }
                )
                GenderOption.entries.forEach { option ->
                    FilterChip(
                        selected = gender == option,
                        onClick = { gender = if (gender == option) null else option },
                        label = { Text(option.label(selectedLanguage.code)) }
                    )
                }
            }

            // Age Range Filter (18 to 80)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.discoverAgeRangeLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${ageRange.start.roundToInt()} – ${ageRange.endInclusive.roundToInt()} yrs",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            RangeSlider(
                value = ageRange,
                onValueChange = { ageRange = it },
                valueRange = 18f..80f,
                modifier = Modifier.testTag("discover_age_range_slider")
            )

            // District Picker (All 36 Maharashtra districts)
            Box {
                OutlinedTextField(
                    value = district ?: strings.discoverAllDistricts,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(strings.districtLabel) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("discover_filter_district_field")
                        .clickable { districtMenuOpen = true },
                    trailingIcon = {
                        TextButton(onClick = { districtMenuOpen = true }) {
                            Text(if (district == null) "36" else "✕")
                        }
                    }
                )
                DropdownMenu(
                    expanded = districtMenuOpen,
                    onDismissRequest = { districtMenuOpen = false },
                    modifier = Modifier.height(320.dp)
                ) {
                    DropdownMenuItem(
                        text = { Text(strings.discoverAllDistricts, fontWeight = FontWeight.SemiBold) },
                        onClick = {
                            district = null
                            districtMenuOpen = false
                        }
                    )
                    AppConstants.MAHARASHTRA_DISTRICTS.forEach { d ->
                        DropdownMenuItem(
                            text = { Text(d) },
                            onClick = {
                                district = d
                                districtMenuOpen = false
                            }
                        )
                    }
                }
            }

            // City / Village Text Filter
            OutlinedTextField(
                value = cityFilter,
                onValueChange = { cityFilter = it.take(60) },
                label = { Text(strings.discoverCityFilterLabel) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("discover_filter_city_input")
            )

            // Friendship Preference Filter
            Text(
                text = strings.preferenceLabel,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = preference == null,
                    onClick = { preference = null },
                    label = { Text(strings.discoverAllPreferences) }
                )
                FriendshipPreference.entries.forEach { pref ->
                    FilterChip(
                        selected = preference == pref,
                        onClick = { preference = if (preference == pref) null else pref },
                        label = { Text(pref.label(selectedLanguage.code)) }
                    )
                }
            }

            Button(
                onClick = {
                    onApply(
                        gender,
                        ageRange.start.roundToInt(),
                        ageRange.endInclusive.roundToInt(),
                        cityFilter,
                        district,
                        preference
                    )
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("discover_apply_filters_button")
            ) {
                Text(strings.discoverApplyFilters)
            }
        }
    }
}

@Composable
fun MemberProfileDetailDialog(
    item: DiscoverMemberCardItem,
    selectedLanguage: AppLanguage,
    onLikeToggle: () -> Unit,
    onFriendAction: () -> Unit,
    onStartChat: () -> Unit,
    onReport: () -> Unit,
    onBlock: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val p = item.profile
    val genderLabel = GenderOption.fromCode(p.gender).label(selectedLanguage.code)
    val prefLabel = FriendshipPreference.fromCode(p.friendshipPreference).label(selectedLanguage.code)
    val distanceLabel = MaharashtraGeoHelper.formatApproxDistanceLabel(item.approxDistanceKm, selectedLanguage.code)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MemberAvatar(
                    displayName = p.displayName,
                    photoUri = p.photoUri,
                    photoVisible = p.photoVisible,
                    colorIndex = p.avatarColorIndex.toInt(),
                    size = 56.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${p.displayName}, ${p.age}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (p.premiumActive) {
                            PremiumBadgeChip(compact = true)
                        }
                    }
                    Text(
                        text = "$genderLabel • $distanceLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = SaffronGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${p.cityOrVillage}, ${p.district}, Maharashtra",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = "${strings.preferenceLabel}: $prefLabel",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (p.internalUserId.isNotBlank()) {
                    Text(
                        text = "${strings.internalIdLabel}: ${p.internalUserId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (p.bio.isNotBlank()) {
                    Text(
                        text = p.bio,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                if (p.premiumActive && p.profileTags.isNotEmpty()) {
                    Text(
                        text = p.profileTags.joinToString(" • "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (p.premiumActive && p.additionalPhotoUrls.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(p.additionalPhotoUrls, key = { it }) { photoUrl ->
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = "${p.displayName} gallery photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onLikeToggle,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (item.isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = null,
                            tint = if (item.isLiked) CoralRose else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (item.isLiked) strings.discoverLiked else strings.discoverLike)
                    }
                    Button(
                        onClick = onStartChat,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChatBubble,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(strings.discoverStartChat)
                    }
                }

                Button(
                    onClick = onFriendAction,
                    enabled = item.connectionStatus != FriendConnectionStatus.FRIENDS,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (item.connectionStatus == FriendConnectionStatus.FRIENDS) {
                            WellnessSage
                        } else {
                            MaterialTheme.colorScheme.secondary
                        }
                    )
                ) {
                    Icon(
                        imageVector = if (item.connectionStatus == FriendConnectionStatus.FRIENDS) {
                            Icons.Filled.Check
                        } else {
                            Icons.Filled.PersonAdd
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when (item.connectionStatus) {
                            FriendConnectionStatus.NONE -> strings.discoverAddFriend
                            FriendConnectionStatus.REQUEST_SENT -> strings.discoverRequestSent
                            FriendConnectionStatus.REQUEST_RECEIVED -> strings.discoverAcceptFriend
                            FriendConnectionStatus.FRIENDS -> strings.discoverFriendsBadge
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = onReport) {
                        Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.discoverReportUser)
                    }
                    TextButton(
                        onClick = onBlock,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.discoverBlockUser)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close)
            }
        }
    )
}

@Composable
fun ReportMemberDialog(
    target: PublicProfile,
    selectedLanguage: AppLanguage,
    onSubmit: (ReportReason, String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedReason by remember { mutableStateOf(ReportReason.FAKE_PROFILE) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "${strings.discoverReportTitle}: ${target.displayName}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ReportReason.entries.forEach { reason ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedReason = reason }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason }
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = reason.label(selectedLanguage.code),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(400) },
                    label = { Text(strings.discoverReportDetailsHint) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedReason, details) },
                modifier = Modifier.testTag("discover_submit_report_button")
            ) {
                Text(strings.discoverSubmitReport)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
fun BlockMemberConfirmDialog(
    target: PublicProfile,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Block,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("${strings.discoverBlockConfirmTitle} (${target.displayName})") },
        text = { Text(strings.discoverBlockConfirmBody) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("discover_confirm_block_button")
            ) {
                Text(strings.discoverBlockUser)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
fun ChatPermissionInfoDialog(
    target: PublicProfile,
    connectionStatus: FriendConnectionStatus,
    onSendFriendRequest: () -> Unit,
    onGoToPremium: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.ChatBubble,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(strings.discoverChatPermissionTitle) },
        text = {
            Text(
                text = "${strings.discoverChatPermissionBody}\n\n• ${target.displayName} (${target.district})",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            if (connectionStatus == FriendConnectionStatus.NONE) {
                Button(onClick = onSendFriendRequest) {
                    Text(strings.discoverAddFriend)
                }
            } else {
                Button(onClick = onGoToPremium) {
                    Text(strings.sectionPremium)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close)
            }
        }
    )
}
