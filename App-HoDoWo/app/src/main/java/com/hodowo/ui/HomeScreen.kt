package com.hodowo.ui

import com.hodowo.ui.accessibility.windowColourVisionFilter
import com.hodowo.ui.theme.Outline
import com.hodowo.ui.theme.TertiaryFixed
import com.hodowo.ui.theme.OnPrimary
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import com.hodowo.ui.adaptive.AdaptiveContent
import com.hodowo.ui.adaptive.LocalAppLayout
import com.hodowo.ui.components.AppTopBar
import com.hodowo.ui.components.scaledWithText
import com.hodowo.ui.components.cappedFontSize
import com.hodowo.ui.components.NotificationIconButton
import com.hodowo.ui.components.SettingsIconButton
import com.hodowo.ui.components.ProfileAvatar
import com.hodowo.ui.theme.OnSurfaceVariant
import com.hodowo.ui.theme.OutlineVariant
import com.hodowo.ui.theme.Primary
import com.hodowo.ui.theme.Secondary
import com.hodowo.ui.theme.SecondaryContainer
import com.hodowo.ui.theme.SurfaceContainerHigh
import com.hodowo.ui.theme.SurfaceContainerLow
import com.hodowo.ui.theme.SurfaceContainerLowest
import com.hodowo.ui.theme.Tertiary
import com.hodowo.viewmodel.HomeUiState
import com.hodowo.viewmodel.HomeViewModel
import com.hodowo.viewmodel.ManualGuide
import com.hodowo.viewmodel.ManualsSection
import com.hodowo.viewmodel.RecentManual
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.platform.LocalDensity
import com.hodowo.viewmodel.relativeTime
import com.hodowo.viewmodel.RelativeTime
import com.hodowo.R
import androidx.compose.ui.res.stringResource
import androidx.annotation.StringRes
import com.hodowo.viewmodel.DEFAULT_USER_NAME
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.minimumInteractiveComponentSize

/** Light orange of the "Market" action (tertiary-fixed in the mockup). */

/**
 * Home screen from the Stitch mockup: greeting, search, quick actions,
 * daily tip, the user's recent manuals and the most popular manuals of all users.
 *
 * @param onSearch sends the text to the AI chat as a question.
 * @param onDiagnose opens the camera to photograph an appliance.
 * @param onAskAboutManual opens the chat with a question about a manual.
 * @param onOpenManualChat opens the chat in which one of the user's recent manuals was written.
 */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onSearch: (String) -> Unit,
    onDiagnose: () -> Unit,
    onOpenArCore: () -> Unit,
    onOpenMarket: () -> Unit,
    onOpenProfile: () -> Unit,
    /** Opens the products the user has for sale ("My listings"). */
    onOpenMyListings: () -> Unit = {},
    /** Opens the sponsored partners page (#141). */
    onOpenSponsored: () -> Unit = {},
    onAskAboutManual: (ManualGuide) -> Unit,
    onOpenManualChat: (ManualGuide) -> Unit = onAskAboutManual,
    /** Photo of the signed-in user for the top bar; null shows the default avatar. */
    profilePhotoUrl: String? = null,
    /** Settings: appearance, accessibility and language (#210). */
    onOpenSettings: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    var openedManual by remember { mutableStateOf<RecentManual?>(null) }
    var viewerUrl by remember { mutableStateOf<String?>(null) }
    var viewerGuide by remember { mutableStateOf<ManualGuide?>(null) }
    val context = LocalContext.current
    val layoutInfo = LocalAppLayout.current

    // Reload every time Home is shown, so manuals created in the chat appear.
    LaunchedEffect(Unit) { viewModel.refresh() }

    // Download the images of both lists into Coil's disk cache, so they can be seen offline.
    LaunchedEffect(state.recentManuals, state.popularManuals) {
        (state.recentManuals + state.popularManuals)
            .mapNotNull { it.guide.imageUrl }
            .filter { it.startsWith("http") }
            .distinct()
            .forEach { url -> context.imageLoader.enqueue(ImageRequest.Builder(context).data(url).build()) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        // In landscape/tablet the rail already shows the notification button and
        // profile avatar at its bottom, so we suppress them here to avoid duplication.
        val useRail = LocalAppLayout.current.useNavigationRail
        AppTopBar(
            subtitle = stringResource(R.string.home_section),
            actions = {
                SettingsIconButton(onClick = onOpenSettings)
                if (!useRail) {
                    NotificationIconButton()
                    ProfileAvatar(name = "", size = 34, onClick = onOpenProfile, photoUrl = profilePhotoUrl)
                }
            }
        )

        AdaptiveContent(maxWidth = 980.dp) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                // Extra space at the bottom, so the "New chat" button never covers a card.
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item { Greeting(state.userName) }
                item { HomeSearchBar(onSearch = onSearch) }
                item {
                    QuickActions(
                        onDiagnose = onDiagnose,
                        onOpenArCore = onOpenArCore,
                        onOpenMarket = onOpenMarket,
                        onOpenMyListings = onOpenMyListings
                    )
                }
                item { SponsoredPartnersCard(onClick = onOpenSponsored) }
                item { HelpfulTipCard(state.tip) }
                state.offPeak?.let { offPeak -> item { OffPeakCard(offPeak, state.now) } }
                item {
                    SectionHeader(section = state.section, onSelect = viewModel::selectSection)
                }
                manualsSection(
                    state = state,
                    isWide = layoutInfo.isWide,
                    onOpen = { manual ->
                        // Your own manuals reopen their chat, as in a chat app; the most
                        // popular ones are other users' guides and open as a card.
                        if (state.section == ManualsSection.RECENT) onOpenManualChat(manual.guide)
                        else openedManual = manual
                    },
                    onImageClick = { viewerUrl = it },
                    onRetry = viewModel::refresh,
                    onDiagnose = onDiagnose
                )
            }
        }
    }

    openedManual?.let { manual ->
        ManualDetailDialog(
            manual = manual,
            onDismiss = { openedManual = null },
            // With steps the image opens pinned beside them; without, as a plain image.
            onImageClick = { url ->
                if (manual.guide.steps.isEmpty()) {
                    viewerUrl = url
                } else {
                    viewerGuide = manual.guide
                }
            },
            onAskInChat = {
                openedManual = null
                onAskAboutManual(manual.guide)
            }
        )
    }

    viewerUrl?.let { url ->
        FullscreenImageViewer(url = url, onDismiss = { viewerUrl = null })
    }

    viewerGuide?.let { guide ->
        GuideViewerDialog(guide = guide, onDismiss = { viewerGuide = null })
    }
}

