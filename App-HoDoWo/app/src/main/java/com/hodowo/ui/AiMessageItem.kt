package com.hodowo.ui

import com.hodowo.ui.theme.OnPrimaryContainer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hodowo.data.MarketplaceProduct
import com.hodowo.data.toProduct
import com.hodowo.ui.theme.PrimaryContainer
import com.hodowo.viewmodel.Message
import com.hodowo.viewmodel.SuggestedPart
import java.text.DateFormat
import java.util.Date
import com.hodowo.R
import androidx.compose.ui.res.stringResource

/**
 * AI Message Item (handles both Manual Guides and Text responses).
 */
@Composable
fun AiMessageItem(
    message: Message,
    currentStepText: String?,
    isSending: Boolean,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onToggleBookmark: () -> Unit,
    onImageClick: (String) -> Unit = {},
    onBuyPart: (SuggestedPart) -> Unit = {},
    onOpenRecommendedProduct: (MarketplaceProduct) -> Unit = {}
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Neurology / AI Avatar
        Surface(
            shape = CircleShape,
            color = PrimaryContainer,
            shadowElevation = 2.dp,
            modifier = Modifier.size(32.dp).padding(top = 2.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Psychology,
                    contentDescription = stringResource(R.string.chat_ai),
                    tint = OnPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            if (message.manualGuide != null) {
                // AI Diagnostic Response Box (Manual Guide)
                ManualGuideCard(
                    guide = message.manualGuide,
                    isBookmarked = message.isBookmarked,
                    feedback = message.feedback,
                    onLike = onLike,
                    onDislike = onDislike,
                    onToggleBookmark = onToggleBookmark,
                    onImageClick = onImageClick,
                    onBuyPart = onBuyPart
                )
            } else {
                // Regular Text Response Bubble
                RegularAiTextBubble(
                    message = message,
                    currentStepText = currentStepText, // 3. Pásalo hacia dentro
                    isSending = isSending,             // 4. Pásalo hacia dentro
                    onLike = onLike,
                    onDislike = onDislike
                )
            }

            if (message.recommendedProducts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.chat_recommended_products),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    message.recommendedProducts.forEach { product ->
                        ResultCard(
                            product = product.toProduct(),
                            onOpen = { onOpenRecommendedProduct(product) },
                            onAddToCart = null
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = formatTime(message.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

/** Time of a message in the user's locale: "8:50 PM" in English, "20:50" in Italian. */
@Composable
fun formatTime(timestamp: Long): String =
    DateFormat.getTimeInstance(DateFormat.SHORT, currentLocale()).format(Date(timestamp))

/** Date and time a conversation started, in the user's locale. */
@Composable
fun formatConversationStart(timestamp: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, currentLocale()).format(Date(timestamp))