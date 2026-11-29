package com.example.features.massage.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.config.LocalAppStrings
import com.example.features.massage.components.BookingStatusBadge
import com.example.features.massage.models.MassageBookingModel
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WellnessSage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MassageBookingConfirmationScreen(
    booking: MassageBookingModel,
    onProceedToPayment: () -> Unit,
    onViewMyBookings: () -> Unit,
    onBackHome: () -> Unit
) {
    BackHandler(onBack = onViewMyBookings)
    val p8 = LocalAppStrings.current.p8

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(p8.bookingConfirmationTitle, fontWeight = FontWeight.Bold) })
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = p8.bookingConfirmationTitle,
                tint = SuccessGreen,
                modifier = Modifier.size(64.dp)
            )
            Text(
                text = p8.bookingConfirmationTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BookingStatusBadge(statusCode = booking.bookingStatus)
                    Text("${p8.bookingIdLabel}: ${booking.bookingId}", fontWeight = FontWeight.Bold)
                    Text("${booking.serviceName} — ${booking.providerName}", style = MaterialTheme.typography.bodyMedium)
                    Text("${p8.bookingDateTimeLabel}: ${booking.bookingDate} • ${booking.bookingTime}", style = MaterialTheme.typography.bodySmall)
                    Text("${p8.servicePriceLabel}: ₹${booking.servicePriceInr} (${p8.massagePaymentPurposeBadge})", fontWeight = FontWeight.SemiBold, color = WellnessSage)
                    Text(
                        text = "Once your provider confirms availability, you can submit your Massage booking payment via PhonePe QR.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = onProceedToPayment,
                colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("confirm_proceed_payment_btn")
            ) {
                Text(p8.proceedToPaymentBtn)
            }

            OutlinedButton(
                onClick = onViewMyBookings,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_view_bookings_btn")
            ) {
                Text(p8.myBookingsTitle)
            }

            OutlinedButton(
                onClick = onBackHome,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(p8.massageServicesHeader)
            }
        }
    }
}
