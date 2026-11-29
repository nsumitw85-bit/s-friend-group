package com.example.features.payment.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.core.config.LocalAppStrings
import com.example.data.model.AdminSettings
import com.example.data.model.PublicProfile
import com.example.features.payment.components.AdminPhonePeQrCard
import com.example.features.payment.components.PaymentSevenStepsCard
import com.example.features.payment.components.Phase7StatusBadge
import com.example.features.payment.viewmodel.PaymentViewModel
import com.example.ui.theme.DeepPlum
import com.example.ui.theme.WarmAmber
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumPaymentScreen(
    currentProfile: PublicProfile,
    adminSettings: AdminSettings,
    paymentViewModel: PaymentViewModel,
    onBack: () -> Unit,
    onOpenPaymentHistory: () -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val currentStatus by paymentViewModel.currentPaymentStatusState.collectAsStateWithLifecycle()
    val busy by paymentViewModel.busy.collectAsStateWithLifecycle()
    val banner by paymentViewModel.banner.collectAsStateWithLifecycle()

    var utrInput by remember { mutableStateOf("") }
    var payerNameInput by remember { mutableStateOf(currentProfile.displayName) }
    var notesInput by remember { mutableStateOf("") }
    var selectedReceiptUri by remember { mutableStateOf<Uri?>(null) }

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) selectedReceiptUri = uri
    }

    LaunchedEffect(banner) {
        val msg = banner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        paymentViewModel.clearBanner()
    }

    BackHandler(onBack = onBack)

    val priceInr = adminSettings.premiumPriceInr.takeIf { it > 0L } ?: 199L
    val durationDays = adminSettings.premiumDurationDays.takeIf { it > 0L } ?: 30L

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.premiumPlanName, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("phase7_payment_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                actions = {
                    TextButton(
                        onClick = onOpenPaymentHistory,
                        modifier = Modifier.testTag("phase7_payment_history_action")
                    ) {
                        Text(strings.p7.paymentHistoryScreenTitle)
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Phase7StatusBadge(status = currentStatus)
                }
                item {
                    PaymentSevenStepsCard()
                }
                item {
                    AdminPhonePeQrCard(
                        adminSettings = adminSettings,
                        priceInr = priceInr,
                        durationDays = durationDays,
                        onUpiCopied = { upi ->
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    String.format(Locale.getDefault(), strings.p6.upiIdCopiedMsg, upi)
                                )
                            }
                        }
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = utrInput,
                            onValueChange = { utrInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(strings.premiumUtrLabel) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = payerNameInput,
                            onValueChange = { payerNameInput = it },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(strings.premiumPayerNameLabel) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = notesInput,
                            onValueChange = { notesInput = it },
                            modifier = Modifier.fillMaxWidth(),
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
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (selectedReceiptUri != null) strings.p6.receiptSelectedChange
                                else strings.p6.uploadPaymentScreenshotBtn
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
                            onClick = {
                                paymentViewModel.submitPayment(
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
                                .height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WarmAmber,
                                contentColor = DeepPlum
                            )
                        ) {
                            if (busy) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.WorkspacePremium, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(strings.p6.submitTransactionBtn, fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenPaymentHistory,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Filled.History, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.p7.viewPaymentHistoryBtn)
                        }
                    }
                }
            }
        }
    }
}
