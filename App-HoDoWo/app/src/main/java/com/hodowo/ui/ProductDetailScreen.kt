package com.hodowo.ui

import com.hodowo.ui.components.selectedOutline
import com.hodowo.ui.components.starIcon
import com.hodowo.ui.theme.Outline
import com.hodowo.ui.theme.OnSurfaceVariant
import com.hodowo.ui.theme.OnPrimary
import com.hodowo.ui.theme.Rating
import com.hodowo.ui.theme.Success
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.hodowo.ui.adaptive.AdaptiveContent
import com.hodowo.ui.components.AppTopBar
import com.hodowo.ui.theme.Error
import com.hodowo.ui.theme.OutlineVariant
import com.hodowo.ui.theme.Primary
import com.hodowo.ui.theme.SurfaceContainerHigh
import com.hodowo.ui.theme.SurfaceContainerLow
import com.hodowo.ui.theme.SurfaceContainerLowest
import com.hodowo.viewmodel.CustomerReview
import com.hodowo.viewmodel.PartCompatibility
import com.hodowo.viewmodel.ProductDetail
import com.hodowo.viewmodel.ProductDetailViewModel
import com.hodowo.viewmodel.ProductForumViewModel
import com.hodowo.viewmodel.ProductReviewsViewModel
import com.hodowo.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.platform.LocalResources
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.minimumInteractiveComponentSize

/** Green used only for the "Fits" compatibility badge: not part of the theme palette. */

/**
 * Product Detail screen (issue #140): one screen for the three marketplace
 * variants (official new product, second-hand listing, spare part), with a
 * gallery, price/title, variant-specific sections and a sticky add-to-cart/buy bar.
 */
