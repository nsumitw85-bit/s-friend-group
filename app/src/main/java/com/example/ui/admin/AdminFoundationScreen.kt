package com.example.ui.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.config.AppConstants
import com.example.core.config.LocalAppStrings
import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminSettings
import com.example.data.model.ChatMessage
import com.example.data.model.DateInvitation
import com.example.data.model.DatingMatch
import com.example.data.model.DatingProfile
import com.example.data.model.GenderOption
import com.example.data.model.MessageType
import com.example.data.model.PaymentRequestStatus
import com.example.data.model.PremiumPaymentRequest
import com.example.data.model.PremiumSubscription
import com.example.data.model.ProfileVerificationRequest
import com.example.data.model.PublicProfile
import com.example.data.model.SupportTicket
import com.example.data.model.UserReport
import com.example.data.model.VerificationStatus
import com.example.features.admin.components.AdminPaymentTab
import com.example.features.admin.payment_management.AdminPaymentManagementSection
import com.example.features.payment.models.PaymentAnalyticsReport
import com.example.features.payment.models.PaymentAuditLog
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminFoundationScreen(
    adminSettings: AdminSettings,
    allProfiles: List<PublicProfile>,
    auditLogs: List<AdminAuditLog>,
    safetyReports: List<UserReport> = emptyList(),
    datingProfiles: List<DatingProfile> = emptyList(),
    datingMatches: List<DatingMatch> = emptyList(),
    dateInvitations: List<DateInvitation> = emptyList(),
    verificationRequests: List<ProfileVerificationRequest> = emptyList(),
    paymentRequests: List<PremiumPaymentRequest> = emptyList(),
    adminSubscriptions: List<PremiumSubscription> = emptyList(),
    paymentAuditLogs: List<PaymentAuditLog> = emptyList(),
    paymentAnalyticsReport: PaymentAnalyticsReport = PaymentAnalyticsReport(),
    mobileByUid: Map<String, String> = emptyMap(),
    supportTickets: List<SupportTicket> = emptyList(),
    inspectedReportChat: Pair<String, List<ChatMessage>>? = null,
    busy: Boolean,
    onSaveSettings: (
        premiumPriceInr: Int,
        premiumDurationDays: Int,
        paymentRequestsEnabled: Boolean,
        maharashtraOnlyEnforced: Boolean,
        phonePeDisplayLabel: String,
        phonePeQrNote: String,
        phonePeUpiId: String,
        phonePeQrImageUrl: String,
        newQrImageUri: Uri?,
        onSaved: () -> Unit
    ) -> Unit,
    onInspectReportedChat: (String) -> Unit = {},
    onDismissInspectedChat: () -> Unit = {},
    onModerateReport: (reportId: String, status: String, notes: String) -> Unit = { _, _, _ -> },
    onSuspendUser: (targetUid: String, displayName: String, reason: String) -> Unit = { _, _, _ -> },
    onReviewVerification: (ProfileVerificationRequest, Boolean, String) -> Unit = { _, _, _ -> },
    onReviewPaymentRequest: (PremiumPaymentRequest, PaymentRequestStatus, String) -> Unit = { _, _, _ -> },
    onRespondSupportTicket: (SupportTicket, String, String) -> Unit = { _, _, _ -> }
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val dateFormatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    var priceText by remember(adminSettings) { mutableStateOf(adminSettings.premiumPriceInr.toString()) }
    var durationText by remember(adminSettings) { mutableStateOf(adminSettings.premiumDurationDays.toString()) }
    var paymentRequestsEnabled by remember(adminSettings) { mutableStateOf(adminSettings.paymentRequestsEnabled) }
    var maharashtraOnly by remember(adminSettings) { mutableStateOf(adminSettings.maharashtraOnlyEnforced) }
    var phonePeLabel by remember(adminSettings) { mutableStateOf(adminSettings.phonePeDisplayLabel) }
    var phonePeUpiId by remember(adminSettings) { mutableStateOf(adminSettings.phonePeUpiId) }
    var phonePeNote by remember(adminSettings) { mutableStateOf(adminSettings.phonePeQrNote) }
    var qrImageUrl by remember(adminSettings) { mutableStateOf(adminSettings.phonePeQrImageUrl) }
    var selectedQrUri by remember { mutableStateOf<Uri?>(null) }

    val qrPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedQrUri = uri
        }
    }

    val saveAllSettings = {
        val price = priceText.toIntOrNull()?.coerceIn(1, 10000) ?: AppConstants.DEFAULT_PREMIUM_PRICE_INR
        val days = durationText.toIntOrNull()?.coerceIn(1, 365) ?: AppConstants.DEFAULT_PREMIUM_DURATION_DAYS
        onSaveSettings(
            price,
            days,
            paymentRequestsEnabled,
            maharashtraOnly,
            phonePeLabel,
            phonePeNote,
            phonePeUpiId,
            qrImageUrl,
            selectedQrUri
        ) {
            selectedQrUri = null
        }
    }

    val totalMembers = allProfiles.size
    val maleCount = allProfiles.count { it.gender == GenderOption.MALE.code }
    val femaleCount = allProfiles.count { it.gender == GenderOption.FEMALE.code }
    val premiumCount = allProfiles.count { it.premiumActive }
    val profilesByUid = remember(allProfiles) {
        allProfiles.associateBy { it.userId.ifBlank { it.id } }
    }
    var suspendConfirmReport by remember { mutableStateOf<UserReport?>(null) }
    var selectedAdminPaymentTab by remember { mutableStateOf(AdminPaymentTab.ALL) }
    var respondTicketTarget by remember { mutableStateOf<SupportTicket?>(null) }
    var ticketReplyInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = strings.adminPortalTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "RBAC Verified • ${AppConstants.ADMIN_EMAIL}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Live Analytics Summary
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = strings.adminStatsTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatPill("Total", totalMembers.toString(), Modifier.weight(1f))
                        StatPill("Male", maleCount.toString(), Modifier.weight(1f))
                        StatPill("Female", femaleCount.toString(), Modifier.weight(1f))
                        StatPill("Premium", premiumCount.toString(), Modifier.weight(1f))
                    }
                }
            }
        }

        // Phase 7: Complete Admin Payment Management (9 Sub-Sections, Search, Reports, Detail Modal & Settings)
        item {
            AdminPaymentManagementSection(
                paymentRequests = paymentRequests,
                subscriptions = adminSubscriptions,
                paymentAuditLogs = paymentAuditLogs,
                analyticsReport = paymentAnalyticsReport,
                profilesByUid = profilesByUid,
                mobileByUid = mobileByUid,
                busy = busy,
                selectedTab = selectedAdminPaymentTab,
                onSelectTab = { selectedAdminPaymentTab = it },
                onReviewPaymentRequest = onReviewPaymentRequest,
                paymentSettingsContent = {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.45f))
                    ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.QrCode2,
                                contentDescription = strings.p6.adminPaymentSettingsTitle,
                                tint = WarmAmber,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.p6.adminPaymentSettingsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        val hasCustomQr = selectedQrUri != null || qrImageUrl.isNotBlank()
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (hasCustomQr) SuccessGreen.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = when {
                                    selectedQrUri != null -> "New QR Selected"
                                    qrImageUrl.isNotBlank() -> "Uploaded QR"
                                    else -> "Default QR"
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (hasCustomQr) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Live PhonePe QR Code Preview + Gallery Picker
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                shadowElevation = 2.dp,
                                modifier = Modifier.size(180.dp)
                            ) {
                                val activeModel: Any? = selectedQrUri ?: qrImageUrl.takeIf { it.isNotBlank() }
                                if (activeModel != null) {
                                    AsyncImage(
                                        model = activeModel,
                                        contentDescription = "Admin PhonePe UPI QR Code",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(8.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .testTag("admin_qr_preview_image"),
                                        contentScale = ContentScale.Fit
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_phonepe_qr_placeholder),
                                        contentDescription = "Default PhonePe QR Placeholder",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(8.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .testTag("admin_qr_preview_image"),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        qrPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !busy,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("admin_pick_qr_button"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (selectedQrUri != null || qrImageUrl.isNotBlank()) "Change QR from Gallery"
                                        else "Upload QR from Gallery"
                                    )
                                }
                                if (selectedQrUri != null || qrImageUrl.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            selectedQrUri = null
                                            qrImageUrl = ""
                                        },
                                        enabled = !busy,
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("admin_clear_qr_button"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Remove QR")
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = phonePeUpiId,
                        onValueChange = { phonePeUpiId = it.take(100) },
                        label = { Text(strings.p6.upiIdLabel) },
                        placeholder = { Text("e.g. yourname@ybl") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_upi_id_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )

                    OutlinedTextField(
                        value = phonePeLabel,
                        onValueChange = { phonePeLabel = it.take(120) },
                        label = { Text("PhonePe Receiver Label") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_phonepe_label_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )

                    OutlinedTextField(
                        value = phonePeNote,
                        onValueChange = { phonePeNote = it.take(300) },
                        label = { Text("Payment Instructions") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_phonepe_note_input"),
                        shape = RoundedCornerShape(14.dp)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it.filter { ch -> ch.isDigit() }.take(5) },
                            label = { Text("Price (INR)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_price_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = durationText,
                            onValueChange = { durationText = it.filter { ch -> ch.isDigit() }.take(3) },
                            label = { Text("Days") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("admin_duration_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Accept Payment Verification Requests", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = paymentRequestsEnabled,
                            onCheckedChange = { paymentRequestsEnabled = it },
                            modifier = Modifier.testTag("admin_payment_requests_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Enforce Maharashtra-Only Restriction", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = maharashtraOnly,
                            onCheckedChange = { maharashtraOnly = it },
                            modifier = Modifier.testTag("admin_maharashtra_lock_switch")
                        )
                    }

                    Button(
                        onClick = saveAllSettings,
                        enabled = !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("admin_save_settings_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (busy) strings.saving else "Save Payment & App Settings",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
                }
            )
        }

        // Phase 5: Dating Management, Activity Stats & Selfie Verification Review Queue
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = strings.adminDatingSectionTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        item {
            val activeDating = datingProfiles.count { it.datingActive && !it.accountSuspended }
            val verifiedDating = datingProfiles.count { it.verified }
            val activeMatchesCount = datingMatches.count { it.status == "MATCHED" }
            val totalInvitesCount = dateInvitations.size
            val nowMs = System.currentTimeMillis()
            val dayMs = 24L * 60L * 60L * 1000L
            val monthMs = 30L * dayMs
            val todayMatches = datingMatches.count { m ->
                val t = m.createdAt?.toDate()?.time ?: 0L
                t > 0L && (nowMs - t) <= dayMs
            }
            val monthMatches = datingMatches.count { m ->
                val t = m.createdAt?.toDate()?.time ?: 0L
                t > 0L && (nowMs - t) <= monthMs
            }
            val todayInvites = dateInvitations.count { inv ->
                val t = inv.createdAt?.toDate()?.time ?: 0L
                t > 0L && (nowMs - t) <= dayMs
            }
            val monthInvites = dateInvitations.count { inv ->
                val t = inv.createdAt?.toDate()?.time ?: 0L
                t > 0L && (nowMs - t) <= monthMs
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatPill("Dating", activeDating.toString(), Modifier.weight(1f))
                        StatPill("Verified", verifiedDating.toString(), Modifier.weight(1f))
                        StatPill("Matches", activeMatchesCount.toString(), Modifier.weight(1f))
                        StatPill("Invites", totalInvitesCount.toString(), Modifier.weight(1f))
                    }
                    Text(
                        text = "Activity • Today: $todayMatches matches, $todayInvites invites • 30d: $monthMatches matches, $monthInvites invites",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        val pendingVerifications = verificationRequests.filter { it.status == VerificationStatus.PENDING.code }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${strings.adminVerificationQueueTitle} (${pendingVerifications.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (pendingVerifications.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "No pending selfie verification requests. Approved/rejected selfies are automatically purged after review.",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(pendingVerifications, key = { it.requestId.ifBlank { it.id } }) { req ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.testTag("admin_verification_card_${req.requestId}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (req.selfiePhotoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = req.selfiePhotoUrl,
                                    contentDescription = "Verification selfie for ${req.displayName}",
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = req.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${req.city}, ${req.district}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Private Admin-only selfie • Purged on decision",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onReviewVerification(req, false, "Selfie unclear or did not match profile") },
                                enabled = !busy,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_reject_ver_${req.requestId}")
                            ) {
                                Text(strings.adminRejectVerificationBtn)
                            }
                            Button(
                                onClick = { onReviewVerification(req, true, "Verified by Admin") },
                                enabled = !busy,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_approve_ver_${req.requestId}")
                            ) {
                                Text(strings.adminApproveVerificationBtn)
                            }
                        }
                    }
                }
            }
        }

        // Chat Safety & Reported Conversations Moderation (Reported-Only Privacy Access)
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = strings.adminModerationTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.adminModerationPrivacyNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        if (safetyReports.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = "No safety or chat abuse reports filed. Ordinary private chats are strictly restricted.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(safetyReports, key = { it.id.ifEmpty { it.hashCode().toString() } }) { report ->
                val reportedProfile = profilesByUid[report.reportedUid]
                val reportedLabel = reportedProfile?.displayName?.ifBlank { null }
                    ?: AppConstants.generateDisplayUserId(report.reportedUid)
                val reportedSfgId = reportedProfile?.displayUserId?.ifBlank { null }
                    ?: AppConstants.generateDisplayUserId(report.reportedUid)
                val isResolved = report.status.equals("RESOLVED", ignoreCase = true)

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.testTag("admin_report_card_${report.id}")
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
                            Text(
                                text = "$reportedLabel ($reportedSfgId)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isResolved) MaterialTheme.colorScheme.surfaceVariant
                                else MaterialTheme.colorScheme.errorContainer
                            ) {
                                Text(
                                    text = report.status.ifBlank { "OPEN" },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isResolved) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }

                        Text(
                            text = "Reason: ${report.reason}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.SemiBold
                        )

                        if (report.details.isNotBlank()) {
                            Text(
                                text = report.details,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        val reportTime = dateFormatter.format((report.createdAt?.toDate()) ?: Date())
                        val sourceTag = when {
                            report.reportSource.equals("DATE_INVITATION", ignoreCase = true) -> " • Date Invitation Report"
                            report.reportSource.equals("DATING_PROFILE", ignoreCase = true) -> " • Dating Profile Report"
                            report.conversationId.isNotBlank() -> " • Reported Chat Attached"
                            else -> ""
                        }
                        Text(
                            text = "Filed: $reportTime$sourceTag",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (report.conversationId.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { onInspectReportedChat(report.conversationId) },
                                    enabled = !busy,
                                    modifier = Modifier.testTag("admin_inspect_chat_${report.id}")
                                ) {
                                    Icon(Icons.Filled.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.adminReviewReportedChat)
                                }
                            }
                            if (!report.status.equals("REVIEWED", ignoreCase = true) && !isResolved) {
                                OutlinedButton(
                                    onClick = { onModerateReport(report.id, "REVIEWED", "Reviewed by Admin") },
                                    enabled = !busy,
                                    modifier = Modifier.testTag("admin_mark_reviewed_${report.id}")
                                ) {
                                    Text(strings.adminMarkReviewed)
                                }
                            }
                            if (!isResolved) {
                                Button(
                                    onClick = { onModerateReport(report.id, "RESOLVED", "Resolved by Admin") },
                                    enabled = !busy,
                                    modifier = Modifier.testTag("admin_mark_resolved_${report.id}")
                                ) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.adminMarkResolved)
                                }
                            }
                            OutlinedButton(
                                onClick = { suspendConfirmReport = report },
                                enabled = !busy,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.testTag("admin_suspend_user_${report.id}")
                            ) {
                                Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.adminSuspendUser)
                            }
                        }
                    }
                }
            }
        }

        // Phase 6: Support & Priority Premium Tickets
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.SupportAgent, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${strings.p6.adminSupportTicketsTitle} (${supportTickets.count { it.status == "OPEN" }})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (supportTickets.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Text(
                        text = strings.p6.adminNoSupportTickets,
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(supportTickets, key = { it.ticketId.ifBlank { it.id } }) { ticket ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${ticket.displayName.ifBlank { ticket.userId.take(8) }} • ${ticket.subject}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (ticket.priority == "HIGH") WarmAmber.copy(alpha = 0.25f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "${ticket.priority} • ${ticket.status}",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = ticket.message,
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (ticket.adminReply.isNotBlank()) {
                            Text(
                                text = "${strings.p6.adminReplyPrefix} ${ticket.adminReply}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (ticket.status != "RESOLVED") {
                            OutlinedButton(
                                onClick = {
                                    ticketReplyInput = ticket.adminReply
                                    respondTicketTarget = ticket
                                },
                                enabled = !busy
                            ) {
                                Text(strings.p6.adminRespondResolveBtn)
                            }
                        }
                    }
                }
            }
        }

        // Immutable Audit Logs
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = strings.adminAuditTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (auditLogs.isEmpty()) {
            item {
                Text(
                    text = "No admin audit logs recorded yet. Saving settings creates an immutable audit record.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(auditLogs, key = { it.id.ifEmpty { it.hashCode().toString() } }) { log ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = log.action,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = log.summary,
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(4.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        Spacer(Modifier.height(4.dp))
                        val timeText = dateFormatter.format((log.createdAt?.toDate()) ?: Date())
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }

    inspectedReportChat?.let { (conversationId, messages) ->
        AlertDialog(
            onDismissRequest = onDismissInspectedChat,
            title = {
                Text(
                    text = strings.adminReviewReportedChat,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Read-only audit review • Conversation ID: ${conversationId.take(18)}...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider()
                    if (messages.isEmpty()) {
                        Text(
                            text = "No messages found in this reported conversation.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        messages.forEach { msg ->
                            val senderTag = profilesByUid[msg.senderId]?.displayName
                                ?: AppConstants.generateDisplayUserId(msg.senderId)
                            val msgTime = dateFormatter.format((msg.createdAt?.toDate()) ?: Date())
                            val body = when {
                                msg.deletedBySender -> "[Deleted by sender]"
                                msg.type == MessageType.IMAGE.code -> "[Image Attachment] ${msg.text}".trim()
                                else -> msg.text
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "$senderTag • $msgTime",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = body,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = onDismissInspectedChat,
                    modifier = Modifier.testTag("admin_close_inspected_chat_button")
                ) {
                    Text(strings.back)
                }
            }
        )
    }

    suspendConfirmReport?.let { report ->
        val reportedLabel = profilesByUid[report.reportedUid]?.displayName
            ?: AppConstants.generateDisplayUserId(report.reportedUid)
        AlertDialog(
            onDismissRequest = { suspendConfirmReport = null },
            title = { Text(strings.adminSuspendUser) },
            text = {
                Text("Suspend $reportedLabel from public discovery and mark this report resolved? This action is recorded in the immutable admin audit log.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSuspendUser(report.reportedUid, reportedLabel, report.reason)
                        onModerateReport(report.id, "RESOLVED", "Member suspended by Admin")
                        suspendConfirmReport = null
                    },
                    modifier = Modifier.testTag("admin_confirm_suspend_button")
                ) {
                    Text(strings.adminSuspendUser, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { suspendConfirmReport = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    respondTicketTarget?.let { ticket ->
        AlertDialog(
            onDismissRequest = { respondTicketTarget = null },
            title = { Text(strings.p6.adminRespondTicketTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${ticket.displayName}: ${ticket.subject}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = ticketReplyInput,
                        onValueChange = { ticketReplyInput = it.take(500) },
                        label = { Text(strings.p6.adminReplyLabel) },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            onRespondSupportTicket(ticket, "IN_PROGRESS", ticketReplyInput.trim())
                            respondTicketTarget = null
                        },
                        enabled = !busy && ticketReplyInput.isNotBlank()
                    ) {
                        Text(strings.p6.adminInProgressBtn)
                    }
                    Button(
                        onClick = {
                            onRespondSupportTicket(ticket, "RESOLVED", ticketReplyInput.trim())
                            respondTicketTarget = null
                        },
                        enabled = !busy && ticketReplyInput.isNotBlank()
                    ) {
                        Text(strings.p6.adminResolveBtn)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { respondTicketTarget = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun StatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
