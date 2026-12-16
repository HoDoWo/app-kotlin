package com.hodowo.ui

import com.hodowo.ui.components.selectedOutline
import com.hodowo.ui.accessibility.windowColourVisionFilter
import com.hodowo.ui.theme.OnOverlay
import com.hodowo.ui.theme.MediaBackground
import com.hodowo.ui.theme.OnPrimary
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.hodowo.data.StepPinLayout
import com.hodowo.ui.components.scaledWithText
import com.hodowo.ui.components.cappedFontSize
import com.hodowo.ui.components.MAX_BOX_SCALE
import com.hodowo.R
import com.hodowo.ui.theme.Primary
import com.hodowo.ui.theme.PrimaryFixed
import com.hodowo.viewmodel.ManualGuide
import com.hodowo.viewmodel.ManualStep
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import com.hodowo.ui.components.MinTouchTarget

private const val VIEWER_MAX_ZOOM = 5f
private const val VIEWER_DOUBLE_TAP_ZOOM = 2.5f

/** Its own AR state, apart from the AR tab's, so one never resumes the other's anchor. */
private const val AR_VIEWER_KEY = "ar-guide-viewer"

/**
 * Full-screen guide (review 10-11): the image is pinned and only the steps
 * scroll, so the image and the text of a step are always visible together.
 *
 * * With the steps shown, the image stays fixed above them (beside them in
 *   landscape). Tapping a numbered pin scrolls to its step and highlights it;
 *   tapping a step highlights its pin.
 * * "Image only" hides the list: tapping a pin then opens a box with the text
 *   of that step over the image, with Previous / Next to read the others.
 *
 * The image can be zoomed (pinch or double-tap) and downloaded in both modes.
 * A guide without an image has nothing to pin and shows nothing here.
 * On phones that support AR, "View in AR" shows the same steps on the appliance (#241).
 */
@Composable
fun GuideViewerDialog(guide: ManualGuide, initialStep: Int? = null, onDismiss: () -> Unit) {
    val url = guide.imageUrl ?: return
    val steps = guide.steps
    // The selected step is its position in the list, not its number: numbers can repeat.
    var selected by remember(guide) {
        mutableStateOf(steps.indexOfFirst { it.number == initialStep }.takeIf { it >= 0 })
    }
    var stepsShown by remember { mutableStateOf(true) }
    val listShown = stepsShown && steps.isNotEmpty()
    val select: (Int) -> Unit = { index -> selected = if (selected == index && listShown) null else index }
    // AR follows the same guide on the appliance (#241); the selected step is shared both ways.
    var arOpen by rememberSaveable { mutableStateOf(false) }
    val arSupport by rememberArSupport()
    val openAr: (() -> Unit)? = if (arSupport.offersAr && steps.isNotEmpty()) {
        { arOpen = true }
    } else {
        null
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        // Its own window: filtered like the screen behind it (#219).
        Box(Modifier.windowColourVisionFilter(), propagateMinConstraints = true) {
            if (arOpen) {
                ArGuideScreen(
                    onClose = { arOpen = false },
                    onOpenGuides = { arOpen = false },
                    steps = steps,
                    initialStepIndex = selected ?: 0,
                    photoUrl = url,
                    applianceName = guide.applianceName,
                    onStepChange = { selected = it },
                    viewModel = viewModel(key = AR_VIEWER_KEY)
                )
            } else BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MediaBackground)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                val sideBySide = maxWidth > maxHeight
                Column(modifier = Modifier.fillMaxSize()) {
                    ViewerTopBar(
                        title = guide.issueTitle,
                        url = url,
                        toggleLabel = if (steps.isEmpty()) null else stringResource(if (listShown) R.string.guide_image_only else R.string.guide_show_steps),
                        onToggle = { stepsShown = !stepsShown },
                        onDismiss = onDismiss,
                        onOpenAr = openAr
                    )
                    if (sideBySide) {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            ImagePane(
                                url = url,
                                steps = steps,
                                selected = selected,
                                listShown = listShown,
                                onSelect = select,
                                onClearSelection = { selected = null },
                                modifier = Modifier.weight(1.2f).fillMaxHeight()
                            )
                            if (listShown) {
                                StepsPane(guide, selected, select, Modifier.weight(1f).fillMaxHeight())
                            }
                        }
                    } else {
                        ImagePane(
                            url = url,
                            steps = steps,
                            selected = selected,
                            listShown = listShown,
                            onSelect = select,
                            onClearSelection = { selected = null },
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )
                        if (listShown) {
                            StepsPane(guide, selected, select, Modifier.weight(1.1f).fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewerTopBar(
    title: String,
    url: String,
    toggleLabel: String?,
    onToggle: () -> Unit,
    onDismiss: () -> Unit,
    onOpenAr: (() -> Unit)?
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onDismiss) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.common_back), tint = OnOverlay)
        }
        Text(
            text = title,
            color = OnOverlay,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() }
        )
        if (toggleLabel != null) {
            TextButton(onClick = onToggle) {
                Text(toggleLabel, color = OnOverlay, fontWeight = FontWeight.SemiBold)
            }
        }
        if (onOpenAr != null) {
            IconButton(onClick = onOpenAr) {
                Icon(Icons.Filled.ViewInAr, contentDescription = stringResource(R.string.ar_view_in_ar), tint = OnOverlay)
            }
        }
        ImageDownloadButton(url = url)
    }
}

