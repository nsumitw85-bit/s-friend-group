package com.example.features.massage.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.core.config.LocalAppStrings
import com.example.features.massage.components.MassagePrivacyGuardChip
import com.example.features.massage.components.MassageScaffoldBanner
import com.example.features.massage.components.MassageVerificationBadge
import com.example.features.massage.models.MassageGenderCombination
import com.example.features.massage.models.MassageProviderProfile
import com.example.features.massage.provider.MassageProviderDirectoryHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MassageProviderListScreen(
    providers: List<MassageProviderProfile>,
    initialCategoryFilter: String?,
    onBack: () -> Unit,
    onSelectProvider: (MassageProviderProfile) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedCombination by remember { mutableStateOf(MassageGenderCombination.ALL) }
    var selectedCategory by remember(initialCategoryFilter) { mutableStateOf(initialCategoryFilter) }

    BackHandler(onBack = onBack)

    val combinations = listOf(
        MassageGenderCombination.ALL to strings.p7.massageFilterAllGenders,
        MassageGenderCombination.MALE_CLIENT_FEMALE_PROVIDER to strings.p7.massageFilterMaleCustomerFemaleProvider,
        MassageGenderCombination.FEMALE_CLIENT_FEMALE_PROVIDER to strings.p7.massageFilterFemaleCustomerFemaleProvider,
        MassageGenderCombination.MALE_CLIENT_MALE_PROVIDER to strings.p7.massageFilterMaleCustomerMaleProvider,
        MassageGenderCombination.FEMALE_CLIENT_MALE_PROVIDER to strings.p7.massageFilterFemaleCustomerMaleProvider
    )

    val filtered = remember(providers, selectedCombination, selectedCategory) {
        MassageProviderDirectoryHelper.filterProviders(
            providers = providers,
            combination = selectedCombination,
            categoryTitle = selectedCategory,
            districtFilter = null
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.p7.massageProvidersHeader, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("massage_providers_back_btn")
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
                item { MassagePrivacyGuardChip() }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(combinations, key = { it.first.code }) { (combo, label) ->
                            FilterChip(
                                selected = selectedCombination == combo,
                                onClick = { selectedCombination = combo },
                                label = { Text(label) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("massage_combo_${combo.code}")
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Text(
                                text = "No massage therapists match this filter yet. Live provider directory onboarding is in scaffold stage.",
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.providerId.ifBlank { it.id } }) { provider ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("massage_provider_card_${provider.providerId}")
                                .clickable { onSelectProvider(provider) },
                            shape = RoundedCornerShape(18.dp),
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
                                        text = provider.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    MassageVerificationBadge(provider = provider)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${provider.city}, ${provider.district}, Maharashtra • ${provider.experienceYears} yrs exp",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = provider.serviceCategories.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
