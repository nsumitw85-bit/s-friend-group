package com.example.features.massage.reviews

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.config.LocalAppStrings
import com.example.features.massage.models.MassageReviewItem
import com.example.features.massage.models.MassageReviewModel
import com.example.ui.theme.CoralRose
import com.example.ui.theme.WarmAmber

@Composable
fun MassageReviewListSection(
    reviews: List<MassageReviewItem>,
    modifier: Modifier = Modifier
) {
    MassageReviewsSection(
        reviews = reviews.map {
            MassageReviewModel(
                id = it.id,
                reviewId = it.reviewId,
                providerId = it.providerId,
                reviewerUid = it.reviewerUid,
                reviewerName = it.authorDisplayName,
                rating = it.rating,
                reviewText = it.comment,
                createdAt = it.createdAt
            )
        },
        currentUid = "",
        modifier = modifier
    )
}

@Composable
fun MassageReviewsSection(
    reviews: List<MassageReviewModel>,
    currentUid: String,
    onEditReview: ((MassageReviewModel) -> Unit)? = null,
    onDeleteReview: ((MassageReviewModel) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current.p8
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "${strings.customerReviewsTitle} (${reviews.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        if (reviews.isEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Text(
                    text = strings.noReviewsYetLabel,
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            reviews.forEach { review ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = review.reviewerName.ifBlank { "Member" },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = WarmAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "${review.rating}/5",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (currentUid.isNotBlank() && review.reviewerUid == currentUid) {
                                if (onEditReview != null) {
                                    IconButton(
                                        onClick = { onEditReview(review) },
                                        modifier = Modifier.testTag("edit_review_${review.reviewId}")
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit review", modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (onDeleteReview != null) {
                                    IconButton(
                                        onClick = { onDeleteReview(review) },
                                        modifier = Modifier.testTag("delete_review_${review.reviewId}")
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete review", tint = CoralRose, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                        if (review.reviewText.isNotBlank()) {
                            Text(
                                text = review.reviewText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
