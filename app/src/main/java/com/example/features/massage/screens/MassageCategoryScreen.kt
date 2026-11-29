package com.example.features.massage.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.config.LocalAppStrings
import com.example.features.massage.components.MassageCategoryCard
import com.example.features.massage.components.MassagePrivacyGuardChip
import com.example.features.massage.models.MassageCategoryModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MassageCategoryScreen(
    categories: List<MassageCategoryModel>,
    onBack: () -> Unit,
    onSelectCategory: (MassageCategoryModel) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.p8.serviceCategoriesTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("massage_categories_back")) {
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
            item { MassagePrivacyGuardChip() }
            if (categories.isEmpty()) {
                item { Text(strings.p8.noCategoriesLabel) }
            } else {
                items(categories, key = { it.categoryId }) { category ->
                    MassageCategoryCard(category = category, onClick = { onSelectCategory(category) })
                }
            }
        }
    }
}
