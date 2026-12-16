package com.hodowo.ui

import androidx.compose.ui.semantics.error
import com.hodowo.ui.components.selectedChipIcon
import com.hodowo.ui.components.FieldMessage
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.hodowo.ui.adaptive.AdaptiveContent
import com.hodowo.ui.adaptive.LocalAppLayout
import com.hodowo.ui.components.AppTopBar
import com.hodowo.ui.theme.Primary
import com.hodowo.ui.theme.SurfaceContainerHigh
import com.hodowo.viewmodel.Listing
import com.hodowo.viewmodel.ListingStatus
import com.hodowo.viewmodel.MyListingsViewModel
import com.hodowo.viewmodel.parsePriceInput
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.hodowo.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.platform.LocalResources
import androidx.annotation.StringRes
import com.hodowo.ui.components.tabMovesFocus

/** Filter chips at the top of "My Listings". */
private enum class ListingFilter(@param:StringRes val labelRes: Int) {
    ALL(R.string.listings_filter_all),
    ACTIVE(R.string.listings_filter_active),
    SOLD(R.string.listings_filter_sold)
}

/**
 * "My Listings": every appliance the signed-in user has posted, with its
 * status and the edit / mark-as-sold / delete actions. The data comes from the
 * marketplace backend (`/api/marketplace/listings?mine=true`), never from
 * sample data.
 */
@Composable
fun MyListingsScreen(
    viewModel: MyListingsViewModel,
    onBack: () -> Unit,
    onPostProduct: () -> Unit = {},
    /** Opens the Product Detail page of a listing, as buyers see it (#111). */
    onOpenListing: (Listing) -> Unit = {},
    /** Opens a listing in the 4 steps of the sell form; null keeps the quick edit dialog. */
    onEditListing: ((Listing) -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val resources = LocalResources.current
    val layoutInfo = LocalAppLayout.current

    var selectedFilter by remember { mutableStateOf(ListingFilter.ALL) }

    LaunchedEffect(Unit) { viewModel.load() }

    // Toast for "Listing updated", "Marked as sold" and "Listing deleted".
    LaunchedEffect(state.message) {
        state.message?.let {
            Toast.makeText(context, resources.getMarketText(it), Toast.LENGTH_SHORT).show()
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                subtitle = stringResource(R.string.listings_section),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_go_back))
                    }
                },
                actions = {
                    TextButton(onClick = onPostProduct) {
                        Icon(Icons.Default.Sell, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.listings_sell), fontWeight = FontWeight.SemiBold)
                    }
                }
            )
        }
    ) { innerPadding ->
        AdaptiveContent(modifier = Modifier.padding(innerPadding), maxWidth = 1100.dp) {
            when {
                state.isLoading && state.listings.isEmpty() && state.error == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Primary)
                    }
                }

                state.error != null && state.listings.isEmpty() -> {
                    EmptyMessage(
                        title = stringResource(R.string.listings_load_failed),
                        body = state.error?.let { marketText(it) } ?: stringResource(R.string.common_check_connection),
                        actionLabel = stringResource(R.string.common_retry),
                        actionIcon = Icons.Default.Refresh,
                        onAction = viewModel::load
                    )
                }

                state.listings.isEmpty() -> {
                    EmptyMessage(
                        title = stringResource(R.string.listings_none_title),
                        body = stringResource(R.string.listings_none_body),
                        actionLabel = stringResource(R.string.listings_post),
                        actionIcon = Icons.Default.Sell,
                        onAction = onPostProduct
                    )
                }

                else -> {
                    val filtered = when (selectedFilter) {
                        ListingFilter.ALL -> state.listings
                        ListingFilter.ACTIVE -> state.listings.filter { it.status == ListingStatus.ACTIVE }
                        ListingFilter.SOLD -> state.listings.filter { it.status == ListingStatus.SOLD }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            ListingsHeader(
                                activeCount = state.listings.count { it.status == ListingStatus.ACTIVE },
                                soldCount = state.listings.count { it.status == ListingStatus.SOLD },
                                selectedFilter = selectedFilter,
                                onSelectFilter = { selectedFilter = it },
                                onRefresh = viewModel::load
                            )
                        }

                        if (filtered.isEmpty()) {
                            item {
                                Text(
                                    text = stringResource(
                                        when (selectedFilter) {
                                            ListingFilter.ACTIVE -> R.string.listings_none_active
                                            ListingFilter.SOLD -> R.string.listings_none_sold
                                            ListingFilter.ALL -> R.string.listings_none_all
                                        }
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(vertical = 24.dp)
                                        .semantics { liveRegion = LiveRegionMode.Polite }
                                )
                            }
                        } else if (layoutInfo.isWide) {
                            // Landscape / tablet: two cards per row so the screen
                            // uses the extra width instead of one tall column.
                            items(filtered.chunked(2), key = { row -> row.joinToString("-") { it.id } }) { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    row.forEach { listing ->
                                        ListingCard(
                                            listing = listing,
                                            onEdit = { onEditListing?.invoke(listing) ?: viewModel.startEditing(listing) },
                                            onMarkAsSold = { viewModel.requestMarkAsSold(listing) },
                                            onDelete = { viewModel.requestDelete(listing) },
                                            onOpen = { onOpenListing(listing) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (row.size == 1) Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        } else {
                            items(filtered, key = { it.id }) { listing ->
                                ListingCard(
                                    listing = listing,
                                    onEdit = { onEditListing?.invoke(listing) ?: viewModel.startEditing(listing) },
                                    onMarkAsSold = { viewModel.requestMarkAsSold(listing) },
                                    onDelete = { viewModel.requestDelete(listing) },
                                    onOpen = { onOpenListing(listing) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    state.editingListing?.let { listing ->
        EditListingDialog(
            listing = listing,
            onDismiss = viewModel::cancelEditing,
            onSave = viewModel::saveEdit
        )
    }

    state.pendingMarkAsSold?.let { listing ->
        AlertDialog(
            onDismissRequest = viewModel::dismissMarkAsSold,
            title = { Text(stringResource(R.string.listings_mark_sold_title)) },
            text = { Text(stringResource(R.string.listings_mark_sold_body, listing.title)) },
            confirmButton = { Button(onClick = viewModel::confirmMarkAsSold) { Text(stringResource(R.string.listings_mark_sold)) } },
            dismissButton = { TextButton(onClick = viewModel::dismissMarkAsSold) { Text(stringResource(R.string.common_cancel)) } }
        )
    }

    state.pendingDelete?.let { listing ->
        AlertDialog(
            onDismissRequest = viewModel::dismissDelete,
            title = { Text(stringResource(R.string.listings_delete_title)) },
            text = { Text(stringResource(R.string.listings_delete_body, listing.title)) },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmDelete,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(stringResource(R.string.common_delete)) }
            },
            dismissButton = { TextButton(onClick = viewModel::dismissDelete) { Text(stringResource(R.string.common_cancel)) } }
        )
    }
}

/** Active/sold counters, the filter chips and a refresh action. */
@Composable
private fun ListingsHeader(
    activeCount: Int,
    soldCount: Int,
    selectedFilter: ListingFilter,
    onSelectFilter: (ListingFilter) -> Unit,
    onRefresh: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.listings_counts, activeCount, soldCount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics {
                        heading()
                        liveRegion = LiveRegionMode.Polite
                    }
                )
                Text(
                    text = stringResource(R.string.listings_only_you),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.listings_refresh))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ListingFilter.values().forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onSelectFilter(filter) },
                    label = { Text(stringResource(filter.labelRes)) },
                    leadingIcon = selectedChipIcon(selectedFilter == filter),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Primary.copy(alpha = 0.12f),
                        selectedLabelColor = Primary
                    )
                )
            }
        }
    }
}

