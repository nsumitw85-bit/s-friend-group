package com.example.ui.premium

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.config.LocalAppStrings
import com.example.core.firebase.PremiumAccessManager
import com.example.data.model.AdminSettings
import com.example.data.model.PremiumFeatureId
import com.example.data.model.PublicProfile
import com.example.ui.components.MemberAvatar
import com.example.ui.theme.CoralRose
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhoLikedMeScreen(
    adminSettings: AdminSettings,
    viewModel: PremiumViewModel,
    onUpgradeToPremium: () -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenDating: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isPremium by viewModel.isPremiumState.collectAsStateWithLifecycle()
    val likes by viewModel.whoLikedMeState.collectAsStateWithLifecycle()
    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    BackHandler(onBack = onBack)

    // Strict defense-in-depth lock check at entry
    if (!isPremium || !PremiumAccessManager.checkFeatureAccess(PremiumFeatureId.WHO_LIKED_ME.id)) {
        PremiumLockedScreen(
            featureId = PremiumFeatureId.WHO_LIKED_ME,
            adminSettings = adminSettings,
            onUpgradeToPremium = onUpgradeToPremium,
            onNotNow = onBack
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.whoLikedMeTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("who_liked_me_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = strings.whoLikedMeSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (likes.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = CoralRose,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = strings.p6.noLikesYetTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.p6.noLikesYetBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(likes, key = { it.likeId }) { item ->
                    val p: PublicProfile = item.likerProfile
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("who_liked_me_card_${p.userId}"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MemberAvatar(
                                displayName = p.displayName,
                                photoUri = p.photoUri,
                                photoVisible = p.photoVisible,
                                colorIndex = p.avatarColorIndex.toInt(),
                                size = 54.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${p.displayName}, ${p.age}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (p.premiumActive) {
                                        PremiumBadgeChip(compact = true)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${p.cityOrVillage.ifBlank { p.district }}, ${p.district}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                item.likedAt?.toDate()?.let {
                                    Text(
                                        text = "${item.source} • ${dateFormat.format(it)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            TextButton(
                                onClick = {
                                    if (item.source.contains("DATING", ignoreCase = true)) {
                                        onOpenDating()
                                    } else {
                                        onOpenDiscover()
                                    }
                                }
                            ) {
                                Text(strings.p6.openLabel)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileVisitorsScreen(
    adminSettings: AdminSettings,
    viewModel: PremiumViewModel,
    onUpgradeToPremium: () -> Unit,
    onOpenDiscover: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isPremium by viewModel.isPremiumState.collectAsStateWithLifecycle()
    val visitors by viewModel.profileVisitorsState.collectAsStateWithLifecycle()
    val dateFormat = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    BackHandler(onBack = onBack)

    // Strict defense-in-depth lock check at entry
    if (!isPremium || !PremiumAccessManager.checkFeatureAccess(PremiumFeatureId.PROFILE_VISITORS.id)) {
        PremiumLockedScreen(
            featureId = PremiumFeatureId.PROFILE_VISITORS,
            adminSettings = adminSettings,
            onUpgradeToPremium = onUpgradeToPremium,
            onNotNow = onBack
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.profileVisitorsTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("profile_visitors_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = strings.profileVisitorsSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (visitors.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = strings.p6.noVisitorsYetTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.p6.noVisitorsYetBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(visitors, key = { it.id.ifBlank { it.visitId } }) { visitor ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("visitor_card_${visitor.visitorUid}"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MemberAvatar(
                                displayName = visitor.visitorDisplayName,
                                photoUri = visitor.visitorPhotoUrl.takeIf { it.isNotBlank() },
                                photoVisible = visitor.visitorPhotoUrl.isNotBlank(),
                                colorIndex = visitor.visitorUid.hashCode().and(0x7fffffff) % 8,
                                size = 50.dp
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "${visitor.visitorDisplayName}, ${visitor.visitorAge}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (visitor.visitorPremium) {
                                        PremiumBadgeChip(compact = true)
                                    }
                                }
                                Text(
                                    text = "${visitor.visitorCity}, ${visitor.visitorDistrict}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                visitor.visitedAt?.toDate()?.let {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = "${strings.p6.visitedPrefix} ${dateFormat.format(it)}",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                            TextButton(onClick = onOpenDiscover) {
                                Text(strings.p6.discoverLabel)
                            }
                        }
                    }
                }
            }
        }
    }
}
