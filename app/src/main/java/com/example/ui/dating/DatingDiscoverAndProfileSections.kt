package com.example.ui.dating

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.config.AppLanguage
import com.example.core.config.LocalAppStrings
import com.example.core.location.MaharashtraGeoHelper
import com.example.data.model.DATING_INTEREST_TAGS
import com.example.data.model.DatingDiscoveryCardItem
import com.example.data.model.DatingProfile
import com.example.data.model.DatingProfileFormInput
import com.example.data.model.DistanceFilterOption
import com.example.data.model.GenderOption
import com.example.data.model.PreferredGenderOption
import com.example.data.model.ProfileVerificationRequest
import com.example.data.model.PublicProfile
import com.example.data.model.RelationshipPreference
import com.example.data.model.VerificationStatus
import com.example.ui.components.MaharashtraDistrictPickerSheet
import com.example.ui.components.MemberAvatar
import com.example.ui.premium.PremiumBadgeChip
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DatingDiscoverSection(
    cards: List<DatingDiscoveryCardItem>,
    ownProfile: DatingProfile?,
    language: AppLanguage,
    isBusy: Boolean,
    onOpenFilters: () -> Unit,
    onLike: (DatingProfile) -> Unit,
    onPass: (String) -> Unit,
    onSendRequest: (DatingProfile) -> Unit,
    onReport: (DatingProfile) -> Unit,
    onBlock: (DatingProfile) -> Unit,
    onClearPasses: () -> Unit,
    onOpenPreferences: () -> Unit
) {
    val strings = LocalAppStrings.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (ownProfile == null) {
            DatingActivationBanner(onActivate = onOpenPreferences)
        } else if (!ownProfile.datingActive) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Your Dating Profile is currently paused.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onOpenPreferences) {
                        Text("Resume")
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${strings.datingTabDiscover} (${cards.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            FilledTonalButton(
                onClick = onOpenFilters,
                modifier = Modifier.testTag("dating_open_filters_button")
            ) {
                Icon(Icons.Filled.FilterList, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.discoverFilters)
            }
        }

        val currentCard = cards.firstOrNull()
        if (currentCard == null) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.FavoriteBorder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = strings.datingEmptyDiscoverTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.datingEmptyDiscoverBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onOpenFilters) {
                            Text(strings.discoverFilters)
                        }
                        Button(
                            onClick = onClearPasses,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("dating_clear_passes_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.datingClearPassesBtn)
                        }
                    }
                }
            }
        } else {
            AnimatedContent(
                targetState = currentCard,
                transitionSpec = {
                    (slideInHorizontally { it / 2 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 2 } + fadeOut())
                },
                label = "dating_card_transition"
            ) { item ->
                val profile = item.profile
                val targetUid = profile.userId.ifBlank { profile.id }
                val relLabel = RelationshipPreference.fromCode(profile.relationshipPreference).label(language.code)
                val distLabel = MaharashtraGeoHelper.formatApproxDistanceLabel(item.approxDistanceKm, language.code)

                Card(
                    shape = RoundedCornerShape(28.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dating_discover_card")
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(310.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primaryContainer,
                                            MaterialTheme.colorScheme.secondaryContainer
                                        )
                                    )
                                )
                        ) {
                            if (profile.photoVisible && !profile.profilePhotoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = profile.profilePhotoUrl,
                                    contentDescription = profile.displayName,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    MemberAvatar(
                                        displayName = profile.displayName,
                                        photoUri = null,
                                        photoVisible = false,
                                        colorIndex = profile.avatarColorIndex.toInt(),
                                        size = 116.dp
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.Black.copy(alpha = 0.72f)
                                            ),
                                            startY = 260f
                                        )
                                    )
                            )

                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (item.isPremium) {
                                    PremiumBadgeChip(compact = true)
                                }
                                if (profile.verified) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.tertiary
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Filled.Verified,
                                                contentDescription = strings.datingVerifiedBadge,
                                                tint = MaterialTheme.colorScheme.onTertiary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = strings.datingVerifiedBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onTertiary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                if (item.likedMe) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondary
                                    ) {
                                        Text(
                                            text = "Liked You",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${profile.displayName}, ${profile.age}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Filled.LocationOn,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.9f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${profile.city.ifBlank { profile.district }}, ${profile.district} • $distLabel",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.92f)
                                    )
                                }
                                if (profile.occupation.isNotBlank()) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Filled.WorkOutline,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = profile.occupation,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.88f)
                                        )
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AssistChip(
                                    onClick = {},
                                    label = { Text(relLabel) }
                                )
                                Row {
                                    IconButton(
                                        onClick = { onReport(profile) },
                                        modifier = Modifier.testTag("dating_card_report_button")
                                    ) {
                                        Icon(
                                            Icons.Filled.Flag,
                                            contentDescription = strings.discoverReportUser,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onBlock(profile) },
                                        modifier = Modifier.testTag("dating_card_block_button")
                                    ) {
                                        Icon(
                                            Icons.Filled.Block,
                                            contentDescription = strings.discoverBlockUser,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }

                            if (profile.bio.isNotBlank()) {
                                Text(
                                    text = profile.bio,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            if (profile.interests.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    profile.interests.forEach { tag ->
                                        val isCommon = tag in item.commonInterests
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (isCommon) {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            }
                                        ) {
                                            Text(
                                                text = tag,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isCommon) {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalIconButton(
                                    onClick = { onPass(targetUid) },
                                    enabled = !isBusy,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .testTag("dating_pass_button"),
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = strings.datingPassAction,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }

                                if (profile.allowDatingRequests && !item.hasPendingRequest) {
                                    FilledTonalButton(
                                        onClick = { onSendRequest(profile) },
                                        enabled = !isBusy && ownProfile != null,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("dating_send_request_button")
                                    ) {
                                        Icon(Icons.Filled.MailOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.datingSendRequestAction)
                                    }
                                }

                                Button(
                                    onClick = { onLike(profile) },
                                    enabled = !isBusy && ownProfile != null,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    modifier = Modifier
                                        .size(64.dp)
                                        .testTag("dating_like_button")
                                ) {
                                    Icon(
                                        Icons.Filled.Favorite,
                                        contentDescription = strings.datingLikeAction,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun DatingActivationBanner(onActivate: () -> Unit) {
    val strings = LocalAppStrings.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = strings.datingSetupPromptTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = strings.datingSetupPromptBody,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onActivate,
                modifier = Modifier.testTag("dating_activate_profile_button")
            ) {
                Text(strings.datingActivateProfileBtn)
            }
        }
    }
}

@Composable
fun DatingMyLikesSection(
    likedProfiles: List<DatingProfile>,
    matchedUids: Set<String>,
    language: AppLanguage,
    onUnlike: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    if (likedProfiles.isEmpty()) {
        DatingEmptyStateCard(
            title = strings.datingTabMyLikes,
            body = "Profiles you like in Dating Discovery appear here. When a member likes you back, a Mutual Match is created automatically."
        )
        return
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(likedProfiles, key = { it.userId.ifBlank { it.id } }) { profile ->
            val uid = profile.userId.ifBlank { profile.id }
            val isMatched = uid in matchedUids
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MemberAvatar(
                        displayName = profile.displayName,
                        photoUri = profile.profilePhotoUrl,
                        photoVisible = profile.photoVisible,
                        colorIndex = profile.avatarColorIndex.toInt(),
                        size = 56.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${profile.displayName}, ${profile.age}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${profile.city.ifBlank { profile.district }}, ${profile.district}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = RelationshipPreference.fromCode(profile.relationshipPreference).label(language.code),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (isMatched) {
                        AssistChip(onClick = {}, label = { Text("Matched") })
                    } else {
                        OutlinedButton(onClick = { onUnlike(uid) }) {
                            Text("Unlike")
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun DatingLikedMeSection(
    likedMeProfiles: List<DatingProfile>,
    allowVisibility: Boolean,
    isBusy: Boolean,
    language: AppLanguage,
    onLikeBack: (DatingProfile) -> Unit,
    onPass: (String) -> Unit,
    onOpenSafetySettings: () -> Unit
) {
    val strings = LocalAppStrings.current
    if (!allowVisibility) {
        Card(
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Incoming Likes Hidden by Your Privacy Preference",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "You disabled incoming likes visibility in Dating Safety Settings. You can re-enable it anytime.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(onClick = onOpenSafetySettings) {
                    Text(strings.datingTabSafety)
                }
            }
        }
        return
    }

    if (likedMeProfiles.isEmpty()) {
        DatingEmptyStateCard(
            title = strings.datingTabLikedMe,
            body = "When other verified 18+ Maharashtra members like your Dating profile, you can Like Back here for an instant Mutual Match."
        )
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(likedMeProfiles, key = { it.userId.ifBlank { it.id } }) { profile ->
            val uid = profile.userId.ifBlank { profile.id }
            Card(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MemberAvatar(
                            displayName = profile.displayName,
                            photoUri = profile.profilePhotoUrl,
                            photoVisible = profile.photoVisible,
                            colorIndex = profile.avatarColorIndex.toInt(),
                            size = 56.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${profile.displayName}, ${profile.age}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (profile.verified) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        Icons.Filled.Verified,
                                        contentDescription = strings.datingVerifiedBadge,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${profile.city.ifBlank { profile.district }}, ${profile.district}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = RelationshipPreference.fromCode(profile.relationshipPreference).label(language.code),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onPass(uid) },
                            enabled = !isBusy,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(strings.datingPassAction)
                        }
                        Button(
                            onClick = { onLikeBack(profile) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("liked_me_like_back_button")
                        ) {
                            Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Like Back")
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DatingPreferencesAndProfileSection(
    ownDatingProfile: DatingProfile?,
    baseProfile: PublicProfile?,
    latestVerification: ProfileVerificationRequest?,
    language: AppLanguage,
    isBusy: Boolean,
    onSaveProfile: (DatingProfileFormInput, Uri?) -> Unit,
    onOpenVerificationDialog: () -> Unit
) {
    val strings = LocalAppStrings.current
    var displayName by remember(ownDatingProfile, baseProfile) {
        mutableStateOf(ownDatingProfile?.displayName ?: baseProfile?.displayName.orEmpty())
    }
    var ageText by remember(ownDatingProfile, baseProfile) {
        mutableStateOf((ownDatingProfile?.age ?: baseProfile?.age ?: 22L).toString())
    }
    var gender by remember(ownDatingProfile, baseProfile) {
        mutableStateOf(GenderOption.fromCode(ownDatingProfile?.gender ?: baseProfile?.gender))
    }
    var district by remember(ownDatingProfile, baseProfile) {
        mutableStateOf(ownDatingProfile?.district?.ifBlank { null } ?: baseProfile?.district?.ifBlank { null } ?: "Pune")
    }
    var city by remember(ownDatingProfile, baseProfile) {
        mutableStateOf(ownDatingProfile?.city?.ifBlank { null } ?: baseProfile?.city?.ifBlank { null } ?: baseProfile?.cityOrVillage.orEmpty())
    }
    var occupation by remember(ownDatingProfile) {
        mutableStateOf(ownDatingProfile?.occupation.orEmpty())
    }
    var bio by remember(ownDatingProfile, baseProfile) {
        mutableStateOf(ownDatingProfile?.bio ?: baseProfile?.bio.orEmpty())
    }
    var selectedInterests by remember(ownDatingProfile) {
        mutableStateOf(ownDatingProfile?.interests?.toSet() ?: setOf("Coffee & Cafes", "Music"))
    }
    var relationshipPref by remember(ownDatingProfile) {
        mutableStateOf(RelationshipPreference.fromCode(ownDatingProfile?.relationshipPreference))
    }
    var preferredGender by remember(ownDatingProfile) {
        mutableStateOf(PreferredGenderOption.fromCode(ownDatingProfile?.preferredGender))
    }
    var ageRange by remember(ownDatingProfile) {
        val min = (ownDatingProfile?.minimumAge ?: 18L).toFloat().coerceIn(18f, 75f)
        val max = (ownDatingProfile?.maximumAge ?: 45L).toFloat().coerceIn(min, 75f)
        mutableStateOf(min..max)
    }
    var maxDistance by remember(ownDatingProfile) {
        mutableStateOf(DistanceFilterOption.fromRadiusKm((ownDatingProfile?.maximumDistance ?: 0L).toInt()))
    }
    var photoVisible by remember(ownDatingProfile, baseProfile) {
        mutableStateOf(ownDatingProfile?.photoVisible ?: baseProfile?.photoVisible ?: true)
    }
    var datingActive by remember(ownDatingProfile) {
        mutableStateOf(ownDatingProfile?.datingActive ?: true)
    }
    var pickedLocalPhoto by remember { mutableStateOf<Uri?>(null) }
    var showDistrictSheet by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) pickedLocalPhoto = uri
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Selfie Verification Status Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.Verified,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.datingVerificationTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                val statusText = when {
                    ownDatingProfile?.verified == true -> "Status: ${strings.datingVerifiedBadge}"
                    latestVerification != null -> "Status: ${VerificationStatus.fromCode(latestVerification.status).label(language.code)}"
                    else -> "Optional badge reviewed manually by Admin. Selfie is permanently deleted after review."
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (ownDatingProfile != null && !ownDatingProfile.verified &&
                    latestVerification?.status != VerificationStatus.PENDING.code
                ) {
                    FilledTonalButton(
                        onClick = onOpenVerificationDialog,
                        modifier = Modifier.testTag("open_selfie_verification_button")
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.datingRequestVerificationBtn)
                    }
                }
            }
        }

        // Photo Picker Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            MemberAvatar(
                displayName = displayName.ifBlank { "S" },
                photoUri = pickedLocalPhoto?.toString() ?: ownDatingProfile?.profilePhotoUrl ?: baseProfile?.photoUri,
                photoVisible = photoVisible,
                colorIndex = (ownDatingProfile?.avatarColorIndex ?: baseProfile?.avatarColorIndex ?: 0L).toInt(),
                size = 72.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("dating_pick_photo_button")
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.changePhoto)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.photoVisibleLabel, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = photoVisible, onCheckedChange = { photoVisible = it })
                }
            }
        }

        OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it.take(40) },
            label = { Text(strings.displayNameLabel) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dating_profile_name_input"),
            shape = RoundedCornerShape(14.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = ageText,
                onValueChange = { ageText = it.filter { ch -> ch.isDigit() }.take(3) },
                label = { Text(strings.ageLabel) },
                singleLine = true,
                modifier = Modifier.weight(0.42f),
                shape = RoundedCornerShape(14.dp)
            )
            OutlinedTextField(
                value = occupation,
                onValueChange = { occupation = it.take(80) },
                label = { Text("Occupation (Optional)") },
                singleLine = true,
                modifier = Modifier.weight(0.58f),
                shape = RoundedCornerShape(14.dp)
            )
        }

        Text(strings.genderLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GenderOption.entries.forEach { g ->
                FilterChip(
                    selected = gender == g,
                    onClick = { gender = g },
                    label = { Text(g.label(language.code)) }
                )
            }
        }

        Text(
            text = strings.stateLockedLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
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
                shape = RoundedCornerShape(14.dp)
            )
            OutlinedButton(onClick = { showDistrictSheet = true }) {
                Text(district.take(16))
            }
        }

        OutlinedTextField(
            value = bio,
            onValueChange = { bio = it.take(400) },
            label = { Text("${strings.bioLabel} (No mobile numbers)") },
            minLines = 3,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dating_profile_bio_input"),
            shape = RoundedCornerShape(14.dp)
        )

        Text("Relationship Preference", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RelationshipPreference.entries.forEach { pref ->
                FilterChip(
                    selected = relationshipPref == pref,
                    onClick = { relationshipPref = pref },
                    label = { Text(pref.label(language.code)) }
                )
            }
        }

        Text("Interests (max 12)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DATING_INTEREST_TAGS.forEach { tag ->
                val chosen = tag in selectedInterests
                FilterChip(
                    selected = chosen,
                    onClick = {
                        selectedInterests = when {
                            chosen -> selectedInterests - tag
                            selectedInterests.size < 12 -> selectedInterests + tag
                            else -> selectedInterests
                        }
                    },
                    label = { Text(tag) }
                )
            }
        }

        Text("Match Preference: Gender", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PreferredGenderOption.entries.forEach { pref ->
                FilterChip(
                    selected = preferredGender == pref,
                    onClick = { preferredGender = pref },
                    label = { Text(pref.label(language.code)) }
                )
            }
        }

        Text(
            text = "Preferred Age Range: ${ageRange.start.roundToInt()} – ${ageRange.endInclusive.roundToInt()} yrs",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        RangeSlider(
            value = ageRange,
            onValueChange = { ageRange = it },
            valueRange = 18f..75f
        )

        Text("Maximum Distance", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DistanceFilterOption.entries.forEach { dist ->
                FilterChip(
                    selected = maxDistance == dist,
                    onClick = { maxDistance = dist },
                    label = { Text(dist.label(language.code)) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.datingPauseProfileLabel, style = MaterialTheme.typography.bodyMedium)
            Switch(checked = datingActive, onCheckedChange = { datingActive = it })
        }

        Button(
            onClick = {
                val parsedAge = ageText.toIntOrNull() ?: 18
                onSaveProfile(
                    DatingProfileFormInput(
                        displayName = displayName,
                        age = parsedAge,
                        gender = gender,
                        city = city.ifBlank { district },
                        district = district,
                        bio = bio,
                        occupation = occupation,
                        interests = selectedInterests.toList(),
                        relationshipPreference = relationshipPref,
                        preferredGender = preferredGender,
                        minimumAge = ageRange.start.roundToInt().coerceIn(18, 95),
                        maximumAge = ageRange.endInclusive.roundToInt().coerceIn(18, 100),
                        maximumDistanceKm = maxDistance.radiusKm,
                        profilePhotoUrl = ownDatingProfile?.profilePhotoUrl ?: baseProfile?.photoUri,
                        photoVisible = photoVisible,
                        datingActive = datingActive,
                        discoveryEnabled = ownDatingProfile?.discoveryEnabled ?: true,
                        allowDatingRequests = ownDatingProfile?.allowDatingRequests ?: true,
                        showIncomingLikesConsent = ownDatingProfile?.showIncomingLikesConsent ?: true
                    ),
                    pickedLocalPhoto
                )
            },
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("save_dating_profile_button")
        ) {
            Text(if (isBusy) strings.saving else strings.saveChanges)
        }
        Spacer(Modifier.height(20.dp))
    }

    if (showDistrictSheet) {
        MaharashtraDistrictPickerSheet(
            selectedDistrict = district,
            onSelect = { district = it },
            onDismiss = { showDistrictSheet = false }
        )
    }
}

@Composable
fun DatingEmptyStateCard(title: String, body: String) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(text = body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
