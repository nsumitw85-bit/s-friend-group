package com.example.features.massage.provider

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.config.LocalAppStrings
import com.example.features.massage.models.MassageBookingModel
import com.example.features.massage.models.MassageBookingPaymentStatus
import com.example.features.massage.models.MassageBookingStatus
import com.example.features.massage.models.MassagePaymentHistoryModel
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WellnessSage

@Composable
fun ProviderEarningsContent(
    providerBookings: List<MassageBookingModel>,
    paymentHistory: List<MassagePaymentHistoryModel>,
    showPaymentHistoryOnly: Boolean = false
) {
    val p8 = LocalAppStrings.current.p8
    val completedPaid = providerBookings.filter {
        it.bookingStatus == MassageBookingStatus.COMPLETED.code &&
            it.paymentStatus == MassageBookingPaymentStatus.PAID.code
    }
    val verifiedPaidTotal = completedPaid.sumOf { it.servicePriceInr }
    val upcomingPaidTotal = providerBookings
        .filter { it.bookingStatus != MassageBookingStatus.COMPLETED.code && it.paymentStatus == MassageBookingPaymentStatus.PAID.code }
        .sumOf { it.servicePriceInr }

    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!showPaymentHistoryOnly) {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(p8.providerEarningsTab, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Completed Paid Earnings: ₹$verifiedPaidTotal (${completedPaid.size} sessions)", fontWeight = FontWeight.Bold, color = SuccessGreen)
                    Text("Upcoming Verified Paid: ₹$upcomingPaidTotal", style = MaterialTheme.typography.bodySmall, color = WellnessSage)
                }
            }
        }

        Text(p8.providerPaymentHistoryTab, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        if (paymentHistory.isEmpty()) {
            Text("No booking payment history recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            paymentHistory.forEach { item ->
                Card(shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(item.serviceName.ifBlank { item.bookingId }, fontWeight = FontWeight.Bold)
                            Text("₹${item.amountInr}", fontWeight = FontWeight.Bold, color = WellnessSage)
                        }
                        Text("Booking: ${item.bookingId} • Status: ${item.status}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
