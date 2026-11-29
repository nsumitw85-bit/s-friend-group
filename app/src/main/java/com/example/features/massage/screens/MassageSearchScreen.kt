package com.example.features.massage.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.config.AppConstants
import com.example.core.config.LocalAppStrings
import com.example.features.massage.components.MassageProviderCard
import com.example.features.massage.components.MassageServiceCard
import com.example.features.massage.models.MassageCategoryModel
import com.example.features.massage.models.MassageGenderCombination
import com.example.features.massage.models.MassageProviderModel
import com.example.features.massage.models.MassageServiceModel
import com.example.features.massage.services.MassageSearchFilter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MassageSearchScreen(
    searchFilter: MassageSearchFilter,
    categories: List<MassageCategoryModel>,
    services: List<MassageServiceModel>,
    providers: List<MassageProviderModel>,
    onUpdateQuery: (String) -> Unit,
    onSelectDistrict: (String) -> Unit,
    onSelectCategory: (String, String) -> Unit,
    onSelectGenderCombination: (MassageGenderCombination) -> Unit,
    onClearFilters: () -> Unit,
    onSelectService: (MassageServiceModel) -> Unit,
    onSelectProvider: (MassageProviderModel) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val p8 = strings.p8
    var tabIndex by remember { mutableIntStateOf(0) }
    var districtExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(p8.massageServicesHeader, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("massage_search_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                actions = {
                    TextButton(onClick = onClearFilters, modifier = Modifier.testTag("massage_search_clear_btn")) {
                        Icon(Icons.Filled.Clear, contentDescription = null)
                        Text("Clear")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchFilter.query,
                    onValueChange = onUpdateQuery,
                    placeholder = { Text(p8.searchServicesPlaceholder) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("massage_search_query_field")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = searchFilter.selectedDistrict.isNotBlank(),
                        onClick = { districtExpanded = true },
                        label = { Text(searchFilter.selectedDistrict.ifBlank { p8.allDistrictsLabel }) }
                    )
                    DropdownMenu(expanded = districtExpanded, onDismissRequest = { districtExpanded = false }) {
                        DropdownMenuItem(text = { Text(p8.allDistrictsLabel) }, onClick = {
                            onSelectDistrict("")
                            districtExpanded = false
                        })
                        AppConstants.MAHARASHTRA_DISTRICTS.forEach { d ->
                            DropdownMenuItem(text = { Text(d) }, onClick = {
                                onSelectDistrict(d)
                                districtExpanded = false
                            })
                        }
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = searchFilter.selectedCategoryName.isBlank(),
                        onClick = { onSelectCategory("", "") },
                        label = { Text("All") }
                    )
                    categories.take(6).forEach { cat ->
                        FilterChip(
                            selected = searchFilter.selectedCategoryName.equals(cat.name, ignoreCase = true),
                            onClick = { onSelectCategory(cat.categoryId, cat.name) },
                            label = { Text(cat.name) }
                        )
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        MassageGenderCombination.ALL to "All Combos",
                        MassageGenderCombination.MALE_CLIENT_FEMALE_PROVIDER to "M → F",
                        MassageGenderCombination.FEMALE_CLIENT_FEMALE_PROVIDER to "F → F",
                        MassageGenderCombination.MALE_CLIENT_MALE_PROVIDER to "M → M",
                        MassageGenderCombination.FEMALE_CLIENT_MALE_PROVIDER to "F → M"
                    ).forEach { (combo, label) ->
                        FilterChip(
                            selected = searchFilter.genderCombination == combo,
                            onClick = { onSelectGenderCombination(combo) },
                            label = { Text(label) }
                        )
                    }
                }
            }

            TabRow(selectedTabIndex = tabIndex) {
                Tab(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    text = { Text("${p8.featuredServicesTitle} (${services.size})") }
                )
                Tab(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    text = { Text("${p8.verifiedProvidersTitle} (${providers.size})") }
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (tabIndex == 0) {
                    if (services.isEmpty()) {
                        item {
                            Text(
                                p8.noServicesFoundLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(services, key = { it.serviceId }) { service ->
                            MassageServiceCard(service = service, onClick = { onSelectService(service) })
                        }
                    }
                } else {
                    if (providers.isEmpty()) {
                        item {
                            Text(
                                p8.providerUnverifiedWarning,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(providers, key = { it.providerId }) { provider ->
                            MassageProviderCard(provider = provider, onClick = { onSelectProvider(provider) })
                        }
                    }
                }
            }
        }
    }
}
