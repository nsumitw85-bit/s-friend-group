package com.example.features.massage.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.config.LocalAppStrings
import com.example.features.massage.components.MassagePrivacyGuardChip
import com.example.features.massage.components.MassageServiceCard
import com.example.features.massage.components.ProviderVerifiedChip
import com.example.features.massage.models.MassageProviderModel
import com.example.features.massage.models.MassageReviewModel
import com.example.features.massage.models.MassageServiceModel
import com.example.features.massage.reviews.MassageReviewsSection
import com.example.ui.theme.CoralRose
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WellnessSage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MassageProviderProfileScreen(
    provider: MassageProviderModel,
    providerServices: List<MassageServiceModel>,
    reviews: List<MassageReviewModel>,
    currentUid: String,
    onBack: () -> Unit,
    onSelectService: (MassageServiceModel) -> Unit,
    onReportProvider: (reason: String, details: String) -> Unit,
    onBlockProvider: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val p8 = strings.p8
    var showReportDialog by remember { mutableStateOf(false) }
    var reportReason by remember { mutableStateOf("") }
    var reportDetails by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(provider.displayName, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("massage_provider_profile_back")) {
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (provider.photoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = provider.photoUrl,
                                    contentDescription = provider.displayName,
                                    modifier = Modifier.size(64.dp).clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Surface(shape = CircleShape, color = WellnessSage.copy(alpha = 0.16f), modifier = Modifier.size(64.dp)) {
                                    Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.padding(16.dp), tint = WellnessSage)
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(provider.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${provider.serviceArea}, ${provider.city}, ${provider.district}", style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.size(4.dp))
                                ProviderVerifiedChip(
                                    providerId = provider.providerId,
                                    verified = provider.verificationStatus == "VERIFIED" || provider.verificationStatus == "APPROVED"
                                )
                            }
                        }
                        if (provider.qualifications.isNotBlank()) {
                            Text("${p8.providerQualificationsLabel}: ${provider.qualifications}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                        Text("${provider.experienceYears} yrs exp • Starting ₹${provider.startingFeeInr}", style = MaterialTheme.typography.labelLarge, color = WellnessSage)
                        if (provider.reviewCount > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${provider.ratingAverage}/5 (${provider.reviewCount})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (provider.bio.isNotBlank()) {
                            Text(provider.bio, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            item { MassagePrivacyGuardChip() }

            item {
                Text(p8.providerServicesOfferedLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            if (providerServices.isEmpty()) {
                item { Text(p8.noServicesFoundLabel, style = MaterialTheme.typography.bodySmall) }
            } else {
                items(providerServices, key = { it.serviceId }) { service ->
                    MassageServiceCard(service = service, onClick = { onSelectService(service) })
                }
            }

            item {
                MassageReviewsSection(reviews = reviews, currentUid = currentUid)
            }

            if (provider.userId != currentUid) {
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { showReportDialog = true },
                            modifier = Modifier.weight(1f).testTag("report_provider_btn")
                        ) {
                            Icon(Icons.Filled.Flag, contentDescription = null, tint = CoralRose, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(p8.reportProviderBtn, color = CoralRose)
                        }
                        OutlinedButton(
                            onClick = onBlockProvider,
                            modifier = Modifier.weight(1f).testTag("block_provider_btn")
                        ) {
                            Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(p8.blockProviderBtn)
                        }
                    }
                }
            }
        }
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text(p8.reportProviderBtn, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = reportReason,
                        onValueChange = { reportReason = it.take(120) },
                        label = { Text("Reason") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reportDetails,
                        onValueChange = { reportDetails = it.take(400) },
                        label = { Text("Details") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReportProvider(reportReason, reportDetails)
                        showReportDialog = false
                    },
                    enabled = reportReason.trim().length >= 3
                ) { Text(p8.reportProviderBtn) }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}
