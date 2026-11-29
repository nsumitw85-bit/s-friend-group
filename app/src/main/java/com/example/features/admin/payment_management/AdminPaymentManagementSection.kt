package com.example.features.admin.payment_management

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.config.LocalAppStrings
import com.example.data.model.PaymentRequestStatus
import com.example.data.model.PremiumPaymentRequest
import com.example.data.model.PremiumSubscription
import com.example.data.model.PublicProfile
import com.example.features.admin.audit_logs.AdminPaymentAuditSection
import com.example.features.admin.components.AdminPaymentSearchBar
import com.example.features.admin.components.AdminPaymentTab
import com.example.features.admin.components.AdminPaymentTabBar
import com.example.features.admin.reports.AdminPaymentReportsCard
import com.example.features.admin.verification.AdminPaymentDetailDialog
import com.example.features.payment.components.Phase7StatusBadge
import com.example.features.payment.models.PaymentAnalyticsReport
import com.example.features.payment.models.PaymentAuditLog
import com.example.features.payment.models.Phase7PaymentStatus
import com.example.ui.theme.WarmAmber
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPaymentManagementSection(
    paymentRequests: List<PremiumPaymentRequest>,
    subscriptions: List<PremiumSubscription>,
    paymentAuditLogs: List<PaymentAuditLog>,
    analyticsReport: PaymentAnalyticsReport,
    profilesByUid: Map<String, PublicProfile>,
    mobileByUid: Map<String, String>,
    busy: Boolean,
    selectedTab: AdminPaymentTab,
    onSelectTab: (AdminPaymentTab) -> Unit,
    onReviewPaymentRequest: (PremiumPaymentRequest, PaymentRequestStatus, String) -> Unit,
    paymentSettingsContent: @Composable () -> Unit
) {
    val strings = LocalAppStrings.current
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
    var searchQuery by remember { mutableStateOf("") }
    var detailTarget by remember { mutableStateOf<PremiumPaymentRequest?>(null) }

    val filteredRequests = remember(paymentRequests, selectedTab, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        paymentRequests.filter { req ->
            val st = Phase7PaymentStatus.fromLegacy(req.status)
            val tabMatch = when (selectedTab) {
                AdminPaymentTab.ALL -> true
                AdminPaymentTab.PENDING -> st == Phase7PaymentStatus.PENDING_VERIFICATION || st == Phase7PaymentStatus.SUBMITTED
                AdminPaymentTab.UNDER_REVIEW -> st == Phase7PaymentStatus.UNDER_REVIEW
                AdminPaymentTab.APPROVED -> st == Phase7PaymentStatus.APPROVED
                AdminPaymentTab.REJECTED -> st == Phase7PaymentStatus.REJECTED || st == Phase7PaymentStatus.CANCELLED
                else -> false
            }
            val queryMatch = q.isBlank() ||
                req.displayName.lowercase(Locale.US).contains(q) ||
                req.displayUserId.lowercase(Locale.US).contains(q) ||
                req.utrNumber.lowercase(Locale.US).contains(q) ||
                req.requestId.lowercase(Locale.US).contains(q)
            tabMatch && queryMatch
        }
    }

    val nowMillis = System.currentTimeMillis()
    val activeSubscriptions = remember(subscriptions, nowMillis) {
        subscriptions.filter {
            it.status == "ACTIVE" && (it.expiryTimestamp?.toDate()?.time ?: 0L) > nowMillis
        }
    }
    val expiredSubscriptions = remember(subscriptions, nowMillis) {
        subscriptions.filter {
            it.status == "EXPIRED" || (it.expiryTimestamp?.toDate()?.time ?: Long.MAX_VALUE) <= nowMillis
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_payment_management_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = WarmAmber)
            Spacer(Modifier.width(8.dp))
            Text(
                text = strings.p7.adminPaymentHubTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        AdminPaymentTabBar(
            selectedTab = selectedTab,
            onSelectTab = onSelectTab
        )

        when (selectedTab) {
            AdminPaymentTab.SETTINGS -> {
                paymentSettingsContent()
            }

            AdminPaymentTab.REPORTS -> {
                AdminPaymentReportsCard(report = analyticsReport)
                AdminPaymentAuditSection(auditLogs = paymentAuditLogs)
            }

            AdminPaymentTab.SUBSCRIPTIONS -> {
                SubscriptionListView(
                    title = "${strings.p7.adminActiveSubsLabel} (${activeSubscriptions.size})",
                    subscriptions = activeSubscriptions,
                    profilesByUid = profilesByUid,
                    mobileByUid = mobileByUid,
                    dateFormat = dateFormat
                )
            }

            AdminPaymentTab.EXPIRED -> {
                SubscriptionListView(
                    title = "${strings.p7.adminExpiredMembershipsLabel} (${expiredSubscriptions.size})",
                    subscriptions = expiredSubscriptions,
                    profilesByUid = profilesByUid,
                    mobileByUid = mobileByUid,
                    dateFormat = dateFormat
                )
            }

            else -> {
                AdminPaymentSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it }
                )

                if (filteredRequests.isEmpty()) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            text = strings.p6.adminPaymentQueueEmpty,
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    filteredRequests.forEach { req ->
                        val status = Phase7PaymentStatus.fromLegacy(req.status)
                        val isOpen = status != Phase7PaymentStatus.APPROVED && status != Phase7PaymentStatus.CANCELLED
                        val mobile = mobileByUid[req.userId].orEmpty()

                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { detailTarget = req }
                                .testTag("admin_payment_card_${req.requestId}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${req.displayName.ifBlank { "Member" }} (${req.displayUserId.ifBlank { req.userId.take(8) }})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "₹${req.amountInr} • ${req.durationDays} ${strings.p6.daysUnit} • UTR: ${req.utrNumber}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (mobile.isNotBlank()) {
                                            Text(
                                                text = "${strings.p7.adminMobileLabel}: $mobile",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Phase7StatusBadge(status = status)
                                }

                                if (req.receiptImageUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = req.receiptImageUrl,
                                        contentDescription = "Payment receipt screenshot",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 150.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }

                                if (req.rejectionReason.isNotBlank()) {
                                    Text(
                                        text = "${strings.p7.rejectionReasonLabel}: ${req.rejectionReason}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { detailTarget = req },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("admin_view_payment_detail_${req.requestId}")
                                    ) {
                                        Text(strings.p7.adminViewDetailsBtn)
                                    }
                                    if (isOpen) {
                                        Button(
                                            onClick = { detailTarget = req },
                                            enabled = !busy,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("admin_approve_payment_${req.requestId}")
                                        ) {
                                            Text(strings.p7.adminApprovePaymentBtn)
                                        }
                                        OutlinedButton(
                                            onClick = { detailTarget = req },
                                            enabled = !busy,
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                contentColor = MaterialTheme.colorScheme.error
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("admin_reject_payment_${req.requestId}")
                                        ) {
                                            Text(strings.p7.adminRejectPaymentBtn)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    detailTarget?.let { target ->
        val attempts = remember(paymentRequests, target) {
            paymentRequests.filter {
                it.userId == target.userId && it.requestId != target.requestId
            }
        }
        AdminPaymentDetailDialog(
            request = target,
            mobileNumberAdminOnly = mobileByUid[target.userId].orEmpty(),
            previousAttempts = attempts,
            busy = busy,
            onDismiss = { detailTarget = null },
            onDecide = { decision, notes ->
                onReviewPaymentRequest(target, decision, notes)
                detailTarget = null
            }
        )
    }
}

@Composable
private fun SubscriptionListView(
    title: String,
    subscriptions: List<PremiumSubscription>,
    profilesByUid: Map<String, PublicProfile>,
    mobileByUid: Map<String, String>,
    dateFormat: SimpleDateFormat
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        if (subscriptions.isEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Text(
                    text = "No subscriptions in this category yet.",
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            subscriptions.forEach { sub ->
                val profile = profilesByUid[sub.userId]
                val mobile = mobileByUid[sub.userId].orEmpty()
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${profile?.displayName ?: "Member"} (${profile?.displayUserId ?: sub.userId.take(8)})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = sub.status,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = "₹${sub.amountInr} • UTR ${sub.utrNumber}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (mobile.isNotBlank()) {
                            Text(
                                text = "Mobile (Admin Only): $mobile",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        sub.expiryTimestamp?.toDate()?.let { exp ->
                            Text(
                                text = "Expiry: ${dateFormat.format(exp)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