/** The pinned image with its pins and, in "Image only", the box with the text of the chosen step. */
@Composable
private fun ImagePane(
    url: String,
    steps: List<ManualStep>,
    selected: Int?,
    listShown: Boolean,
    onSelect: (Int) -> Unit,
    onClearSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.clipToBounds()) {
        ZoomableGuideImage(
            url = url,
            steps = steps,
            selected = selected,
            onSelect = onSelect,
            modifier = Modifier.fillMaxSize()
        )
        if (!listShown) {
            val step = selected?.let { steps.getOrNull(it) }
            if (step != null) {
                StepCallout(
                    step = step,
                    position = stringResource(R.string.guide_position, selected + 1, steps.size),
                    onPrevious = if (selected > 0) ({ onSelect(selected - 1) }) else null,
                    onNext = if (selected < steps.lastIndex) ({ onSelect(selected + 1) }) else null,
                    onClose = onClearSelection,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            } else {
                Text(
                    text = stringResource(if (steps.any { it.pin != null }) R.string.guide_tap_number else R.string.guide_pinch_zoom),
                    color = OnOverlay.copy(alpha = 0.75f),
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
                )
            }
        }
    }
}

/**
 * The guide image fitted in the space it has, zoomable, with a numbered pin on
 * the control of each step. The pins are placed on the image itself, so they
 * stay on their controls while zooming, and keep their size.
 */
