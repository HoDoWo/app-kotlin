package com.hodowo.ui

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.hodowo.viewmodel.AppPreferencesViewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hodowo.BuildConfig
import com.hodowo.data.AiServiceProvider
import com.hodowo.data.MarketplaceProduct
import com.hodowo.data.cartProductType
import com.hodowo.data.model.toMarketplaceProduct as searchResultToMarketplaceProduct
import com.hodowo.data.toMarketplaceProduct
import com.hodowo.data.AuthManager
import com.hodowo.data.auth.FirebaseAuthRepository
import com.hodowo.data.auth.GoogleSignInHelper
import com.hodowo.viewmodel.AuthViewModel
import com.hodowo.viewmodel.Listing
import com.hodowo.viewmodel.MyListingsViewModel
import com.hodowo.viewmodel.PayoutsViewModel
import com.hodowo.viewmodel.SalesViewModel
import com.hodowo.viewmodel.OrdersViewModel
import com.hodowo.viewmodel.MessagesViewModel
import com.hodowo.viewmodel.NotificationsViewModel
import com.hodowo.data.AppNotification
import com.hodowo.data.NotificationTarget
import com.hodowo.viewmodel.ProductForumViewModel
import com.hodowo.viewmodel.ProductReviewsViewModel
import com.hodowo.ui.adaptive.LocalAppLayout
import com.hodowo.ui.adaptive.appLayoutInfoFor
import com.hodowo.ui.components.AppNavTab
import com.hodowo.ui.components.AppNavigationRail
import com.hodowo.ui.components.BottomNavBar
import com.hodowo.ui.components.LocalNotificationBell
import com.hodowo.ui.components.NotificationBell
import com.hodowo.ui.components.NotificationIconButton
import com.hodowo.ui.components.ProfileAvatar
import com.hodowo.ui.components.NewChatButton
import com.hodowo.viewmodel.ApplianceEfficiencyViewModel
import com.hodowo.viewmodel.CartViewModel
import com.hodowo.viewmodel.ChatViewModel
import com.hodowo.viewmodel.CheckoutViewModel
import com.hodowo.viewmodel.DonationsViewModel
import com.hodowo.viewmodel.HomeViewModel
import com.hodowo.viewmodel.MarketplaceViewModel
import com.hodowo.viewmodel.ProductViewModel
import com.hodowo.viewmodel.PostProductViewModel
import com.hodowo.viewmodel.SponsoredPartnersViewModel
import com.hodowo.R
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalLifecycleOwner

/**
 * Root composable of the application.
 */