private fun LazyListScope.manualsSection(
    state: HomeUiState,
    isWide: Boolean,
    onOpen: (RecentManual) -> Unit,
    onImageClick: (String) -> Unit,
    onRetry: () -> Unit,
    onDiagnose: () -> Unit
) {
    val isPopular = state.section == ManualsSection.POPULAR
    val manuals = state.shownManuals

    when {
        manuals.isNotEmpty() -> {
            // Saved copy shown because the backend could not be reached.
            if (state.shownFailed) {
                item { OfflineRow(onRetry = onRetry) }
            }
            itemsIndexed(manuals, key = { index, manual -> "${state.section}-${manual.guide.manualId ?: index}" }) { index, manual ->
                RecentManualCard(
                    manual = manual,
                    now = state.now,
                    highlighted = index % 2 == 0,
                    isPopular = isPopular,
                    isWide = isWide,
                    onClick = { onOpen(manual) },
                    onImageClick = onImageClick
                )
            }
        }
        state.isLoadingShown -> item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Primary, strokeWidth = 3.dp)
            }
        }
        state.shownFailed -> item { ManualsErrorRow(onRetry = onRetry) }
        isPopular -> item { EmptyPopularCard() }
        else -> item { EmptyManualsCard(onDiagnose = onDiagnose) }
    }
}

/** Title of the list with the "Recent / Most popular" switch next to it. */
@Composable
private fun SectionHeader(section: ManualsSection, onSelect: (ManualsSection) -> Unit) {
    val other = if (section == ManualsSection.RECENT) ManualsSection.POPULAR else ManualsSection.RECENT
    val showOther = stringResource(R.string.a11y_home_show_list, stringResource(other.titleRes()))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Tapping the title also switches list.
        Text(
            text = stringResource(section.titleRes()),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .semantics { heading() }
                .clickable(onClickLabel = showOther, role = Role.Button) { onSelect(other) }
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = SurfaceContainerHigh,
            modifier = Modifier.padding(start = 8.dp)
        ) {
            Row(modifier = Modifier.padding(3.dp)) {
                SwitchOption(
                    label = stringResource(R.string.home_switch_recent),
                    selected = section == ManualsSection.RECENT,
                    onClick = { onSelect(ManualsSection.RECENT) }
                )
                SwitchOption(
                    label = stringResource(R.string.home_switch_popular),
                    selected = section == ManualsSection.POPULAR,
                    onClick = { onSelect(ManualsSection.POPULAR) }
                )
            }
        }
    }
}