@Composable
private fun ZoomableGuideImage(
    url: String,
    steps: List<ManualStep>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var ratio by remember(url) { mutableStateOf<Float?>(null) }
    val pinMarkers = remember(steps, ratio) { StepPinLayout.markers(steps, ratio ?: 1f) }
    var scale by remember(url) { mutableFloatStateOf(1f) }
    var offset by remember(url) { mutableStateOf(Offset.Zero) }

    // Pins sit on photo coordinates: the photo never mirrors, so neither do they in right-to-left (#238).
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
            val areaWidthPx = constraints.maxWidth.toFloat()
            val areaHeightPx = constraints.maxHeight.toFloat()
            val imageRatio = ratio
            // The size the image takes when it fits the area keeping its proportions.
            val areaIsWider = imageRatio != null && maxWidth / maxHeight > imageRatio
            val imageWidth = if (imageRatio != null && areaIsWider) maxHeight * imageRatio else maxWidth
            val imageHeight = if (imageRatio != null && !areaIsWider) maxWidth / imageRatio else maxHeight

            Box(
                modifier = Modifier
                    .size(imageWidth, imageHeight)
                    .pointerInput(url) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = VIEWER_DOUBLE_TAP_ZOOM
                                }
                            }
                        )
                    }
                    .pointerInput(url, areaWidthPx, areaHeightPx) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, VIEWER_MAX_ZOOM)
                            // Keeps the zoomed image inside its area.
                            val maxX = areaWidthPx * (scale - 1f) / 2f
                            val maxY = areaHeightPx * (scale - 1f) / 2f
                            val moved = offset + pan
                            offset = if (scale == 1f) {
                                Offset.Zero
                            } else {
                                Offset(moved.x.coerceIn(-maxX, maxX), moved.y.coerceIn(-maxY, maxY))
                            }
                        }
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(imageData(url))
                        .crossfade(true)
                        .build(),
                    contentDescription = stringResource(R.string.guide_diagram),
                    contentScale = if (imageRatio != null) ContentScale.FillBounds else ContentScale.Fit,
                    onSuccess = { state ->
                        val size = state.painter.intrinsicSize
                        if (size.width > 0f && size.height > 0f) ratio = size.width / size.height
                    },
                    modifier = Modifier.fillMaxSize()
                )
                // Pins only once the proportions are known, so they land on the right control.
                if (imageRatio != null) {
                    val openStepLabel = stringResource(R.string.a11y_guide_open_step)
                    PinLines(pinMarkers, selectedIndex = selected, modifier = Modifier.fillMaxSize(), zoom = scale)
                    pinMarkers.forEach { pin ->
                        val index = pin.index
                        val step = steps[index]
                        val isSelected = index == selected
                        val pinSize = scaledWithText(if (isSelected) 38.dp else 30.dp)
                        val pinDescription = stringResource(R.string.guide_step_pin, step.number, step.title)
                        // 48dp to tap at any zoom (#227); the dot inside keeps its size.
                        val touch = maxOf(pinSize, MinTouchTarget)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .offset(x = imageWidth * pin.x - touch / 2, y = imageHeight * pin.y - touch / 2)
                                .size(touch)
                                .graphicsLayer {
                                    scaleX = 1f / scale
                                    scaleY = 1f / scale
                                }
                                .clip(CircleShape)
                                .clickable(onClickLabel = openStepLabel, role = Role.Button) { onSelect(index) }
                                .semantics {
                                    contentDescription = pinDescription
                                    this.selected = isSelected
                                }
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = pinColor(isSelected, pin.placed),
                                border = BorderStroke(pinRingWidth(isSelected), OnOverlay),
                                shadowElevation = 3.dp,
                                modifier = Modifier.size(pinSize)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "${step.number}",
                                        color = OnOverlay,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = cappedFontSize(14.sp),
                                        lineHeight = cappedFontSize(18.sp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The steps, the only part that scrolls; it follows the pin chosen on the image. */
@Composable
internal fun StepsPane(guide: ManualGuide, selected: Int?, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()
    // The header is the first item of the list, so the steps start at position 1.
    LaunchedEffect(selected) {
        if (selected != null) listState.animateScrollToItem(selected + 1)
    }

    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = guide.applianceName.uppercase(currentLocale()),
                        style = MaterialTheme.typography.labelMedium,
                        color = Primary,
                        fontWeight = FontWeight.Bold
                    )
                    if (guide.overview.isNotBlank()) {
                        Text(
                            text = markdownText(guide.overview),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            itemsIndexed(guide.steps) { index, step ->
                StepRow(step = step, isSelected = index == selected, onClick = { onSelect(index) })
            }
            itemsIndexed(guide.warnings) { _, warning ->
                Text(
                    text = markdownText(stringResource(R.string.home_warning, warning)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun StepRow(step: ManualStep, isSelected: Boolean, onClick: () -> Unit) {
    val highlightLabel = stringResource(R.string.a11y_guide_highlight_on_image)
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) PrimaryFixed else Color.Transparent)
            // The chosen step is outlined, not only tinted (#229).
            .selectedOutline(isSelected, Primary, RoundedCornerShape(12.dp))
            .clickable(onClickLabel = highlightLabel, role = Role.Button, onClick = onClick)
            // One item per step, a heading to jump from step to step.
            .semantics {
                heading()
                selected = isSelected
            }
            .padding(10.dp)
    ) {
        StepNumber(step.number)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = markdownText(step.title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp
            )
            if (step.description.isNotBlank()) {
                Text(
                    text = markdownText(step.description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 15.sp,
                    lineHeight = 22.sp
                )
            }
        }
    }
}

@Composable
private fun StepNumber(number: Int) {
    Surface(shape = CircleShape, color = Primary, modifier = Modifier.size(scaledWithText(28.dp))) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "$number",
                color = OnPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = cappedFontSize(14.sp),
                lineHeight = cappedFontSize(18.sp)
            )
        }
    }
}

/** The text of one step over the full-screen image, with the way to the previous and next step. */
@Composable
private fun StepCallout(
    step: ManualStep,
    position: String,
    onPrevious: (() -> Unit)?,
    onNext: (() -> Unit)?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth().padding(12.dp)
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StepNumber(step.number)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = markdownText(step.title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    // Previous / Next change the step: TalkBack reads the new title.
                    modifier = Modifier.weight(1f).semantics {
                        heading()
                        liveRegion = LiveRegionMode.Polite
                    }
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.guide_close_step))
                }
            }
            if (step.description.isNotBlank()) {
                Text(
                    text = markdownText(step.description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    modifier = Modifier
                        .heightIn(max = scaledWithText(140.dp, MAX_BOX_SCALE))
                        .verticalScroll(rememberScrollState())
                        .padding(end = 8.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { onPrevious?.invoke() }, enabled = onPrevious != null) { Text(stringResource(R.string.common_previous)) }
                Text(position, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { onNext?.invoke() }, enabled = onNext != null) { Text(stringResource(R.string.common_next)) }
            }
        }
    }
}
