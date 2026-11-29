package com.example.features.massage.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.config.LocalAppStrings
import com.example.features.massage.components.ProviderVerifiedChip
import com.example.features.massage.models.MassageProviderModel
import com.example.features.massage.models.MassageReviewModel
import com.example.features.massage.models.MassageServiceModel
import com.example.features.massage.reviews.MassageReviewsSection
import com.example.ui.theme.WellnessSage

/**
 * Full Service Details Screen displaying:
 * Service ID, Name, Category, Description, Duration, Price, Provider info, Verification badge,
 * Service Area, Available Booking Slots, Cancellation Policy, Safety Info, Customer Reviews, and Book button.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MassageServiceDetailsScreen(
    service: MassageServiceModel,
    provider: MassageProviderModel?,
    availableSlots: List<String>,
    reviews: List<MassageReviewModel>,
    currentUid: String,
    onBack: () -> Unit,
    onOpenProviderProfile: (MassageProviderModel) -> Unit,
    onBookService: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val p8 = strings.p8

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(p8.serviceDetailsTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("massage_service_details_back")) {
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = service.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(shape = RoundedCornerShape(50), color = WellnessSage.copy(alpha = 0.16f)) {
                                Text(
                                    text = "₹${service.priceInr}",
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = WellnessSage
                                )
                            }
                        }
                        Text(
                            text = "ID: ${service.serviceId} • ${service.categoryName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(4.dp))
                            Text("${service.durationMinutes} ${p8.durationMinutesSuffix}", style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.width(12.dp))
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${p8.serviceAreaLabel}: ${service.serviceArea}, ${service.city}, ${service.district}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(service.description, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (provider != null) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenProviderProfile(provider) },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(provider.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                ProviderVerifiedChip(
                                    providerId = provider.providerId,
                                    verified = provider.verificationStatus == "VERIFIED" || provider.verificationStatus == "APPROVED"
                                )
                            }
                            Text(
                                text = "${provider.qualifications.ifBlank { "Certified Wellness Practitioner" }} • ${provider.experienceYears} yrs exp",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${p8.viewServiceDetailsBtn} →",
                                style = MaterialTheme.typography.labelMedium,
                                color = WellnessSage,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(p8.availableSlotsTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            availableSlots.forEach { slot ->
                                AssistChip(onClick = onBookService, label = { Text(slot) })
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = WellnessSage)
                            Spacer(Modifier.width(6.dp))
                            Text(p8.cancellationPolicyTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(service.cancellationPolicy, style = MaterialTheme.typography.bodySmall)
                        Text(p8.safetyInfoTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(service.safetyInfo, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            item {
                MassageReviewsSection(reviews = reviews, currentUid = currentUid)
            }

            item {
                Button(
                    onClick = onBookService,
                    colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("book_service_cta_btn")
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("${p8.bookThisServiceBtn} • ₹${service.priceInr}")
                }
            }
        }
    }
}
