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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.material3.Text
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
import com.example.features.massage.models.MassageSafetyReportModel
import com.example.features.massage.safety.MassageConsentManager
import com.example.ui.theme.WellnessSage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MassageHelpScreen(
    ownReports: List<MassageSafetyReportModel>,
    blockedUids: Set<String>,
    busy: Boolean,
    onSubmitSupportOrSafetyReport: (reason: String, details: String) -> Unit,
    onUnblockUser: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val p8 = strings.p8
    var reason by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(p8.helpSafetyTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("massage_help_back")) {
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
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = WellnessSage)
                            Spacer(Modifier.width(8.dp))
                            Text(p8.safetyInfoTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(strings.p7.massageSafetyPolicyRules, style = MaterialTheme.typography.bodySmall)
                        Text(MassageConsentManager.MANDATORY_CONSENT_SUMMARY, style = MaterialTheme.typography.bodySmall)
                        Text(p8.massagePaymentIsolationNote, style = MaterialTheme.typography.labelSmall, color = WellnessSage)
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Submit Massage Safety or Booking Issue", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it.take(120) },
                            label = { Text("Subject / Issue") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = details,
                            onValueChange = { details = it.take(500) },
                            label = { Text("Details") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                onSubmitSupportOrSafetyReport(reason, details)
                                reason = ""
                                details = ""
                            },
                            enabled = !busy && reason.trim().length >= 3,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Submit to Massage Safety Team")
                        }
                    }
                }
            }

            if (blockedUids.isNotEmpty()) {
                item { Text("Blocked Users / Providers (${blockedUids.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
                items(blockedUids.toList(), key = { it }) { blockedUid ->
                    Card(shape = RoundedCornerShape(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(blockedUid, style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = { onUnblockUser(blockedUid) }) {
                                Text("Unblock")
                            }
                        }
                    }
                }
            }

            if (ownReports.isNotEmpty()) {
                item { Text("My Safety Reports (${ownReports.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold) }
                items(ownReports, key = { it.reportId }) { rep ->
                    Card(shape = RoundedCornerShape(14.dp)) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${rep.reason} • ${rep.status}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            if (rep.details.isNotBlank()) Text(rep.details, style = MaterialTheme.typography.bodySmall)
                            if (rep.adminNotes.isNotBlank()) Text("Admin: ${rep.adminNotes}", style = MaterialTheme.typography.labelSmall, color = WellnessSage)
                        }
                    }
                }
            }
        }
    }
}
