package com.example.features.massage.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.config.LocalAppStrings
import com.example.features.massage.components.BookingSummaryCard
import com.example.features.massage.models.MassageBookingModel
import com.example.features.massage.models.MassageBookingStatus

/**
 * Customer Bookings Hub with all 6 mandatory tabs:
 * All, Requested, Upcoming, Confirmed, Completed, Cancelled.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyMassageBookingsScreen(
    bookings: List<MassageBookingModel>,
    onBack: () -> Unit,
    onSelectBooking: (MassageBookingModel) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val p8 = strings.p8
    var selectedTab by remember { mutableIntStateOf(0) }

    val tabs = listOf(
        p8.tabAll,
        p8.tabRequested,
        p8.tabUpcoming,
        p8.tabConfirmed,
        p8.tabCompleted,
        p8.tabCancelled
    )

    val filtered = remember(bookings, selectedTab) {
        when (selectedTab) {
            1 -> bookings.filter {
                it.bookingStatus == MassageBookingStatus.REQUESTED.code ||
                    it.bookingStatus == MassageBookingStatus.AWAITING_PROVIDER_CONFIRMATION.code
            }
            2 -> bookings.filter {
                it.bookingStatus in setOf(
                    MassageBookingStatus.CONFIRMED.code,
                    MassageBookingStatus.PAYMENT_PENDING.code,
                    MassageBookingStatus.PAID.code,
                    MassageBookingStatus.IN_PROGRESS.code
                )
            }
            3 -> bookings.filter {
                it.bookingStatus == MassageBookingStatus.CONFIRMED.code ||
                    it.bookingStatus == MassageBookingStatus.PAID.code
            }
            4 -> bookings.filter { it.bookingStatus == MassageBookingStatus.COMPLETED.code }
            5 -> bookings.filter {
                it.bookingStatus in setOf(
                    MassageBookingStatus.CANCELLED.code,
                    MassageBookingStatus.REJECTED.code,
                    MassageBookingStatus.REFUND_REQUESTED.code,
                    MassageBookingStatus.REFUNDED.code
                )
            }
            else -> bookings
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(p8.myBookingsTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("my_bookings_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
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
            ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) },
                        modifier = Modifier.testTag("my_bookings_tab_$index")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        Text(
                            text = "No Massage bookings in ${tabs[selectedTab]}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(filtered, key = { it.bookingId }) { booking ->
                        BookingSummaryCard(
                            booking = booking,
                            isProviderView = false,
                            onClick = { onSelectBooking(booking) }
                        )
                    }
                }
            }
        }
    }
}