@Composable
fun ProductDetailScreen(
    viewModel: ProductDetailViewModel,
    onBack: () -> Unit,
    /** Community questions about this product (app #150); null hides the section. */
    forumViewModel: ProductForumViewModel? = null,
    /** Reviews of buyers, with stars; null hides the section. */
    reviewsViewModel: ProductReviewsViewModel? = null,
    /** "Buy now" put the product in the cart: show the cart to pay. */
    onOpenCart: () -> Unit = {},
    /** Second-hand listings: message the seller, or make an offer (true). Null hides the buttons. */
    onContactSeller: ((makeOffer: Boolean) -> Unit)? = null,
    /** Opens the public profile of the community seller (#250). */
    onOpenSellerProfile: ((String, Double?) -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val resources = LocalResources.current

    LaunchedEffect(Unit) { viewModel.load() }

    LaunchedEffect(state.cartMessage) {
        state.cartMessage?.let {
            Toast.makeText(context, resources.getMarketText(it), Toast.LENGTH_SHORT).show()
            viewModel.consumeCartMessage()
        }
    }

    LaunchedEffect(state.openCart) {
        if (state.openCart) {
            viewModel.onCartOpened()
            onOpenCart()
        }
    }

    val forumState = forumViewModel?.uiState?.collectAsState()?.value
    LaunchedEffect(forumViewModel) { forumViewModel?.load() }
    LaunchedEffect(forumState?.message) {
        forumState?.message?.let {
            Toast.makeText(context, resources.getMarketText(it), Toast.LENGTH_SHORT).show()
            forumViewModel?.consumeMessage()
        }
    }

    val reviewsState = reviewsViewModel?.uiState?.collectAsState()?.value
    LaunchedEffect(reviewsViewModel) { reviewsViewModel?.load() }
    LaunchedEffect(reviewsState?.message) {
        reviewsState?.message?.let {
            Toast.makeText(context, resources.getMarketText(it), Toast.LENGTH_SHORT).show()
            reviewsViewModel?.consumeMessage()
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                subtitle = stringResource(R.string.product_section),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_go_back))
                    }
                }
            )
        },
        bottomBar = {
            state.product?.let { product ->
                BottomActionBar(
                    product = product,
                    onAddToCart = viewModel::onAddToCartClicked,
                    onBuyNow = viewModel::onBuyNowClicked
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when {
                state.isLoading && state.product == null -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                state.error != null && state.product == null -> {
                    Text(
                        text = state.error?.let { marketText(it) } ?: stringResource(R.string.product_error),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(32.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite }
                    )
                }
                state.product != null -> {
                    AdaptiveContent(maxWidth = 1000.dp) {
                        ProductDetailContent(product = state.product!!, onContactSeller = onContactSeller, onOpenSellerProfile = onOpenSellerProfile) {
                            Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                                if (reviewsViewModel != null && reviewsState != null) {
                                    ProductReviewsSection(state = reviewsState, viewModel = reviewsViewModel)
                                }
                                if (forumViewModel != null && forumState != null) {
                                    ProductForumSection(state = forumState, viewModel = forumViewModel)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.pendingIncompatibleConfirmation) {
        AlertDialog(
            onDismissRequest = viewModel::dismissIncompatibleConfirmation,
            title = { Text(stringResource(R.string.product_misfit_title)) },
            text = { Text(stringResource(R.string.product_misfit_body)) },
            confirmButton = {
                Button(onClick = viewModel::confirmIncompatibleAction) { Text(stringResource(R.string.product_add_anyway)) }
            },
            dismissButton = {
                OutlinedButton(onClick = viewModel::dismissIncompatibleConfirmation) { Text(stringResource(R.string.common_cancel)) }
            }
        )
    }
}

@Composable
private fun ProductDetailContent(
    product: ProductDetail,
    onContactSeller: ((makeOffer: Boolean) -> Unit)? = null,
    onOpenSellerProfile: ((String, Double?) -> Unit)? = null,
    forum: @Composable () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        ImageGallery(
            images = product.images,
            badgeText = if (product is ProductDetail.New) product.partnerName else null
        )

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = product.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )

            // Only real reviews: no stars until the product has some.
            if (product is ProductDetail.New && product.reviewCount > 0) {
                RatingRow(rating = product.rating, reviewCount = product.reviewCount)
            }

            Text(
                text = euroText(product.price),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 8.dp)
            )

            product.description?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        when (product) {
            is ProductDetail.New -> NewProductSections(product)
            is ProductDetail.SecondHand -> SecondHandSection(product, onContactSeller, onOpenSellerProfile)
            is ProductDetail.Part -> PartSection(product)
        }

        // The forum is about every kind of product: new, second-hand and parts.
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) { forum() }
    }
}

@Composable
private fun ImageGallery(images: List<String>, badgeText: String?) {
    var selectedIndex by remember(images) { mutableIntStateOf(0) }
    val heroUrl = images.getOrNull(selectedIndex)

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceContainerLowest)
        ) {
            if (heroUrl != null) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current).data(imageData(heroUrl)).crossfade(true).build(),
                    contentDescription = stringResource(R.string.product_image),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(16.dp)
                )
            }

            if (badgeText != null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SurfaceContainerLowest.copy(alpha = 0.9f),
                    shadowElevation = 1.dp,
                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Verified, contentDescription = null, tint = Primary, modifier = Modifier.size(16.dp))
                        Text(
                            text = badgeText.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (images.size > 1) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(images) { index, url ->
                    val isSelected = index == selectedIndex
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) SurfaceContainerHigh else SurfaceContainerLowest)
                            // The photo shown is outlined, not only tinted (#229).
                            .selectedOutline(isSelected, Primary, RoundedCornerShape(8.dp))
                            .selectable(selected = isSelected, role = Role.Tab) { selectedIndex = index }
                            .padding(4.dp)
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(LocalContext.current).data(imageData(url)).crossfade(true).build(),
                            contentDescription = stringResource(R.string.a11y_product_photo_n, index + 1, images.size),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RatingRow(rating: Double, reviewCount: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(Icons.Default.Star, contentDescription = stringResource(R.string.a11y_rating), tint = Rating, modifier = Modifier.size(16.dp))
        Text(
            text = rating.toString(),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = pluralStringResource(R.plurals.product_verified_repairs, reviewCount, reviewCount),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ---------- New product ----------

@Composable
private fun NewProductSections(product: ProductDetail.New) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (product.matchedAppliance != null) {
            CompatibleApplianceCard(matchedAppliance = product.matchedAppliance)
        }

        if (product.specs.isNotEmpty()) {
            SpecsCard(specs = product.specs)
        }

        if (product.reviews.isNotEmpty()) {
            SectionTitle(stringResource(R.string.product_customer_reviews))
            product.reviews.forEach { ReviewCard(it) }
        }
    }
}

@Composable
private fun CompatibleApplianceCard(matchedAppliance: String) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainerLow)
    ) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(Primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Verified, contentDescription = null, tint = OnPrimary, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(
                    text = stringResource(R.string.product_confirmed_compatible),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.product_matched_with, matchedAppliance),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SpecsCard(specs: List<Pair<String, String>>) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
        border = BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.product_specs),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            specs.chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    row.forEach { (label, value) ->
                        Column(modifier = Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { heading() }
    )
}

