package com.hodowo.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalWindowInfo
import com.hodowo.data.MarketplaceProduct
import com.hodowo.data.SponsoredEvent
import com.hodowo.data.SponsoredEventRecorder
import com.hodowo.data.SponsoredVisibility
import com.hodowo.data.model.Product
import kotlinx.coroutines.delay

/**
 * Reports one impression when [content] has been at least half visible for a
 * second (#275). Scrolling past it, or having it under another item, cancels
 * the timer; it is not an impression until the whole second is over.
 */
@Composable
fun SponsoredImpression(
    productId: String,
    partnerName: String?,
    campaignId: String?,
    surface: SponsoredEvent.Surface,
    recorder: SponsoredEventRecorder,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val windowSize = LocalWindowInfo.current.containerSize
    var halfVisible by remember(productId) { mutableStateOf(false) }

    Box(
        modifier = modifier.onGloballyPositioned { coordinates ->
            val bounds = coordinates.boundsInWindow()
            val fraction = SponsoredVisibility.visibleFraction(
                itemLeft = bounds.left,
                itemTop = bounds.top,
                itemRight = bounds.right,
                itemBottom = bounds.bottom,
                windowWidth = windowSize.width.toFloat(),
                windowHeight = windowSize.height.toFloat()
            )
            val visible = fraction >= SponsoredVisibility.MIN_VISIBLE_FRACTION
            if (visible != halfVisible) halfVisible = visible
        }
    ) {
        content()
    }

    LaunchedEffect(halfVisible, productId, surface) {
        if (!halfVisible) return@LaunchedEffect
        delay(SponsoredVisibility.MIN_VISIBLE_MILLIS)
        recorder.recordImpression(productId, partnerName, campaignId, surface)
    }
}

/** [SponsoredImpression] for a marketplace item; partner and campaign come from the product. */
@Composable
fun SponsoredImpression(
    product: MarketplaceProduct,
    surface: SponsoredEvent.Surface,
    recorder: SponsoredEventRecorder,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) = SponsoredImpression(
    productId = product.id,
    partnerName = product.partnerName ?: product.sellerName,
    campaignId = product.campaignId,
    surface = surface,
    recorder = recorder,
    modifier = modifier,
    content = content
)

/** [SponsoredImpression] for a search result; the original marketplace item has the campaign. */
@Composable
fun SponsoredImpression(
    product: Product,
    surface: SponsoredEvent.Surface,
    recorder: SponsoredEventRecorder,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) = SponsoredImpression(
    productId = product.id,
    partnerName = product.source?.partnerName ?: product.partner,
    campaignId = product.source?.campaignId,
    surface = surface,
    recorder = recorder,
    modifier = modifier,
    content = content
)

/** Reports a click on a search result before opening it. */
fun SponsoredEventRecorder.recordClick(product: Product, surface: SponsoredEvent.Surface) =
    recordClick(
        productId = product.id,
        partnerName = product.source?.partnerName ?: product.partner,
        campaignId = product.source?.campaignId,
        surface = surface
    )
