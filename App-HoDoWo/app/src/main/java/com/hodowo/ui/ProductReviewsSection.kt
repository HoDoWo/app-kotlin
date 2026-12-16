package com.hodowo.ui

import com.hodowo.ui.theme.Rating
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hodowo.data.ProductReview
import com.hodowo.data.ReviewsSummary
import com.hodowo.ui.theme.OutlineVariant
import com.hodowo.ui.theme.Primary
import com.hodowo.ui.theme.SurfaceContainerHigh
import com.hodowo.ui.theme.SurfaceContainerLowest
import com.hodowo.viewmodel.ProductReviewsUiState
import com.hodowo.viewmodel.ProductReviewsViewModel
import com.hodowo.viewmodel.ReviewEditorState
import com.hodowo.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.hodowo.ui.components.tabMovesFocus


/**
 * "Customer Reviews" of the product page: the average with the stars, how many
 * reviews there are for each number of stars, the reviews (newest first), and
 * "Write a review" for who bought the product.
 */
@Composable
fun ProductReviewsSection(state: ProductReviewsUiState, viewModel: ProductReviewsViewModel) {
    val page = state.page
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.reviews_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f).semantics { heading() }
            )
            if (page.canReview) {
                TextButton(onClick = viewModel::startWriting) {
                    Text(stringResource(if (page.myReview != null) R.string.reviews_edit else R.string.reviews_write), fontWeight = FontWeight.SemiBold)
                }
            }
        }
        when {
            state.isLoading && page.summary.count == 0 -> Box(Modifier.fillMaxWidth().padding(16.dp), Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
            }
            state.error != null && page.summary.count == 0 -> Text(
                text = marketText(state.error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            page.summary.count == 0 -> Text(
                text = stringResource(if (page.canReview) R.string.reviews_empty_buyer else R.string.reviews_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            else -> {
                SummaryCard(page.summary)
                page.items.forEach { ReviewItem(it) }
            }
        }
    }
    state.editor?.let { ReviewEditorDialog(it, viewModel) }
}

@Composable
private fun SummaryCard(summary: ReviewsSummary) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
        border = BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.semantics(mergeDescendants = true) {},
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = decimalText(summary.average),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Stars(rating = Math.round(summary.average).toInt(), size = 16)
                Text(
                    text = pluralStringResource(R.plurals.reviews_count, summary.count, summary.count),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                (ProductReviewsViewModel.MAX_STARS downTo 1).forEach { stars ->
                    val count = summary.stars[stars] ?: 0
                    val share = if (summary.count > 0) count.toFloat() / summary.count else 0f
                    // Read as "5 stars, 3 reviews" instead of two loose numbers and a bar.
                    val rowDescription = pluralStringResource(R.plurals.reviews_stars, stars, stars) + ", " +
                        pluralStringResource(R.plurals.reviews_count, count, count)
                    Row(
                        modifier = Modifier.clearAndSetSemantics { contentDescription = rowDescription },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("$stars", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp))
                                .background(SurfaceContainerHigh)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(share).height(6.dp).clip(RoundedCornerShape(3.dp))
                                    .background(Rating)
                            )
                        }
                        Text(
                            "$count",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewItem(review: ProductReview) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
        border = BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.4f))
    ) {
        // One review is read as one item: author, stars, date and text.
        Column(
            modifier = Modifier.padding(16.dp).semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (review.mine) stringResource(R.string.reviews_author_you, review.authorName) else review.authorName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (review.verifiedPurchase) {
                            Icon(
                                Icons.Default.Verified,
                                contentDescription = stringResource(R.string.product_verified_purchase),
                                tint = Primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Stars(rating = review.rating, size = 14)
                }
                relativeTimeText(review.createdAt, System.currentTimeMillis())?.let {
                    Text(text = it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (review.text.isNotBlank()) {
                Text(text = review.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun Stars(rating: Int, size: Int) {
    val description = pluralStringResource(R.plurals.reviews_stars, rating, rating)
    Row(modifier = Modifier.clearAndSetSemantics { contentDescription = description }) {
        repeat(ProductReviewsViewModel.MAX_STARS) { index ->
            Icon(
                Icons.Default.Star,
                contentDescription = null,
                tint = if (index < rating) Rating else OutlineVariant,
                modifier = Modifier.size(size.dp)
            )
        }
    }
}

@Composable
private fun ReviewEditorDialog(editor: ReviewEditorState, viewModel: ProductReviewsViewModel) {
    AlertDialog(
        onDismissRequest = { if (!editor.isSending) viewModel.cancel() },
        title = { Text(stringResource(if (editor.editing) R.string.reviews_edit else R.string.reviews_write)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                    (1..ProductReviewsViewModel.MAX_STARS).forEach { stars ->
                        IconButton(
                            onClick = { viewModel.setRating(stars) },
                            enabled = !editor.isSending,
                            modifier = Modifier.semantics { selected = stars == editor.rating }
                        ) {
                            Icon(
                                imageVector = if (stars <= editor.rating) Icons.Default.Star else Icons.Outlined.StarOutline,
                                contentDescription = pluralStringResource(R.plurals.reviews_stars, stars, stars),
                                tint = if (stars <= editor.rating) Rating else OutlineVariant,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = editor.text,
                    onValueChange = viewModel::setText,
                    label = { Text(stringResource(R.string.reviews_comment_hint)) },
                    minLines = 3,
                    maxLines = 6,
                    enabled = !editor.isSending,
                    // Multi-line: Tab still leaves the field (#227).
                    modifier = Modifier.fillMaxWidth().tabMovesFocus()
                )
                editor.error?.let {
                    Text(
                        marketText(it),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = viewModel::submit, enabled = !editor.isSending && editor.rating > 0) {
                Text(stringResource(if (editor.isSending) R.string.reviews_saving else R.string.reviews_publish))
            }
        },
        dismissButton = {
            Row {
                if (editor.editing) {
                    TextButton(onClick = viewModel::delete, enabled = !editor.isSending) {
                        Text(stringResource(R.string.common_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = viewModel::cancel, enabled = !editor.isSending) { Text(stringResource(R.string.common_cancel)) }
            }
        }
    )
}
