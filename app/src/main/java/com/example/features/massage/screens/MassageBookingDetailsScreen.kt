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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.config.LocalAppStrings
import com.example.features.massage.booking.BookingAvailabilityManager
import com.example.features.massage.components.BookingStatusBadge
import com.example.features.massage.models.MassageBookingModel
import com.example.features.massage.models.MassageBookingPaymentStatus
import com.example.features.massage.models.MassageBookingStatus
import com.example.features.massage.payment.MassageRefundManager
import com.example.features.massage.safety.MassageConsentManager
import com.example.ui.theme.CoralRose
import com.example.ui.theme.WellnessSage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MassageBookingDetailsScreen(
    booking: MassageBookingModel,
    busy: Boolean,
    onBack: () -> Unit,
    onProceedToPayment: () -> Unit,
    onCancelBooking: (String) -> Unit,
    onRescheduleBooking: (String, String, String) -> Unit,
    onRequestRefund: (String) -> Unit,
    onWriteReview: () -> Unit,
    onReportProvider: (String, String) -> Unit,
    onBlockProvider: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val p8 = strings.p8

    var showCancelDialog by remember { mutableStateOf(false) }
    var cancelReason by remember { mutableStateOf("") }

    var showRescheduleDialog by remember { mutableStateOf(false) }
    var resDate by remember { mutableStateOf(booking.bookingDate) }
    var resTime by remember { mutableStateOf(booking.bookingTime) }
    var resNote by remember { mutableStateOf("") }

    var showRefundDialog by remember { mutableStateOf(false) }
    var refundReason by remember { mutableStateOf("") }

    var showReportDialog by remember { mutableStateOf(false) }
    var reportReason by remember { mutableStateOf("") }
    var reportDetails by remember { mutableStateOf("") }

    val status = MassageBookingStatus.fromCode(booking.bookingStatus)
    val payStatus = MassageBookingPaymentStatus.fromCode(booking.paymentStatus)
    val canPay = status in setOf(
        MassageBookingStatus.CONFIRMED,
        MassageBookingStatus.AWAITING_PROVIDER_CONFIRMATION,
        MassageBookingStatus.REQUESTED
    ) && payStatus != MassageBookingPaymentStatus.PAID && payStatus != MassageBookingPaymentStatus.SUBMITTED
    val canCancel = status in setOf(
        MassageBookingStatus.REQUESTED,
        MassageBookingStatus.AWAITING_PROVIDER_CONFIRMATION,
        MassageBookingStatus.CONFIRMED,
        MassageBookingStatus.PAYMENT_PENDING
    )
    val canRefund = MassageRefundManager.isBookingEligibleForRefundRequest(booking)
    val canReview = status == MassageBookingStatus.COMPLETED && !booking.reviewSubmitted
    val revealLocation = MassageConsentManager.canRevealConfirmedVenueDetails(booking.bookingStatus, booking.consentAccepted)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(p8.bookingDetailsTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("booking_details_back")) {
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
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        BookingStatusBadge(statusCode = booking.bookingStatus)
                        Text(booking.serviceName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${p8.bookingIdLabel}: ${booking.bookingId}", style = MaterialTheme.typography.labelSmall)
                        Text("${booking.providerName} • ${booking.categoryName}", style = MaterialTheme.typography.bodyMedium)
                        Text("${p8.bookingDateTimeLabel}: ${booking.bookingDate} • ${booking.bookingTime} (${booking.durationMinutes} ${p8.durationMinutesSuffix})")
                        Text("${p8.servicePriceLabel}: ₹${booking.servicePriceInr} • ${p8.paymentStatusLabel}: ${booking.paymentStatus}", fontWeight = FontWeight.Bold, color = WellnessSage)
                        if (booking.suggestedDate.isNotBlank() && booking.suggestedTime.isNotBlank()) {
                            Text(
                                text = "Provider suggested time: ${booking.suggestedDate} • ${booking.suggestedTime} (${booking.rescheduleNote})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (booking.cancellationReason.isNotBlank()) {
                            Text("Note: ${booking.cancellationReason}", style = MaterialTheme.typography.bodySmall, color = CoralRose)
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = WellnessSage)
                            Spacer(Modifier.width(6.dp))
                            Text(p8.serviceLocationTypeLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = if (revealLocation) booking.confirmedLocationDetails else "${booking.serviceArea} (Exact wellness venue revealed after provider confirmation)",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(booking.cancellationPolicy, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (canPay) {
                        Button(
                            onClick = onProceedToPayment,
                            enabled = !busy,
                            colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
                            modifier = Modifier.fillMaxWidth().testTag("booking_details_pay_btn")
                        ) {
                            Icon(Icons.Filled.Payment, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("${p8.proceedToPaymentBtn} • ₹${booking.servicePriceInr}")
                        }
                    }
                    if (canReview) {
                        Button(
                            onClick = onWriteReview,
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth().testTag("booking_details_review_btn")
                        ) {
                            Icon(Icons.Filled.Star, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(p8.submitReviewBtn)
                        }
                    }
                    if (canCancel) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showRescheduleDialog = true },
                                enabled = !busy,
                                modifier = Modifier.weight(1f).testTag("booking_reschedule_btn")
                            ) {
                                Text(p8.requestRescheduleBtn)
                            }
                            OutlinedButton(
                                onClick = { showCancelDialog = true },
                                enabled = !busy,
                                modifier = Modifier.weight(1f).testTag("booking_cancel_btn")
                            ) {
                                Text(p8.cancelBookingBtn, color = CoralRose)
                            }
                        }
                    }
                    if (canRefund) {
                        OutlinedButton(
                            onClick = { showRefundDialog = true },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth().testTag("booking_refund_btn")
                        ) {
                            Text(p8.requestRefundBtn)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showReportDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Flag, contentDescription = null, tint = CoralRose)
                            Spacer(Modifier.width(4.dp))
                            Text(p8.reportProviderBtn, color = CoralRose)
                        }
                        OutlinedButton(
                            onClick = onBlockProvider,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Block, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(p8.blockProviderBtn)
                        }
                    }
                }
            }
        }
    }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text(p8.cancelBookingBtn, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = cancelReason,
                    onValueChange = { cancelReason = it.take(200) },
                    label = { Text("Reason for cancellation") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onCancelBooking(cancelReason)
                    showCancelDialog = false
                }) { Text(p8.cancelBookingBtn) }
            },
            dismissButton = { TextButton(onClick = { showCancelDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showRescheduleDialog) {
        AlertDialog(
            onDismissRequest = { showRescheduleDialog = false },
            title = { Text(p8.requestRescheduleBtn, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = resDate, onValueChange = { resDate = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true)
                    Text(p8.selectTimeSlotLabel, style = MaterialTheme.typography.labelMedium)
                    BookingAvailabilityManager.DEFAULT_SLOTS.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            row.forEach { slot ->
                                TextButton(onClick = { resTime = slot }) {
                                    Text(slot, fontWeight = if (resTime == slot) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                    }
                    OutlinedTextField(value = resNote, onValueChange = { resNote = it }, label = { Text("Note") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onRescheduleBooking(resDate, resTime, resNote)
                    showRescheduleDialog = false
                }) { Text(p8.requestRescheduleBtn) }
            },
            dismissButton = { TextButton(onClick = { showRescheduleDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showRefundDialog) {
        AlertDialog(
            onDismissRequest = { showRefundDialog = false },
            title = { Text(p8.requestRefundBtn, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = refundReason,
                    onValueChange = { refundReason = it.take(250) },
                    label = { Text("Refund reason (required)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRequestRefund(refundReason)
                        showRefundDialog = false
                    },
                    enabled = refundReason.trim().length >= 5
                ) { Text(p8.requestRefundBtn) }
            },
            dismissButton = { TextButton(onClick = { showRefundDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text(p8.reportProviderBtn, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = reportReason, onValueChange = { reportReason = it }, label = { Text("Reason") })
                    OutlinedTextField(value = reportDetails, onValueChange = { reportDetails = it }, label = { Text("Details") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onReportProvider(reportReason, reportDetails)
                    showReportDialog = false
                }, enabled = reportReason.trim().length >= 3) { Text(p8.reportProviderBtn) }
            },
            dismissButton = { TextButton(onClick = { showReportDialog = false }) { Text(strings.cancel) } }
        )
    }
}
