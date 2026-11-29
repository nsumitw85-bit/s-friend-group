package com.example.features.massage.provider

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.config.LocalAppStrings
import com.example.features.massage.components.BookingStatusBadge
import com.example.features.massage.models.MassageBookingModel
import com.example.features.massage.models.MassageBookingPaymentStatus
import com.example.features.massage.models.MassageBookingStatus
import com.example.ui.theme.CoralRose
import com.example.ui.theme.WellnessSage

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProviderBookingRequestsContent(
    bookings: List<MassageBookingModel>,
    emptyMessage: String,
    busy: Boolean,
    onAccept: (MassageBookingModel) -> Unit,
    onReject: (MassageBookingModel, String) -> Unit,
    onSuggestAlternativeTime: (MassageBookingModel, String, String, String) -> Unit,
    onMarkStarted: (MassageBookingModel) -> Unit,
    onMarkCompleted: (MassageBookingModel) -> Unit,
    onReportCustomer: (MassageBookingModel, String, String) -> Unit,
    onBlockCustomer: (MassageBookingModel) -> Unit
) {
    val strings = LocalAppStrings.current
    val p8 = strings.p8

    var rejectTarget by remember { mutableStateOf<MassageBookingModel?>(null) }
    var rejectReason by remember { mutableStateOf("") }

    var suggestTarget by remember { mutableStateOf<MassageBookingModel?>(null) }
    var sugDate by remember { mutableStateOf("") }
    var sugTime by remember { mutableStateOf("04:00 PM") }
    var sugNote by remember { mutableStateOf("") }

    var reportTarget by remember { mutableStateOf<MassageBookingModel?>(null) }
    var repReason by remember { mutableStateOf("") }
    var repDetails by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (bookings.isEmpty()) {
            Text(emptyMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            bookings.forEach { b ->
                val st = MassageBookingStatus.fromCode(b.bookingStatus)
                val paid = b.paymentStatus == MassageBookingPaymentStatus.PAID.code
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(b.serviceName, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            BookingStatusBadge(statusCode = b.bookingStatus)
                        }
                        Text("${b.customerName} (${b.customerInternalId}) • ₹${b.servicePriceInr} • Payment: ${b.paymentStatus}", style = MaterialTheme.typography.bodySmall)
                        Text("${b.bookingDate} • ${b.bookingTime}", style = MaterialTheme.typography.labelMedium)

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (st == MassageBookingStatus.REQUESTED || st == MassageBookingStatus.AWAITING_PROVIDER_CONFIRMATION) {
                                Button(
                                    onClick = { onAccept(b) },
                                    enabled = !busy,
                                    colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
                                    modifier = Modifier.testTag("prov_accept_${b.bookingId}")
                                ) { Text(p8.acceptBookingBtn) }

                                OutlinedButton(
                                    onClick = {
                                        suggestTarget = b
                                        sugDate = b.bookingDate
                                        sugTime = b.bookingTime
                                    },
                                    enabled = !busy
                                ) { Text(p8.suggestAlternativeTimeBtn) }

                                OutlinedButton(
                                    onClick = { rejectTarget = b },
                                    enabled = !busy
                                ) { Text(p8.rejectBookingBtn, color = CoralRose) }
                            }
                            if (paid && (st == MassageBookingStatus.PAID || st == MassageBookingStatus.CONFIRMED)) {
                                Button(
                                    onClick = { onMarkStarted(b) },
                                    enabled = !busy
                                ) { Text(p8.markStartedBtn) }
                            }
                            if (paid && (st == MassageBookingStatus.IN_PROGRESS || st == MassageBookingStatus.PAID)) {
                                Button(
                                    onClick = { onMarkCompleted(b) },
                                    enabled = !busy,
                                    colors = ButtonDefaults.buttonColors(containerColor = WellnessSage)
                                ) { Text(p8.markCompletedBtn) }
                            }
                            OutlinedButton(onClick = { reportTarget = b }) { Text(p8.reportCustomerBtn, color = CoralRose) }
                            OutlinedButton(onClick = { onBlockCustomer(b) }) { Text(p8.blockCustomerBtn) }
                        }
                    }
                }
            }
        }
    }

    rejectTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text(p8.rejectBookingBtn) },
            text = { OutlinedTextField(value = rejectReason, onValueChange = { rejectReason = it }, label = { Text("Reason") }) },
            confirmButton = {
                Button(onClick = {
                    onReject(target, rejectReason)
                    rejectTarget = null
                    rejectReason = ""
                }) { Text(p8.rejectBookingBtn) }
            },
            dismissButton = { TextButton(onClick = { rejectTarget = null }) { Text(strings.cancel) } }
        )
    }

    suggestTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { suggestTarget = null },
            title = { Text(p8.suggestAlternativeTimeBtn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sugDate, onValueChange = { sugDate = it }, label = { Text("Suggested Date") })
                    OutlinedTextField(value = sugTime, onValueChange = { sugTime = it }, label = { Text("Suggested Time") })
                    OutlinedTextField(value = sugNote, onValueChange = { sugNote = it }, label = { Text("Note") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSuggestAlternativeTime(target, sugDate, sugTime, sugNote)
                    suggestTarget = null
                }) { Text(p8.suggestAlternativeTimeBtn) }
            },
            dismissButton = { TextButton(onClick = { suggestTarget = null }) { Text(strings.cancel) } }
        )
    }

    reportTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { reportTarget = null },
            title = { Text(p8.reportCustomerBtn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = repReason, onValueChange = { repReason = it }, label = { Text("Reason") })
                    OutlinedTextField(value = repDetails, onValueChange = { repDetails = it }, label = { Text("Details") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onReportCustomer(target, repReason, repDetails)
                    reportTarget = null
                }, enabled = repReason.trim().length >= 3) { Text(p8.reportCustomerBtn) }
            },
            dismissButton = { TextButton(onClick = { reportTarget = null }) { Text(strings.cancel) } }
        )
    }
}
