package com.example.features.massage.provider

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.config.LocalAppStrings
import com.example.features.massage.components.ProviderVerifiedChip
import com.example.features.massage.models.MassageBookingModel
import com.example.features.massage.models.MassageBookingStatus
import com.example.features.massage.models.MassageCategoryModel
import com.example.features.massage.models.MassagePaymentHistoryModel
import com.example.features.massage.models.MassageProviderApplication
import com.example.features.massage.models.MassageProviderAvailability
import com.example.features.massage.models.MassageProviderDocument
import com.example.features.massage.models.MassageProviderModel
import com.example.features.massage.models.MassageReviewModel
import com.example.features.massage.models.MassageSafetyReportModel
import com.example.features.massage.models.MassageServiceModel
import com.example.features.massage.reviews.MassageReviewsSection
import com.example.ui.theme.WellnessSage

/**
 * Full 15-section Provider Dashboard:
 * Overview, Edit Profile, Manage Services, Manage Prices, Manage Service Areas,
 * Manage Availability, New Booking Requests, Confirmed, Completed, Cancelled,
 * Earnings Summary, Payment History, Customer Reviews, Customer Complaints, Verification Status.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderDashboardScreen(
    provider: MassageProviderModel?,
    application: MassageProviderApplication?,
    documents: List<MassageProviderDocument>,
    categories: List<MassageCategoryModel>,
    ownServices: List<MassageServiceModel>,
    availability: MassageProviderAvailability?,
    providerBookings: List<MassageBookingModel>,
    paymentHistory: List<MassagePaymentHistoryModel>,
    reviews: List<MassageReviewModel>,
    complaints: List<MassageSafetyReportModel>,
    busy: Boolean,
    onBack: () -> Unit,
    onOpenRegistration: () -> Unit,
    onUploadPhoto: (Uri, (String) -> Unit) -> Unit,
    onSaveProfile: (String, String, String, String, String, String, String, Int, String) -> Unit,
    onSaveService: (String?, String, String, String, String, Int, Int, String, String, Boolean) -> Unit,
    onDeleteService: (String) -> Unit,
    onSaveAvailability: (List<String>, List<String>, List<String>, Int, Boolean) -> Unit,
    onAcceptBooking: (MassageBookingModel) -> Unit,
    onRejectBooking: (MassageBookingModel, String) -> Unit,
    onSuggestAlternativeTime: (MassageBookingModel, String, String, String) -> Unit,
    onMarkStarted: (MassageBookingModel) -> Unit,
    onMarkCompleted: (MassageBookingModel) -> Unit,
    onReportCustomer: (MassageBookingModel, String, String) -> Unit,
    onBlockCustomer: (MassageBookingModel) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val p8 = strings.p8
    var selectedTab by remember { mutableIntStateOf(0) }

    val tabs = listOf(
        p8.providerOverviewTab,
        p8.providerEditProfileTab,
        p8.providerManageServicesTab,
        p8.providerManagePricesTab,
        p8.providerServiceAreasTab,
        p8.providerAvailabilityTab,
        p8.providerNewRequestsTab,
        p8.providerConfirmedTab,
        p8.providerCompletedTab,
        p8.providerCancelledTab,
        p8.providerEarningsTab,
        p8.providerPaymentHistoryTab,
        p8.providerReviewsTab,
        p8.providerComplaintsTab,
        p8.providerStatusTab
    )

    val newRequests = remember(providerBookings) {
        providerBookings.filter {
            it.bookingStatus == MassageBookingStatus.REQUESTED.code ||
                it.bookingStatus == MassageBookingStatus.AWAITING_PROVIDER_CONFIRMATION.code
        }
    }
    val confirmedBookings = remember(providerBookings) {
        providerBookings.filter {
            it.bookingStatus in setOf(
                MassageBookingStatus.CONFIRMED.code,
                MassageBookingStatus.PAYMENT_PENDING.code,
                MassageBookingStatus.PAID.code,
                MassageBookingStatus.IN_PROGRESS.code
            )
        }
    }
    val completedBookings = remember(providerBookings) {
        providerBookings.filter { it.bookingStatus == MassageBookingStatus.COMPLETED.code }
    }
    val cancelledBookings = remember(providerBookings) {
        providerBookings.filter {
            it.bookingStatus in setOf(
                MassageBookingStatus.CANCELLED.code,
                MassageBookingStatus.REJECTED.code,
                MassageBookingStatus.REFUND_REQUESTED.code,
                MassageBookingStatus.REFUNDED.code
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(p8.providerDashboardTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("provider_dashboard_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = { Text(label) },
                        modifier = Modifier.testTag("provider_dash_tab_$idx")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                item {
                    if (provider == null && selectedTab != 14) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(p8.providerUnverifiedWarning, style = MaterialTheme.typography.bodyMedium)
                            Button(onClick = onOpenRegistration, modifier = Modifier.fillMaxWidth()) {
                                Text(p8.becomeProviderBtn)
                            }
                        }
                    } else {
                        when (selectedTab) {
                            0 -> provider?.let { prov ->
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(prov.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                ProviderVerifiedChip(
                                                    providerId = prov.providerId,
                                                    verified = prov.verificationStatus == "VERIFIED" || prov.verificationStatus == "APPROVED"
                                                )
                                            }
                                            Text("${prov.serviceArea}, ${prov.city}, ${prov.district}", style = MaterialTheme.typography.bodySmall)
                                            Text("Services: ${ownServices.size} • New Requests: ${newRequests.size} • Completed: ${completedBookings.size}", fontWeight = FontWeight.SemiBold, color = WellnessSage)
                                        }
                                    }
                                    ProviderEarningsContent(providerBookings = providerBookings, paymentHistory = paymentHistory)
                                }
                            }
                            1, 4 -> provider?.let { prov ->
                                ProviderProfileEditContent(
                                    provider = prov,
                                    busy = busy,
                                    onUploadPhoto = onUploadPhoto,
                                    onSaveProfile = onSaveProfile
                                )
                            }
                            2, 3 -> provider?.let { prov ->
                                ProviderServicesContent(
                                    provider = prov,
                                    categories = categories,
                                    services = ownServices,
                                    busy = busy,
                                    onSaveService = onSaveService,
                                    onDeleteService = onDeleteService
                                )
                            }
                            5 -> ProviderAvailabilityContent(
                                availability = availability,
                                busy = busy,
                                onSaveAvailability = onSaveAvailability
                            )
                            6 -> ProviderBookingRequestsContent(
                                bookings = newRequests,
                                emptyMessage = "No new booking requests.",
                                busy = busy,
                                onAccept = onAcceptBooking,
                                onReject = onRejectBooking,
                                onSuggestAlternativeTime = onSuggestAlternativeTime,
                                onMarkStarted = onMarkStarted,
                                onMarkCompleted = onMarkCompleted,
                                onReportCustomer = onReportCustomer,
                                onBlockCustomer = onBlockCustomer
                            )
                            7 -> ProviderBookingRequestsContent(
                                bookings = confirmedBookings,
                                emptyMessage = "No upcoming/confirmed bookings.",
                                busy = busy,
                                onAccept = onAcceptBooking,
                                onReject = onRejectBooking,
                                onSuggestAlternativeTime = onSuggestAlternativeTime,
                                onMarkStarted = onMarkStarted,
                                onMarkCompleted = onMarkCompleted,
                                onReportCustomer = onReportCustomer,
                                onBlockCustomer = onBlockCustomer
                            )
                            8 -> ProviderBookingRequestsContent(
                                bookings = completedBookings,
                                emptyMessage = "No completed sessions yet.",
                                busy = busy,
                                onAccept = onAcceptBooking,
                                onReject = onRejectBooking,
                                onSuggestAlternativeTime = onSuggestAlternativeTime,
                                onMarkStarted = onMarkStarted,
                                onMarkCompleted = onMarkCompleted,
                                onReportCustomer = onReportCustomer,
                                onBlockCustomer = onBlockCustomer
                            )
                            9 -> ProviderBookingRequestsContent(
                                bookings = cancelledBookings,
                                emptyMessage = "No cancelled or rejected bookings.",
                                busy = busy,
                                onAccept = onAcceptBooking,
                                onReject = onRejectBooking,
                                onSuggestAlternativeTime = onSuggestAlternativeTime,
                                onMarkStarted = onMarkStarted,
                                onMarkCompleted = onMarkCompleted,
                                onReportCustomer = onReportCustomer,
                                onBlockCustomer = onBlockCustomer
                            )
                            10 -> ProviderEarningsContent(providerBookings = providerBookings, paymentHistory = paymentHistory, showPaymentHistoryOnly = false)
                            11 -> ProviderEarningsContent(providerBookings = providerBookings, paymentHistory = paymentHistory, showPaymentHistoryOnly = true)
                            12 -> Column(modifier = Modifier.padding(16.dp)) {
                                MassageReviewsSection(reviews = reviews, currentUid = provider?.userId.orEmpty())
                            }
                            13 -> Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${p8.providerComplaintsTab} (${complaints.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (complaints.isEmpty()) {
                                    Text("No complaints recorded.", style = MaterialTheme.typography.bodySmall)
                                } else {
                                    complaints.forEach { rep ->
                                        Card(shape = RoundedCornerShape(14.dp)) {
                                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                                Text("${rep.reason} • ${rep.status}", fontWeight = FontWeight.Bold)
                                                Text(rep.details, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                            }
                            else -> ProviderVerificationStatusContent(
                                provider = provider,
                                application = application,
                                documents = documents,
                                onEditOrResubmit = onOpenRegistration
                            )
                        }
                    }
                }
            }
        }
    }
}
