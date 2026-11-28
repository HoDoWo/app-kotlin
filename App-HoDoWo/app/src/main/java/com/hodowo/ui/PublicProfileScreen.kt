package com.hodowo.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.hodowo.data.ListingsService
import com.hodowo.data.MarketplaceProduct
import com.hodowo.data.toMarketplaceProduct
import com.hodowo.ui.adaptive.AdaptiveContent
import com.hodowo.ui.components.AppTopBar
import com.hodowo.ui.components.ProfileAvatar
import com.hodowo.viewmodel.Listing
import com.hodowo.viewmodel.MarketplaceViewModel
import java.util.Locale

/**
 * Public Profile screen for a community seller (#250).
 * Displays real user info, direct chat action, and fetches the listings posted by this specific seller.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicProfileScreen(
    sellerName: String,
    sellerRating: Double? = null,
    listingsService: ListingsService? = null,
    marketplaceViewModel: MarketplaceViewModel? = null,
    selectedProduct: MarketplaceProduct? = null,
    onBack: () -> Unit,
    onChatWithSeller: (String) -> Unit = {},
    onOpenProduct: (MarketplaceProduct) -> Unit = {}
) {
    val displaySubtitle = sellerRating?.let { "Community Seller · $it★" } ?: "Community Seller"
    val allMarketProducts = marketplaceViewModel?.products?.collectAsState()?.value ?: emptyList()
    var fetchedListings by remember { mutableStateOf<List<Listing>>(emptyList()) }

    // Fetch user's posted items from the backend
    LaunchedEffect(sellerName) {
        if (listingsService != null) {
            try {
                fetchedListings = listingsService.sellerListings(sellerName)
            } catch (_: Exception) {}
        }
    }

    // Combine fetched seller listings, selectedProduct, and marketplace search items matching sellerName
    val sellerProducts = remember(fetchedListings, allMarketProducts, selectedProduct, sellerName) {
        val cleanName = sellerName.trim().lowercase().takeWhile { it.isLetter() }
        val fetchedAsProducts = fetchedListings.map { it.toMarketplaceProduct(sellerName) }

        val searchMatched = (listOfNotNull(selectedProduct) + allMarketProducts).distinctBy { it.type to it.id }
            .filter { product ->
                val pSeller = product.sellerName.trim().lowercase()
                val pPartner = product.partnerName?.trim()?.lowercase().orEmpty()
                pSeller.contains(cleanName) ||
                        cleanName.contains(pSeller.takeWhile { it.isLetter() }) ||
                        (pPartner.isNotEmpty() && (pPartner.contains(cleanName) || cleanName.contains(pPartner)))
            }

        (fetchedAsProducts + searchMatched).distinctBy { it.id }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                subtitle = "SELLER PROFILE",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        AdaptiveContent(modifier = Modifier.padding(innerPadding), maxWidth = 980.dp) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. SELLER HEADER CARD
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            ProfileAvatar(name = sellerName, size = 64, photoUrl = null)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = sellerName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = displaySubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(6.dp))
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                                    Text(
                                        text = "Verified Community Member",
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        // Chat with seller action button
                        Button(
                            onClick = { onChatWithSeller(sellerName) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Chat with $sellerName", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 2. LISTINGS POSTED BY SELLER
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Listings by $sellerName",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Active second-hand offerings from this seller",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(Modifier.height(4.dp))

                    if (sellerProducts.isEmpty()) {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("No active listings found for $sellerName", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    } else {
                        sellerProducts.forEach { product ->
                            RealProductListingCard(product = product, onClick = { onOpenProduct(product) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RealProductListingCard(
    product: MarketplaceProduct,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!product.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = imageData(product.imageUrl),
                    contentDescription = product.title,
                    modifier = Modifier.size(54.dp).clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Sell, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = product.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)) {
                        Text(
                            text = product.condition.replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = product.sellerName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "$" + String.format(Locale.US, "%.2f", product.price),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