@Composable
private fun SwitchOption(label: String, selected: Boolean, onClick: () -> Unit) {
    // Works like a tab: TalkBack says which list is shown.
    Surface(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) Primary else Color.Transparent,
        modifier = Modifier.semantics { role = Role.Tab }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            color = if (selected) OnPrimary else OnSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun Greeting(userName: String) {
    Column {
        Text(
            text = if (userName == DEFAULT_USER_NAME) {
                stringResource(R.string.home_greeting_guest)
            } else {
                stringResource(R.string.home_greeting, userName)
            },
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.home_greeting_question),
            style = MaterialTheme.typography.bodyLarge,
            fontSize = 16.sp,
            color = OnSurfaceVariant
        )
    }
}

@Composable
private fun HomeSearchBar(onSearch: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    fun submit() {
        val text = query.trim()
        if (text.isNotEmpty()) {
            focusManager.clearFocus()
            onSearch(text)
            query = ""
        }
    }

    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
        placeholder = {
            Text(
                stringResource(R.string.home_search_hint),
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp)
            )
        },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = OnSurfaceVariant) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { submit() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SurfaceContainerLowest,
            unfocusedContainerColor = SurfaceContainerLowest,
            focusedBorderColor = Primary,
            unfocusedBorderColor = Outline
        )
    )
}

@Composable
private fun QuickActions(
    onDiagnose: () -> Unit,
    onOpenArCore: () -> Unit,
    onOpenMarket: () -> Unit,
    onOpenMyListings: () -> Unit
) {
    val primaryTint = Primary.copy(alpha = 0.1f)
    val actions = listOf(
        QuickAction(
            stringResource(R.string.home_action_diagnose), Icons.Outlined.DocumentScanner, Primary, primaryTint, onDiagnose,
            stringResource(R.string.home_action_diagnose_sub)
        ),
        QuickAction(stringResource(R.string.home_action_ar), Icons.Outlined.Kitchen, Secondary, SecondaryContainer, onOpenArCore),
        QuickAction(stringResource(R.string.home_action_market), Icons.Outlined.ShoppingBag, Tertiary, TertiaryFixed, onOpenMarket),
        QuickAction(
            stringResource(R.string.home_action_selling), Icons.Outlined.Sell, Primary, primaryTint, onOpenMyListings,
            stringResource(R.string.home_action_selling_sub)
        )
    )
    // Four cards in a row leave about 80 dp each. When a label would be broken inside a
    // word there (large text, a long translation) the cards go two by two.
    BoxWithConstraints {
        val measurer = rememberTextMeasurer()
        val labelStyle = quickActionLabelStyle()
        val subtitleStyle = quickActionSubtitleStyle()
        val cardWidth = (maxWidth - QUICK_ACTION_GAP * (actions.size - 1)) / actions.size
        val room = with(LocalDensity.current) { (cardWidth - QUICK_ACTION_PADDING * 2).roundToPx() }
        // Wrapping between words is fine; only a word wider than the card is not.
        fun fits(text: String?, style: TextStyle): Boolean = text == null ||
            text.split(' ').all { word -> measurer.measure(word, style, softWrap = false).size.width <= room }
        val fitsInOneRow = actions.all { fits(it.label, labelStyle) && fits(it.subtitle, subtitleStyle) }
        QuickActionRows(actions, perRow = if (fitsInOneRow) actions.size else 2)
    }
}

@Composable
private fun QuickActionRows(actions: List<QuickAction>, perRow: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(QUICK_ACTION_GAP)) {
        actions.chunked(perRow).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(QUICK_ACTION_GAP)
            ) {
                row.forEach { action ->
                    QuickActionButton(
                        label = action.label,
                        subtitle = action.subtitle,
                        icon = action.icon,
                        iconTint = action.tint,
                        iconBackground = action.background,
                        onClick = action.onClick,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        }
    }
}

private val QUICK_ACTION_GAP = 8.dp
private val QUICK_ACTION_PADDING = 8.dp

@Composable
private fun quickActionLabelStyle(): TextStyle =
    MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp)

@Composable
private fun quickActionSubtitleStyle(): TextStyle = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp)

