package com.example.features.massage.provider

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.features.massage.models.MassageCategoryModel
import com.example.features.massage.models.MassageProviderModel
import com.example.features.massage.models.MassageServiceModel
import com.example.ui.theme.CoralRose
import com.example.ui.theme.WellnessSage

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProviderServicesContent(
    provider: MassageProviderModel,
    categories: List<MassageCategoryModel>,
    services: List<MassageServiceModel>,
    busy: Boolean,
    onSaveService: (
        existingId: String?,
        categoryId: String,
        categoryName: String,
        title: String,
        description: String,
        durationMinutes: Int,
        priceInr: Int,
        serviceArea: String,
        cancellationPolicy: String,
        active: Boolean
    ) -> Unit,
    onDeleteService: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val p8 = strings.p8
    val isVerified = provider.verificationStatus == "VERIFIED" || provider.verificationStatus == "APPROVED"

    var editingService by remember { mutableStateOf<MassageServiceModel?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!isVerified) {
            Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Text(
                    text = "Only verified providers can publish live Massage services. Your verification status: ${provider.verificationStatus}",
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        } else {
            Button(
                onClick = {
                    editingService = null
                    showEditor = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
                modifier = Modifier.fillMaxWidth().testTag("provider_add_service_btn")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Add / Manage Service & Price")
            }
        }

        services.forEach { service ->
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(service.title, fontWeight = FontWeight.Bold)
                            Text("${service.categoryName} • ${service.durationMinutes}m • ₹${service.priceInr}", style = MaterialTheme.typography.labelMedium, color = WellnessSage)
                            Text("Moderation: ${service.moderatedStatus} • Active: ${service.active}", style = MaterialTheme.typography.labelSmall)
                        }
                        IconButton(onClick = {
                            editingService = service
                            showEditor = true
                        }) { Icon(Icons.Filled.Edit, contentDescription = "Edit service") }
                        IconButton(onClick = { onDeleteService(service.serviceId) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete service", tint = CoralRose)
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        val current = editingService
        var title by remember(current) { mutableStateOf(current?.title.orEmpty()) }
        var selectedCat by remember(current, categories) {
            mutableStateOf(categories.firstOrNull { it.categoryId == current?.categoryId } ?: categories.firstOrNull())
        }
        var description by remember(current) { mutableStateOf(current?.description.orEmpty()) }
        var durationInput by remember(current) { mutableStateOf((current?.durationMinutes ?: 60).toString()) }
        var priceInput by remember(current) { mutableStateOf((current?.priceInr ?: provider.startingFeeInr).toString()) }
        var area by remember(current, provider) { mutableStateOf(current?.serviceArea?.ifBlank { provider.serviceArea } ?: provider.serviceArea) }
        var policy by remember(current) { mutableStateOf(current?.cancellationPolicy ?: "Free cancellation up to 6 hours before session.") }
        var active by remember(current) { mutableStateOf(current?.active ?: true) }

        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = { Text(if (current == null) "Add Massage Service" else "Edit Massage Service", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Service Title") }, singleLine = true)
                    Text(p8.serviceCategoriesTitle, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        categories.take(6).forEach { cat ->
                            FilterChip(
                                selected = selectedCat?.categoryId == cat.categoryId,
                                onClick = { selectedCat = cat },
                                label = { Text(cat.name) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = durationInput, onValueChange = { durationInput = it.filter { c -> c.isDigit() } }, label = { Text("Mins") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = priceInput, onValueChange = { priceInput = it.filter { c -> c.isDigit() } }, label = { Text("Price ₹") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text(p8.serviceAreaLabel) }, singleLine = true)
                    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2)
                    OutlinedTextField(value = policy, onValueChange = { policy = it }, label = { Text(p8.cancellationPolicyTitle) }, minLines = 2)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Active Listing", modifier = Modifier.weight(1f))
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cat = selectedCat ?: return@Button
                        onSaveService(
                            current?.serviceId,
                            cat.categoryId,
                            cat.name,
                            title,
                            description,
                            durationInput.toIntOrNull() ?: 60,
                            priceInput.toIntOrNull() ?: 999,
                            area,
                            policy,
                            active
                        )
                        showEditor = false
                    },
                    enabled = !busy && selectedCat != null
                ) { Text(strings.saveChanges) }
            },
            dismissButton = { TextButton(onClick = { showEditor = false }) { Text(strings.cancel) } }
        )
    }
}
