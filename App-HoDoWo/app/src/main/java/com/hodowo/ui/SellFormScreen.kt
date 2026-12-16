package com.hodowo.ui

import com.hodowo.ui.components.selectedChipIconVector
import com.hodowo.ui.components.selectedOutline
import com.hodowo.ui.components.FieldMessage
import android.net.Uri
import android.widget.Toast
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.hodowo.ui.adaptive.AdaptiveContent
import com.hodowo.ui.adaptive.LocalAppLayout
import com.hodowo.ui.components.AppTopBar
import com.hodowo.ui.theme.Error
import com.hodowo.ui.theme.InverseOnSurface
import com.hodowo.ui.theme.InverseSurface
import com.hodowo.ui.theme.OnPrimary
import com.hodowo.ui.theme.OnSurface
import com.hodowo.ui.theme.OnSurfaceVariant
import com.hodowo.ui.theme.OnTertiaryFixed
import com.hodowo.ui.theme.OutlineVariant
import com.hodowo.ui.theme.Primary
import com.hodowo.ui.theme.PrimaryFixed
import com.hodowo.ui.theme.Secondary
import com.hodowo.ui.theme.SecondaryContainer
import com.hodowo.ui.theme.SecondaryFixed
import com.hodowo.ui.theme.Surface
import com.hodowo.ui.theme.SurfaceContainer
import com.hodowo.ui.theme.SurfaceContainerHigh
import com.hodowo.ui.theme.SurfaceContainerLow
import com.hodowo.ui.theme.SurfaceContainerLowest
import com.hodowo.ui.theme.TertiaryFixed
import com.hodowo.viewmodel.Listing
import com.hodowo.viewmodel.ListingDetails
import com.hodowo.viewmodel.ListingEdit
import com.hodowo.viewmodel.ListingStatus
import com.hodowo.viewmodel.ModelScanResult
import com.hodowo.viewmodel.PriceEstimate
import com.hodowo.viewmodel.parsePriceInput
import com.hodowo.data.formatPriceInput
import kotlinx.coroutines.delay
import java.io.File
import com.hodowo.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalResources
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.minimumInteractiveComponentSize
import com.hodowo.ui.components.MinTouchTarget
import com.hodowo.ui.components.tabMovesFocus
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.text.input.ImeAction

private const val MAX_LISTING_PHOTOS = 8
private const val MIN_TITLE_LENGTH = 3
private const val MIN_DESCRIPTION_LENGTH = 30
private const val MAX_DESCRIPTION_LENGTH = 800

/** [label] is the English name the backend and its price estimate receive; [labelRes] is shown. */
private data class ApplianceType(val label: String, val value: String, @StringRes val labelRes: Int)

private val APPLIANCE_TYPES = listOf(
    ApplianceType("Washing Machine / Washer", "washing-machine", R.string.sell_type_washer),
    ApplianceType("Refrigerator / Freezer", "refrigerator", R.string.sell_type_fridge),
    ApplianceType("Espresso & Coffee Maker", "coffee-maker", R.string.sell_type_coffee),
    ApplianceType("Dishwasher", "dishwasher", R.string.sell_type_dishwasher),
    ApplianceType("Tumble Dryer", "dryer", R.string.sell_type_dryer),
    ApplianceType("Oven / Induction Range", "oven-range", R.string.sell_type_oven),
    ApplianceType("Other Household Device", "other", R.string.sell_type_other)
)

/** The form's appliance type of a saved category (its value or its label); unknown ones are "Other". */
private fun applianceTypeOf(category: String?): String {
    if (category.isNullOrBlank()) return APPLIANCE_TYPES.first().value
    return APPLIANCE_TYPES.firstOrNull {
        it.value.equals(category, ignoreCase = true) || it.label.equals(category, ignoreCase = true)
    }?.value ?: "other"
}

private val POPULAR_BRANDS = listOf("Bosch", "Samsung", "LG", "Miele", "Whirlpool", "De'Longhi")

/** The small label next to a condition; its colour says what kind of hint it is. */
private enum class ConditionBadge(@param:StringRes val labelRes: Int) {
    FACTORY_BOX(R.string.sell_badge_factory_box),
    RECOMMENDED(R.string.sell_badge_recommended),
    HARVESTING(R.string.sell_badge_harvesting)
}

private data class ConditionChoice(
    val value: String,
    @StringRes val title: Int,
    @StringRes val description: Int,
    val badge: ConditionBadge? = null
)

private val CONDITION_CHOICES = listOf(
    ConditionChoice("unopened", R.string.sell_cond_unopened, R.string.sell_cond_unopened_desc, ConditionBadge.FACTORY_BOX),
    ConditionChoice("like-new", R.string.sell_cond_like_new, R.string.sell_cond_like_new_desc),
    ConditionChoice("used-good", R.string.sell_cond_used_good, R.string.sell_cond_used_good_desc, ConditionBadge.RECOMMENDED),
    ConditionChoice("parts-only", R.string.sell_cond_parts, R.string.sell_cond_parts_desc, ConditionBadge.HARVESTING)
)