/** Empty/error state with one clear action (post a listing or retry). */
@Composable
private fun EmptyMessage(
    title: String,
    body: String,
    actionLabel: String,
    actionIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(shape = CircleShape, color = Primary.copy(alpha = 0.1f), modifier = Modifier.size(72.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(actionIcon, contentDescription = null, tint = Primary, modifier = Modifier.size(32.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            }
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onAction, shape = RoundedCornerShape(10.dp)) {
            Icon(actionIcon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(actionLabel)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListingCard(
    listing: Listing,
    onEdit: () -> Unit,
    onMarkAsSold: () -> Unit,
    onDelete: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSold = listing.status == ListingStatus.SOLD
    val statusColor = if (isSold) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary

    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth().clickable(
            onClickLabel = stringResource(R.string.listings_view_as_buyer),
            role = Role.Button,
            onClick = onOpen
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ListingThumbnail(listing = listing)

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = listing.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        StatusPill(
                            text = stringResource(if (isSold) R.string.listings_status_sold else R.string.listings_status_active),
                            icon = listing.status.icon(),
                            contentColor = statusColor,
                            containerColor = statusColor.copy(alpha = 0.12f)
                        )
                    }

                    Text(
                        text = euroText(listing.price),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = stringResource(
                            R.string.listings_meta,
                            conditionLabel(listing.condition),
                            pluralStringResource(R.plurals.listings_inquiries, listing.inquiryCount, listing.inquiryCount),
                            postedText(listing.createdAt, listing.postedAgo)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (listing.description.isNotBlank()) {
                Text(
                    text = listing.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // The bin goes to a new line with large text instead of being squeezed (#218).
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (isSold) {
                    // A sold listing cannot be edited: the same form puts it back on sale.
                    OutlinedButton(onClick = onEdit, shape = RoundedCornerShape(8.dp)) {
                        Icon(Icons.Default.Autorenew, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                        Text(stringResource(R.string.listings_relist), style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    OutlinedButton(onClick = onEdit, shape = RoundedCornerShape(8.dp)) {
                        Text(stringResource(R.string.common_edit), style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(onClick = onMarkAsSold, shape = RoundedCornerShape(8.dp)) {
                        Icon(Icons.Default.Sell, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                        Text(stringResource(R.string.listings_mark_sold), style = MaterialTheme.typography.labelMedium)
                    }
                }
                // A bin icon instead of the word: "Elimina" did not fit next to the
                // other two buttons and broke one letter per line.
                OutlinedIconButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(8.dp),
                    colors = IconButtonDefaults.outlinedIconButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = stringResource(R.string.common_delete))
                }
            }
        }
    }
}

/** Square photo of the listing; a store icon when it has none. */
@Composable
private fun ListingThumbnail(listing: Listing) {
    Box(
        modifier = Modifier
            .size(84.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        listing.imageUrl?.let { url ->
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(imageData(url))
                    .crossfade(true)
                    .build(),
                // The title is read right after, as part of the same card.
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } ?: Icon(
            Icons.Default.Storefront,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(32.dp)
        )
    }
}

/**
 * Edit form (title, description, condition, price) that saves through the
 * marketplace API. It mirrors the backend validation (3+ character title,
 * 30+ character description, a positive price) so the dialog explains a
 * problem instead of letting the request fail.
 */
@Composable
private fun EditListingDialog(
    listing: Listing,
    onDismiss: () -> Unit,
    onSave: (title: String, description: String, condition: String, price: Double) -> Unit
) {
    var title by remember(listing.id) { mutableStateOf(listing.title) }
    var description by remember(listing.id) { mutableStateOf(listing.description) }
    var condition by remember(listing.id) { mutableStateOf(conditionKeyOf(listing.condition)) }
    val startPrice = priceInputText(listing.price)
    var price by remember(listing.id) { mutableStateOf(startPrice) }

    val trimmedTitle = title.trim()
    val trimmedDescription = description.trim()
    val priceValue = parsePriceInput(price) ?: 0.0
    val canSave = trimmedTitle.length >= 3 && trimmedDescription.length >= 30 && priceValue > 0
    val titleError = trimmedTitle.isNotEmpty() && trimmedTitle.length < 3
    val descriptionError = trimmedDescription.isNotEmpty() && trimmedDescription.length < 30
    val priceError = price.isNotBlank() && priceValue <= 0
    val titleHint = stringResource(R.string.listings_title_hint)
    val descriptionHint = stringResource(R.string.listings_description_hint, trimmedDescription.length)
    val priceHint = stringResource(R.string.listings_price_hint)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.listings_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.listings_title)) },
                    singleLine = true,
                    isError = titleError,
                    // The hint turns into the error, with an icon, not only red (#229).
                    supportingText = { FieldMessage(titleHint, isError = titleError) },
                    modifier = Modifier.fillMaxWidth().semantics { if (titleError) error(titleHint) }
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.listings_description)) },
                    isError = descriptionError,
                    supportingText = { FieldMessage(descriptionHint, isError = descriptionError) },
                    // Multi-line: Tab still goes on to the next field (#227).
                    modifier = Modifier.fillMaxWidth().tabMovesFocus().semantics { if (descriptionError) error(descriptionHint) }
                )
                Text(stringResource(R.string.listings_condition), style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LISTING_CONDITIONS.forEach { (label, key) ->
                        FilterChip(
                            selected = condition == key,
                            onClick = { condition = key },
                            label = { Text(usedConditionRes(key)?.let { stringResource(it) } ?: label) },
                            leadingIcon = selectedChipIcon(condition == key),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Primary.copy(alpha = 0.12f),
                                selectedLabelColor = Primary
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it },
                    label = { Text(stringResource(R.string.listings_price)) },
                    singleLine = true,
                    leadingIcon = { Text(euroSign()) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = priceError,
                    supportingText = { FieldMessage(priceHint, isError = priceError) },
                    modifier = Modifier.fillMaxWidth().semantics { if (priceError) error(priceHint) }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(trimmedTitle, trimmedDescription, condition, priceValue) },
                enabled = canSave
            ) { Text(stringResource(R.string.common_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } }
    )
}

