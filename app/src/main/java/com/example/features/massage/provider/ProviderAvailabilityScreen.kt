package com.example.features.massage.provider

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.config.LocalAppStrings
import com.example.features.massage.booking.BookingAvailabilityManager
import com.example.features.massage.models.MassageProviderAvailability
import com.example.ui.theme.WellnessSage

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProviderAvailabilityContent(
    availability: MassageProviderAvailability?,
    busy: Boolean,
    onSaveAvailability: (
        workingDays: List<String>,
        timeSlots: List<String>,
        blockedDates: List<String>,
        slotDurationMinutes: Int,
        active: Boolean
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val allDays = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")
    val allSlots = BookingAvailabilityManager.DEFAULT_SLOTS + listOf("07:30 PM")

    var workingDays by remember(availability) {
        mutableStateOf(availability?.workingDays ?: listOf("MON", "TUE", "WED", "THU", "FRI", "SAT"))
    }
    var timeSlots by remember(availability) {
        mutableStateOf(availability?.timeSlots ?: BookingAvailabilityManager.DEFAULT_SLOTS)
    }
    var blockedDatesText by remember(availability) {
        mutableStateOf(availability?.blockedDates?.joinToString(", ").orEmpty())
    }
    var slotDuration by remember(availability) {
        mutableStateOf((availability?.slotDurationMinutes ?: 60).toString())
    }
    var active by remember(availability) { mutableStateOf(availability?.active ?: true) }

    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Accepting New Bookings", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Switch(checked = active, onCheckedChange = { active = it })
        }

        Text("Working Days", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            allDays.forEach { d ->
                val checked = d in workingDays
                FilterChip(
                    selected = checked,
                    onClick = { workingDays = if (checked) workingDays - d else workingDays + d },
                    label = { Text(d) }
                )
            }
        }

        Text("Available Time Slots", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            allSlots.forEach { slot ->
                val checked = slot in timeSlots
                FilterChip(
                    selected = checked,
                    onClick = { timeSlots = if (checked) timeSlots - slot else timeSlots + slot },
                    label = { Text(slot) }
                )
            }
        }

        OutlinedTextField(
            value = blockedDatesText,
            onValueChange = { blockedDatesText = it },
            label = { Text("Blocked / Holiday Dates (comma-separated YYYY-MM-DD)") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = slotDuration,
            onValueChange = { slotDuration = it.filter { c -> c.isDigit() } },
            label = { Text("Default Slot Duration (Minutes)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                val blocked = blockedDatesText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                onSaveAvailability(workingDays, timeSlots, blocked, slotDuration.toIntOrNull() ?: 60, active)
            },
            enabled = !busy,
            colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(strings.saveChanges)
        }
    }
}
