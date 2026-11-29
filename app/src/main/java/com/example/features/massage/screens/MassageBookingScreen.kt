package com.example.features.massage.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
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
import com.example.core.config.AppConstants
import com.example.core.config.LocalAppStrings
import com.example.features.massage.booking.BookingAvailabilityManager
import com.example.features.massage.models.MassageBookingModel
import com.example.features.massage.models.MassageProviderAvailability
import com.example.features.massage.models.MassageProviderModel
import com.example.features.massage.models.MassageServiceModel
import com.example.features.massage.models.ServiceLocationType
import com.example.features.massage.safety.MassageConsentManager
import com.example.ui.theme.WellnessSage

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MassageBookingScreen(
    service: MassageServiceModel,
    provider: MassageProviderModel,
    availability: MassageProviderAvailability?,
    occupiedBookings: List<MassageBookingModel>,
    bookingsEnabled: Boolean,
    busy: Boolean,
    onBack: () -> Unit,
    onSubmitBooking: (
        bookingDate: String,
        bookingTime: String,
        serviceLocationType: String,
        consentAccepted: Boolean
    ) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val p8 = strings.p8

    val defaultDate = remember { AppConstants.formatIsoDateFromMillis(System.currentTimeMillis() + 86_400_000L) }
    var selectedDate by remember { mutableStateOf(defaultDate) }
    var showDatePicker by remember { mutableStateOf(false) }

    val availableSlots = remember(availability, occupiedBookings, provider.providerId, selectedDate) {
        BookingAvailabilityManager.getAvailableSlotsForDate(
            availability = availability,
            existingBookings = occupiedBookings,
            providerId = provider.providerId,
            bookingDate = selectedDate
        )
    }

    var selectedSlot by remember(availableSlots) { mutableStateOf(availableSlots.firstOrNull().orEmpty()) }
    var locationType by remember { mutableStateOf(ServiceLocationType.PROVIDER_BUSINESS_VENUE.code) }
    var consentAccepted by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(p8.bookServiceTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("massage_booking_back")) {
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
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(service.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${provider.displayName} • ${service.durationMinutes} ${p8.durationMinutesSuffix}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "${p8.servicePriceLabel}: ₹${service.priceInr}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = WellnessSage
                        )
                    }
                }
            }

            if (!bookingsEnabled) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Text(
                            text = "Massage bookings are temporarily paused by Admin.",
                            modifier = Modifier.padding(14.dp),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 1. Select Date
            item {
                Text(p8.selectDateLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth().testTag("booking_pick_date_btn")
                ) {
                    Icon(Icons.Filled.CalendarToday, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(selectedDate)
                }
            }

            // 2. Select Available Time Slot
            item {
                Text(p8.selectTimeSlotLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                if (availableSlots.isEmpty()) {
                    Text(
                        text = "No available slots left on $selectedDate. Please pick another date.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        availableSlots.forEach { slot ->
                            FilterChip(
                                selected = selectedSlot == slot,
                                onClick = { selectedSlot = slot },
                                label = { Text(slot) },
                                modifier = Modifier.testTag("slot_chip_${slot.replace(" ", "_")}")
                            )
                        }
                    }
                }
            }

            // 3. Permitted Location Type
            item {
                Text(p8.serviceLocationTypeLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                listOf(
                    ServiceLocationType.PROVIDER_BUSINESS_VENUE.code to p8.locationProviderVenue,
                    ServiceLocationType.PERMITTED_PARTNER_CENTER.code to p8.locationPermittedPartnerCenter
                ).forEach { (code, label) ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        RadioButton(selected = locationType == code, onClick = { locationType = code })
                        Text(label, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // 4. Policy, Terms, Price & Consent
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(p8.cancellationPolicyTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(service.cancellationPolicy, style = MaterialTheme.typography.bodySmall)
                        Text(MassageConsentManager.MANDATORY_CONSENT_SUMMARY, style = MaterialTheme.typography.bodySmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = consentAccepted,
                                onCheckedChange = { consentAccepted = it },
                                modifier = Modifier.testTag("booking_consent_checkbox")
                            )
                            Text(p8.acceptConsentLabel, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        onSubmitBooking(selectedDate, selectedSlot, locationType, consentAccepted)
                    },
                    enabled = !busy && bookingsEnabled && selectedSlot.isNotBlank() && consentAccepted,
                    colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("confirm_booking_request_btn")
                ) {
                    if (busy) {
                        CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("${p8.confirmBookingRequestBtn} • ₹${service.priceInr}")
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val todayUtc = remember { System.currentTimeMillis() - 86_400_000L }
        val datePickerState = rememberDatePickerState(
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= todayUtc
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        selectedDate = AppConstants.formatIsoDateFromMillis(it)
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(strings.cancel) }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
