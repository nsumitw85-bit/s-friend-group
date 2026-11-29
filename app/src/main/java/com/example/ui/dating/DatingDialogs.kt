package com.example.ui.dating

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.config.AppLanguage
import com.example.core.config.LocalAppStrings
import com.example.data.model.CounterProposalInput
import com.example.data.model.DATING_INTEREST_TAGS
import com.example.data.model.DateInvitation
import com.example.data.model.DateInvitationInput
import com.example.data.model.DatingFilterState
import com.example.data.model.DatingMatch
import com.example.data.model.DatingProfile
import com.example.data.model.DistanceFilterOption
import com.example.data.model.PreferredGenderOption
import com.example.data.model.RelationshipPreference
import com.example.data.model.ReportReason
import com.example.data.model.VenueCategory
import com.example.ui.components.MaharashtraDistrictPickerSheet
import com.example.ui.components.MemberAvatar
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun MatchSuccessDialog(
    match: DatingMatch,
    currentUid: String,
    ownPhotoUrl: String?,
    ownDisplayName: String,
    onStartChat: (DatingMatch) -> Unit,
    onProposeDate: (DatingMatch) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val otherName = match.otherName(currentUid)
    val otherPhoto = match.otherPhoto(currentUid)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.secondary,
                                MaterialTheme.colorScheme.primary
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = strings.datingMatchSuccessTitle,
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.size(30.dp)
                )
            }
        },
        title = {
            Text(
                text = strings.datingMatchSuccessTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MemberAvatar(
                        displayName = ownDisplayName,
                        photoUri = ownPhotoUrl,
                        photoVisible = !ownPhotoUrl.isNullOrBlank(),
                        colorIndex = 1,
                        size = 64.dp
                    )
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(28.dp)
                    )
                    MemberAvatar(
                        displayName = otherName,
                        photoUri = otherPhoto,
                        photoVisible = !otherPhoto.isNullOrBlank(),
                        colorIndex = 4,
                        size = 64.dp
                    )
                }
                Text(
                    text = "$ownDisplayName & $otherName",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.datingMatchSuccessSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onStartChat(match) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("match_success_start_chat_button")
                ) {
                    Icon(Icons.Filled.ChatBubble, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.datingStartPrivateChatBtn)
                }
                OutlinedButton(
                    onClick = { onProposeDate(match) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("match_success_propose_date_button")
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.datingInviteOnDateBtn)
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.close)
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DatingFiltersBottomSheet(
    currentFilters: DatingFilterState,
    language: AppLanguage,
    onApply: (DatingFilterState) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var gender by remember(currentFilters) { mutableStateOf(currentFilters.preferredGender) }
    var ageRange by remember(currentFilters) {
        mutableStateOf(currentFilters.minAge.toFloat()..currentFilters.maxAge.toFloat())
    }
    var district by remember(currentFilters) { mutableStateOf(currentFilters.selectedDistrict) }
    var city by remember(currentFilters) { mutableStateOf(currentFilters.cityFilter) }
    var distance by remember(currentFilters) { mutableStateOf(currentFilters.distanceFilter) }
    var relPref by remember(currentFilters) { mutableStateOf(currentFilters.relationshipPreference) }
    var selectedInterests by remember(currentFilters) { mutableStateOf(currentFilters.selectedInterests) }
    var recentOnly by remember(currentFilters) { mutableStateOf(currentFilters.recentlyJoinedOnly) }
    var verifiedOnly by remember(currentFilters) { mutableStateOf(currentFilters.verifiedOnly) }
    var showDistrictSheet by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = strings.discoverFilters,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = strings.genderLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PreferredGenderOption.entries.forEach { option ->
                    FilterChip(
                        selected = gender == option,
                        onClick = { gender = option },
                        label = { Text(option.label(language.code)) }
                    )
                }
            }

            Text(
                text = "${strings.discoverAgeRangeLabel}: ${ageRange.start.roundToInt()} – ${ageRange.endInclusive.roundToInt()} yrs",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            RangeSlider(
                value = ageRange,
                onValueChange = { ageRange = it },
                valueRange = 18f..75f,
                modifier = Modifier.testTag("dating_filter_age_slider")
            )

            Text(
                text = strings.districtLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { showDistrictSheet = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(district ?: strings.discoverAllDistricts)
                }
                if (district != null) {
                    TextButton(onClick = { district = null }) {
                        Text(strings.discoverResetFilters)
                    }
                }
            }

            OutlinedTextField(
                value = city,
                onValueChange = { city = it.take(60) },
                label = { Text(strings.discoverCityFilterLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            Text(
                text = strings.discoverDistanceTitle,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DistanceFilterOption.entries.forEach { opt ->
                    FilterChip(
                        selected = distance == opt,
                        onClick = { distance = opt },
                        label = { Text(opt.label(language.code)) }
                    )
                }
            }

            Text(
                text = strings.preferenceLabel,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = relPref == null,
                    onClick = { relPref = null },
                    label = { Text(strings.discoverAllPreferences) }
                )
                RelationshipPreference.entries.forEach { pref ->
                    FilterChip(
                        selected = relPref == pref,
                        onClick = { relPref = pref },
                        label = { Text(pref.label(language.code)) }
                    )
                }
            }

            Text(
                text = "Interests",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DATING_INTEREST_TAGS.take(10).forEach { tag ->
                    val chosen = tag in selectedInterests
                    FilterChip(
                        selected = chosen,
                        onClick = {
                            selectedInterests = if (chosen) selectedInterests - tag else selectedInterests + tag
                        },
                        label = { Text(tag) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.discoverTabRecent, style = MaterialTheme.typography.bodyMedium)
                Switch(checked = recentOnly, onCheckedChange = { recentOnly = it })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.datingVerifiedBadge, style = MaterialTheme.typography.bodyMedium)
                Switch(checked = verifiedOnly, onCheckedChange = { verifiedOnly = it })
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = strings.datingPremiumPreviewTitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = strings.datingPremiumPreviewBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onReset()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.discoverResetFilters)
                }
                Button(
                    onClick = {
                        onApply(
                            DatingFilterState(
                                preferredGender = gender,
                                minAge = ageRange.start.roundToInt().coerceIn(18, 95),
                                maxAge = ageRange.endInclusive.roundToInt().coerceIn(18, 100),
                                selectedDistrict = district,
                                cityFilter = city.trim(),
                                distanceFilter = distance,
                                relationshipPreference = relPref,
                                selectedInterests = selectedInterests,
                                recentlyJoinedOnly = recentOnly,
                                verifiedOnly = verifiedOnly
                            )
                        )
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dating_apply_filters_button")
                ) {
                    Text(strings.discoverApplyFilters)
                }
            }
        }
    }

    if (showDistrictSheet) {
        MaharashtraDistrictPickerSheet(
            selectedDistrict = district.orEmpty(),
            onSelect = { district = it },
            onDismiss = { showDistrictSheet = false }
        )
    }
}