@Composable
fun HoDoWoApp(
    chatViewModel: ChatViewModel = viewModel(
        factory = AiServiceProvider.chatViewModelFactory(
            LocalContext.current.applicationContext
        )
    ),
    homeViewModel: HomeViewModel = viewModel(
        factory = AiServiceProvider.homeViewModelFactory(
            LocalContext.current.applicationContext
        )
    ),
    authManager: AuthManager = AiServiceProvider.authManager,
    authViewModel: AuthViewModel = viewModel(
        factory = viewModelFactory {
            initializer { AuthViewModel(FirebaseAuthRepository()) }
        }
    ),
    /** The app was opened from a phone notification: the bell's list opens. */
    openNotifications: Boolean = false,
    onNotificationsOpened: () -> Unit = {}
) {

    val context = LocalContext.current
    val cameraDeniedText = stringResource(R.string.camera_permission_denied)
    // Follows a language change (lint LocalContextGetResourceValueCall); used in click handlers.
    val resources = LocalResources.current

    // The auth state of AuthManager is the single source of truth: it already
    // follows FirebaseAuth (restored session, email login, Google, sign out).
    // AuthViewModel only owns the login form.
    val currentUser by authManager.currentUser.collectAsState()
    val isSignedIn = currentUser != null && !authManager.isAnonymous

    // Signed out: nothing queued for the previous account may go out with the next one.
    LaunchedEffect(isSignedIn) {
        if (!isSignedIn) AiServiceProvider.clearSponsoredEvents()
    }

    // Nothing else is shown until the user is signed in (#54).
    if (!isSignedIn) {
        AuthRoute(
            viewModel = authViewModel,
            googleSignIn = remember { GoogleSignInHelper(BuildConfig.GOOGLE_WEB_CLIENT_ID) },
            context = context
        )
        return
    }

    // Sponsored impressions and clicks (#275): shared by the Market screens, sent in
    // batches every 30 seconds and once more when the app leaves the foreground.
    val sponsoredTracker = remember(context) { AiServiceProvider.sponsoredEventTracker(context) }
    val trackerScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, sponsoredTracker) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                trackerScope.launch { sponsoredTracker.flush() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val marketplaceViewModel: MarketplaceViewModel = viewModel(factory = AiServiceProvider.marketplaceViewModelFactory())
    val postProductViewModel: PostProductViewModel = viewModel(
        factory = AiServiceProvider.postProductViewModelFactory(context)
    )
    val cartViewModel: CartViewModel = viewModel(factory = AiServiceProvider.cartViewModelFactory())
    // The same instance MainActivity uses for the theme: both are scoped to the activity.
    val preferencesViewModel: AppPreferencesViewModel = viewModel(
        factory = AppPreferencesViewModel.factory(LocalContext.current.applicationContext)
    )
    val checkoutViewModel: CheckoutViewModel = viewModel(factory = AiServiceProvider.checkoutViewModelFactory())
    val donationsViewModel: DonationsViewModel = viewModel(factory = AiServiceProvider.donationsViewModelFactory())
    val efficiencyViewModel: ApplianceEfficiencyViewModel = viewModel(
        factory = AiServiceProvider.applianceEfficiencyViewModelFactory(context.applicationContext)
    )
    val sponsoredPartnersViewModel: SponsoredPartnersViewModel = viewModel(
        factory = AiServiceProvider.sponsoredPartnersViewModelFactory()
    )
    val productViewModel: ProductViewModel = viewModel(factory = AiServiceProvider.productViewModelFactory(context))
    val myListingsViewModel: MyListingsViewModel = viewModel(factory = AiServiceProvider.myListingsViewModelFactory())
    var currentTab by rememberSaveable { mutableStateOf(AppNavTab.HOME) }
    var showCamera by rememberSaveable { mutableStateOf(false) }
    val chatState by chatViewModel.uiState.collectAsState()
    var showAuthDialog by rememberSaveable { mutableStateOf(false) }
    var showApplianceManuals by rememberSaveable { mutableStateOf(false) }
    // The AR session inside the AR tab (#240).
    var showArSession by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showPostProduct by rememberSaveable { mutableStateOf(false) }
    var showMarketplaceSearch by rememberSaveable { mutableStateOf(false) }
    var showMyListings by rememberSaveable { mutableStateOf(false) }
    // A listing of "My listings" open in the 4 steps of the sell form.
    var editingListing by remember { mutableStateOf<Listing?>(null) }
    var showSponsored by rememberSaveable { mutableStateOf(false) }
    var showCart by rememberSaveable { mutableStateOf(false) }
    // Product opened from a marketplace card: its Product Detail page (#140) with the forum (#150).
    var selectedMarketProduct by remember { mutableStateOf<MarketplaceProduct?>(null) }
    // Order confirmation after paying and the purchase history in the profile (#144).
    val ordersViewModel: OrdersViewModel = viewModel(factory = AiServiceProvider.ordersViewModelFactory())
    var showOrderConfirmation by rememberSaveable { mutableStateOf(false) }
    var showOrders by rememberSaveable { mutableStateOf(false) }
    // The seller's sales (label, drop-off) and payouts (IBAN, balance): Vinted-like test shipping.
    val salesViewModel: SalesViewModel = viewModel(factory = AiServiceProvider.salesViewModelFactory())
    val payoutsViewModel: PayoutsViewModel = viewModel(factory = AiServiceProvider.payoutsViewModelFactory())
    var showSales by rememberSaveable { mutableStateOf(false) }
    var showPayouts by rememberSaveable { mutableStateOf(false) }
    // "Support us" donations (#20).
    var showDonations by rememberSaveable { mutableStateOf(false) }
    // Messages and offers with buyers and sellers of second-hand listings.
    var showMessages by rememberSaveable { mutableStateOf(false) }
    val messagesViewModel: MessagesViewModel = viewModel(factory = AiServiceProvider.messagesViewModelFactory())
    val messagesState by messagesViewModel.uiState.collectAsState()
    // Public seller profile opened from Product Detail (#250).
    var selectedSellerProfile by rememberSaveable { mutableStateOf<Pair<String, Double?>?>(null) }
    var activeSellerChatFilter by rememberSaveable { mutableStateOf<String?>(null) }

    // If viewing a public seller profile, render it full screen with a back button.
    selectedSellerProfile?.let { (sellerName, sellerRating) ->
        BackHandler { selectedSellerProfile = null }
        PublicProfileScreen(
            sellerName = sellerName,
            sellerRating = sellerRating,
            marketplaceViewModel = marketplaceViewModel,
            selectedProduct = selectedMarketProduct,
            onBack = { selectedSellerProfile = null },
            onChatWithSeller = { name ->
                messagesViewModel.loadInbox()
                activeSellerChatFilter = name
                selectedMarketProduct = null
                selectedSellerProfile = null
                showMessages = true
                currentTab = AppNavTab.MARKET
            },
            onOpenProduct = { product ->
                selectedMarketProduct = product
                currentTab = AppNavTab.MARKET
                selectedSellerProfile = null
            }
        )
        return@HoDoWoApp
    }

    // The unread badge on the marketplace: refreshed every time the marketplace is shown.
    LaunchedEffect(currentTab) {
        if (currentTab == AppNavTab.MARKET) messagesViewModel.loadInbox()
    }
    // The bell: messages, offers, price changes in the cart and a sponsored product.
    val notificationsViewModel: NotificationsViewModel = viewModel(
        factory = AiServiceProvider.notificationsViewModelFactory(context)
    )
    val notificationsState by notificationsViewModel.uiState.collectAsState()
    // Checked again every 15 seconds while the app is open, and at once when the section
    // changes, so the bell follows new messages, offers and sponsored products.
    LaunchedEffect(currentTab) {
        while (true) {
            notificationsViewModel.load()
            delay(NOTIFICATIONS_REFRESH_MS)
        }
    }
    // Tapping a notification in the phone's bar opens the same list as the bell.
    LaunchedEffect(openNotifications) {
        if (openNotifications) {
            notificationsViewModel.open()
            onNotificationsOpened()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showCamera = true
        } else {
            Toast.makeText(context, cameraDeniedText, Toast.LENGTH_SHORT).show()
        }
    }

    /** "New chat" button of every section: starts an empty chat and shows it. */
    fun startNewChat() {
        chatViewModel.startNewChat()
        currentTab = AppNavTab.AI_CHAT
    }

    fun openCamera() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            showCamera = true
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    /** Opens what a notification is about, from any section. */
    fun openNotification(notification: AppNotification) {
        // The tip and the energy advice have nothing to open: the list stays open.
        if (!notification.opensScreen) return
        notificationsViewModel.close()
        val target = notification.target ?: return
        showApplianceManuals = false
        showMarketplaceSearch = false
        showPostProduct = false
        showMyListings = false
        editingListing = null
        showSponsored = false
        showOrders = false
        showSales = false
        showPayouts = false
        showDonations = false
        showOrderConfirmation = false
        showCart = false
        showMessages = false
        showSettings = false
        selectedMarketProduct = null
        selectedSellerProfile = null
        currentTab = AppNavTab.MARKET
        when (target) {
            is NotificationTarget.Conversation -> {
                messagesViewModel.openConversation(target.id)
                showMessages = true
            }
            NotificationTarget.Cart -> showCart = true
            is NotificationTarget.Product -> selectedMarketProduct = target.product
            NotificationTarget.MyListings -> {
                showMyListings = true
                currentTab = AppNavTab.PROFILE
            }
            NotificationTarget.Orders -> {
                showOrders = true
                currentTab = AppNavTab.PROFILE
            }
            NotificationTarget.Payouts -> {
                showPayouts = true
                currentTab = AppNavTab.PROFILE
            }
            NotificationTarget.Home -> Unit
        }
    }

    if (notificationsState.isOpen) {
        NotificationsSheet(
            state = notificationsState,
            onOpen = ::openNotification,
            onDismiss = notificationsViewModel::close,
            tracker = sponsoredTracker
        )
    }

    CompositionLocalProvider(
        LocalNotificationBell provides NotificationBell(notificationsState.badge, notificationsViewModel::open)
    ) {
        if (showCamera) {
            BackHandler {
                showCamera = false
            }
            CameraScreen(
                onImageCaptured = { uri ->
                    showCamera = false
                    currentTab = AppNavTab.AI_CHAT
                    chatViewModel.setSelectedImage(uri)
                },
                onClose = {
                    showCamera = false
                }
            )
        } else {
            // The window size decides between a vertical navigation rail (landscape
            // and tablets) and the bottom tab bar (portrait phones).
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
                val layoutInfo = appLayoutInfoFor(width = maxWidth, isLandscape = isLandscape)
                // The AR camera is full screen: no tab bar, rail or "New chat" over it.
                val arCameraOpen = currentTab == AppNavTab.AR_CORE && showArSession
                val useRail = layoutInfo.useNavigationRail && !showPostProduct && editingListing == null && !arCameraOpen

                CompositionLocalProvider(LocalAppLayout provides layoutInfo) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            AppNavigationRail(
                                modifier = Modifier.width(80.dp),
                                currentTab = currentTab,
                                onTabSelected = {
                                    showApplianceManuals = false
                                    showMarketplaceSearch = false
                                    showPostProduct = false
                                    showMyListings = false
                                    editingListing = null
                                    showSponsored = false
                                    showOrders = false
                                    showDonations = false
                                    showOrderConfirmation = false
                                    showCart = false
                                    showMessages = false
                                    showSettings = false
                                    selectedMarketProduct = null
                                    selectedSellerProfile = null
                                    currentTab = it
                                },
                                bottomActions = {
                                    NotificationIconButton()
                                    ProfileAvatar(
                                        name = "",
                                        size = 34,
                                        onClick = {
                                            showApplianceManuals = false
                                            showMarketplaceSearch = false
                                            showPostProduct = false
                                            showMyListings = false
                                            showSponsored = false
                                            showOrders = false
                                            showDonations = false
                                            showOrderConfirmation = false
                                            showCart = false
                                            selectedMarketProduct = null
                                            selectedSellerProfile = null
                                            currentTab = AppNavTab.PROFILE
                                        },
                                        photoUrl = chatState.userProfile?.photoUrl
                                    )
                                }
                            )
                        }

                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            Box(modifier = Modifier.weight(1f)) {
                                when (currentTab) {
                                    AppNavTab.HOME -> {
                                        HomeScreen(
                                            viewModel = homeViewModel,
                                            onSearch = { query ->
                                                currentTab = AppNavTab.AI_CHAT
                                                chatViewModel.sendTextMessage(query)
                                            },
                                            onDiagnose = ::openCamera,
                                            onOpenArCore = { currentTab = AppNavTab.AR_CORE },
                                            onOpenMarket = { currentTab = AppNavTab.MARKET },
                                            onOpenProfile = { currentTab = AppNavTab.PROFILE },
                                            onOpenMyListings = {
                                                showMyListings = true
                                                currentTab = AppNavTab.PROFILE
                                            },
                                            onOpenSponsored = {
                                                showSponsored = true
                                                currentTab = AppNavTab.MARKET
                                            },
                                            onAskAboutManual = { guide ->
                                                currentTab = AppNavTab.AI_CHAT
                                                chatViewModel.sendTextMessage(
                                                    resources.getString(R.string.chat_help_with_guide, guide.issueTitle, guide.applianceName)
                                                )
                                            },
                                            onOpenManualChat = { guide ->
                                                currentTab = AppNavTab.AI_CHAT
                                                chatViewModel.openChatForGuide(guide)
                                            },
                                            profilePhotoUrl = chatState.userProfile?.photoUrl,
                                            onOpenSettings = {
                                                showSettings = true
                                                currentTab = AppNavTab.PROFILE
                                            }
                                        )
                                    }
                                    AppNavTab.AI_CHAT -> {
                                        ChatScreen(
                                            viewModel = chatViewModel,
                                            onOpenCamera = ::openCamera,
                                            onOpenAuth = { showAuthDialog = true },
                                            // "Buy part" of the part the diagnosis suggests (#30): its Product Detail page.
                                            onBuyPart = { part ->
                                                showCart = false
                                                showMessages = false
                                                currentTab = AppNavTab.MARKET
                                                selectedMarketProduct = part.toMarketplaceProduct()
                                            },
                                            // Product recommended by the chat for a shopping request:
                                            // its Product Detail page, in the marketplace tab.
                                            onOpenRecommendedProduct = { product ->
                                                showCart = false
                                                showMessages = false
                                                currentTab = AppNavTab.MARKET
                                                selectedMarketProduct = product
                                            }
                                        )
                                    }
                                    AppNavTab.PROFILE -> {
                                        if (showSettings) {
                                            BackHandler { showSettings = false }
                                            SettingsScreen(
                                                viewModel = preferencesViewModel,
                                                onBack = { showSettings = false }
                                            )
                                        } else if (showDonations) {
                                            BackHandler { showDonations = false }
                                            DonationsScreen(
                                                viewModel = donationsViewModel,
                                                onBack = { showDonations = false }
                                            )
                                        } else if (showPayouts) {
                                            BackHandler { showPayouts = false }
                                            PayoutsScreen(viewModel = payoutsViewModel, onBack = { showPayouts = false })
                                        } else if (showSales) {
                                            BackHandler { showSales = false }
                                            SalesScreen(
                                                viewModel = salesViewModel,
                                                onBack = { showSales = false },
                                                onOpenPayouts = { showPayouts = true }
                                            )
                                        } else if (showOrders) {
                                            BackHandler { showOrders = false }
                                            PurchaseHistoryScreen(
                                                viewModel = ordersViewModel,
                                                onBack = { showOrders = false },
                                                onBrowse = {
                                                    showOrders = false
                                                    currentTab = AppNavTab.MARKET
                                                    showMarketplaceSearch = true
                                                },
                                                onOpenItem = { item, order ->
                                                    showOrders = false
                                                    currentTab = AppNavTab.MARKET
                                                    selectedMarketProduct = item.toMarketplaceProduct(order.sellerName)
                                                }
                                            )
                                        } else if (showApplianceManuals) {
                                            ApplianceManualsScreen(
                                                viewModel = chatViewModel,
                                                onBack = { showApplianceManuals = false },
                                                onNavigateAiChat = {
                                                    showApplianceManuals = false
                                                    currentTab = AppNavTab.AI_CHAT
                                                }
                                            )
                                        } else if (showMyListings && editingListing != null) {
                                            val listing = editingListing
                                            BackHandler { editingListing = null }
                                            PostProductScreen(
                                                viewModel = postProductViewModel,
                                                userId = authManager.currentUserId,
                                                onPublished = {
                                                    editingListing = null
                                                    myListingsViewModel.load()
                                                },
                                                onBack = { editingListing = null },
                                                onOpenCart = {
                                                    editingListing = null
                                                    currentTab = AppNavTab.MARKET
                                                    showCart = true
                                                },
                                                editing = listing
                                            )
                                        } else if (showMyListings) {
                                            MyListingsScreen(
                                                viewModel = myListingsViewModel,
                                                onBack = { showMyListings = false },
                                                onPostProduct = {
                                                    showMyListings = false
                                                    currentTab = AppNavTab.MARKET
                                                    showPostProduct = true
                                                },
                                                onOpenListing = { listing ->
                                                    showMyListings = false
                                                    currentTab = AppNavTab.MARKET
                                                    selectedMarketProduct = listing.toMarketplaceProduct()
                                                },
                                                onEditListing = { editingListing = it }
                                            )
                                        } else {
                                            ProfileScreen(
                                                authManager = authManager,
                                                viewModel = chatViewModel,
                                                myListingsViewModel = myListingsViewModel,
                                                onOpenAuth = { showAuthDialog = true },
                                                onNavigateHome = { currentTab = AppNavTab.HOME },
                                                onNavigateAiChat = { currentTab = AppNavTab.AI_CHAT },
                                                onNavigateMarket = { currentTab = AppNavTab.MARKET },
                                                onNavigateArCore = { currentTab = AppNavTab.AR_CORE },
                                                onNavigateProfile = { currentTab = AppNavTab.PROFILE },
                                                onOpenApplianceManuals = { showApplianceManuals = true },
                                                onOpenMyListings = { showMyListings = true },
                                                onOpenOrders = { showOrders = true },
                                                onOpenSales = { showSales = true },
                                                onOpenPayouts = { showPayouts = true },
                                                onOpenSettings = { showSettings = true },
                                                efficiencyViewModel = efficiencyViewModel,
                                                onOpenDonations = { showDonations = true },
                                                onOpenBetterModels = { category ->
                                                    productViewModel.searchFor(category)
                                                    currentTab = AppNavTab.MARKET
                                                    showMarketplaceSearch = true
                                                },
                                                onPostProduct = {
                                                    currentTab = AppNavTab.MARKET
                                                    showPostProduct = true
                                                },
                                                onSignedOut = {
                                                    // Back to the login screen owned by AuthViewModel.
                                                    authViewModel.signOut()
                                                }
                                            )
                                        }
                                    }
                                    AppNavTab.MARKET -> {
                                        val product = selectedMarketProduct
                                        if (showOrderConfirmation) {
                                            fun leaveConfirmation() {
                                                showOrderConfirmation = false
                                                showCart = false
                                                ordersViewModel.closeConfirmation()
                                            }
                                            BackHandler { leaveConfirmation() }
                                            OrderConfirmationScreen(
                                                viewModel = ordersViewModel,
                                                onViewOrders = {
                                                    leaveConfirmation()
                                                    currentTab = AppNavTab.PROFILE
                                                    showOrders = true
                                                },
                                                onBackToMarket = { leaveConfirmation() },
                                                onOpenItem = { item, order ->
                                                    leaveConfirmation()
                                                    selectedMarketProduct = item.toMarketplaceProduct(order.sellerName)
                                                }
                                            )
                                        } else if (showMessages && !showCart) {
                                            val marketProducts = marketplaceViewModel.products.collectAsState().value
                                            val activeSellerAppliances = remember(activeSellerChatFilter, marketProducts, messagesState.conversations) {
                                                val filterName = activeSellerChatFilter
                                                if (filterName.isNullOrBlank()) emptyList()
                                                else {
                                                    val fromConvs = messagesState.conversations
                                                        .filter { it.otherName.equals(filterName, ignoreCase = true) }
                                                        .map { it.listing.id to it.listing.title }

                                                    val fromMarket = marketProducts
                                                        .filter { it.sellerName.equals(filterName, ignoreCase = true) }
                                                        .map { it.id to it.title }

                                                    (fromConvs + fromMarket)
                                                        .filter { it.first.isNotBlank() && it.second.isNotBlank() }
                                                        .distinctBy { it.first }
                                                }
                                            }

                                            MessagesScreen(
                                                viewModel = messagesViewModel,
                                                onBack = {
                                                    showMessages = false
                                                    activeSellerChatFilter = null
                                                },
                                                onOpenCart = { showCart = true },
                                                sellerName = activeSellerChatFilter,
                                                sellerAppliances = activeSellerAppliances,
                                                onStartNewChatWithSeller = { name, applianceId ->
                                                    messagesViewModel.contactSeller(applianceId, false)
                                                }
                                            )
                                        } else if (showCart) {
                                            BackHandler { showCart = false }
                                            CartScreen(
                                                viewModel = cartViewModel,
                                                checkoutViewModel = checkoutViewModel,
                                                onBack = { showCart = false },
                                                onBrowse = {
                                                    showCart = false
                                                    showMarketplaceSearch = true
                                                },
                                                onOpenProduct = { line ->
                                                    showCart = false
                                                    selectedMarketProduct = line.toMarketplaceProduct()
                                                },
                                                onOrderPlaced = { session ->
                                                    ordersViewModel.showConfirmation(session)
                                                    showOrderConfirmation = true
                                                }
                                            )
                                        } else if (product != null) {
                                            BackHandler { selectedMarketProduct = null }
                                            val productType = product.cartProductType()
                                            ProductDetailScreen(
                                                viewModel = viewModel(
                                                    key = "detail-${product.type}-${product.id}",
                                                    factory = AiServiceProvider.productDetailViewModelFactory(product)
                                                ),
                                                forumViewModel = productType?.let {
                                                    viewModel<ProductForumViewModel>(
                                                        key = "forum-$it-${product.id}",
                                                        factory = AiServiceProvider.productForumViewModelFactory(it, product.id)
                                                    )
                                                },
                                                reviewsViewModel = productType?.let {
                                                    viewModel<ProductReviewsViewModel>(
                                                        key = "reviews-$it-${product.id}",
                                                        factory = AiServiceProvider.productReviewsViewModelFactory(it, product.id)
                                                    )
                                                },
                                                onBack = { selectedMarketProduct = null },
                                                onOpenCart = { showCart = true },
                                                onContactSeller = if (product.type == "used") {
                                                    { makeOffer: Boolean ->
                                                        messagesViewModel.contactSeller(product.id, makeOffer)
                                                        showMessages = true
                                                    }
                                                } else null,
                                                onOpenSellerProfile = { name, rating ->
                                                    selectedSellerProfile = Pair(name, rating)
                                                }
                                            )
                                        } else if (showPostProduct) {
                                            PostProductScreen(
                                                viewModel = postProductViewModel,
                                                userId = authManager.currentUserId,
                                                onPublished = { showPostProduct = false },
                                                onBack = { showPostProduct = false },
                                                onOpenCart = { showCart = true }
                                            )
                                        } else if (showSponsored) {
                                            BackHandler { showSponsored = false }
                                            SponsoredPartnersScreen(
                                                viewModel = sponsoredPartnersViewModel,
                                                onBack = { showSponsored = false },
                                                onOpenProduct = { selectedMarketProduct = it },
                                                tracker = sponsoredTracker
                                            )
                                        } else if (showMarketplaceSearch) {
                                            ProductSearchScreen(
                                                viewModel = productViewModel,
                                                onBack = { showMarketplaceSearch = false },
                                                onCart = { showCart = true },
                                                onProductClick = { selectedMarketProduct = it.searchResultToMarketplaceProduct() },
                                                tracker = sponsoredTracker
                                            )
                                        } else {
                                            MarketplaceHomeScreen(
                                                viewModel = marketplaceViewModel,
                                                onOpenSearch = { showMarketplaceSearch = true },
                                                onPostProduct = { showPostProduct = true },
                                                onOpenProfile = { currentTab = AppNavTab.PROFILE },
                                                onCartClick = { showCart = true },
                                                onOpenSponsored = { showSponsored = true },
                                                onOpenProduct = { selectedMarketProduct = it },
                                                profilePhotoUrl = chatState.userProfile?.photoUrl,
                                                onOpenMessages = { showMessages = true },
                                                unreadMessages = messagesState.unread,
                                                tracker = sponsoredTracker
                                            )
                                        }
                                    }
                                    AppNavTab.AR_CORE -> {
                                        // Says whether this phone can do AR and keeps the 2D guide one tap away (#239);
                                        // Start AR opens the AR session (#240).
                                        if (showArSession) {
                                            ArGuideScreen(
                                                onClose = { showArSession = false },
                                                onOpenGuides = {
                                                    showArSession = false
                                                    showApplianceManuals = true
                                                    currentTab = AppNavTab.PROFILE
                                                }
                                            )
                                        } else {
                                            ArCoreScreen(
                                                onStartAr = { showArSession = true },
                                                onOpenGuides = {
                                                    showApplianceManuals = true
                                                    currentTab = AppNavTab.PROFILE
                                                },
                                                onDiagnose = ::openCamera
                                            )
                                        }
                                    }
                                }

                                // The chat has its own "+" in the header. Product Detail, the cart and the sell
                                // form have their own sticky bar at the bottom, which this button would overlap.
                                if (currentTab != AppNavTab.AI_CHAT && selectedMarketProduct == null && !showCart &&
                                    !showPostProduct && editingListing == null &&
                                    !(showMessages && currentTab == AppNavTab.MARKET) && !arCameraOpen
                                ) {
                                    NewChatButton(
                                        onClick = { startNewChat() },
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(16.dp)
                                    )
                                }
                            }

                            // Bottom Navigation Bar matching HTML mockup. The sell form has its own
                            // sticky publish bar, so the tab bar is hidden while it is open.
                            if (!showPostProduct && editingListing == null && !useRail && !arCameraOpen) {
                                BottomNavBar(
                                    currentTab = currentTab,
                                    onTabSelected = {
                                        showApplianceManuals = false
                                        showMarketplaceSearch = false
                                        showPostProduct = false
                                        showMyListings = false
                                        editingListing = null
                                        showSponsored = false
                                        showOrders = false
                                        showSales = false
                                        showPayouts = false
                                        showDonations = false
                                        showOrderConfirmation = false
                                        showCart = false
                                        showMessages = false
                                        showSettings = false
                                        selectedMarketProduct = null
                                        selectedSellerProfile = null
                                        currentTab = it
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

    }

    if (showAuthDialog) {
        AuthDialog(
            authManager = authManager,
            onSignedOut = {
                // The login screen owns the session state: signing out here must
                // send the user back to it, not leave the app in a guest mode.
                authViewModel.signOut()
            },
            onDismiss = {
                showAuthDialog = false
                chatViewModel.refreshBookmarks()
                chatViewModel.refreshChatHistory()
            }
        )
    }
}

/**
 * Clean placeholder screen for tabs not implemented yet.
 */
/** How often the bell asks the backend for new notifications while the app is open. */
private const val NOTIFICATIONS_REFRESH_MS = 15_000L