/**
 * "Sell an appliance or part" form (marketplace #147/#148).
 *
 * Four steps, one per screen, like Wallapop (review 10-11): photos, what it
 * is, condition and description, price and handover. The AI price estimate is
 * calculated when the user leaves step 3, so the price step already shows it
 * (and fills the price when it is empty). Publishing uploads the photos to Firebase
 * Storage and POSTs the listing to `/api/marketplace/listings`, which stores it
 * in the `listings` collection of the DB diagram.
 */
@Composable
fun PostProductScreen(
    viewModel: com.hodowo.viewmodel.PostProductViewModel,
    userId: String,
    onPublished: () -> Unit,
    onBack: () -> Unit = onPublished,
    onOpenCart: () -> Unit = {},
    /** A listing to change: the same 4 steps open already filled in, and "Publish" saves the changes. */
    editing: Listing? = null
) {
    val start = editing?.details
    val editKey = editing?.id
    // A sold listing is not edited: the same form puts it back on sale.
    val relisting = editing?.status == ListingStatus.SOLD
    val startMethods = start?.handoverMethods.orEmpty()
    var listingKind by rememberSaveable(editKey) { mutableStateOf(start?.listingKind ?: "part") }
    var applianceType by rememberSaveable(editKey) { mutableStateOf(applianceTypeOf(start?.category)) }
    var brand by rememberSaveable(editKey) { mutableStateOf(start?.brand.orEmpty()) }
    var modelCode by rememberSaveable(editKey) { mutableStateOf(start?.model.orEmpty()) }
    var title by rememberSaveable(editKey) { mutableStateOf(start?.title ?: editing?.title.orEmpty()) }
    var condition by rememberSaveable(editKey) {
        mutableStateOf(start?.condition?.takeIf { it.isNotBlank() } ?: "used-good")
    }
    var description by rememberSaveable(editKey) { mutableStateOf(start?.description ?: editing?.description.orEmpty()) }
    // Price fields are written and read the app language's way: "85,50" in Spanish (#236).
    val locale = currentLocale()
    var priceInput by rememberSaveable(editKey) {
        mutableStateOf(start?.price?.takeIf { it > 0 }?.let { formatPriceInput(it, locale) }.orEmpty())
    }
    var pickup by rememberSaveable(editKey) { mutableStateOf(startMethods.isEmpty() || "pickup" in startMethods) }
    var shipping by rememberSaveable(editKey) { mutableStateOf(startMethods.isEmpty() || "shipping" in startMethods) }
    var pickupZip by rememberSaveable(editKey) { mutableStateOf(start?.pickupZip.orEmpty()) }
    // Like Vinted: the seller gives the parcel size, the buyer chooses and pays the carrier.
    var parcelSize by rememberSaveable(editKey) { mutableStateOf(start?.parcelSize) }
    var images by remember(editKey) {
        mutableStateOf<List<Uri>>(start?.imageUrls.orEmpty().map(Uri::parse))
    }
    var attempted by rememberSaveable { mutableStateOf(false) }
    var publishedSuccess by rememberSaveable { mutableStateOf(false) }
    var priceEstimate by remember { mutableStateOf<PriceEstimate?>(null) }
    var pendingLabelPhoto by remember { mutableStateOf<Uri?>(null) }
    var step by rememberSaveable { mutableIntStateOf(0) }
    /** The user tried to continue: the errors of the current step are shown. */
    var stepAttempted by rememberSaveable { mutableStateOf(false) }

    val message by viewModel.message.collectAsState()
    val submitting by viewModel.isSubmitting.collectAsState()
    val polishing by viewModel.isPolishing.collectAsState()
    val estimating by viewModel.isEstimating.collectAsState()
    val scanningLabel by viewModel.isScanningLabel.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val resources = LocalResources.current

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        images = (images + uris).distinctBy { it.toString() }.take(MAX_LISTING_PHOTOS)
    }

    /** Fills the identification fields with whatever the AI could read. */
    fun applyLabelScan(result: ModelScanResult?) {
        if (result == null) return
        val readBrand = result.brand?.trim().orEmpty()
        val readCode = result.model?.trim().takeUnless { it.isNullOrEmpty() }
            ?: result.partNumber?.trim().takeUnless { it.isNullOrEmpty() }
        if (readBrand.isNotEmpty()) brand = readBrand
        if (readCode != null) modelCode = readCode

        val feedback = when {
            readBrand.isEmpty() && readCode == null -> resources.getString(R.string.sell_scan_nothing)
            !result.evidence.isNullOrBlank() -> result.evidence
            readCode != null -> resources.getString(R.string.sell_scan_code, readCode)
            else -> resources.getString(R.string.sell_scan_brand, readBrand)
        }
        Toast.makeText(context, feedback, Toast.LENGTH_LONG).show()
    }

    val labelCamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = pendingLabelPhoto
        pendingLabelPhoto = null
        if (saved && uri != null) viewModel.scanModelLabel(uri, ::applyLabelScan)
    }
    val labelGallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.scanModelLabel(uri, ::applyLabelScan)
    }

    fun scanWithCamera() {
        val photo = File(context.cacheDir, "listing-label-${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photo)
        pendingLabelPhoto = uri
        labelCamera.launch(uri)
    }

    LaunchedEffect(message) {
        message?.let { snackbarHostState.showSnackbar(resources.getMarketText(it)) }
    }
    LaunchedEffect(publishedSuccess) {
        if (publishedSuccess) {
            delay(1_400)
            onPublished()
        }
    }

    val priceValue = parsePriceInput(priceInput)
    val totalValue = priceValue ?: 0.0
    val parcelSizeError = attempted && shipping && parcelSize == null
    val titleError = (attempted || stepAttempted) && title.trim().length < MIN_TITLE_LENGTH
    val descriptionError = (attempted || stepAttempted) && description.trim().length < MIN_DESCRIPTION_LENGTH
    val priceError = attempted && (priceValue == null || priceValue <= 0)
    val photosError = (attempted || stepAttempted) && images.isEmpty()
    val handoverError = attempted && !pickup && !shipping

    fun listingDetails() = ListingDetails(
        title = title,
        description = description,
        category = APPLIANCE_TYPES.firstOrNull { it.value == applianceType }?.label ?: applianceType,
        brand = brand,
        model = modelCode,
        condition = condition,
        listingKind = listingKind,
        photoCount = images.size,
        pickup = pickup,
        shipping = shipping,
        location = pickupZip
    )

    /** The estimate of the price step; an empty price takes the suggested one. */
    fun estimate() {
        viewModel.estimatePrice(listingDetails()) { result ->
            priceEstimate = result
            if (priceInput.isBlank() && result != null) {
                priceInput = formatPriceInput((result.low + result.high) / 2, locale)
            }
        }
    }

    fun stepIsValid(): Boolean = when (step) {
        0 -> images.isNotEmpty()
        1 -> title.trim().length >= MIN_TITLE_LENGTH
        2 -> description.trim().length >= MIN_DESCRIPTION_LENGTH
        else -> true
    }

    fun next() {
        if (!stepIsValid()) {
            stepAttempted = true
            return
        }
        stepAttempted = false
        step += 1
        // Leaving step 3 everything the price depends on is known: calculate it now.
        if (step == LAST_STEP && priceEstimate == null && !estimating) estimate()
    }

    fun previous() {
        stepAttempted = false
        if (step > 0) step -= 1 else onBack()
    }

    BackHandler(enabled = step > 0 && !publishedSuccess) { previous() }

    fun publish() {
        attempted = true
        if (shipping && parcelSize == null) return
        // The buyer pays the carrier: the listing has no shipping price of its own any more.
        val shippingCents: Int? = null
        val size = parcelSize.takeIf { shipping }
        if (editing != null) {
            viewModel.saveEdit(
                listingId = editing.id,
                edit = ListingEdit(
                    title = title,
                    description = description,
                    category = applianceType,
                    brand = brand,
                    model = modelCode,
                    listingKind = listingKind,
                    condition = condition,
                    price = parsePriceInput(priceInput) ?: 0.0,
                    imageUrls = emptyList(),
                    handoverMethods = buildList {
                        if (pickup) add("pickup")
                        if (shipping) add("shipping")
                    },
                    pickupZip = pickupZip,
                    shippingPriceCents = shippingCents,
                    parcelSize = size
                ),
                photos = images,
                onSuccess = { publishedSuccess = true },
                relist = relisting
            )
            return
        }
        viewModel.submit(
            userId = userId,
            title = title,
            description = description,
            category = applianceType,
            brand = brand,
            model = modelCode,
            partNumber = modelCode,
            listingKind = listingKind,
            condition = condition,
            priceText = priceInput,
            imageUris = images,
            diagnosticMediaUris = emptyList(),
            handoverMethods = buildList {
                if (pickup) add("pickup")
                if (shipping) add("shipping")
            },
            pickupZip = pickupZip,
            shippingPriceCents = shippingCents,
            onSuccess = { publishedSuccess = true },
            parcelSize = size
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(Surface).imePadding()) {
        Column(modifier = Modifier.fillMaxSize()) {
            AppTopBar(
                subtitle = when {
                    relisting -> stringResource(R.string.sell_section_relist)
                    editing != null -> stringResource(R.string.sell_section_edit)
                    else -> stringResource(R.string.sell_section_new)
                },
                navigationIcon = {
                    IconButton(onClick = ::previous) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(if (step > 0) R.string.sell_previous_step else R.string.common_go_back),
                            tint = OnSurface
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenCart) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = stringResource(R.string.common_cart),
                            tint = OnSurfaceVariant
                        )
                    }
                }
            )

            StepProgress(step = step)

            AdaptiveContent(modifier = Modifier.weight(1f), maxWidth = 900.dp) {
                val listState = rememberLazyListState()
                // Every step starts from its top.
                LaunchedEffect(step) { listState.scrollToItem(0) }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (step == 0) item { AuxiliaryBar() }

                    if (step == 0) item {
                        PhotoSection(
                            images = images,
                            showError = photosError,
                            onAdd = { imagePicker.launch("image/*") },
                            onRemove = { uri -> images = images.filterNot { it == uri } }
                        )
                    }

                    if (step == 1) item {
                        IdentitySection(
                            listingKind = listingKind,
                            onListingKindChange = { listingKind = it },
                            applianceType = applianceType,
                            onApplianceTypeChange = { applianceType = it },
                            brand = brand,
                            onBrandChange = { brand = it },
                            modelCode = modelCode,
                            onModelCodeChange = { modelCode = it },
                            title = title,
                            onTitleChange = { title = it.take(120) },
                            titleError = titleError,
                            scanning = scanningLabel,
                            onScanWithCamera = ::scanWithCamera,
                            onScanFromGallery = { labelGallery.launch("image/*") }
                        )
                    }

                    if (step == 2) item {
                        ConditionSection(
                            condition = condition,
                            onConditionChange = {
                                condition = it
                                priceEstimate = null
                            }
                        )
                    }

                    if (step == 2) item {
                        NarrativeSection(
                            description = description,
                            onDescriptionChange = {
                                description = it.take(MAX_DESCRIPTION_LENGTH)
                                priceEstimate = null
                            },
                            descriptionError = descriptionError,
                            polishing = polishing,
                            onPolish = {
                                viewModel.polishDescription(description) { polished ->
                                    description = polished.take(MAX_DESCRIPTION_LENGTH)
                                }
                            }
                        )
                    }

                    if (step == LAST_STEP) item {
                        PricingSection(
                            priceInput = priceInput,
                            onPriceChange = { priceInput = sanitizeMoney(it) },
                            priceError = priceError,
                            estimate = priceEstimate,
                            estimating = estimating,
                            onEstimate = ::estimate,
                            onUseEstimate = { price ->
                                priceInput = formatPriceInput(price, locale)
                            },
                            pickup = pickup,
                            onPickupChange = { pickup = it },
                            shipping = shipping,
                            onShippingChange = { shipping = it },
                            pickupZip = pickupZip,
                            onPickupZipChange = { pickupZip = it.take(20) },
                            parcelSize = parcelSize,
                            onParcelSizeChange = { parcelSize = it },
                            parcelSizeError = parcelSizeError,
                            handoverError = handoverError
                        )
                    }
                }
            }

            if (step < LAST_STEP) {
                StepNavigationBar(step = step, onBack = ::previous, onNext = ::next)
            } else PublishBar(
                priceLabel = euroText(totalValue),
                breakdown = if (shipping) stringResource(R.string.ship_buyer_pays) else null,
                submitting = submitting,
                published = publishedSuccess,
                onPublish = ::publish,
                editing = editing != null,
                relisting = relisting
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp, vertical = 96.dp)
        )
    }
}