@Composable
fun SendDatingRequestDialog(
    targetProfile: DatingProfile,
    onSend: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var intro by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "${strings.datingSendRequestAction} — ${targetProfile.displayName}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Introduce yourself respectfully. Mobile numbers are automatically blocked for privacy.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = intro,
                    onValueChange = { intro = it.take(240) },
                    label = { Text("Short greeting (optional)") },
                    minLines = 3,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dating_request_intro_input"),
                    shape = RoundedCornerShape(14.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(intro.trim()) },
                modifier = Modifier.testTag("confirm_send_dating_request_button")
            ) {
                Text(strings.datingSendRequestAction)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateDateInvitationDialog(
    match: DatingMatch,
    currentUid: String,
    defaultCity: String,
    defaultDistrict: String,
    language: AppLanguage,
    onSend: (DateInvitationInput) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val defaultDate = remember {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 2) }
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }
    var venueCategory by remember { mutableStateOf(VenueCategory.CAFE) }
    var meetingPlace by remember { mutableStateOf("") }
    var proposedDate by remember { mutableStateOf(defaultDate) }
    var proposedTime by remember { mutableStateOf("05:30 PM") }
    var city by remember { mutableStateOf(defaultCity) }
    var district by remember { mutableStateOf(defaultDistrict.ifBlank { "Pune" }) }
    var message by remember { mutableStateOf("") }
    var safetyAccepted by remember { mutableStateOf(false) }
    var showDistrictSheet by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = strings.datingInviteTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "With ${match.otherName(currentUid)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.datingVenueCategoryLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    VenueCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = venueCategory == cat,
                            onClick = { venueCategory = cat },
                            label = { Text(cat.label(language.code)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = meetingPlace,
                    onValueChange = { meetingPlace = it.take(120) },
                    label = { Text(strings.datingMeetingPlaceLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("date_invite_place_input"),
                    shape = RoundedCornerShape(12.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = proposedDate,
                        onValueChange = { proposedDate = it.take(10) },
                        label = { Text(strings.datingProposedDateLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("date_invite_date_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = proposedTime,
                        onValueChange = { proposedTime = it.take(32) },
                        label = { Text(strings.datingProposedTimeLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("date_invite_time_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it.take(60) },
                        label = { Text(strings.cityLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedButton(onClick = { showDistrictSheet = true }) {
                        Text(district.take(14))
                    }
                }
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(300) },
                    label = { Text(strings.datingInvitationMessageLabel) },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("date_invite_message_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.datingSafetyChecklistTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = strings.datingSafetyChecklistBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { safetyAccepted = !safetyAccepted }
                        ) {
                            Checkbox(
                                checked = safetyAccepted,
                                onCheckedChange = { safetyAccepted = it },
                                modifier = Modifier.testTag("date_invite_safety_checkbox")
                            )
                            Text(
                                text = strings.datingSafetyAckLabel,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSend(
                        DateInvitationInput(
                            match = match,
                            proposedDate = proposedDate,
                            proposedTime = proposedTime,
                            venueCategory = venueCategory,
                            meetingPlace = meetingPlace,
                            city = city.ifBlank { district },
                            district = district,
                            message = message,
                            safetyReminderAcknowledged = safetyAccepted
                        )
                    )
                },
                enabled = safetyAccepted && meetingPlace.trim().length >= 2,
                modifier = Modifier.testTag("confirm_send_date_invite_button")
            ) {
                Text(strings.datingSendInvitationBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )

    if (showDistrictSheet) {
        MaharashtraDistrictPickerSheet(
            selectedDistrict = district,
            onSelect = { district = it },
            onDismiss = { showDistrictSheet = false }
        )
    }
}

@Composable
fun CounterProposalDialog(
    invitation: DateInvitation,
    onSubmit: (CounterProposalInput) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var altDate by remember(invitation) {
        mutableStateOf(invitation.counterDate.ifBlank { invitation.proposedDate })
    }
    var altTime by remember(invitation) {
        mutableStateOf(invitation.counterTime.ifBlank { invitation.proposedTime })
    }
    var altPlace by remember(invitation) {
        mutableStateOf(invitation.counterPlace.ifBlank { invitation.meetingPlace })
    }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.datingCounterProposeBtn,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = altDate,
                    onValueChange = { altDate = it.take(10) },
                    label = { Text(strings.datingProposedDateLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = altTime,
                    onValueChange = { altTime = it.take(32) },
                    label = { Text(strings.datingProposedTimeLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = altPlace,
                    onValueChange = { altPlace = it.take(120) },
                    label = { Text(strings.datingMeetingPlaceLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(240) },
                    label = { Text("Note (optional, no phone numbers)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        CounterProposalInput(
                            invitationId = invitation.invitationId.ifBlank { invitation.id },
                            counterDate = altDate,
                            counterTime = altTime,
                            counterPlace = altPlace,
                            counterNote = note
                        )
                    )
                },
                enabled = altPlace.trim().length >= 2 && altDate.length == 10
            ) {
                Text(strings.datingCounterProposeBtn)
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
fun AcceptDateSafetyDialog(
    invitation: DateInvitation,
    currentUid: String,
    onConfirmAccept: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var ack by remember { mutableStateOf(false) }
    val dateLabel = if (invitation.status == "COUNTER_PROPOSED" && invitation.counterDate.isNotBlank()) {
        "${invitation.counterDate} at ${invitation.counterTime}"
    } else {
        "${invitation.proposedDate} at ${invitation.proposedTime}"
    }
    val placeLabel = if (invitation.status == "COUNTER_PROPOSED" && invitation.counterPlace.isNotBlank()) {
        invitation.counterPlace
    } else {
        invitation.meetingPlace
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary) },
        title = {
            Text(
                text = strings.datingAcceptInvitationBtn,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Meeting with ${invitation.otherDisplayName(currentUid)}\n$placeLabel (${invitation.city}, ${invitation.district})\n$dateLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                HorizontalDivider()
                Text(
                    text = strings.datingSafetyChecklistBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { ack = !ack }
                ) {
                    Checkbox(checked = ack, onCheckedChange = { ack = it })
                    Text(
                        text = strings.datingSafetyAckLabel,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmAccept,
                enabled = ack,
                modifier = Modifier.testTag("confirm_accept_date_button")
            ) {
                Text(strings.datingAcceptInvitationBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun SelfieVerificationDialog(
    isBusy: Boolean,
    onSubmitSelfie: (Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var retentionAck by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(strings.datingVerificationTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = strings.datingVerificationRetentionNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (pickedUri != null) {
                    AsyncImage(
                        model = pickedUri,
                        contentDescription = "Verification selfie preview",
                        modifier = Modifier
                            .size(140.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                OutlinedButton(
                    onClick = {
                        picker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("pick_verification_selfie_button")
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (pickedUri == null) "Select Clear Selfie" else "Change Selfie")
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { retentionAck = !retentionAck }
                ) {
                    Checkbox(
                        checked = retentionAck,
                        onCheckedChange = { retentionAck = it },
                        modifier = Modifier.testTag("verification_retention_checkbox")
                    )
                    Text(
                        text = "I understand this selfie is reviewed only by Admin and deleted after review.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { pickedUri?.let(onSubmitSelfie) },
                enabled = !isBusy && pickedUri != null && retentionAck,
                modifier = Modifier.testTag("submit_verification_selfie_button")
            ) {
                Text(if (isBusy) strings.saving else strings.datingRequestVerificationBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DatingReportDialog(
    targetName: String,
    language: AppLanguage,
    onSubmit: (ReportReason, String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedReason by remember { mutableStateOf(ReportReason.FAKE_PROFILE) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
        title = { Text("${strings.discoverReportTitle}: $targetName", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ReportReason.DATING_REPORT_REASONS.forEach { reason ->
                        FilterChip(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            label = { Text(reason.label(language.code)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(400) },
                    label = { Text(strings.discoverReportDetailsHint) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedReason, details.trim()) },
                modifier = Modifier.testTag("confirm_dating_report_button")
            ) {
                Text(strings.discoverSubmitReport)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