@Composable
private fun ReviewCard(review: CustomerReview) {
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
                            text = review.authorName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (review.verifiedPurchase) {
                            Icon(Icons.Default.Verified, contentDescription = stringResource(R.string.product_verified_purchase), tint = Primary, modifier = Modifier.size(14.dp))
                        }
                    }
                    StarRow(rating = review.rating)
                }
                Text(text = review.postedAgo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(text = review.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun StarRow(rating: Int) {
    val description = pluralStringResource(R.plurals.reviews_stars, rating, rating)
    Row(modifier = Modifier.clearAndSetSemantics { contentDescription = description }) {
        repeat(5) { index ->
            // Empty stars are outlined, not only grey (#229).
            Icon(
                starIcon(filled = index < rating),
                contentDescription = null,
                tint = if (index < rating) Rating else Outline,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

// ---------- Second-hand ----------

@Composable
private fun SecondHandSection(
    product: ProductDetail.SecondHand,
    onContactSeller: ((makeOffer: Boolean) -> Unit)? = null,
    onOpenSellerProfile: ((String, Double?) -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
        border = BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoChip(label = stringResource(R.string.product_condition), value = conditionLabel(product.condition))
                val posted = postedText(product.createdAt, product.postedAgo)
                if (posted.isNotBlank()) {
                    InfoChip(label = stringResource(R.string.product_posted), value = posted)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                val place = when {
                    product.distanceKm != null -> stringResource(R.string.market_km_away, decimalText(product.distanceKm))
                    product.location.isNotBlank() -> product.location
                    else -> handoverText(product.handoverMethods)
                }
                Text(text = place, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = if (onOpenSellerProfile != null) {
                    Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            onClickLabel = stringResource(R.string.product_view_profile),
                            role = Role.Button
                        ) { onOpenSellerProfile(product.sellerName, product.sellerRating) }
                        .padding(vertical = 4.dp)
                } else Modifier
            ) {
                Icon(Icons.Outlined.Person, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                Text(
                    text = product.sellerRating?.let { stringResource(R.string.product_sold_by_rating, product.sellerName, it.toString()) }
                        ?: stringResource(R.string.common_sold_by, product.sellerName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (onOpenSellerProfile != null) Primary else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (onOpenSellerProfile != null) FontWeight.SemiBold else FontWeight.Normal
                )
                if (onOpenSellerProfile != null) {
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                }
            }
            if (onContactSeller != null) {
                // Like Vinted: ask the seller, or propose a price they can accept.
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onContactSeller(false) }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.product_message_seller))
                    }
                    OutlinedButton(onClick = { onContactSeller(true) }, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.product_make_offer))
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoChip(label: String, value: String) {
    Surface(shape = RoundedCornerShape(8.dp), color = SurfaceContainerLow) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).semantics(mergeDescendants = true) {}) {
            Text(text = label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

// ---------- Part ----------

@Composable
private fun PartSection(product: ProductDetail.Part) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceContainerLowest),
            border = BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoChip(label = stringResource(R.string.product_sku), value = product.sku)
                }
                CompatibilityBadge(compatibility = product.compatibility, evidence = product.compatibilityEvidence)

                if (product.compatibility == PartCompatibility.DOES_NOT_FIT) {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.errorContainer)
                            .padding(12.dp)
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = Error, modifier = Modifier.size(18.dp))
                        Text(
                            text = stringResource(R.string.product_misfit_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }

        if (product.specs.isNotEmpty()) {
            SpecsCard(specs = product.specs)
        }
    }
}

@Composable
internal fun CompatibilityBadge(compatibility: PartCompatibility, evidence: String? = null) {
    val color = when (compatibility) {
        PartCompatibility.FITS -> Success
        PartCompatibility.DOES_NOT_FIT -> Error
        PartCompatibility.UNKNOWN -> OnSurfaceVariant
    }
    val label = stringResource(
        when (compatibility) {
            PartCompatibility.FITS -> R.string.product_fits
            PartCompatibility.DOES_NOT_FIT -> R.string.product_does_not_fit
            PartCompatibility.UNKNOWN -> R.string.product_fit_unknown
        }
    )

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.12f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                // A different icon for each state, not only a different colour (#223): in
                // grayscale or for colour-blind users the colours can look the same.
                Icon(compatibility.icon(), contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                // Neutral text: green or red text on its own wash drops below AA through the
                // colour filters (#228); the icon and the wash keep the colour.
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        evidence?.let {
            Text(text = it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** The icon that tells the compatibility states apart without colour (#223). */
internal fun PartCompatibility.icon(): ImageVector = when (this) {
    PartCompatibility.FITS -> Icons.Filled.CheckCircle
    PartCompatibility.DOES_NOT_FIT -> Icons.Filled.Cancel
    PartCompatibility.UNKNOWN -> Icons.AutoMirrored.Filled.HelpOutline
}

// ---------- Bottom action bar ----------

@Composable
private fun BottomActionBar(product: ProductDetail, onAddToCart: () -> Unit, onBuyNow: () -> Unit) {
    val isSecondHand = product is ProductDetail.SecondHand

    Surface(
        shadowElevation = 8.dp,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = euroText(product.price),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )

            OutlinedButton(
                onClick = onAddToCart,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.common_add))
            }

            Button(
                onClick = onBuyNow,
                colors = ButtonDefaults.buttonColors(containerColor = Primary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(if (isSecondHand) R.string.product_contact_buy else R.string.common_buy_now), fontWeight = FontWeight.Bold)
            }
        }
    }
}