@Composable
private fun AuxiliaryBar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceContainerLow)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Storefront,
            contentDescription = null,
            tint = Primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.sell_post),
            style = MaterialTheme.typography.labelLarge,
            color = OnSurface
        )
    }
}

@Composable
private fun PhotoSection(
    images: List<Uri>,
    showError: Boolean,
    onAdd: () -> Unit,
    onRemove: (Uri) -> Unit
) {
    SectionCard {
        StepHeader(number = 1, title = stringResource(R.string.sell_photos_title)) {
            Text(
                text = stringResource(R.string.sell_photos_count, images.size, MAX_LISTING_PHOTOS),
                style = MaterialTheme.typography.labelSmall,
                color = OnSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(SurfaceContainer)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        Text(
            text = stringResource(R.string.sell_photos_tip),
            style = MaterialTheme.typography.bodySmall,
            color = OnSurfaceVariant
        )
        PhotoGrid(images = images, onAdd = onAdd, onRemove = onRemove)
        if (showError) {
            FieldMessage(
                text = stringResource(R.string.sell_photos_required),
                isError = true,
                style = MaterialTheme.typography.bodySmall,
                color = Error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
    }
}

@Composable
private fun PhotoGrid(
    images: List<Uri>,
    onAdd: () -> Unit,
    onRemove: (Uri) -> Unit
) {
    // Use more columns in landscape / wide layouts so the grid fills horizontal space
    val columns = if (LocalAppLayout.current.isWide) 5 else 3
    val slots = buildList<Uri?> {
        if (images.size < MAX_LISTING_PHOTOS) add(null)
        addAll(images)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        slots.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { uri ->
                    if (uri == null) {
                        AddPhotoTile(onAdd = onAdd)
                    } else {
                        PhotoTile(
                            uri = uri,
                            isCover = uri == images.firstOrNull(),
                            onRemove = { onRemove(uri) }
                        )
                    }
                }
                repeat(columns - row.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun RowScope.AddPhotoTile(onAdd: () -> Unit) {
    Box(
        modifier = Modifier
            .weight(1f)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceContainerHigh)
            .clickable(role = Role.Button, onClick = onAdd),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                // The "Add Photo" text below already names the tile.
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = stringResource(R.string.sell_add_photo),
                style = MaterialTheme.typography.labelSmall,
                color = Primary,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun RowScope.PhotoTile(uri: Uri, isCover: Boolean, onRemove: () -> Unit) {
    Box(
        modifier = Modifier
            .weight(1f)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceContainer)
    ) {
        AsyncImage(
            model = uri,
            contentDescription = stringResource(R.string.sell_listing_photo),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        if (isCover) {
            Text(
                text = stringResource(R.string.sell_cover),
                style = MaterialTheme.typography.labelSmall,
                color = OnSurface,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(SurfaceContainerLowest.copy(alpha = 0.92f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        // 48dp to tap (#227) in the corner of the photo; the round "x" keeps its 22dp look.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(MinTouchTarget)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onRemove)
                .padding(4.dp),
            contentAlignment = Alignment.TopEnd
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(InverseSurface.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.sell_remove_photo),
                    tint = InverseOnSurface,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun IdentitySection(
    listingKind: String,
    onListingKindChange: (String) -> Unit,
    applianceType: String,
    onApplianceTypeChange: (String) -> Unit,
    brand: String,
    onBrandChange: (String) -> Unit,
    modelCode: String,
    onModelCodeChange: (String) -> Unit,
    title: String,
    onTitleChange: (String) -> Unit,
    titleError: Boolean,
    scanning: Boolean,
    onScanWithCamera: () -> Unit,
    onScanFromGallery: () -> Unit
) {
    SectionCard {
        StepHeader(number = 2, title = stringResource(R.string.sell_identify_title))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceContainerHigh)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ModeButton(
                label = stringResource(R.string.sell_kind_part),
                icon = Icons.Default.Build,
                selected = listingKind == "part",
                onClick = { onListingKindChange("part") },
                modifier = Modifier.weight(1f)
            )
            ModeButton(
                label = stringResource(R.string.sell_kind_appliance),
                icon = Icons.Default.Kitchen,
                selected = listingKind == "appliance",
                onClick = { onListingKindChange("appliance") },
                modifier = Modifier.weight(1f)
            )
        }

        ApplianceTypeSelect(value = applianceType, onValueChange = onApplianceTypeChange)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FormLabel(stringResource(R.string.sell_brand))
            OutlinedTextField(
                value = brand,
                onValueChange = { onBrandChange(it.take(80)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                // The keyboard's Next / Tab go from field to field in the order they are shown (#227).
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                placeholder = { Text(stringResource(R.string.sell_brand_hint)) },
                trailingIcon = if (brand.isNotBlank()) {
                    {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = stringResource(R.string.sell_brand_entered),
                            tint = Primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    null
                },
                shape = RoundedCornerShape(12.dp)
            )
            BrandSuggestions(current = brand, onSelect = onBrandChange)
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FormLabel(stringResource(R.string.sell_model))
            OutlinedTextField(
                value = modelCode,
                onValueChange = { onModelCodeChange(it.take(80)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                placeholder = { Text(stringResource(R.string.sell_model_hint)) },
                trailingIcon = {
                    LabelScanButton(
                        scanning = scanning,
                        onScanWithCamera = onScanWithCamera,
                        onScanFromGallery = onScanFromGallery
                    )
                },
                supportingText = {
                    Text(stringResource(R.string.sell_model_scan_tip))
                },
                shape = RoundedCornerShape(12.dp)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FormLabel(stringResource(R.string.sell_listing_title))
            OutlinedTextField(
                value = title,
                onValueChange = onTitleChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                isError = titleError,
                placeholder = { Text(stringResource(R.string.sell_title_hint)) },
                supportingText = {
                    FieldMessage(
                        text = if (titleError) {
                            stringResource(R.string.sell_title_short, MIN_TITLE_LENGTH)
                        } else {
                            stringResource(R.string.sell_title_help)
                        },
                        isError = titleError
                    )
                },
                shape = RoundedCornerShape(12.dp)
            )
        }
    }
}

@Composable
private fun RowScope.ModeButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) SurfaceContainerLowest else Color.Transparent)
            // The chosen mode is outlined, not only lighter (#229).
            .selectedOutline(selected, Primary, RoundedCornerShape(10.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Primary else OnSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Primary else OnSurfaceVariant,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun ApplianceTypeSelect(value: String, onValueChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val selected = APPLIANCE_TYPES.firstOrNull { it.value == value } ?: APPLIANCE_TYPES.first()

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FormLabel(stringResource(R.string.sell_classification))
        Box {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceContainerLowest)
                    .border(1.dp, OutlineVariant, RoundedCornerShape(12.dp))
                    .clickable(role = Role.DropdownList) { expanded = true }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(selected.labelRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnSurface,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = OnSurfaceVariant
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                APPLIANCE_TYPES.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(stringResource(option.labelRes)) },
                        onClick = {
                            onValueChange(option.value)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun BrandSuggestions(current: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.sell_popular),
            style = MaterialTheme.typography.labelSmall,
            color = OnSurfaceVariant
        )
        POPULAR_BRANDS.forEach { brandName ->
            val selected = current.equals(brandName, ignoreCase = true)
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) PrimaryFixed else SurfaceContainer)
                    .selectable(selected = selected, role = Role.RadioButton) { onSelect(brandName) }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // A tick on the chosen brand, not only a tint (#229).
                selectedChipIconVector(selected)?.let { tick ->
                    Icon(tick, contentDescription = null, tint = Primary, modifier = Modifier.size(14.dp))
                }
                Text(
                    text = brandName,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Primary else OnSurface,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Scan button of the model/part field: opens a small menu to take a new photo
 * or pick one from the gallery, then the ViewModel sends it to the AI.
 */
@Composable
private fun LabelScanButton(
    scanning: Boolean,
    onScanWithCamera: () -> Unit,
    onScanFromGallery: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(
            onClick = { expanded = true },
            enabled = !scanning
        ) {
            if (scanning) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = Primary
                )
            } else {
                Icon(
                    imageVector = Icons.Default.QrCodeScanner,
                    contentDescription = stringResource(R.string.sell_scan_label),
                    tint = Primary
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.sell_take_photo)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.PhotoCamera,
                        contentDescription = null,
                        tint = OnSurfaceVariant
                    )
                },
                onClick = {
                    expanded = false
                    onScanWithCamera()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.sell_choose_gallery)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        tint = OnSurfaceVariant
                    )
                },
                onClick = {
                    expanded = false
                    onScanFromGallery()
                }
            )
        }
    }
}

@Composable
private fun ConditionSection(condition: String, onConditionChange: (String) -> Unit) {
    SectionCard {
        StepHeader(number = 3, title = stringResource(R.string.sell_condition_title))
        CONDITION_CHOICES.forEach { choice ->
            ConditionCard(
                choice = choice,
                selected = condition == choice.value,
                onClick = { onConditionChange(choice.value) }
            )
        }
    }
}

@Composable
private fun ConditionCard(choice: ConditionChoice, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) SurfaceContainerHigh else SurfaceContainerLowest)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) Primary else SurfaceContainerHigh,
                shape = shape
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(selectedColor = Primary)
        )
        Column(
            modifier = Modifier.weight(1f).padding(start = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(choice.title),
                    style = MaterialTheme.typography.titleSmall,
                    color = OnSurface,
                    fontWeight = FontWeight.SemiBold
                )
                choice.badge?.let { badge ->
                    Text(
                        text = stringResource(badge.labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        color = when (badge) {
                            ConditionBadge.HARVESTING -> OnTertiaryFixed
                            ConditionBadge.RECOMMENDED -> Primary
                            ConditionBadge.FACTORY_BOX -> Secondary
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                when (badge) {
                                    ConditionBadge.HARVESTING -> TertiaryFixed
                                    ConditionBadge.RECOMMENDED -> PrimaryFixed
                                    ConditionBadge.FACTORY_BOX -> SecondaryFixed
                                }
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = stringResource(choice.description),
                style = MaterialTheme.typography.bodySmall,
                color = OnSurfaceVariant
            )
        }
    }
}

@Composable
private fun NarrativeSection(
    description: String,
    onDescriptionChange: (String) -> Unit,
    descriptionError: Boolean,
    polishing: Boolean,
    onPolish: () -> Unit
) {
    val descriptionErrorText = stringResource(R.string.sell_description_min, MIN_DESCRIPTION_LENGTH)
    SectionCard {
        StepHeader(number = null, title = stringResource(R.string.sell_narrative_title)) {
            TextButton(
                onClick = onPolish,
                enabled = description.isNotBlank() && !polishing
            ) {
                if (polishing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(if (polishing) R.string.sell_polishing else R.string.sell_ai_polish),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        OutlinedTextField(
            value = description,
            onValueChange = onDescriptionChange,
            minLines = 4,
            maxLines = 8,
            isError = descriptionError,
            // Multi-line: Tab still leaves the field (#227).
            modifier = Modifier.fillMaxWidth().tabMovesFocus().semantics {
                if (descriptionError) error(descriptionErrorText)
            },
            placeholder = {
                Text(
                    stringResource(R.string.sell_description_hint)
                )
            },
            shape = RoundedCornerShape(12.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FieldMessage(
                text = if (description.trim().length < MIN_DESCRIPTION_LENGTH) {
                    stringResource(R.string.sell_description_min, MIN_DESCRIPTION_LENGTH)
                } else {
                    stringResource(R.string.sell_description_ok)
                },
                isError = descriptionError,
                style = MaterialTheme.typography.bodySmall,
                color = if (descriptionError) Error else OnSurfaceVariant,
                modifier = Modifier.weight(1f, fill = false)
            )
            Text(
                text = stringResource(R.string.sell_counter, description.length, MAX_DESCRIPTION_LENGTH),
                style = MaterialTheme.typography.bodySmall,
                color = OnSurfaceVariant
            )
        }
    }
}

@Composable
private fun PricingSection(
    priceInput: String,
    onPriceChange: (String) -> Unit,
    priceError: Boolean,
    estimate: PriceEstimate?,
    estimating: Boolean,
    onEstimate: () -> Unit,
    onUseEstimate: (Double) -> Unit,
    pickup: Boolean,
    onPickupChange: (Boolean) -> Unit,
    shipping: Boolean,
    onShippingChange: (Boolean) -> Unit,
    pickupZip: String,
    onPickupZipChange: (String) -> Unit,
    parcelSize: String?,
    onParcelSizeChange: (String) -> Unit,
    parcelSizeError: Boolean,
    handoverError: Boolean
) {
    val priceErrorText = stringResource(R.string.sell_price_required)
    SectionCard {
        StepHeader(number = 4, title = stringResource(R.string.sell_pricing_title))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            FormLabel(stringResource(R.string.sell_asking_price))
            OutlinedTextField(
                value = priceInput,
                onValueChange = onPriceChange,
                modifier = Modifier.fillMaxWidth().semantics {
                    if (priceError) error(priceErrorText)
                },
                singleLine = true,
                isError = priceError,
                textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                leadingIcon = {
                    Text(
                        text = euroSign(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = OnSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                placeholder = { Text(priceInputText(0.0)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                shape = RoundedCornerShape(12.dp)
            )
            if (priceError) {
                FieldMessage(
                    text = priceErrorText,
                    isError = true,
                    style = MaterialTheme.typography.bodySmall,
                    color = Error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
        }

        AiEstimateCard(
            estimate = estimate,
            estimating = estimating,
            onEstimate = onEstimate,
            onUseEstimate = onUseEstimate
        )

        FormLabel(stringResource(R.string.sell_handover))

        HandoverCard(
            checked = pickup,
            onCheckedChange = onPickupChange,
            icon = Icons.Default.LocationOn,
            title = stringResource(R.string.sell_pickup_title),
            description = stringResource(R.string.sell_pickup_desc)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = pickupZip,
                    onValueChange = onPickupZipChange,
                    modifier = Modifier.width(160.dp),
                    singleLine = true,
                    label = { Text(stringResource(R.string.sell_zip)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.sell_zip_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
            }
        }

        HandoverCard(
            checked = shipping,
            onCheckedChange = onShippingChange,
            icon = Icons.Default.LocalShipping,
            title = stringResource(R.string.sell_shipping_title),
            description = stringResource(R.string.sell_shipping_desc)
        ) {
            ParcelSizePicker(selected = parcelSize, onSelect = onParcelSizeChange, showError = parcelSizeError)
        }

        if (handoverError) {
            FieldMessage(
                text = stringResource(R.string.sell_handover_required),
                isError = true,
                style = MaterialTheme.typography.bodySmall,
                color = Error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
    }
}

/** AI valuation box: sends the whole form to the backend and shows its range. */
@Composable
private fun AiEstimateCard(
    estimate: PriceEstimate?,
    estimating: Boolean,
    onEstimate: () -> Unit,
    onUseEstimate: (Double) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceContainerHigh.copy(alpha = 0.6f))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(
                imageVector = Icons.Default.Insights,
                contentDescription = null,
                tint = Primary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.sell_ai_estimate),
                    style = MaterialTheme.typography.labelMedium,
                    color = OnSurface,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = stringResource(R.string.sell_ai_estimate_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
            }
        }

        estimate?.let { value ->
            Text(
                text = stringResource(R.string.sell_estimate_range, moneyText(value.low, value.currency), moneyText(value.high, value.currency)),
                style = MaterialTheme.typography.titleMedium,
                color = OnSurface,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            if (value.rationale.isNotBlank()) {
                Text(
                    text = value.rationale,
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
            }
            TextButton(
                onClick = { onUseEstimate((value.low + value.high) / 2) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
            ) {
                Text(
                    text = stringResource(R.string.sell_use_middle, moneyText((value.low + value.high) / 2, value.currency)),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Button(
            onClick = onEstimate,
            enabled = !estimating,
            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
            shape = RoundedCornerShape(10.dp)
        ) {
            if (estimating) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = OnPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.sell_estimating), style = MaterialTheme.typography.labelLarge)
            } else {
                Text(
                    text = stringResource(if (estimate == null) R.string.sell_calculate else R.string.sell_recalculate),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun HandoverCard(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SurfaceContainerLowest)
            .border(
                width = 1.dp,
                color = if (checked) Primary.copy(alpha = 0.45f) else SurfaceContainerHigh,
                shape = shape
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = onCheckedChange
            ),
            verticalAlignment = Alignment.Top
        ) {
            // The whole row is the toggle; the box itself stays out of the TalkBack order.
            Checkbox(
                checked = checked,
                onCheckedChange = onCheckedChange,
                // Nor in the keyboard order: Tab stops once, on the row (#227).
                modifier = Modifier.clearAndSetSemantics {}.focusProperties { canFocus = false }
            )
            Column(
                modifier = Modifier.weight(1f).padding(start = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = OnSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
            }
        }
        if (checked) {
            Box(modifier = Modifier.padding(start = 28.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun PublishBar(
    priceLabel: String,
    breakdown: String?,
    submitting: Boolean,
    published: Boolean,
    onPublish: () -> Unit,
    editing: Boolean = false,
    relisting: Boolean = false
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Surface.copy(alpha = 0.97f),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(R.string.orders_total),
                    style = MaterialTheme.typography.bodySmall,
                    color = OnSurfaceVariant
                )
                Text(
                    text = priceLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = OnSurface,
                    fontWeight = FontWeight.Bold
                )
                breakdown?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = OnSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Button(
                onClick = onPublish,
                enabled = !submitting && !published,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (published) SecondaryFixed else Primary,
                    contentColor = if (published) Secondary else OnPrimary,
                    disabledContainerColor = if (published) SecondaryFixed else Primary.copy(alpha = 0.6f),
                    disabledContentColor = if (published) Secondary else OnPrimary
                )
            ) {
                when {
                    submitting -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = OnPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            when {
                                relisting -> stringResource(R.string.sell_relisting)
                                editing -> stringResource(R.string.reviews_saving)
                                else -> stringResource(R.string.sell_publishing)
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    published -> {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            stringResource(if (editing && !relisting) R.string.sell_changes_saved else R.string.sell_live),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Default.Publish,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            when {
                                relisting -> stringResource(R.string.listings_relist)
                                editing -> stringResource(R.string.sell_save_changes)
                                else -> stringResource(R.string.sell_publish)
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SurfaceContainerLowest,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
private fun StepHeader(number: Int?, title: String, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // A second section of the same step has no number of its own.
        if (number != null) Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(PrimaryFixed),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$number",
                style = MaterialTheme.typography.labelMedium,
                color = Primary,
                fontWeight = FontWeight.Bold
            )
        }
        if (number != null) Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = OnSurface,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f).semantics { heading() }
        )
        trailing?.invoke()
    }
}

@Composable
private fun FormLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = OnSurfaceVariant,
        fontWeight = FontWeight.SemiBold
    )
}

/**
 * Keeps digits and one decimal separator, "," or "." as the seller types it (#236),
 * with at most six digits before it and two after.
 */
private fun sanitizeMoney(raw: String): String {
    val kept = raw.filter { it.isDigit() || it == '.' || it == ',' }
    val separator = kept.indexOfFirst { it == '.' || it == ',' }
    if (separator < 0) return kept.take(6)
    val whole = kept.substring(0, separator).take(6)
    val decimals = kept.substring(separator + 1).filter { it.isDigit() }.take(2)
    return whole + kept[separator] + decimals
}

// ---------- steps ----------

private const val LAST_STEP = 3
private val STEP_TITLES = listOf(R.string.sell_step_photos, R.string.sell_step_what, R.string.sell_step_condition, R.string.sell_step_price)

/** "Step 2 of 4 · What it is" and a bar that fills step by step. */
@Composable
private fun StepProgress(step: Int) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = stringResource(R.string.sell_step_of, step + 1, STEP_TITLES.size, stringResource(STEP_TITLES[step])),
            style = MaterialTheme.typography.labelLarge,
            color = Primary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            STEP_TITLES.indices.forEach { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (index <= step) Primary else SurfaceContainerLow)
                )
            }
        }
    }
}

@Composable
private fun StepNavigationBar(step: Int, onBack: () -> Unit, onNext: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Surface.copy(alpha = 0.97f),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (step > 0) {
                OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.common_back)) }
            }
            Button(
                onClick = onNext,
                colors = ButtonDefaults.buttonColors(containerColor = Primary),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(if (step == LAST_STEP - 1) R.string.sell_continue_price else R.string.sell_continue))
            }
        }
    }
}