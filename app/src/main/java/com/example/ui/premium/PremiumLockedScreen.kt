package com.example.ui.premium

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.config.AppStrings
import com.example.core.config.LocalAppStrings
import com.example.data.model.AdminSettings
import com.example.data.model.PremiumFeatureId
import com.example.ui.theme.WarmAmber

data class PremiumFeatureMeta(
    val featureId: PremiumFeatureId,
    val title: String,
    val description: String,
    val icon: ImageVector
)

fun premiumFeatureCatalog(strings: AppStrings): List<PremiumFeatureMeta> = listOf(
    PremiumFeatureMeta(
        featureId = PremiumFeatureId.PREMIUM_BADGE,
        title = strings.p6.featBadgeTitle,
        description = strings.p6.featBadgeDesc,
        icon = Icons.Filled.WorkspacePremium
    ),
    PremiumFeatureMeta(
        featureId = PremiumFeatureId.WHO_LIKED_ME,
        title = strings.p6.featWhoLikedMeTitle,
        description = strings.p6.featWhoLikedMeDesc,
        icon = Icons.Filled.Favorite
    ),
    PremiumFeatureMeta(
        featureId = PremiumFeatureId.ADVANCED_FRIEND_SEARCH,
        title = strings.p6.featAdvFriendSearchTitle,
        description = strings.p6.featAdvFriendSearchDesc,
        icon = Icons.Filled.FilterList
    ),
    PremiumFeatureMeta(
        featureId = PremiumFeatureId.ADVANCED_DATING_FILTERS,
        title = strings.p6.featAdvDatingFiltersTitle,
        description = strings.p6.featAdvDatingFiltersDesc,
        icon = Icons.Filled.Tune
    ),
    PremiumFeatureMeta(
        featureId = PremiumFeatureId.PROFILE_VISITORS,
        title = strings.p6.featVisitorsTitle,
        description = strings.p6.featVisitorsDesc,
        icon = Icons.Filled.Visibility
    ),
    PremiumFeatureMeta(
        featureId = PremiumFeatureId.PRIORITY_DISCOVERY,
        title = strings.p6.featPriorityTitle,
        description = strings.p6.featPriorityDesc,
        icon = Icons.Filled.Bolt
    ),
    PremiumFeatureMeta(
        featureId = PremiumFeatureId.ADDITIONAL_PHOTOS,
        title = strings.p6.featAdditionalPhotosTitle,
        description = strings.p6.featAdditionalPhotosDesc,
        icon = Icons.Filled.PhotoLibrary
    ),
    PremiumFeatureMeta(
        featureId = PremiumFeatureId.PROFILE_CUSTOMIZATION,
        title = strings.p6.featCustomizationTitle,
        description = strings.p6.featCustomizationDesc,
        icon = Icons.Filled.Palette
    ),
    PremiumFeatureMeta(
        featureId = PremiumFeatureId.CONTACT_SHARING_REQUEST,
        title = strings.p6.featContactShareTitle,
        description = strings.p6.featContactShareDesc,
        icon = Icons.Filled.ContactPhone
    ),
    PremiumFeatureMeta(
        featureId = PremiumFeatureId.PREMIUM_SUPPORT,
        title = strings.p6.featSupportTitle,
        description = strings.p6.featSupportDesc,
        icon = Icons.Filled.SupportAgent
    )
)

fun metaForFeature(featureId: PremiumFeatureId, strings: AppStrings): PremiumFeatureMeta =
    premiumFeatureCatalog(strings).first { it.featureId == featureId }

@Composable
fun PremiumBadgeChip(
    label: String = "Premium",
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = WarmAmber.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 10.dp,
                vertical = if (compact) 2.dp else 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.WorkspacePremium,
                contentDescription = label,
                tint = WarmAmber,
                modifier = Modifier.size(if (compact) 13.dp else 15.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumLockedScreen(
    featureId: PremiumFeatureId,
    adminSettings: AdminSettings,
    onUpgradeToPremium: () -> Unit,
    onNotNow: () -> Unit
) {
    val strings = LocalAppStrings.current
    val feature = metaForFeature(featureId, strings)
    val allBenefits = premiumFeatureCatalog(strings)
    val priceInr = adminSettings.premiumPriceInr.takeIf { it > 0L } ?: 199L
    val days = adminSettings.premiumDurationDays.takeIf { it > 0L } ?: 30L

    BackHandler(onBack = onNotNow)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.premiumLockedTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onNotNow,
                        modifier = Modifier.testTag("premium_locked_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.back
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = WarmAmber.copy(alpha = 0.22f),
                            modifier = Modifier.size(68.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = feature.icon,
                                    contentDescription = feature.title,
                                    tint = WarmAmber,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = strings.premiumLockedTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = feature.title,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = strings.premiumLockedMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = WarmAmber
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${strings.premiumPlanName} • ₹$priceInr / $days ${strings.p6.daysUnit}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onUpgradeToPremium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("premium_locked_upgrade_btn"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarmAmber,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(Icons.Filled.WorkspacePremium, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${strings.premiumUpgradeBtn} • ₹$priceInr / $days ${strings.p6.daysUnit}",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onNotNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("premium_locked_not_now_btn"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(strings.notNowBtn)
                    }
                }
            }

            item {
                Text(
                    text = strings.premiumBenefitsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(allBenefits, key = { it.featureId.id }) { item ->
                val isHighlighted = item.featureId == featureId
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isHighlighted) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = if (isHighlighted) WarmAmber else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PremiumLockedDialog(
    featureId: PremiumFeatureId,
    adminSettings: AdminSettings,
    onUpgradeToPremium: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val meta = metaForFeature(featureId, strings)
    val priceInr = adminSettings.premiumPriceInr.takeIf { it > 0L } ?: 199L
    val days = adminSettings.premiumDurationDays.takeIf { it > 0L } ?: 30L
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = WarmAmber
            )
        },
        title = {
            Text(
                text = meta.title,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.premiumLockedMessage,
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = "${strings.premiumPlanName} • ₹$priceInr / $days ${strings.p6.daysUnit}",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onUpgradeToPremium,
                modifier = Modifier.testTag("premium_dialog_upgrade_btn")
            ) {
                Text(strings.premiumUpgradeBtn)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("premium_dialog_not_now_btn")
            ) {
                Text(strings.notNowBtn)
            }
        }
    )
}
