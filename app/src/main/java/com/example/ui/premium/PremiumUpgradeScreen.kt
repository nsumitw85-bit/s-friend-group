package com.example.ui.premium

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.config.LocalAppStrings
import com.example.core.firebase.PremiumAccessManager
import com.example.data.model.AdminSettings
import com.example.data.model.PremiumPaymentRequest
import com.example.data.model.PublicProfile
import com.example.features.payment.components.PaymentSevenStepsCard
import com.example.features.payment.components.Phase7StatusBadge
import com.example.features.payment.models.Phase7PaymentStatus
import com.example.ui.components.BrandLogoBadge
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.RoyalPlum
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

private data class UpgradeHighlightBenefit(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val accent: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumUpgradeScreen(
    currentProfile: PublicProfile,
    adminSettings: AdminSettings,
    viewModel: PremiumViewModel,
    onBack: () -> Unit,
    onOpenMembershipDetails: () -> Unit = {},
    onOpenPaymentHistory: () -> Unit = {},
    onCancelPendingRequest: (PremiumPaymentRequest) -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }

    val entitlement by viewModel.entitlementState.collectAsStateWithLifecycle()
    val isPremium by viewModel.isPremiumState.collectAsStateWithLifecycle()
    val paymentRequests by viewModel.paymentRequestsState.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val banner by viewModel.banner.collectAsStateWithLifecycle()

    var utrInput by remember { mutableStateOf("") }
    var payerNameInput by remember { mutableStateOf(currentProfile.displayName) }
    var notesInput by remember { mutableStateOf("") }
    var selectedReceiptUri by remember { mutableStateOf<Uri?>(null) }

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

    val coreBenefits = remember(strings) {
        listOf(
            UpgradeHighlightBenefit(
                id = "badge",
                title = strings.p6.featBadgeTitle,
                description = strings.p6.featBadgeDesc,
                icon = Icons.Filled.WorkspacePremium,
                accent = WarmAmber
            ),
            UpgradeHighlightBenefit(
                id = "search",
                title = strings.p6.featAdvFriendSearchTitle,
                description = strings.p6.featAdvFriendSearchDesc,
                icon = Icons.Filled.Search,
                accent = SaffronGold
            ),
            UpgradeHighlightBenefit(
                id = "visitor_history",
                title = strings.p6.featVisitorsTitle,
                description = strings.p6.featVisitorsDesc,
                icon = Icons.Filled.Visibility,
                accent = Color(0xFF34D399)
            )
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.p6.premiumUpgradeTitle,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("premium_upgrade_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.back
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = onOpenMembershipDetails,
                        modifier = Modifier.testTag("upgrade_view_membership_action")
                    ) {
                        Text(strings.p6.manageBtn)
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 620.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Luxury Gradient Hero Banner
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(26.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        border = BorderStroke(1.5.dp, WarmAmber.copy(alpha = 0.65f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = listOf(DeepPlum, RoyalPlum)
                                    )
                                )
                                .padding(20.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    BrandLogoBadge(size = 54.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        PremiumBadgeChip(label = strings.premiumBadgeLabel)
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = strings.premiumPlanName,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }

                                Text(
                                    text = strings.p6.premiumUpgradeHeroSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE5DCF5)
                                )

                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                        color = Color.White
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White.copy(alpha = 0.12f)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                                else -> WarmAmber
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = when {
                                                    isPremium -> "${strings.premiumActiveLabel} • $remainingDays ${strings.p6.daysLeftSuffix}"
                                                    isExpired -> strings.premiumExpiredLabel
                                                    else -> strings.premiumFreePlanLabel
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                            entitlement?.expiryTimestamp?.toDate()?.let { expiry ->
                                                val prefix = if (isPremium) strings.p6.validUntilPrefix else strings.p6.expiredOnPrefix
                                                Text(
                                                    text = "$prefix ${dateFormat.format(expiry)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color(0xFFDCD2EE)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Highlighted Core Benefits (Badge, Search, Visitor History)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = strings.p6.featuredBenefitsTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        coreBenefits.forEach { benefit ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("upgrade_benefit_${benefit.id}"),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = benefit.accent.copy(alpha = 0.16f),
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = benefit.icon,
                                                contentDescription = benefit.title,
                                                tint = benefit.accent,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = benefit.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = benefit.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = SuccessGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        ) {
                            Text(
                                text = strings.p6.moreBenefitsIncludedNote,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // 2B. 7-Step PhonePe Payment Guide
                item {
                    PaymentSevenStepsCard()
                }

                // 3. PhonePe QR Code Placeholder + Transaction Submission Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.QrCodeScanner,
                                            contentDescription = strings.p6.scanWithPhonePeLabel,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.p6.scanWithPhonePeLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${adminSettings.phonePeDisplayLabel} • ₹$priceInr / $durationDays ${strings.p6.daysUnit}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            // PhonePe QR Image Container (Admin-uploaded QR or built-in placeholder)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.45f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = Color.White,
                                        shadowElevation = 3.dp,
                                        modifier = Modifier.size(216.dp)
                                    ) {
                                        if (adminSettings.phonePeQrImageUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = adminSettings.phonePeQrImageUrl,
                                                contentDescription = strings.p6.scanWithPhonePeLabel,
                                                placeholder = painterResource(id = R.drawable.img_phonepe_qr_placeholder),
                                                error = painterResource(id = R.drawable.img_phonepe_qr_placeholder),
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(10.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .testTag("phonepe_qr_uploaded_image"),
                                                contentScale = ContentScale.Fit
                                            )
                                        } else {
                                            Image(
                                                painter = painterResource(id = R.drawable.img_phonepe_qr_placeholder),
                                                contentDescription = strings.p6.qrPlaceholderCaption,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(10.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .testTag("phonepe_qr_placeholder_image"),
                                                contentScale = ContentScale.Fit
                                            )
                                        }
                                    }
                                    if (adminSettings.phonePeUpiId.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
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
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.testTag("upgrade_upi_id_text")
                                                    )
                                                }
                                                FilledTonalButton(
                                                    onClick = {
                                                        clipboardManager.setText(AnnotatedString(adminSettings.phonePeUpiId))
                                                        scope.launch {
                                                            snackbarHostState.showSnackbar(
                                                                String.format(
                                                                    Locale.getDefault(),
                                                                    strings.p6.upiIdCopiedMsg,
                                                                    adminSettings.phonePeUpiId
                                                                )
                                                            )
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .testTag("copy_upi_id_button"),
                                                    shape = RoundedCornerShape(12.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.ContentCopy,
                                                        contentDescription = strings.p6.copyUpiIdBtn,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(strings.p6.copyUpiIdBtn, fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = if (adminSettings.phonePeQrImageUrl.isNotBlank()) {
                                            adminSettings.phonePeDisplayLabel
                                        } else {
                                            strings.p6.qrPlaceholderCaption
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = adminSettings.phonePeQrNote.ifBlank { strings.premiumPaymentInstructionsBody },
                                        style = MaterialTheme.typography.bodySmall,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                            Text(
                                text = strings.p6.uploadPaymentProofHeader,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )

                            OutlinedTextField(
                                value = utrInput,
                                onValueChange = { utrInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("upgrade_utr_input"),
                                label = { Text(strings.premiumUtrLabel) },
                                placeholder = { Text("e.g. T261128145901234567890") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )

                            OutlinedTextField(
                                value = payerNameInput,
                                onValueChange = { payerNameInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("upgrade_payer_name_input"),
                                label = { Text(strings.premiumPayerNameLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )

                            OutlinedTextField(
                                value = notesInput,
                                onValueChange = { notesInput = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("upgrade_payment_notes_input"),
                                label = { Text(strings.premiumPaymentNotesLabel) },
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp)
                            )

                            OutlinedButton(
                                onClick = {
                                    receiptPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("upgrade_pick_receipt_btn"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (selectedReceiptUri != null) {
                                        strings.p6.receiptSelectedChange
                                    } else {
                                        strings.p6.uploadPaymentScreenshotBtn
                                    }
                                )
                            }

                            if (selectedReceiptUri != null) {
                                AsyncImage(
                                    model = selectedReceiptUri,
                                    contentDescription = strings.premiumAttachReceiptBtn,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(140.dp)
                                        .clip(RoundedCornerShape(14.dp)),
                                    contentScale = ContentScale.Crop
                                )
                            }

                            Button(
                                onClick = {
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
                                },
                                enabled = !busy && adminSettings.paymentRequestsEnabled,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("submit_transaction_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WarmAmber,
                                    contentColor = DeepPlum
                                )
                            ) {
                                if (busy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = DeepPlum
                                    )
                                } else {
                                    Icon(Icons.Filled.WorkspacePremium, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = strings.p6.submitTransactionBtn,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Latest Submitted Verification Status (if any)
                if (latestRequest != null) {
                    item {
                        UpgradeVerificationStatusCard(
                            latestRequest = latestRequest,
                            dateFormat = dateFormat,
                            onCancelPendingRequest = { onCancelPendingRequest(latestRequest) }
                        )
                    }
                }

                // 5. Link to Payment History & full Membership Details
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onOpenPaymentHistory,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("upgrade_open_payment_history_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.History, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.p7.viewPaymentHistoryBtn)
                        }
                        OutlinedButton(
                            onClick = onOpenMembershipDetails,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("upgrade_open_membership_details_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.p6.viewMembershipDetailsBtn)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpgradeVerificationStatusCard(
    latestRequest: PremiumPaymentRequest,
    dateFormat: SimpleDateFormat,
    onCancelPendingRequest: () -> Unit = {}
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
        modifier = Modifier
            .fillMaxWidth()
            .testTag("upgrade_verification_status_card"),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.p6.utrReferenceLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = latestRequest.utrNumber,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.p6.amountPlanLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "₹${latestRequest.amountInr} / ${latestRequest.durationDays} ${strings.p6.daysUnit}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            latestRequest.createdAt?.toDate()?.let {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.p6.submittedOnLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = dateFormat.format(it),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (latestRequest.rejectionReason.isNotBlank()) {
                Text(
                    text = "${strings.p7.rejectionReasonLabel}: ${latestRequest.rejectionReason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else if (latestRequest.adminNotes.isNotBlank()) {
                Text(
                    text = "${strings.p6.adminNotePrefix} ${latestRequest.adminNotes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (status.isCancellableByUser()) {
                OutlinedButton(
                    onClick = onCancelPendingRequest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("upgrade_cancel_pending_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(strings.p7.cancelRequestBtn, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
