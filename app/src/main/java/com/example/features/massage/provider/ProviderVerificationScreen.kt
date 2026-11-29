package com.example.features.massage.provider

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.config.LocalAppStrings
import com.example.features.massage.models.MassageProviderApplication
import com.example.features.massage.models.MassageProviderDocument
import com.example.features.massage.models.MassageProviderModel
import com.example.ui.theme.CoralRose
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningAmber

@Composable
fun ProviderVerificationStatusContent(
    provider: MassageProviderModel?,
    application: MassageProviderApplication?,
    documents: List<MassageProviderDocument>,
    onEditOrResubmit: () -> Unit
) {
    val p8 = LocalAppStrings.current.p8
    val statusCode = provider?.verificationStatus ?: application?.status ?: "NOT_SUBMITTED"
    val statusColor = when (statusCode) {
        "VERIFIED", "APPROVED" -> SuccessGreen
        "REJECTED", "SUSPENDED" -> CoralRose
        else -> WarningAmber
    }

    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(p8.providerVerificationTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text("Status: $statusCode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = statusColor)
                val reason = provider?.rejectionReason?.ifBlank { application?.rejectionReason.orEmpty() } ?: application?.rejectionReason.orEmpty()
                if (reason.isNotBlank()) {
                    Text("Admin Note: $reason", style = MaterialTheme.typography.bodySmall, color = CoralRose)
                }
                Text(p8.providerUnverifiedWarning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Button(onClick = onEditOrResubmit, modifier = Modifier.fillMaxWidth()) {
            Text(if (statusCode == "REJECTED" || statusCode == "DRAFT") p8.providerResubmitBtn else "Edit Registration Application")
        }

        Text("Uploaded Verification Documents (${documents.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        documents.forEach { doc ->
            Card(shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Text("${doc.title} (${doc.docType})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                    Text("Verification: ${doc.verificationStatus}", style = MaterialTheme.typography.labelSmall)
                    if (doc.adminNotes.isNotBlank()) Text("Admin: ${doc.adminNotes}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
