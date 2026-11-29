package com.example.features.massage.provider

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.config.AppConstants
import com.example.core.config.LocalAppStrings
import com.example.data.model.PrivateUserData
import com.example.data.model.PublicProfile
import com.example.features.massage.models.MassageCategoryModel
import com.example.features.massage.models.MassageProviderApplication
import com.example.features.massage.models.MassageProviderDocument
import com.example.features.massage.models.ProviderApplicationStatus
import com.example.ui.theme.CoralRose
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WellnessSage

/**
 * Full 14-field Massage Service Provider Registration & Resubmission screen.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProviderRegistrationScreen(
    currentProfile: PublicProfile,
    privateData: PrivateUserData?,
    userEmail: String,
    existingApplication: MassageProviderApplication?,
    uploadedDocs: List<MassageProviderDocument>,
    categories: List<MassageCategoryModel>,
    busy: Boolean,
    onUploadPhoto: (Uri, (String) -> Unit) -> Unit,
    onUploadDoc: (Uri, String, String, String, String, (MassageProviderDocument) -> Unit) -> Unit,
    onSaveOrSubmit: (
        fullName: String,
        displayName: String,
        photoUrl: String,
        mobileVerified: Boolean,
        email: String,
        city: String,
        district: String,
        serviceArea: String,
        providerGender: String,
        supportedClientGenders: List<String>,
        experienceYears: Int,
        qualifications: String,
        description: String,
        servicesOffered: List<String>,
        startingPriceInr: Int,
        availabilitySummary: String,
        documentUrls: List<String>,
        submitForReview: Boolean
    ) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val p8 = strings.p8
    val context = LocalContext.current

    var fullName by remember(existingApplication, privateData) {
        mutableStateOf(existingApplication?.fullName?.ifBlank { privateData?.fullName.orEmpty() } ?: privateData?.fullName.orEmpty())
    }
    var displayName by remember(existingApplication, currentProfile) {
        mutableStateOf(existingApplication?.displayName?.ifBlank { currentProfile.displayName } ?: currentProfile.displayName)
    }
    var photoUrl by remember(existingApplication) { mutableStateOf(existingApplication?.photoUrl.orEmpty()) }
    var email by remember(existingApplication, userEmail) {
        mutableStateOf(existingApplication?.email?.ifBlank { userEmail } ?: userEmail)
    }
    var city by remember(existingApplication, currentProfile) {
        mutableStateOf(existingApplication?.city?.ifBlank { currentProfile.cityOrVillage } ?: currentProfile.cityOrVillage)
    }
    var district by remember(existingApplication, currentProfile) {
        mutableStateOf(existingApplication?.district?.ifBlank { currentProfile.district } ?: currentProfile.district)
    }
    var serviceArea by remember(existingApplication) { mutableStateOf(existingApplication?.serviceArea.orEmpty()) }
    var providerGender by remember(existingApplication, currentProfile) {
        mutableStateOf(existingApplication?.providerGender?.ifBlank { currentProfile.gender } ?: currentProfile.gender)
    }
    var supportedClients by remember(existingApplication) {
        mutableStateOf(existingApplication?.supportedClientGenders?.ifEmpty { listOf("MALE", "FEMALE") } ?: listOf("MALE", "FEMALE"))
    }
    var experienceInput by remember(existingApplication) {
        mutableStateOf((existingApplication?.experienceYears ?: 2).toString())
    }
    var qualifications by remember(existingApplication) { mutableStateOf(existingApplication?.qualifications.orEmpty()) }
    var description by remember(existingApplication) { mutableStateOf(existingApplication?.description.orEmpty()) }
    var selectedCategories by remember(existingApplication) {
        mutableStateOf(existingApplication?.servicesOffered ?: emptyList())
    }
    var startingPriceInput by remember(existingApplication) {
        mutableStateOf((existingApplication?.startingPriceInr ?: 999).toString())
    }
    var availabilitySummary by remember(existingApplication) {
        mutableStateOf(existingApplication?.availabilitySummary?.ifBlank { "10:00 AM - 07:00 PM (Mon - Sat)" } ?: "10:00 AM - 07:00 PM (Mon - Sat)")
    }
    var docUrls by remember(existingApplication, uploadedDocs) {
        mutableStateOf(
            (existingApplication?.documentUrls.orEmpty() + uploadedDocs.map { it.storageUrl }).distinct()
        )
    }

    var districtExpanded by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onUploadPhoto(uri) { url -> photoUrl = url }
        }
    }
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val appId = existingApplication?.applicationId?.ifBlank { "mpa_${currentProfile.userId}" } ?: "mpa_${currentProfile.userId}"
            val provId = existingApplication?.providerId?.ifBlank { "mp_${currentProfile.userId}" } ?: "mp_${currentProfile.userId}"
            onUploadDoc(uri, appId, provId, "QUALIFICATION_CERTIFICATE", "Training / Business Certificate") { doc ->
                docUrls = (docUrls + doc.storageUrl).distinct()
            }
        }
    }

    val mobileVerified = privateData?.mobileVerified == true
    val isRejected = existingApplication?.status == ProviderApplicationStatus.REJECTED.code

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(p8.providerRegistrationTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("provider_reg_back")) {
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isRejected && existingApplication?.rejectionReason?.isNotBlank() == true) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = CoralRose.copy(alpha = 0.14f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Application Returned / Rejected", fontWeight = FontWeight.Bold, color = CoralRose)
                            Text(existingApplication.rejectionReason, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                Surface(shape = RoundedCornerShape(14.dp), color = WellnessSage.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(p8.providerUnverifiedWarning, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = if (mobileVerified) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (mobileVerified) strings.otpVerifiedBadge else strings.otpNotVerifiedBadge,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text(p8.providerFullNameLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("prov_reg_fullname"))
            }
            item {
                OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text(p8.providerDisplayNameLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("prov_reg_displayname"))
            }
            item {
                OutlinedButton(
                    onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (photoUrl.isBlank()) p8.providerPhotoUploadBtn else "${p8.providerPhotoUploadBtn} ✓")
                }
            }
            item {
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text(strings.emailLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text(p8.providerCityLabel) }, singleLine = true, modifier = Modifier.weight(1f))
                    FilterChip(
                        selected = district.isNotBlank(),
                        onClick = { districtExpanded = true },
                        label = { Text(district.ifBlank { p8.providerDistrictLabel }) },
                        modifier = Modifier.weight(1f)
                    )
                    DropdownMenu(expanded = districtExpanded, onDismissRequest = { districtExpanded = false }) {
                        AppConstants.MAHARASHTRA_DISTRICTS.forEach { d ->
                            DropdownMenuItem(text = { Text(d) }, onClick = {
                                district = d
                                districtExpanded = false
                            })
                        }
                    }
                }
            }
            item {
                OutlinedTextField(value = serviceArea, onValueChange = { serviceArea = it }, label = { Text(p8.providerServiceAreaLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("prov_reg_area"))
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = experienceInput, onValueChange = { experienceInput = it.filter { c -> c.isDigit() } }, label = { Text(p8.providerExperienceLabel) }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = startingPriceInput, onValueChange = { startingPriceInput = it.filter { c -> c.isDigit() } }, label = { Text(p8.providerPricingLabel) }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
            item {
                OutlinedTextField(value = qualifications, onValueChange = { qualifications = it }, label = { Text(p8.providerQualificationsLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            item {
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text(p8.providerDescriptionLabel) }, minLines = 3, modifier = Modifier.fillMaxWidth().testTag("prov_reg_bio"))
            }
            item {
                Text(p8.providerServicesOfferedLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { cat ->
                        val checked = cat.name in selectedCategories
                        FilterChip(
                            selected = checked,
                            onClick = {
                                selectedCategories = if (checked) selectedCategories - cat.name else selectedCategories + cat.name
                            },
                            label = { Text(cat.name) }
                        )
                    }
                }
            }
            item {
                Text("Provider Gender & Supported Clients", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("FEMALE", "MALE").forEach { g ->
                        FilterChip(selected = providerGender == g, onClick = { providerGender = g }, label = { Text("I am $g") })
                    }
                    listOf("MALE", "FEMALE").forEach { cg ->
                        val active = cg in supportedClients
                        FilterChip(
                            selected = active,
                            onClick = {
                                supportedClients = if (active) supportedClients - cg else supportedClients + cg
                            },
                            label = { Text("Clients: $cg") }
                        )
                    }
                }
            }
            item {
                OutlinedTextField(value = availabilitySummary, onValueChange = { availabilitySummary = it }, label = { Text(p8.providerAvailabilityLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
            item {
                OutlinedButton(
                    onClick = { docPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.fillMaxWidth().testTag("prov_reg_upload_doc_btn")
                ) {
                    Icon(Icons.Filled.UploadFile, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("${p8.providerDocUploadBtn} (${docUrls.size} uploaded)")
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            onSaveOrSubmit(
                                fullName, displayName, photoUrl, mobileVerified, email, city, district,
                                serviceArea, providerGender, supportedClients,
                                experienceInput.toIntOrNull() ?: 1, qualifications, description,
                                selectedCategories, startingPriceInput.toIntOrNull() ?: 999,
                                availabilitySummary, docUrls, false
                            )
                        },
                        enabled = !busy,
                        modifier = Modifier.weight(1f).testTag("prov_reg_draft_btn")
                    ) { Text(p8.providerSaveDraftBtn) }

                    Button(
                        onClick = {
                            onSaveOrSubmit(
                                fullName, displayName, photoUrl, mobileVerified, email, city, district,
                                serviceArea, providerGender, supportedClients,
                                experienceInput.toIntOrNull() ?: 1, qualifications, description,
                                selectedCategories, startingPriceInput.toIntOrNull() ?: 999,
                                availabilitySummary, docUrls, true
                            )
                        },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
                        modifier = Modifier.weight(1f).testTag("prov_reg_submit_btn")
                    ) {
                        if (busy) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        } else {
                            Text(if (isRejected) p8.providerResubmitBtn else p8.providerSubmitAppBtn)
                        }
                    }
                }
            }
        }
    }
}