/** One of the shortcut cards at the top of Home. */
private data class QuickAction(
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val background: Color,
    val onClick: () -> Unit,
    val subtitle: String? = null
)

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    iconBackground: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = SurfaceContainerLowest,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.2f)),
        modifier = modifier.heightIn(min = 100.dp)
    ) {
        Column(
            modifier = Modifier.padding(QUICK_ACTION_PADDING),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(shape = CircleShape, color = iconBackground, modifier = Modifier.size(42.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = quickActionLabelStyle(),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            subtitle?.let {
                Text(
                    text = it,
                    style = quickActionSubtitleStyle(),
                    color = OnSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** Entry to the sponsored partners page (#141). */
@Composable
private fun SponsoredPartnersCard(onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceContainerLowest,
        border = BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.3f)),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Campaign, contentDescription = null, tint = Primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_sponsored_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.home_sponsored_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurfaceVariant
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = OnSurfaceVariant)
        }
    }
}

@Composable
private fun HelpfulTipCard(tip: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceContainerLow,
        border = BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // Decorative: the title says it is a tip.
            Text(text = "💡", fontSize = 24.sp, modifier = Modifier.clearAndSetSemantics { })
            Column {
                Text(
                    text = stringResource(R.string.home_tip_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = tip,
                    style = MaterialTheme.typography.bodyLarge,
                    fontSize = 16.sp,
                    lineHeight = 23.sp,
                    color = OnSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RecentManualCard(
    manual: RecentManual,
    now: Long,
    highlighted: Boolean,
    isPopular: Boolean,
    isWide: Boolean,
    onClick: () -> Unit,
    onImageClick: (String) -> Unit
) {
    val guide = manual.guide
    val imageUrl = guide.imageUrl

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = SurfaceContainerLowest,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (isWide && imageUrl != null) {
            // Landscape / tablet: the picture sits beside the text so the card
            // stays short and two guides fit on screen.
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ManualCardHeader(
                        guide = guide,
                        manual = manual,
                        now = now,
                        highlighted = highlighted,
                        isPopular = isPopular
                    )
                    ManualCardText(guide = guide)
                }

                GuideImage(
                    url = imageUrl,
                    onClick = { onImageClick(imageUrl) },
                    modifier = Modifier
                        .width(260.dp)
                        .height(170.dp),
                    contentScale = ContentScale.Crop
                )
            }
        } else {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ManualCardHeader(
                    guide = guide,
                    manual = manual,
                    now = now,
                    highlighted = highlighted,
                    isPopular = isPopular
                )
                ManualCardText(guide = guide)
                imageUrl?.let { url -> GuideImage(url = url, onClick = { onImageClick(url) }) }
            }
        }
    }
}

/** Appliance chip and the "generated 2h ago" / popularity line of a manual card. */
@Composable
private fun ManualCardHeader(
    guide: ManualGuide,
    manual: RecentManual,
    now: Long,
    highlighted: Boolean,
    isPopular: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ApplianceChip(name = guide.applianceName, highlighted = highlighted, modifier = Modifier.weight(1f, fill = false))
        if (isPopular) {
            PopularityLabel(searches = manual.searchCount, saves = manual.saveCount)
        } else generatedLabel(manual.createdAtMillis, now)?.let { label ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.Outlined.Schedule, contentDescription = null, tint = OnSurfaceVariant, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = label, style = MaterialTheme.typography.labelMedium, fontSize = 13.sp, color = OnSurfaceVariant)
            }
        }
    }
}

