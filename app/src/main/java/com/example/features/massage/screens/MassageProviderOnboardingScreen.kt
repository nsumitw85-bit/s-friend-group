package com.example.features.massage.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.config.AppConstants
import com.example.core.config.LocalAppStrings
import com.example.data.model.PublicProfile
import com.example.features.massage.components.MassagePrivacyGuardChip
import com.example.features.massage.components.MassageScaffoldBanner

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MassageProviderOnboardingScreen(
    currentProfile: PublicProfile,
    busy: Boolean,
    onBack: () -> Unit,
    onSubmitApplication: (
        displayName: String,
        providerGender: String,
        district: String,
        city: String,
        bio: String,
        categories: List<String>,
        clientGenders: List<String>,
        experienceYears: Int,
        startingFeeInr: Int
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    var displayName by remember { mutableStateOf(currentProfile.displayName) }
    var providerGender by remember { mutableStateOf("FEMALE") }
    var district by remember { mutableStateOf(currentProfile.district.ifBlank { "Pune" }) }
    var city by remember { mutableStateOf(currentProfile.cityOrVillage.ifBlank { "Pune" }) }
    var bio by remember { mutableStateOf("") }
    var selectedCategories by remember { mutableStateOf(setOf("Relaxation Massage")) }
    var clientGenders by remember { mutableStateOf(setOf("MALE", "FEMALE")) }
    var experienceYears by remember { mutableStateOf("2") }
    var startingFee by remember { mutableStateOf("999") }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.p7.massageOnboardingTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("massage_onboarding_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                }
            )
        },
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { MassageScaffoldBanner() }
                item {
                    Text(
                        text = strings.p7.massageOnboardingNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                item { MassagePrivacyGuardChip() }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it.take(60) },
                            label = { Text("Therapist Display Name") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        RowGenderChips(
                            title = "Therapist Gender",
                            options = listOf("FEMALE", "MALE"),
                            selected = setOf(providerGender),
                            onToggle = { providerGender = it }
                        )
                        OutlinedTextField(
                            value = district,
                            onValueChange = { district = it.take(50) },
                            label = { Text("Maharashtra District") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it.take(50) },
                            label = { Text("City / Area") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        Text(
                            text = strings.p7.massageCategoriesHeader,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppConstants.MASSAGE_SERVICE_CATEGORIES.forEach { cat ->
                                FilterChip(
                                    selected = cat in selectedCategories,
                                    onClick = {
                                        selectedCategories = if (cat in selectedCategories) {
                                            selectedCategories - cat
                                        } else {
                                            selectedCategories + cat
                                        }
                                    },
                                    label = { Text(cat) }
                                )
                            }
                        }
                        RowGenderChips(
                            title = "Client Genders Served",
                            options = listOf("MALE", "FEMALE"),
                            selected = clientGenders,
                            onToggle = { g ->
                                clientGenders = if (g in clientGenders) clientGenders - g else clientGenders + g
                            }
                        )
                        OutlinedTextField(
                            value = experienceYears,
                            onValueChange = { experienceYears = it.filter { ch -> ch.isDigit() }.take(2) },
                            label = { Text("Years of Wellness Experience") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = startingFee,
                            onValueChange = { startingFee = it.filter { ch -> ch.isDigit() }.take(5) },
                            label = { Text("Guide Session Fee (INR)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = bio,
                            onValueChange = { bio = it.take(260) },
                            label = { Text("Professional Qualifications & Bio (No phone numbers)") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Button(
                            onClick = {
                                onSubmitApplication(
                                    displayName,
                                    providerGender,
                                    district,
                                    city,
                                    bio,
                                    selectedCategories.toList(),
                                    clientGenders.toList(),
                                    experienceYears.toIntOrNull() ?: 1,
                                    startingFee.toIntOrNull() ?: 999
                                )
                            },
                            enabled = !busy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("massage_submit_application_btn"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(strings.p7.massageSubmitApplicationBtn, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RowGenderChips(
    title: String,
    options: List<String>,
    selected: Set<String>,
    onToggle: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                FilterChip(
                    selected = option in selected,
                    onClick = { onToggle(option) },
                    label = { Text(option) }
                )
            }
        }
    }
}
