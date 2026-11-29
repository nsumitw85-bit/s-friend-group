package com.example.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.example.core.config.AppConstants
import com.example.core.config.LocalAppStrings
import com.example.core.firebase.PremiumAccessManager
import com.example.data.model.PremiumFeatureId
import com.example.data.model.SupportTicket

@Composable
fun HelpAndSupportDialog(
    tickets: List<SupportTicket>,
    initialCategory: String = "GENERAL_HELP",
    busy: Boolean,
    onSubmitTicket: (category: String, subject: String, message: String) -> Unit,
    onOpenPrioritySupport: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val hasPriorityAccess = PremiumAccessManager.checkFeatureAccess(PremiumFeatureId.PREMIUM_SUPPORT.id)

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Help, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        title = { Text(strings.settingsHelpSupportSection, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(strings.p6.faqTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    text = strings.p6.faqBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                OutlinedButton(
                    onClick = onOpenPrioritySupport,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_priority_support_btn")
                ) {
                    Icon(Icons.Filled.SupportAgent, contentDescription = null)
                    Text(
                        text = if (hasPriorityAccess) {
                            "  ${strings.premiumSupportTitle} (${strings.p6.unlockedTag})"
                        } else {
                            "  ${strings.premiumSupportTitle} (${strings.p6.premiumTag})"
                        }
                    )
                }

                Text(strings.p6.submitTicketHeader, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "GENERAL_HELP" to strings.p6.catHelp,
                        "BUG_REPORT" to strings.p6.catProblem,
                        "ACCOUNT_HELP" to strings.p6.catAccount,
                        "SUSPICIOUS_ACTIVITY" to strings.p6.catSecurity
                    ).forEach { (code, label) ->
                        FilterChip(
                            selected = category == code,
                            onClick = { category = code },
                            label = { Text(label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(strings.p6.ticketSubjectLabel) },
                    singleLine = true
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(strings.p6.ticketMessageLabel) },
                    minLines = 3,
                    maxLines = 4
                )

                if (tickets.isNotEmpty()) {
                    Text("${strings.p6.recentTicketsLabel} (${tickets.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    tickets.take(3).forEach { ticket ->
                        Text(
                            text = "• ${ticket.subject} [${ticket.status}]${if (ticket.adminReply.isNotBlank()) " — ${strings.p6.adminReplyPrefix} ${ticket.adminReply}" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmitTicket(category, subject, message)
                    subject = ""
                    message = ""
                },
                enabled = !busy && subject.trim().length >= 3 && message.trim().length >= 5,
                modifier = Modifier.testTag("submit_general_support_btn")
            ) {
                Text(strings.p6.sendTicketBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.close)
            }
        }
    )
}

object Phase6LegalCopy {
    const val ABOUT_APP =
        "${AppConstants.APP_NAME} (v1.0)\n\n" +
            "A respectful, verified 18+ Friendship, Real-Time Chat, and Dating community exclusive to Maharashtra.\n" +
            "Operated by ${AppConstants.ADMIN_NAME} (${AppConstants.ADMIN_EMAIL})."

    const val COMMUNITY_GUIDELINES =
        "1. Respectful Conduct: Treat all Maharashtra members with dignity. Harassment, hate speech, threats, or non-consensual behaviour results in permanent suspension.\n" +
            "2. Adults Only (18+): Every member must be at least 18 years old.\n" +
            "3. Privacy & Safety: Never coerce anyone into sharing phone numbers, home addresses, or financial details.\n" +
            "4. Authentic Profiles: Impersonation and duplicate UTR fraud are prohibited."

    const val SAFETY_GUIDELINES =
        "1. Keep initial conversations inside S Friend Group's number-free chat.\n" +
            "2. Always choose well-lit public places for first meetings.\n" +
            "3. Inform a trusted friend or family member of your meeting plans.\n" +
            "4. Use the Report / Block tools immediately if any user acts suspiciously."

    const val SUBSCRIPTION_AND_REFUND_TERMS =
        "${AppConstants.PREMIUM_PLAN_NAME} Plan: ₹199 INR for 30 Days.\n\n" +
            "• Activation occurs manually after Admin verification of your submitted PhonePe UTR / Transaction Reference.\n" +
            "• Membership runs for 30 calendar days from approval and automatically reverts to the Free plan upon expiry (no silent auto-debit).\n" +
            "• Refund Policy: Duplicate or unverified rejected transactions can be reviewed via Help & Support with your UTR proof within 7 days."

    const val CONTACT_INFO =
        "Administrator: ${AppConstants.ADMIN_NAME}\n" +
            "Official Support Email: ${AppConstants.ADMIN_EMAIL}\n" +
            "Region: ${AppConstants.TARGET_STATE}, India\n" +
            "For priority assistance, Active Premium members can submit Priority Support tickets directly in-app."
}