/** Title and short summary of a manual card. */
@Composable
private fun ManualCardText(guide: ManualGuide) {
    Column {
        Text(
            text = guide.issueTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (guide.overview.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = guide.overview,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = OnSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** "🔍 12  🔖 3": how many times a popular guide was searched and saved. */
@Composable
private fun PopularityLabel(searches: Int, saves: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Spacer(modifier = Modifier.width(8.dp))
        Icon(Icons.Default.Search, contentDescription = stringResource(R.string.home_searches), tint = OnSurfaceVariant, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(2.dp))
        Text(text = "$searches", style = MaterialTheme.typography.labelMedium, fontSize = 13.sp, color = OnSurfaceVariant)
        Spacer(modifier = Modifier.width(8.dp))
        Icon(Icons.Default.Bookmark, contentDescription = stringResource(R.string.home_saves), tint = OnSurfaceVariant, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(2.dp))
        Text(text = "$saves", style = MaterialTheme.typography.labelMedium, fontSize = 13.sp, color = OnSurfaceVariant)
    }
}

/** "Generated 2h ago" for recent manuals, "Yesterday" / a date for older ones. */
@Composable
private fun generatedLabel(createdAtMillis: Long?, now: Long): String? =
    when (val time = relativeTime(createdAtMillis, now)) {
        null -> null
        RelativeTime.JustNow -> stringResource(R.string.home_generated_just_now)
        is RelativeTime.Minutes, is RelativeTime.Hours, is RelativeTime.Days ->
            stringResource(R.string.home_generated, relativeTimeText(time))
        else -> relativeTimeText(time)
    }

/** Title of a Home list, in the app language. */
@StringRes
private fun ManualsSection.titleRes(): Int = when (this) {
    ManualsSection.RECENT -> R.string.home_recent_manuals
    ManualsSection.POPULAR -> R.string.home_popular_manuals
}

@Composable
private fun ApplianceChip(name: String, highlighted: Boolean, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (highlighted) Primary.copy(alpha = 0.1f) else SecondaryContainer,
        modifier = modifier
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = if (highlighted) Primary else Secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

/** Guide image; tapping it opens the full-screen viewer (zoom, download). */
@Composable
private fun GuideImage(
    url: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    contentScale: ContentScale = ContentScale.FillWidth
) {
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current).data(imageData(url)).crossfade(true).build(),
        contentDescription = stringResource(R.string.home_guide_image),
        contentScale = contentScale,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(SurfaceContainerHigh)
            .clickable(onClickLabel = stringResource(R.string.a11y_open_full_screen), role = Role.Image, onClick = onClick)
    )
}

@Composable
private fun EmptyPopularCard() {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceContainerLowest,
        border = BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = stringResource(R.string.home_popular_empty),
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 15.sp,
            color = OnSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(20.dp)
        )
    }
}

/** Shown above a saved copy of the list when the backend cannot be reached. */
@Composable
private fun OfflineRow(onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.home_offline),
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 14.sp,
            color = OnSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        OutlinedButton(onClick = onRetry, shape = RoundedCornerShape(12.dp)) {
            Text(stringResource(R.string.common_retry), fontSize = 14.sp)
        }
    }
}

@Composable
private fun EmptyManualsCard(onDiagnose: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceContainerLowest,
        border = BorderStroke(1.dp, OutlineVariant.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.home_manuals_empty_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.home_manuals_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 15.sp,
                color = OnSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onDiagnose,
                colors = ButtonDefaults.buttonColors(containerColor = Primary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(stringResource(R.string.home_diagnose_issue), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ManualsErrorRow(onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.home_manuals_error),
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.weight(1f)
        )
        OutlinedButton(onClick = onRetry, shape = RoundedCornerShape(12.dp)) {
            Text(stringResource(R.string.common_retry), fontSize = 14.sp)
        }
    }
}

@Composable
private fun ManualDetailDialog(
    manual: RecentManual,
    onDismiss: () -> Unit,
    onImageClick: (String) -> Unit,
    onAskInChat: () -> Unit
) {
    val guide = manual.guide

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        // Its own window: filtered like the screen behind it (#219).
        Box(Modifier.windowColourVisionFilter(), propagateMinConstraints = true) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ApplianceChip(name = guide.applianceName, highlighted = true, modifier = Modifier.weight(1f, fill = false))
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.common_close))
                        }
                    }

                    Text(
                        text = guide.issueTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (guide.overview.isNotBlank()) {
                        Text(
                            text = guide.overview,
                            style = MaterialTheme.typography.bodyLarge,
                            fontSize = 16.sp,
                            lineHeight = 23.sp,
                            color = OnSurfaceVariant
                        )
                    }
                    guide.imageUrl?.let { url -> GuideImage(url = url, onClick = { onImageClick(url) }) }

                    guide.steps.forEach { step ->
                        val stepTitle = stringResource(R.string.guide_step_pin, step.number, step.title)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            // The number is in the title TalkBack reads: "Step 1: …".
                            Surface(
                                shape = CircleShape,
                                color = Primary,
                                modifier = Modifier.size(scaledWithText(28.dp)).clearAndSetSemantics { }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${step.number}",
                                        color = OnPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = cappedFontSize(14.sp),
                                        lineHeight = cappedFontSize(18.sp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = step.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    modifier = Modifier.semantics {
                                        heading()
                                        contentDescription = stepTitle
                                    }
                                )
                                if (step.description.isNotBlank()) {
                                    Text(text = step.description, style = MaterialTheme.typography.bodyMedium, fontSize = 15.sp, color = OnSurfaceVariant)
                                }
                            }
                        }
                    }

                    guide.warnings.forEach { warning ->
                        Text(
                            text = stringResource(R.string.home_warning, warning),
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = onAskInChat,
                        colors = ButtonDefaults.buttonColors(containerColor = Primary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.home_ask_in_chat), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}