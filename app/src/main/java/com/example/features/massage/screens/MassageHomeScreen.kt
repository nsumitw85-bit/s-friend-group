package com.example.features.massage.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.features.massage.components.MassageCategoryCard
import com.example.features.massage.components.MassagePrivacyGuardChip
import com.example.features.massage.components.MassageProviderCard
import com.example.features.massage.components.MassageScaffoldBanner
import com.example.features.massage.components.MassageServiceCard
import com.example.features.massage.models.MassageCategoryModel
import com.example.features.massage.models.MassageProviderModel
import com.example.features.massage.models.MassageServiceModel
import com.example.features.massage.services.MassageSearchFilter
import com.example.ui.theme.WellnessSage

/**
 * Complete Massage Services Home Screen with all 12 marketplace sections:
 * Header, Search bar, Select City, Select District, Service Categories, Featured Services,
 * Verified Providers, Nearby Services, Popular Services, My Bookings, Become a Provider /
 * Provider Dashboard, and Help & Safety.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MassageHomeScreen(
    currentProfile: PublicProfile,
    categories: List<MassageCategoryModel>,
    featuredServices: List<MassageServiceModel>,
    verifiedProviders: List<MassageProviderModel>,
    nearbyServices: List<MassageServiceModel>,
    popularServices: List<MassageServiceModel>,
    searchFilter: MassageSearchFilter,
    hasProviderAccount: Boolean,
    bookingsCount: Int,
    onBack: () -> Unit,
    onUpdateQuery: (String) -> Unit,
    onSelectCity: (String) -> Unit,
    onSelectDistrict: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenAllCategories: () -> Unit,
    onSelectCategory: (MassageCategoryModel) -> Unit,
    onSelectService: (MassageServiceModel) -> Unit,
    onSelectProvider: (MassageProviderModel) -> Unit,
    onOpenMyBookings: () -> Unit,
    onOpenPaymentHistory: () -> Unit,
    onOpenProviderPortal: () -> Unit,
    onOpenHelpAndSafety: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val p8 = strings.p8

    val availableCities = remember(verifiedProviders, currentProfile) {
        (listOf(currentProfile.cityOrVillage, currentProfile.city) + verifiedProviders.map { it.city })
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }

    var cityMenuExpanded by remember { mutableStateOf(false) }
    var districtMenuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Spa, contentDescription = null, tint = WellnessSage)
                        Spacer(Modifier.width(8.dp))
                        Text(p8.massageServicesHeader, fontWeight = FontWeight.Bold)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("massage_home_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenPaymentHistory,
                        modifier = Modifier.testTag("massage_home_pay_history_btn")
                    ) {
                        Icon(Icons.Filled.Payment, contentDescription = p8.massagePaymentHistoryTitle)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { MassageScaffoldBanner() }

            // 2. Search Bar
            item {
                OutlinedTextField(
                    value = searchFilter.query,
                    onValueChange = onUpdateQuery,
                    placeholder = { Text(p8.searchServicesPlaceholder) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        TextButton(onClick = onOpenSearch, modifier = Modifier.testTag("massage_open_search_btn")) {
                            Text(strings.p7.massageProvidersTitle.split(" ").firstOrNull() ?: "Search")
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("massage_home_search_input")
                )
            }

            // 3 & 4. Select City + Select District
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = searchFilter.selectedCity.isNotBlank(),
                        onClick = { cityMenuExpanded = true },
                        label = { Text(searchFilter.selectedCity.ifBlank { p8.selectCityLabel }) },
                        leadingIcon = { Icon(Icons.Filled.LocationCity, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("massage_select_city_chip")
                    )
                    DropdownMenu(expanded = cityMenuExpanded, onDismissRequest = { cityMenuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(p8.allCitiesLabel) },
                            onClick = {
                                onSelectCity("")
                                cityMenuExpanded = false
                            }
                        )
                        availableCities.forEach { city ->
                            DropdownMenuItem(
                                text = { Text(city) },
                                onClick = {
                                    onSelectCity(city)
                                    cityMenuExpanded = false
                                }
                            )
                        }
                    }

                    FilterChip(
                        selected = searchFilter.selectedDistrict.isNotBlank(),
                        onClick = { districtMenuExpanded = true },
                        label = { Text(searchFilter.selectedDistrict.ifBlank { p8.selectDistrictLabel }) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("massage_select_district_chip")
                    )
                    DropdownMenu(expanded = districtMenuExpanded, onDismissRequest = { districtMenuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(p8.allDistrictsLabel) },
                            onClick = {
                                onSelectDistrict("")
                                districtMenuExpanded = false
                            }
                        )
                        AppConstants.MAHARASHTRA_DISTRICTS.forEach { dist ->
                            DropdownMenuItem(
                                text = { Text(dist) },
                                onClick = {
                                    onSelectDistrict(dist)
                                    districtMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // Quick Actions: 10. My Bookings, 11. Become a Provider / Provider Dashboard, 12. Help & Safety
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenMyBookings,
                        colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
                        modifier = Modifier.testTag("massage_my_bookings_btn")
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${p8.myBookingsBtn} ($bookingsCount)")
                    }
                    OutlinedButton(
                        onClick = onOpenProviderPortal,
                        modifier = Modifier.testTag("massage_provider_portal_btn")
                    ) {
                        Icon(Icons.Filled.WorkOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (hasProviderAccount) p8.providerDashboardBtn else p8.becomeProviderBtn)
                    }
                    OutlinedButton(
                        onClick = onOpenHelpAndSafety,
                        modifier = Modifier.testTag("massage_help_safety_btn")
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(p8.helpAndSafetyBtn)
                    }
                }
            }

            // 5. Service Categories
            item {
                SectionHeaderRow(
                    title = p8.serviceCategoriesTitle,
                    actionLabel = p8.viewServiceDetailsBtn,
                    onAction = onOpenAllCategories
                )
                Spacer(Modifier.height(8.dp))
                if (categories.isEmpty()) {
                    Text(p8.noCategoriesLabel, style = MaterialTheme.typography.bodySmall)
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(categories, key = { it.categoryId }) { cat ->
                            MassageCategoryCard(
                                category = cat,
                                onClick = { onSelectCategory(cat) },
                                modifier = Modifier.width(220.dp)
                            )
                        }
                    }
                }
            }

            // 6. Featured Services
            item {
                SectionHeaderRow(
                    title = p8.featuredServicesTitle,
                    actionLabel = p8.viewServiceDetailsBtn,
                    onAction = onOpenSearch
                )
            }
            if (featuredServices.isEmpty()) {
                item { EmptySectionHint(p8.noServicesFoundLabel) }
            } else {
                items(featuredServices.take(5), key = { "feat_${it.serviceId}" }) { service ->
                    MassageServiceCard(service = service, onClick = { onSelectService(service) })
                }
            }

            // 7. Verified Providers
            item {
                SectionHeaderRow(
                    title = p8.verifiedProvidersTitle,
                    actionLabel = p8.viewServiceDetailsBtn,
                    onAction = onOpenSearch
                )
            }
            if (verifiedProviders.isEmpty()) {
                item { EmptySectionHint(p8.providerUnverifiedWarning) }
            } else {
                items(verifiedProviders.take(5), key = { "prov_${it.providerId}" }) { provider ->
                    MassageProviderCard(provider = provider, onClick = { onSelectProvider(provider) })
                }
            }

            // 8. Nearby Services
            item {
                SectionHeaderRow(
                    title = "${p8.nearbyServicesTitle} (${currentProfile.district})",
                    actionLabel = p8.viewServiceDetailsBtn,
                    onAction = onOpenSearch
                )
            }
            if (nearbyServices.isEmpty()) {
                item { EmptySectionHint(p8.noServicesFoundLabel) }
            } else {
                items(nearbyServices.take(5), key = { "near_${it.serviceId}" }) { service ->
                    MassageServiceCard(service = service, onClick = { onSelectService(service) })
                }
            }

            // 9. Popular Services
            item {
                SectionHeaderRow(
                    title = p8.popularServicesTitle,
                    actionLabel = p8.viewServiceDetailsBtn,
                    onAction = onOpenSearch
                )
            }
            if (popularServices.isEmpty()) {
                item { EmptySectionHint(p8.noServicesFoundLabel) }
            } else {
                items(popularServices.take(5), key = { "pop_${it.serviceId}" }) { service ->
                    MassageServiceCard(service = service, onClick = { onSelectService(service) })
                }
            }

            item { MassagePrivacyGuardChip() }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.labelLarge,
            color = WellnessSage,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.clickable(onClick = onAction)
        )
    }
}

@Composable
private fun EmptySectionHint(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}
