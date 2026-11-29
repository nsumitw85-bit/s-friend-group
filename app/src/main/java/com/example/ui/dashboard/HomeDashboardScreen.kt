package com.example.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.config.AppLanguage
import com.example.core.config.LocalAppStrings
import com.example.core.firebase.PremiumAccessManager
import com.example.data.model.AdminSettings
import com.example.data.model.PublicProfile
import com.example.ui.components.BrandLogoBadge
import com.example.ui.components.LanguageSelectorRow
import com.example.ui.components.MemberAvatar
import com.example.ui.theme.CoralRose
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WellnessSage

enum class DashboardModuleRoute(val route: String) {
    DISCOVER("module_discover"),
    CHAT("module_chat"),
    DATING("module_dating"),
    MASSAGE("module_massage"),
    PREMIUM("module_premium"),
    PROFILE("tab_profile"),
    NOTIFICATIONS("tab_notifications"),
    SETTINGS("tab_settings"),
    ADMIN("tab_admin")
}

private data class DashboardCardItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val badgeText: String,
    val route: DashboardModuleRoute,
    val testTag: String
)

@Composable
fun HomeDashboardScreen(
    profile: PublicProfile,
    adminSettings: AdminSettings,
    unreadNotifications: Int,
    unreadChatCount: Int = 0,
    selectedLanguage: AppLanguage,
    isDarkTheme: Boolean,
    isAdmin: Boolean,
    onLanguageChange: (AppLanguage) -> Unit,
    onToggleTheme: () -> Unit,
    onNavigate: (DashboardModuleRoute) -> Unit
) {
    val strings = LocalAppStrings.current
    val isPremium by PremiumAccessManager.isPremiumFlow.collectAsStateWithLifecycle()

    val moduleItems = listOf(
        DashboardCardItem(
            title = strings.sectionDiscoverFriends,
            subtitle = strings.sectionDiscoverFriendsSub,
            icon = Icons.Filled.Explore,
            accent = SaffronGold,
            badgeText = strings.phaseLiveBadge,
            route = DashboardModuleRoute.DISCOVER,
            testTag = "dash_card_discover"
        ),
        DashboardCardItem(
            title = strings.sectionPrivateChat,
            subtitle = if (unreadChatCount > 0) "$unreadChatCount ${strings.p6.unreadBadgeSuffix} • ${strings.sectionPrivateChatSub}" else strings.sectionPrivateChatSub,
            icon = Icons.Filled.ChatBubble,
            accent = Color(0xFF5B4B9E),
            badgeText = if (unreadChatCount > 0) "$unreadChatCount ${strings.p6.newBadgeSuffix}" else strings.phaseLiveBadge,
            route = DashboardModuleRoute.CHAT,
            testTag = "dash_card_chat"
        ),
        DashboardCardItem(
            title = strings.sectionDating,
            subtitle = strings.sectionDatingSub,
            icon = Icons.Filled.Favorite,
            accent = CoralRose,
            badgeText = strings.phaseLiveBadge,
            route = DashboardModuleRoute.DATING,
            testTag = "dash_card_dating"
        ),
        DashboardCardItem(
            title = strings.sectionMassageServices,
            subtitle = strings.sectionMassageServicesSub,
            icon = Icons.Filled.Spa,
            accent = WellnessSage,
            badgeText = strings.phaseLiveBadge,
            route = DashboardModuleRoute.MASSAGE,
            testTag = "dash_card_massage"
        ),
        DashboardCardItem(
            title = strings.sectionPremium,
            subtitle = "₹${adminSettings.premiumPriceInr} / ${adminSettings.premiumDurationDays} ${strings.p6.daysUnit}",
            icon = Icons.Filled.WorkspacePremium,
            accent = WarmAmber,
            badgeText = if (isPremium) strings.p6.badgeActive else strings.phaseLiveBadge,
            route = DashboardModuleRoute.PREMIUM,
            testTag = "dash_card_premium"
        ),
        DashboardCardItem(
            title = strings.sectionMyProfile,
            subtitle = strings.sectionMyProfileSub,
            icon = Icons.Filled.Person,
            accent = DeepPlum,
            badgeText = strings.phaseLiveBadge,
            route = DashboardModuleRoute.PROFILE,
            testTag = "dash_card_profile"
        ),
        DashboardCardItem(
            title = strings.sectionNotifications,
            subtitle = if (unreadNotifications > 0) "$unreadNotifications ${strings.p6.newBadgeSuffix}" else strings.sectionNotificationsSub,
            icon = Icons.Filled.Notifications,
            accent = Color(0xFF0F766E),
            badgeText = strings.phaseLiveBadge,
            route = DashboardModuleRoute.NOTIFICATIONS,
            testTag = "dash_card_notifications"
        ),
        DashboardCardItem(
            title = strings.sectionSettings,
            subtitle = strings.sectionSettingsSub,
            icon = Icons.Filled.Settings,
            accent = Color(0xFF475569),
            badgeText = strings.phaseLiveBadge,
            route = DashboardModuleRoute.SETTINGS,
            testTag = "dash_card_settings"
        )
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BrandLogoBadge(size = 42.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.regionBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onNavigate(DashboardModuleRoute.NOTIFICATIONS) },
                        modifier = Modifier.testTag("dashboard_notifications_button")
                    ) {
                        if (unreadNotifications > 0) {
                            BadgedBox(badge = { Badge { Text(unreadNotifications.toString()) } }) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = strings.sectionNotifications
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Notifications,
                                contentDescription = strings.sectionNotifications
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("dashboard_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = strings.themeLabel
                        )
                    }
                }
            }
        }

        // Welcome Hero Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(listOf(DeepPlum, RoyalPlum))
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        MemberAvatar(
                            displayName = profile.displayName,
                            photoUri = profile.photoUri,
                            photoVisible = profile.photoVisible,
                            colorIndex = profile.avatarColorIndex.toInt(),
                            size = 58.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.dashboardGreeting}, ${profile.displayName}",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = WarmAmber,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${profile.cityOrVillage}, ${profile.district} • ${profile.age} yrs",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isPremium) WarmAmber else Color.White.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = if (isPremium) {
                                        String.format(java.util.Locale.getDefault(), strings.p6.heroPremiumRemaining, PremiumAccessManager.remainingDays())
                                    } else {
                                        "${strings.p6.heroFreeMember} • ₹${adminSettings.premiumPriceInr} / ${adminSettings.premiumDurationDays} ${strings.p6.daysUnit}"
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPremium) DeepPlum else Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Language Quick Switcher
        item {
            LanguageSelectorRow(
                selected = selectedLanguage,
                onSelect = onLanguageChange
            )
        }

        // Admin Portal Banner (Visible ONLY to authorized admin)
        if (isAdmin) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dash_card_admin")
                        .clickable { onNavigate(DashboardModuleRoute.ADMIN) },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = Color.White
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.adminPortalTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = strings.adminPortalSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }

        // 8 Main Sections in a clean 2-column grid layout
        val rows = moduleItems.chunked(2)
        items(rows.size) { rowIndex ->
            val pair = rows[rowIndex]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { item ->
                    DashboardModuleCard(
                        item = item,
                        onClick = { onNavigate(item.route) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun DashboardModuleCard(
    item: DashboardCardItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(148.dp)
            .testTag(item.testTag)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = item.accent.copy(alpha = 0.14f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
                            tint = item.accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = item.badgeText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
