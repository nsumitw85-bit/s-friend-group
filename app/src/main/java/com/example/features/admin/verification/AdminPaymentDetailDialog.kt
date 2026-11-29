package com.example.features.admin.verification

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.features.payment.components.Phase7StatusBadge
import com.example.features.payment.components.ReceiptFullscreenDialog
import com.example.features.payment.models.Phase7PaymentStatus
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPaymentDetailDialog(
    request: PremiumPaymentRequest,
    mobileNumberAdminOnly: String,
    previousAttempts: List<PremiumPaymentRequest>,
    busy: Boolean,
    onDismiss: () -> Unit,
    onDecide: (decision: PaymentRequestStatus, reasonOrNotes: String) -> Unit
) {
    val strings = LocalAppStrings.current
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
    val status = Phase7PaymentStatus.fromLegacy(request.status)
    val canReview = status != Phase7PaymentStatus.APPROVED && status != Phase7PaymentStatus.CANCELLED

    var notesInput by remember(request.requestId) {
        mutableStateOf(request.rejectionReason.ifBlank { request.adminNotes })
    }
    var validationError by remember(request.requestId) { mutableStateOf<String?>(null) }
    var showApproveConfirm by remember { mutableStateOf(false) }
    var fullscreenReceiptUrl by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.p7.adminPaymentDetailTitle,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
                Phase7StatusBadge(status = status)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailRow("Member", request.displayName.ifBlank { "Member" })
                DetailRow(strings.p7.adminSfgIdLabel, request.displayUserId.ifBlank { request.userId.take(10) })
                DetailRow(
                    strings.p7.adminMobileLabel,
                    mobileNumberAdminOnly.ifBlank { "Private / Not Linked" }
                )
                DetailRow(strings.p7.requestIdLabel, request.requestId.ifBlank { request.id })
                DetailRow(strings.p7.paymentPurposeLabel, request.paymentPurpose.ifBlank { "PREMIUM_SUBSCRIPTION" })
                DetailRow(strings.p6.amountPlanLabel, "₹${request.amountInr} / ${request.durationDays} ${strings.p6.daysUnit}")
                DetailRow(strings.p6.utrReferenceLabel, request.utrNumber)
                if (request.payerName.isNotBlank()) {
                    DetailRow(strings.premiumPayerNameLabel, request.payerName)
                }
                request.createdAt?.toDate()?.let {
                    DetailRow(strings.p6.submittedOnLabel, dateFormat.format(it))
                }
                request.verifiedAt?.toDate()?.let {
                    DetailRow(strings.p7.verifiedOnLabel, dateFormat.format(it))
                }
                if (request.userNotes.isNotBlank()) {
                    DetailRow("User Notes", request.userNotes)
                }

                if (request.receiptImageUrl.isNotBlank()) {
                    Text(
                        text = strings.p7.tapReceiptToViewLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    AsyncImage(
                        model = request.receiptImageUrl,
                        contentDescription = "Receipt screenshot",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { fullscreenReceiptUrl = request.receiptImageUrl }
                            .testTag("admin_detail_receipt_preview"),
                        contentScale = ContentScale.Crop
                    )
                }

                if (canReview) {
                    HorizontalDivider()
                    OutlinedTextField(
                        value = notesInput,
                        onValueChange = {
                            notesInput = it.take(240)
                            validationError = null
                        },
                        label = { Text(strings.p6.adminVerificationNotesLabel) },
                        placeholder = { Text(strings.p7.adminRejectionReasonRequiredHint) },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_detail_notes_input")
                    )
                    if (validationError != null) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showApproveConfirm = true },
                            enabled = !busy,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_detail_approve_btn")
                        ) {
                            Text(strings.p7.adminApprovePaymentBtn)
                        }
                        if (status != Phase7PaymentStatus.UNDER_REVIEW) {
                            OutlinedButton(
                                onClick = {
                                    onDecide(
                                        PaymentRequestStatus.UNDER_REVIEW,
                                        notesInput.trim().ifBlank { "Under verification by admin" }
                                    )
                                },
                                enabled = !busy,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("admin_detail_under_review_btn")
                            ) {
                                Text(strings.p6.adminUnderReviewBtn)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                val reason = notesInput.trim()
                                if (reason.length < 4) {
                                    validationError = strings.p7.adminRejectionReasonRequiredHint
                                } else {
                                    onDecide(PaymentRequestStatus.REJECTED, reason)
                                }
                            },
                            enabled = !busy,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("admin_detail_reject_btn")
                        ) {
                            Text(strings.p7.adminRejectPaymentBtn)
                        }
                    }
                }

                HorizontalDivider()
                Text(
                    text = "${strings.p7.adminPreviousAttemptsTitle} (${previousAttempts.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (previousAttempts.isEmpty()) {
                    Text(
                        text = strings.p7.adminNoPreviousAttempts,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    previousAttempts.forEach { prev ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "UTR ${prev.utrNumber} • ₹${prev.amountInr}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(6.dp))
                                Phase7StatusBadge(status = Phase7PaymentStatus.fromLegacy(prev.status))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.back)
            }
        }
    )

    if (showApproveConfirm) {
        AlertDialog(
            onDismissRequest = { showApproveConfirm = false },
            title = { Text(strings.p7.adminApproveConfirmTitle, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    String.format(
                        Locale.getDefault(),
                        strings.p7.adminApproveConfirmBody,
                        request.utrNumber,
                        request.displayName.ifBlank { "Member" },
                        request.amountInr,
                        request.durationDays
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showApproveConfirm = false
                        onDecide(
                            PaymentRequestStatus.APPROVED,
                            notesInput.trim().ifBlank { "Approved after UTR verification" }
                        )
                    },
                    modifier = Modifier.testTag("admin_confirm_approve_payment_btn")
                ) {
                    Text(strings.p7.adminApprovePaymentBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showApproveConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    fullscreenReceiptUrl?.let { url ->
        ReceiptFullscreenDialog(
            imageUrl = url,
            onDismiss = { fullscreenReceiptUrl = null }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}
