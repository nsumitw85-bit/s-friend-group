package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.config.AppConstants
import com.example.core.config.LocalAppStrings
import com.example.data.model.AdminSettings
import com.example.data.model.PublicProfile
import com.example.ui.dashboard.DashboardModuleRoute
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WellnessSage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModuleDetailScreen(
    module: DashboardModuleRoute,
    profile: PublicProfile,
    adminSettings: AdminSettings,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val title = when (module) {
        DashboardModuleRoute.DISCOVER -> strings.sectionDiscoverFriends
        DashboardModuleRoute.CHAT -> strings.sectionPrivateChat
        DashboardModuleRoute.DATING -> strings.sectionDating
        DashboardModuleRoute.MASSAGE -> "${AppConstants.APP_NAME} – Massage Services"
        DashboardModuleRoute.PREMIUM -> strings.sectionPremium
        else -> strings.appName
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("module_back_button")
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
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (module) {
                DashboardModuleRoute.DISCOVER -> {
                    item {
                        StatusHeaderCard(
                            badge = "Phase 3–4 Roadmap",
                            heading = "Maharashtra-Only Friend Discovery",
                            description = "Your active district is ${profile.district}, ${profile.state}. Location discovery is currently ${if (profile.locationDiscoveryEnabled) "ENABLED" else "PAUSED"}."
                        )
                    }
                    item {
                        BulletFeatureCard(
                            title = "Architecture Ready in Firestore",
                            points = listOf(
                                "All 36 Maharashtra districts indexed with strict state == 'Maharashtra' security rules.",
                                "Approximate distance & city-level display only — exact GPS coordinates are never exposed.",
                                "Filter by nearby members, same city, same district, or across Maharashtra (Phase 3–4)."
                            )
                        )
                    }
                }

                DashboardModuleRoute.CHAT -> {
                    item {
                        StatusHeaderCard(
                            badge = "Phase 4 Roadmap",
                            heading = "Number-Free Real-Time Private Chat",
                            description = "Free members can message privately using internal user IDs without ever exposing mobile numbers or addresses."
                        )
                    }
                    item {
                        BulletFeatureCard(
                            title = "Built-In Safety & Privacy Rules",
                            points = listOf(
                                "Zero mobile numbers displayed inside chat threads.",
                                "Strict participant-only Firestore conversation rules.",
                                "Supports text, emoji, consented photos, delivery/read receipts, delete own messages, block & report."
                            )
                        )
                    }
                }

                DashboardModuleRoute.DATING -> {
                    item {
                        StatusHeaderCard(
                            badge = "Phase 5 Roadmap",
                            heading = "Mutual-Consent Adult (18+) Dating",
                            description = "Separate from Massage Services. Matches require mutual interest, and meeting invitations require recipient acceptance."
                        )
                    }
                    item {
                        BulletFeatureCard(
                            title = "Dating Safety Guarantees",
                            points = listOf(
                                "Filters for age range (18+), gender preference, Maharashtra district, city, distance & intent.",
                                "Proposed meeting date, time & public venue invitations with safety reminder before confirmation.",
                                "Contact details & exact locations remain locked unless both members explicitly consent."
                            )
                        )
                    }
                }

                DashboardModuleRoute.MASSAGE -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column {
                                Image(
                                    painter = painterResource(id = R.drawable.img_massage_wellness_1795793979132),
                                    contentDescription = "Professional Wellness Massage Services",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = WellnessSage.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = "Independent Wellness Module • Phase 7",
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WellnessSage,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "S Friend Group – Massage Services",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Completely separated from Friendship & Dating. All therapists undergo identity & professional qualification verification before accepting bookings.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "7 Official Wellness Service Categories",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    items(AppConstants.MASSAGE_SERVICE_CATEGORIES) { category ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Spa,
                                    contentDescription = null,
                                    tint = WellnessSage,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
                            )
                        ) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Filled.Security,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Strict Professional Code of Conduct",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Zero tolerance for sexual services, harassment, exploitation, or non-consensual conduct. All four legitimate professional booking combinations (male/female customers with male/female verified providers) are supported.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                DashboardModuleRoute.PREMIUM -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.WorkspacePremium,
                                        contentDescription = null,
                                        tint = WarmAmber,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = "₹${adminSettings.premiumPriceInr} / ${adminSettings.premiumDurationDays} Days",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Live pricing synced from Firestore Admin Settings (${adminSettings.phonePeDisplayLabel}).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = adminSettings.phonePeQrNote,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        BulletFeatureCard(
                            title = "Premium Benefits & Strict Privacy Rule",
                            points = listOf(
                                "Premium profile badge, enhanced discovery, advanced filters, and priority visibility.",
                                "Request mutual-consent contact or address sharing — NEVER grants automatic access to private info.",
                                "Manual UTR/Transaction ID verification by Admin (${AppConstants.ADMIN_NAME}) before 30-day activation (Phase 6)."
                            )
                        )
                    }
                }

                else -> Unit
            }
        }
    }
}

@Composable
private fun StatusHeaderCard(badge: String, heading: String, description: String) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = heading,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BulletFeatureCard(title: String, points: List<String>) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            points.forEach { point ->
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp).padding(top = 2.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = point,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
