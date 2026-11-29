package com.example.features.massage.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import com.example.core.config.LocalAppStrings
import com.example.features.massage.models.MassageBookingModel
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WellnessSage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MassageReviewScreen(
    booking: MassageBookingModel,
    busy: Boolean,
    onBack: () -> Unit,
    onSubmitReview: (rating: Int, reviewText: String) -> Unit
) {
    BackHandler(onBack = onBack)
    val strings = LocalAppStrings.current
    val p8 = strings.p8
    var rating by remember { mutableIntStateOf(5) }
    var reviewText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(p8.writeReviewTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("massage_review_back")) {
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("${booking.serviceName} — ${booking.providerName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("${p8.bookingIdLabel}: ${booking.bookingId}", style = MaterialTheme.typography.labelSmall)
            Text(p8.ratingLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..5).forEach { star ->
                    IconButton(
                        onClick = { rating = star },
                        modifier = Modifier.testTag("review_star_$star")
                    ) {
                        Icon(
                            imageVector = if (star <= rating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = "$star stars",
                            tint = WarmAmber,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = reviewText,
                onValueChange = { reviewText = it.take(500) },
                label = { Text(p8.reviewCommentLabel) },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth().testTag("review_text_input")
            )

            Spacer(Modifier.height(6.dp))

            Button(
                onClick = { onSubmitReview(rating, reviewText) },
                enabled = !busy,
                colors = ButtonDefaults.buttonColors(containerColor = WellnessSage),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_review_cta_btn")
            ) {
                if (busy) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text(p8.submitReviewBtn)
                }
            }
        }
    }
}
