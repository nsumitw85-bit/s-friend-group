package com.example.features.massage.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.config.LocalAppStrings
import com.example.features.massage.models.MassagePaymentHistoryModel
import com.example.features.massage.models.MassagePaymentRequestModel
import com.example.features.massage.models.MassagePaymentStatus
import com.example.features.massage.models.MassageRefundRequestModel
import com.example.ui.theme.CoralRose
import com.example.ui.theme.WellnessSage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MassagePaymentHistoryScreen(
    requests: List<MassagePaymentRequestModel>,
    history: List<MassagePaymentHistoryModel>,
    refunds: List<MassageRefundRequestModel>,
    busy: Boolean,
    onCancelPendingPayment: (MassagePaymentRequestModel) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val p8 = strings.p8

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(p8.massagePaymentHistoryTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("massage_pay_history_back")) {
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
            if (requests.any { MassagePaymentStatus.fromCode(it.status).isCancellableByCustomer() }) {
                item {
                    Text("Pending Payment Verification", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(
                    requests.filter { MassagePaymentStatus.fromCode(it.status).isCancellableByCustomer() },
                    key = { "req_${it.requestId}" }
                ) { req ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${req.serviceName} • ₹${req.amountInr}", fontWeight = FontWeight.Bold)
                            Text("Booking: ${req.bookingId} • UTR: ${req.utrNumber}", style = MaterialTheme.typography.bodySmall)
                            Text("Purpose: ${req.paymentPurpose} • Status: ${req.status}", style = MaterialTheme.typography.labelSmall, color = WellnessSage)
                            OutlinedButton(
                                onClick = { onCancelPendingPayment(req) },
                                enabled = !busy
                            ) { Text(strings.p7.cancelPendingRequestButton, color = CoralRose) }
                        }
                    }
                }
            }

            if (refunds.isNotEmpty()) {
                item {
                    Text(p8.requestRefundBtn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                items(refunds, key = { "ref_${it.refundId}" }) { ref ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Booking: ${ref.bookingId} • ₹${ref.amountInr}", fontWeight = FontWeight.Bold)
                            Text("Refund Status: ${ref.status}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text("Reason: ${ref.reason}", style = MaterialTheme.typography.bodySmall)
                            if (ref.providerReference.isNotBlank()) {
                                Text("Provider Ref: ${ref.providerReference}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            item {
                Text(p8.massagePaymentHistoryTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            if (history.isEmpty()) {
                item {
                    Text("No Massage booking payments recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                items(history, key = { it.historyId }) { item ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(item.serviceName.ifBlank { item.bookingId }, fontWeight = FontWeight.Bold)
                                Text("₹${item.amountInr}", fontWeight = FontWeight.Bold, color = WellnessSage)
                            }
                            Text("Booking ID: ${item.bookingId} • UTR: ${item.utrNumber}", style = MaterialTheme.typography.bodySmall)
                            Text("${item.paymentPurpose} • ${item.status}", style = MaterialTheme.typography.labelSmall)
                            if (item.adminNotes.isNotBlank()) {
                                Text(item.adminNotes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
