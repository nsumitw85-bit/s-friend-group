package com.example.features.admin.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.config.LocalAppStrings

enum class AdminPaymentTab {
    ALL,
    PENDING,
    UNDER_REVIEW,
    APPROVED,
    REJECTED,
    SUBSCRIPTIONS,
    EXPIRED,
    REPORTS,
    SETTINGS
}

@Composable
fun AdminPaymentTabBar(
    selectedTab: AdminPaymentTab,
    onSelectTab: (AdminPaymentTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val items = listOf(
        AdminPaymentTab.ALL to strings.p7.adminTabAll,
        AdminPaymentTab.PENDING to strings.p7.adminTabPending,
        AdminPaymentTab.UNDER_REVIEW to strings.p7.adminTabUnderReview,
        AdminPaymentTab.APPROVED to strings.p7.adminTabApproved,
        AdminPaymentTab.REJECTED to strings.p7.adminTabRejected,
        AdminPaymentTab.SUBSCRIPTIONS to strings.p7.adminTabSubscriptions,
        AdminPaymentTab.EXPIRED to strings.p7.adminTabExpired,
        AdminPaymentTab.REPORTS to strings.p7.adminTabReports,
        AdminPaymentTab.SETTINGS to strings.p7.adminTabSettings
    )
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_payment_tabs_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(items, key = { it.first.name }) { (tab, label) ->
            FilterChip(
                selected = selectedTab == tab,
                onClick = { onSelectTab(tab) },
                label = { Text(label, fontWeight = FontWeight.SemiBold) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("admin_payment_tab_${tab.name.lowercase()}")
            )
        }
    }
}

@Composable
fun AdminPaymentSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    OutlinedTextField(
        value = query,
        onValueChange = { onQueryChange(it.take(80)) },
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_payment_search_input"),
        leadingIcon = {
            Icon(Icons.Filled.Search, contentDescription = strings.p7.adminSearchPaymentsHint)
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                }
            }
        },
        placeholder = { Text(strings.p7.adminSearchPaymentsHint) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp)
    )
}
