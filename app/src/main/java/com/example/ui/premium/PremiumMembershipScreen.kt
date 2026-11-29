package com.example.ui.premium

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.config.LocalAppStrings
import com.example.core.firebase.PremiumAccessManager
import com.example.data.model.AdminSettings
import com.example.data.model.PaymentRequestStatus
import com.example.data.model.PremiumEntitlement
import com.example.data.model.PremiumFeatureId
import com.example.data.model.PremiumPaymentHistory
import com.example.data.model.PremiumPaymentRequest
import com.example.data.model.PublicProfile
import com.example.features.payment.components.PaymentSevenStepsCard
import com.example.features.payment.components.Phase7StatusBadge
import com.example.features.payment.models.Phase7PaymentStatus
import com.example.ui.components.BrandLogoBadge
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumMembershipScreen(
    currentProfile: PublicProfile,
    adminSettings: AdminSettings,
    viewModel: PremiumViewModel,
    onBack: () -> Unit,
    onOpenLockedFeature: (PremiumFeatureId) -> Unit,
    onOpenUnlockedFeature: (PremiumFeatureId) -> Unit,
    onOpenUpgradeScreen: () -> Unit = {},
    onOpenPaymentHistory: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    val entitlement by viewModel.entitlementState.collectAsStateWithLifecycle()
    val isPremium by viewModel.isPremiumState.collectAsStateWithLifecycle()
    val paymentRequests by viewModel.paymentRequestsState.collectAsStateWithLifecycle()
    val paymentHistory by viewModel.paymentHistoryState.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val banner by viewModel.banner.collectAsStateWithLifecycle()

    var utrInput by remember { mutableStateOf("") }
    var payerNameInput by remember { mutableStateOf(currentProfile.displayName) }
    var notesInput by remember { mutableStateOf("") }
    var selectedReceiptUri by remember { mutableStateOf<Uri?>(null) }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val scope = rememberCoroutineScope()

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedReceiptUri = uri
        }
    }

    LaunchedEffect(banner) {
        val msg = banner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBanner()
    }

    BackHandler(onBack = onBack)

    val priceInr = adminSettings.premiumPriceInr.takeIf { it > 0L } ?: 199L
    val durationDays = adminSettings.premiumDurationDays.takeIf { it > 0L } ?: 30L
    val remainingDays = remember(entitlement, isPremium) {
        if (isPremium) PremiumAccessManager.remainingDays() else 0L
    }
    val isExpired = remember(entitlement, isPremium) {
        !isPremium && PremiumAccessManager.isExpiredWithinRecord()
    }
    val latestRequest = paymentRequests.firstOrNull()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.premiumPlanName, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("premium_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.back
                        )
                    }
                },
                actions = {
                    androidx.compose.material3.TextButton(
                        onClick = onOpenUpgradeScreen,
                        modifier = Modifier.testTag("membership_open_upgrade_btn")
                    ) {
                        Text(strings.premiumUpgradeBtn)
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Header Card: Logo, Badge, Price, Subscribe/Renew CTA
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    border = BorderStroke(1.5.dp, WarmAmber.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            BrandLogoBadge(size = 56.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                PremiumBadgeChip(label = strings.premiumBadgeLabel)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = strings.premiumPlanName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "₹$priceInr",
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = WarmAmber
                            )
                            Text(
                                text = "/ $durationDays ${strings.p6.daysUnit}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = when {
                                        isPremium -> Icons.Filled.CheckCircle
                                        isExpired -> Icons.Filled.History
                                        else -> Icons.Filled.Lock
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        isPremium -> SuccessGreen
                                        isExpired -> WarningAmber
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when {
                                            isPremium -> "${strings.premiumActiveLabel} • $remainingDays ${strings.p6.daysLeftSuffix}"
                                            isExpired -> strings.premiumExpiredLabel
                                            else -> strings.premiumFreePlanLabel
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val expiryText = entitlement?.expiryTimestamp?.toDate()?.let {
                                        dateFormat.format(it)
                                    }
                                    if (expiryText != null) {
                                        Text(
                                            text = if (isPremium) "${strings.p6.validUntilPrefix} $expiryText" else "${strings.p6.expiredOnPrefix} $expiryText",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                scope.launch {
                                    listState.animateScrollToItem(2)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("premium_subscribe_cta_btn"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WarmAmber,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(Icons.Filled.WorkspacePremium, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isPremium || isExpired) {
                                    "${strings.premiumRenewNowBtn} • ₹$priceInr / $durationDays ${strings.p6.daysUnit}"
                                } else {
                                    "${strings.premiumSubscribeNowBtn} • ₹$priceInr / $durationDays ${strings.p6.daysUnit}"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // My Premium Membership Section
            item {
                MyMembershipSummaryCard(
                    entitlement = entitlement,
                    isPremium = isPremium,
                    isExpired = isExpired,
                    remainingDays = remainingDays,
                    dateFormat = dateFormat
                )
            }

            // 7-Step PhonePe Instructions Guide
            item {
                PaymentSevenStepsCard()
            }

            // PhonePe QR Instructions & Manual Payment Submission Form
            item {
                PhonePePaymentSubmissionCard(
                    adminSettings = adminSettings,
                    priceInr = priceInr,
                    durationDays = durationDays,
                    utrInput = utrInput,
                    onUtrChange = { utrInput = it },
                    payerNameInput = payerNameInput,
                    onPayerNameChange = { payerNameInput = it },
                    notesInput = notesInput,
                    onNotesChange = { notesInput = it },
                    selectedReceiptUri = selectedReceiptUri,
                    onPickReceipt = {
                        receiptPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    busy = busy,
                    onUpiCopied = { upi ->
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                String.format(Locale.getDefault(), strings.p6.upiIdCopiedMsg, upi)
                            )
                        }
                    },
                    onSubmit = {
                        viewModel.submitPayment(
                            context = context,
                            currentProfile = currentProfile,
                            adminSettings = adminSettings,
                            utrNumber = utrInput,
                            payerName = payerNameInput,
                            userNotes = notesInput,
                            receiptImageUri = selectedReceiptUri,
                            onSuccess = {
                                utrInput = ""
                                notesInput = ""
                                selectedReceiptUri = null
                            }
                        )
                    }
                )
            }

            // Latest Payment Verification Status
            if (latestRequest != null) {
                item {
                    PaymentVerificationStatusCard(
                        latestRequest = latestRequest,
                        dateFormat = dateFormat
                    )
                }
            }

            // All 10 Premium Benefits (interactive: locked opens PremiumLockedScreen, unlocked opens feature)
            item {
                Text(
                    text = strings.premiumBenefitsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(premiumFeatureCatalog(strings), key = { it.featureId.id }) { item ->
                val unlocked = PremiumAccessManager.checkFeatureAccess(item.featureId.id)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("premium_benefit_${item.featureId.id}")
                        .clickable {
                            if (unlocked) {
                                onOpenUnlockedFeature(item.featureId)
                            } else {
                                onOpenLockedFeature(item.featureId)
                            }
                        },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (unlocked) {
                                SuccessGreen.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier.size(42.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = if (unlocked) SuccessGreen else WarmAmber,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = if (unlocked) Icons.Filled.ChevronRight else Icons.Filled.Lock,
                            contentDescription = if (unlocked) strings.p6.lockActionOpen else strings.p6.lockActionLocked,
                            tint = if (unlocked) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Payment History Section + Dedicated Screen Link
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.premiumPaymentHistoryTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    androidx.compose.material3.TextButton(
                        onClick = onOpenPaymentHistory,
                        modifier = Modifier.testTag("membership_view_full_history_btn")
                    ) {
                        Text(strings.p7.viewPaymentHistoryBtn)
                    }
                }
            }

            if (paymentHistory.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            text = strings.p6.noPaymentHistoryYet,
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(paymentHistory, key = { it.id.ifBlank { it.historyId } }) { history ->
                    PaymentHistoryItemCard(history = history, dateFormat = dateFormat)
                }
            }
        }
    }
}

@Composable
private fun MyMembershipSummaryCard(
    entitlement: PremiumEntitlement?,
    isPremium: Boolean,
    isExpired: Boolean,
    remainingDays: Long,
    dateFormat: SimpleDateFormat
) {
    val strings = LocalAppStrings.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = strings.premiumMyMembershipTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            InfoPairRow(strings.p6.planLabel, strings.premiumPlanName)
            InfoPairRow(
                strings.p6.statusLabel,
                when {
                    isPremium -> String.format(Locale.getDefault(), strings.p6.statusActiveRemaining, remainingDays)
                    isExpired -> strings.p6.statusExpiredFree
                    else -> strings.p6.statusFreePlan
                }
            )
            val startStr = entitlement?.startTimestamp?.toDate()?.let { dateFormat.format(it) } ?: strings.p6.notActivatedLabel
            val endStr = entitlement?.expiryTimestamp?.toDate()?.let { dateFormat.format(it) } ?: "—"
            InfoPairRow(strings.p6.startDateLabel, startStr)
            InfoPairRow(strings.p6.expiryDateLabel, endStr)
            if (!entitlement?.subscriptionId.isNullOrBlank()) {
                InfoPairRow(strings.p6.subscriptionIdLabel, entitlement?.subscriptionId.orEmpty())
            }
            Text(
                text = strings.p6.expiryAutoRevertNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun InfoPairRow(label: String, value: String) {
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

@Composable
private fun PhonePePaymentSubmissionCard(
    adminSettings: AdminSettings,
    priceInr: Long,
    durationDays: Long,
    utrInput: String,
    onUtrChange: (String) -> Unit,
    payerNameInput: String,
    onPayerNameChange: (String) -> Unit,
    notesInput: String,
    onNotesChange: (String) -> Unit,
    selectedReceiptUri: Uri?,
    onPickReceipt: () -> Unit,
    busy: Boolean,
    onUpiCopied: (String) -> Unit,
    onSubmit: () -> Unit
) {
    val strings = LocalAppStrings.current
    val clipboardManager = LocalClipboardManager.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.QrCode2,
                    contentDescription = "PhonePe QR",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = strings.premiumPaymentInstructionsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = adminSettings.phonePeDisplayLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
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
                        if (adminSettings.phonePeQrImageUrl.isNotBlank()) {
                            AsyncImage(
                                model = adminSettings.phonePeQrImageUrl,
                                contentDescription = "PhonePe QR Code",
                                placeholder = painterResource(id = R.drawable.img_phonepe_qr_placeholder),
                                error = painterResource(id = R.drawable.img_phonepe_qr_placeholder),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_phonepe_qr_placeholder),
                                contentDescription = "PhonePe QR Code",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }

                    Text(
                        text = "${strings.p6.officialPhonePeQrTitle} • ₹$priceInr / $durationDays ${strings.p6.daysUnit}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    if (adminSettings.phonePeUpiId.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.p6.upiIdLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = adminSettings.phonePeUpiId,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(adminSettings.phonePeUpiId))
                                        onUpiCopied(adminSettings.phonePeUpiId)
                                    },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("membership_copy_upi_btn"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = strings.p6.copyUpiIdBtn, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.p6.copyUpiIdBtn)
                                }
                            }
                        }
                    }

                    Text(
                        text = adminSettings.phonePeQrNote.ifBlank { strings.premiumPaymentInstructionsBody },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Text(
                text = strings.p6.uploadPaymentProofHeader,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = utrInput,
                onValueChange = onUtrChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("premium_utr_input"),
                label = { Text(strings.premiumUtrLabel) },
                placeholder = { Text("e.g. T261128145901234567890") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedTextField(
                value = payerNameInput,
                onValueChange = onPayerNameChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("premium_payer_name_input"),
                label = { Text(strings.premiumPayerNameLabel) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedTextField(
                value = notesInput,
                onValueChange = onNotesChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("premium_payment_notes_input"),
                label = { Text(strings.premiumPaymentNotesLabel) },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp)
            )

            OutlinedButton(
                onClick = onPickReceipt,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("premium_pick_receipt_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.AttachFile, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (selectedReceiptUri != null) strings.p6.receiptSelectedChange
                    else strings.premiumAttachReceiptBtn
                )
            }

            if (selectedReceiptUri != null) {
                AsyncImage(
                    model = selectedReceiptUri,
                    contentDescription = "Selected payment receipt",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            Button(
                onClick = onSubmit,
                enabled = !busy && adminSettings.paymentRequestsEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_phonepe_payment_btn"),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(strings.premiumSubmitPaymentBtn, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PaymentVerificationStatusCard(
    latestRequest: PremiumPaymentRequest,
    dateFormat: SimpleDateFormat
) {
    val strings = LocalAppStrings.current
    val status = Phase7PaymentStatus.fromLegacy(latestRequest.status)
    val badgeColor = when (status) {
        Phase7PaymentStatus.APPROVED -> SuccessGreen
        Phase7PaymentStatus.REJECTED -> MaterialTheme.colorScheme.error
        Phase7PaymentStatus.CANCELLED, Phase7PaymentStatus.NOT_SUBMITTED -> MaterialTheme.colorScheme.onSurfaceVariant
        Phase7PaymentStatus.SUBMITTED,
        Phase7PaymentStatus.PENDING_VERIFICATION,
        Phase7PaymentStatus.UNDER_REVIEW -> WarningAmber
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.PendingActions, contentDescription = null, tint = badgeColor)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.premiumVerificationStatusTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Phase7StatusBadge(status = status)
            }
            InfoPairRow(strings.p6.utrReferenceLabel, latestRequest.utrNumber)
            InfoPairRow(strings.p6.amountPlanLabel, "₹${latestRequest.amountInr} / ${latestRequest.durationDays} ${strings.p6.daysUnit}")
            latestRequest.createdAt?.toDate()?.let {
                InfoPairRow(strings.p6.submittedOnLabel, dateFormat.format(it))
            }
            if (latestRequest.adminNotes.isNotBlank()) {
                Text(
                    text = "${strings.p6.adminNotePrefix} ${latestRequest.adminNotes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PaymentHistoryItemCard(
    history: PremiumPaymentHistory,
    dateFormat: SimpleDateFormat
) {
    val strings = LocalAppStrings.current
    val status = PaymentRequestStatus.fromCode(history.status)
    val color = when (status) {
        PaymentRequestStatus.APPROVED -> SuccessGreen
        PaymentRequestStatus.REJECTED, PaymentRequestStatus.EXPIRED -> MaterialTheme.colorScheme.error
        else -> WarningAmber
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "₹${history.amountInr} • UTR ${history.utrNumber}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                val timeStr = history.createdAt?.toDate()?.let { dateFormat.format(it) } ?: strings.p6.recentLabel
                Text(
                    text = "$timeStr • ${history.adminNotes.ifBlank { history.planName }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = color.copy(alpha = 0.15f)
            ) {
                Text(
                    text = status.code.replace('_', ' '),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
        }
    }
}
