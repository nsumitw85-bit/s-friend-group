package com.example.features.massage.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.config.LocalAppStrings
import com.example.data.model.AdminSettings
import com.example.features.massage.models.MassageBookingModel
import com.example.features.massage.models.MassageSettingsModel
import com.example.ui.theme.WellnessSage

/**
 * Dedicated, strictly isolated Massage Booking Payment Screen.
 * Always submits with `paymentPurpose = MASSAGE_BOOKING` and exact `booking.servicePriceInr`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MassagePaymentScreen(
    booking: MassageBookingModel,
    massageSettings: MassageSettingsModel,
    fallbackAdminSettings: AdminSettings,
    busy: Boolean,
    onBack: () -> Unit,
    onSubmitPayment: (
        utrNumber: String,
        payerName: String,
        notes: String,
        receiptUri: Uri?
    ) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val p8 = strings.p8
    val clipboard = LocalClipboardManager.current

    val effectiveQrUrl = massageSettings.phonePeQrImageUrl.ifBlank { fallbackAdminSettings.phonePeQrImageUrl }
    val effectiveUpiId = massageSettings.phonePeUpiId.ifBlank { fallbackAdminSettings.phonePeUpiId }
    val effectiveLabel = massageSettings.phonePeReceiverLabel.ifBlank { fallbackAdminSettings.phonePeDisplayLabel }

    var utrInput by remember { mutableStateOf("") }
    var payerNameInput by remember { mutableStateOf("") }
    var notesInput by remember { mutableStateOf("") }
    var receiptUri by remember { mutableStateOf<Uri?>(null) }

    val receiptPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) receiptUri = uri
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(p8.massagePaymentTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("massage_payment_back")) {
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
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WellnessSage.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(p8.massagePaymentPurposeBadge, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = WellnessSage)
                        Text(p8.massagePaymentIsolationNote, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${booking.serviceName} (${booking.providerName})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${p8.bookingIdLabel}: ${booking.bookingId}", style = MaterialTheme.typography.labelSmall)
                        Text("${p8.bookingDateTimeLabel}: ${booking.bookingDate} • ${booking.bookingTime}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "${p8.servicePriceLabel}: ₹${booking.servicePriceInr}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = WellnessSage
                        )
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(effectiveLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (effectiveQrUrl.isNotBlank()) {
                            AsyncImage(
                                model = effectiveQrUrl,
                                contentDescription = "PhonePe Massage Payment QR",
                                modifier = Modifier
                                    .size(210.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Fit
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(180.dp)
                            ) {
                                Icon(Icons.Filled.QrCode2, contentDescription = "PhonePe QR Placeholder", modifier = Modifier.padding(32.dp))
                            }
                        }
                        if (effectiveUpiId.isNotBlank()) {
                            OutlinedButton(
                                onClick = { clipboard.setText(AnnotatedString(effectiveUpiId)) },
                                modifier = Modifier.testTag("massage_copy_upi_btn")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("UPI: $effectiveUpiId")
                            }
                        }
                        Text(massageSettings.paymentInstructions, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = utrInput,
                        onValueChange = { utrInput = it.take(32) },
                        label = { Text(strings.p7.paymentUtrLabel) },
                        placeholder = { Text(strings.p7.paymentUtrPlaceholder) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("massage_payment_utr_input")
                    )
                    OutlinedTextField(
                        value = payerNameInput,
                        onValueChange = { payerNameInput = it.take(80) },
                        label = { Text(strings.p7.paymentPayerNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notesInput,
                        onValueChange = { notesInput = it.take(200) },
                        label = { Text(strings.p7.paymentNotesLabel) },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            receiptPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("massage_upload_receipt_btn")
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (receiptUri == null) strings.p7.paymentUploadReceiptButton else strings.p7.paymentChangeReceiptButton)
                    }
                    if (receiptUri != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = WellnessSage)
                            Spacer(Modifier.width(6.dp))
                            Text("Receipt screenshot attached", style = MaterialTheme.typography.labelMedium, color = WellnessSage)
                        }
                    }
                    Text(
                        text = p8.receiptProofDisclaimer,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { onSubmitPayment(utrInput, payerNameInput, notesInput, receiptUri) },
                        enabled = !busy && utrInput.trim().length >= 6 && receiptUri != null,
                        colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_massage_payment_btn")
                    ) {
                        if (busy) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Text("${p8.submitMassagePaymentBtn} (₹${booking.servicePriceInr})")
                        }
                    }
                }
            }
        }
    }
}
