package com.hodowo.ui

import androidx.compose.ui.unit.Dp
import com.hodowo.ui.components.selectedOutline
import com.hodowo.ui.theme.OnOverlay
import com.hodowo.ui.theme.OverlayBrand
import com.hodowo.ui.theme.OnPrimary
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.hodowo.data.PinMarker
import com.hodowo.data.StepPinLayout
import com.hodowo.ui.adaptive.LocalAppLayout
import com.hodowo.ui.components.scaledWithText
import com.hodowo.ui.components.cappedFontSize
import com.hodowo.ui.theme.Primary
import com.hodowo.ui.theme.PrimaryFixed
import com.hodowo.ui.theme.SurfaceContainerHigh
import com.hodowo.ui.theme.SurfaceContainerLow
import com.hodowo.ui.theme.SurfaceContainerLowest
import com.hodowo.viewmodel.Feedback
import com.hodowo.viewmodel.ManualGuide
import com.hodowo.viewmodel.ManualStep
import com.hodowo.viewmodel.SuggestedPart
import com.hodowo.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.material3.minimumInteractiveComponentSize
import com.hodowo.ui.components.MinTouchTarget
import com.hodowo.ui.components.focusRing

/**
 * AI Diagnostic Response Box matching the HTML mock with enlarged typography.
 *
 * In landscape / wide layouts the diagram image is shown beside the step list
 * instead of below it, making better use of horizontal space.
 */
@Composable
fun ManualGuideCard(
    guide: ManualGuide,
    isBookmarked: Boolean,
    feedback: Feedback?,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onToggleBookmark: () -> Unit,
    onImageClick: (String) -> Unit,
    /** "Buy part" of the suggested spare part (#149): opens its detail page. */
    onBuyPart: (SuggestedPart) -> Unit = {}
) {
    val isWide = LocalAppLayout.current.isWide
    // Step chosen in the list: its pin on the image is shown highlighted.
    var selectedStep by remember(guide) { mutableStateOf<Int?>(null) }
    val onSelectStep: (Int) -> Unit = { number -> selectedStep = if (selectedStep == number) null else number }
    // The full-screen guide: the image stays pinned while the steps scroll (review 10-11).
    var viewerOpen by remember(guide) { mutableStateOf(false) }
    var viewerStep by remember(guide) { mutableStateOf<Int?>(null) }
    val openViewer: (Int?) -> Unit = { number ->
        viewerStep = number
        viewerOpen = true
    }
    // An image without steps has nothing to pin: it opens in the plain image viewer.
    val onGuideImageClick: (String) -> Unit = { url ->
        if (guide.steps.isEmpty()) onImageClick(url) else openViewer(null)
    }

    Surface(
        shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
        color = SurfaceContainerLowest,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SurfaceContainerHigh.copy(alpha = 0.7f), RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Badge & Title
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = guide.applianceName.uppercase(currentLocale()),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        fontSize = 13.sp
                    )

                    // Bookmark Button
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.focusRing()
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = stringResource(R.string.guide_bookmark),
                            tint = if (isBookmarked) Primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Text(
                    text = guide.issueTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 26.sp,
                    fontSize = 20.sp,
                    modifier = Modifier.semantics { heading() }
                )
            }

            HorizontalDivider(color = SurfaceContainerHigh.copy(alpha = 0.6f))

            // Diagnostic Overview
            Text(
                text = markdownText(guide.overview),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 24.sp,
                fontSize = 16.sp
            )

            // Step-by-Step Instructions + optional side image in wide layout
            if (isWide && guide.imageUrl != null) {
                // Landscape: steps on the left, image on the right
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Steps column (takes remaining space)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        StepsSection(guide, selectedStep, onSelectStep)
                    }

                    // Diagram image (fixed width beside steps), with the step pins
                    GuideImage(
                        url = guide.imageUrl,
                        steps = guide.steps,
                        selectedStep = selectedStep,
                        onSelectStep = { number -> openViewer(number) },
                        onImageClick = onGuideImageClick,
                        modifier = Modifier.width(200.dp)
                    )
                }
            } else {
                // Portrait: steps, then image below
                if (guide.steps.isNotEmpty()) {
                    StepsSection(guide, selectedStep, onSelectStep)
                }

                guide.imageUrl?.let { url ->
                    GuideImage(
                        url = url,
                        steps = guide.steps,
                        selectedStep = selectedStep,
                        onSelectStep = { number -> openViewer(number) },
                        onImageClick = onGuideImageClick,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Hidden entirely when the diagnosis has no confident suggestion.
            guide.suggestedPart?.let { part ->
                SuggestedPartBlock(part = part, onBuy = { onBuyPart(part) })
            }

            HorizontalDivider(color = SurfaceContainerHigh.copy(alpha = 0.6f))

            // Helpfulness Feedback Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.guide_helpful),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    // The question wraps; the two answers keep their size.
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FeedbackPill(
                        text = stringResource(R.string.common_yes),
                        icon = Icons.Default.ThumbUp,
                        isSelected = feedback == Feedback.LIKE,
                        selectedColor = Primary,
                        onClick = onLike
                    )
                    FeedbackPill(
                        text = stringResource(R.string.common_no),
                        icon = Icons.Default.ThumbDown,
                        isSelected = feedback == Feedback.DISLIKE,
                        selectedColor = MaterialTheme.colorScheme.error,
                        onClick = onDislike
                    )
                }
            }
        }
    }

    if (viewerOpen) {
        GuideViewerDialog(guide = guide, initialStep = viewerStep, onDismiss = { viewerOpen = false })
    }
}

