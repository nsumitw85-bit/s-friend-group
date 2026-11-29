package com.example.features.massage.provider

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.config.LocalAppStrings
import com.example.features.massage.models.MassageProviderModel
import com.example.ui.theme.WellnessSage

@Composable
fun ProviderProfileEditContent(
    provider: MassageProviderModel,
    busy: Boolean,
    onUploadPhoto: (Uri, (String) -> Unit) -> Unit,
    onSaveProfile: (
        displayName: String,
        city: String,
        district: String,
        serviceArea: String,
        qualifications: String,
        bio: String,
        businessLocationLabel: String,
        startingFeeInr: Int,
        photoUrl: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val p8 = strings.p8

    var displayName by remember(provider) { mutableStateOf(provider.displayName) }
    var city by remember(provider) { mutableStateOf(provider.city) }
    var district by remember(provider) { mutableStateOf(provider.district) }
    var serviceArea by remember(provider) { mutableStateOf(provider.serviceArea) }
    var qualifications by remember(provider) { mutableStateOf(provider.qualifications) }
    var bio by remember(provider) { mutableStateOf(provider.bio) }
    var venueLabel by remember(provider) { mutableStateOf(provider.businessLocationLabel) }
    var startingFee by remember(provider) { mutableStateOf(provider.startingFeeInr.toString()) }
    var photoUrl by remember(provider) { mutableStateOf(provider.photoUrl) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onUploadPhoto(uri) { photoUrl = it }
        }
    }

    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth()) {
            Text(p8.providerPhotoUploadBtn)
        }
        OutlinedTextField(value = displayName, onValueChange = { displayName = it }, label = { Text(p8.providerDisplayNameLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text(p8.providerCityLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = district, onValueChange = { district = it }, label = { Text(p8.providerDistrictLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = serviceArea, onValueChange = { serviceArea = it }, label = { Text(p8.providerServiceAreaLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = venueLabel, onValueChange = { venueLabel = it }, label = { Text("Permitted Wellness Center Name & Locality") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = qualifications, onValueChange = { qualifications = it }, label = { Text(p8.providerQualificationsLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = startingFee, onValueChange = { startingFee = it.filter { c -> c.isDigit() } }, label = { Text(p8.providerPricingLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text(p8.providerDescriptionLabel) }, minLines = 3, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = {
                onSaveProfile(
                    displayName, city, district, serviceArea, qualifications, bio,
                    venueLabel, startingFee.toIntOrNull() ?: provider.startingFeeInr, photoUrl
                )
            },
            enabled = !busy,
            colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(strings.saveChanges)
        }
    }
}