/** Numbered step list, shared between portrait and landscape layouts. */
@Composable
private fun StepsSection(guide: ManualGuide, selectedStep: Int?, onSelectStep: (Int) -> Unit) {
    if (guide.steps.isEmpty()) return

    Text(
        text = stringResource(R.string.guide_follow_steps),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = 17.sp,
        modifier = Modifier.semantics { heading() }
    )

    // With pins every step has a number on the image, so every step can be chosen.
    val hasPins = guide.steps.any { it.pin != null }
    val highlightLabel = stringResource(R.string.a11y_guide_highlight_on_image)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        guide.steps.forEach { step ->
            val selected = step.number == selectedStep
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) PrimaryFixed else Color.Transparent)
                    // The chosen step is outlined, not only tinted (#229).
                    .selectedOutline(selected, Primary, RoundedCornerShape(10.dp))
                    .then(
                        if (hasPins) {
                            Modifier.clickable(onClickLabel = highlightLabel, role = Role.Button) { onSelectStep(step.number) }
                        } else {
                            Modifier
                        }
                    )
                    // One item per step (number, title and text), a heading to jump from step to step.
                    .semantics(mergeDescendants = true) {
                        heading()
                        if (hasPins) this.selected = selected
                    }
                    .padding(4.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Primary,
                    modifier = Modifier.size(scaledWithText(28.dp)).padding(top = 1.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${step.number}",
                            style = MaterialTheme.typography.labelMedium,
                            color = OnPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = cappedFontSize(14.sp),
                            lineHeight = cappedFontSize(18.sp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = markdownText(
                            buildString {
                                append(step.title)
                                if (step.description.isNotBlank()) {
                                    append(": ")
                                    append(step.description)
                                }
                            }
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 23.sp,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

/**
 * The guide image with a numbered pin on the control of each step (review 10-11).
 * The image keeps its proportions so the pins stay on their controls. Tapping a
 * pin or the image opens the full-screen guide ([GuideViewerDialog]), where the
 * image stays pinned beside the steps; a step chosen in the list highlights its pin.
 */
@Composable
private fun GuideImage(
    url: String,
    steps: List<ManualStep>,
    selectedStep: Int?,
    onSelectStep: (Int) -> Unit,
    onImageClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var ratio by remember(url) { mutableStateOf<Float?>(null) }
    val pins = remember(steps, ratio) { StepPinLayout.markers(steps, ratio ?: 1f) }
    // Pins sit on photo coordinates: the photo never mirrors, so neither do they in right-to-left (#238).
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = modifier
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, SurfaceContainerHigh, RoundedCornerShape(12.dp))
                .then(ratio?.let { Modifier.aspectRatio(it) } ?: Modifier)
                .clickable(onClickLabel = stringResource(R.string.a11y_open_full_screen), role = Role.Image) { onImageClick(url) }
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(imageData(url))
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(R.string.guide_diagram),
                contentScale = if (ratio != null) ContentScale.FillBounds else ContentScale.FillWidth,
                onSuccess = { state ->
                    val size = state.painter.intrinsicSize
                    if (size.width > 0f && size.height > 0f) ratio = size.width / size.height
                },
                modifier = Modifier.fillMaxWidth()
            )
            // Pins only once the proportions are known, so they land on the right control.
            if (ratio != null) {
                val openStepLabel = stringResource(R.string.a11y_guide_open_step)
                PinLines(
                    pins,
                    selectedIndex = steps.indexOfFirst { it.number == selectedStep },
                    modifier = Modifier.matchParentSize()
                )
                pins.forEach { pin ->
                    val step = steps[pin.index]
                    val selected = step.number == selectedStep
                    val size = scaledWithText(if (selected) 34.dp else 26.dp)
                    val pinDescription = stringResource(R.string.guide_step_pin, step.number, step.title)
                    // The pin takes taps in 48dp around it (#227); the dot keeps its size.
                    val touch = maxOf(size, MinTouchTarget)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset(x = maxWidth * pin.x - touch / 2, y = maxHeight * pin.y - touch / 2)
                            .size(touch)
                            .clip(CircleShape)
                            .clickable(onClickLabel = openStepLabel, role = Role.Button) { onSelectStep(step.number) }
                            .semantics {
                                contentDescription = pinDescription
                                this.selected = selected
                            }
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = pinColor(selected, pin.placed),
                            border = BorderStroke(pinRingWidth(selected), OnOverlay),
                            shadowElevation = 3.dp,
                            modifier = Modifier.size(size)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "${step.number}",
                                    color = OnOverlay,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = cappedFontSize(13.sp),
                                    lineHeight = cappedFontSize(17.sp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The spare part the diagnosis points to: image, name, price, compatibility and a buy action (#149). */
@Composable
private fun SuggestedPartBlock(part: SuggestedPart, onBuy: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceContainerLow,
        modifier = Modifier.fillMaxWidth().border(1.dp, SurfaceContainerHigh, RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.guide_suggested_part),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Primary,
                modifier = Modifier.semantics { heading() }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)).background(SurfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    if (part.imageUrl != null) {
                        AsyncImage(
                            model = part.imageUrl,
                            contentDescription = part.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Default.Build, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = part.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2
                    )
                    part.priceCents?.let {
                        Text(
                            text = priceText(it),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Primary
                        )
                    }
                    CompatibilityBadge(compatibility = part.compatibility)
                }
            }
            Button(onClick = onBuy, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.guide_buy_part))
            }
        }
    }
}

/**
 * Colour of a step pin: strong when chosen, lighter for a step whose control is
 * not on the photo (shown in the row at the bottom of the image).
 */
internal fun pinColor(selected: Boolean, placed: Boolean): Color = when {
    selected -> OverlayBrand
    placed -> OverlayBrand.copy(alpha = 0.85f)
    else -> OverlayBrand.copy(alpha = 0.55f)
}

/**
 * White ring round a step pin: thicker on the chosen pin (#229), which is also bigger,
 * so the choice shows without colour (the pins are all brand purple).
 */
internal fun pinRingWidth(selected: Boolean): Dp = if (selected) 4.dp else 2.dp

/** Width of the line from a pin to its control: thicker for the chosen step. */
internal fun pinLineWidth(selected: Boolean): Dp = if (selected) 3.dp else 2.dp

/**
 * The line from each number to the exact point of its control, ending in a dot,
 * like the arrows of the annotated images. [zoom] keeps the lines thin while the
 * image is zoomed in.
 */
@Composable
internal fun PinLines(pins: List<PinMarker>, selectedIndex: Int?, modifier: Modifier = Modifier, zoom: Float = 1f) {
    Canvas(modifier = modifier) {
        pins.forEach { pin ->
            val anchorX = pin.anchorX ?: return@forEach
            val anchorY = pin.anchorY ?: return@forEach
            val anchor = Offset(size.width * anchorX, size.height * anchorY)
            val number = Offset(size.width * pin.x, size.height * pin.y)
            val chosen = pin.index == selectedIndex
            val color = if (chosen) OverlayBrand else OverlayBrand.copy(alpha = 0.85f)
            val line = pinLineWidth(chosen).toPx()
            drawLine(OnOverlay, number, anchor, strokeWidth = (line + 2.dp.toPx()) / zoom, cap = StrokeCap.Round)
            drawLine(color, number, anchor, strokeWidth = line / zoom, cap = StrokeCap.Round)
            drawCircle(OnOverlay, radius = 5.dp.toPx() / zoom, center = anchor)
            drawCircle(color, radius = 3.5f.dp.toPx() / zoom, center = anchor)
        }
    }
}
