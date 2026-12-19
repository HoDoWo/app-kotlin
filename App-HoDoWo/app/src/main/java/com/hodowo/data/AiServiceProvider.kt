package com.hodowo.data

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.hodowo.BuildConfig
import com.hodowo.viewmodel.ApplianceEfficiencyViewModel
import com.hodowo.viewmodel.CartViewModel
import com.hodowo.viewmodel.DonationsViewModel
import com.hodowo.viewmodel.PayoutsViewModel
import com.hodowo.viewmodel.SalesViewModel
import com.hodowo.viewmodel.ChatViewModel
import com.hodowo.viewmodel.CheckoutViewModel
import com.hodowo.viewmodel.DemoHoDoWoAiService
import com.hodowo.viewmodel.HoDoWoAiService
import com.hodowo.viewmodel.HomeViewModel
import com.hodowo.viewmodel.MarketplaceViewModel
import com.hodowo.viewmodel.PostProductViewModel
import com.hodowo.viewmodel.SponsoredPartnersViewModel
import com.hodowo.viewmodel.MyListingsViewModel
import com.hodowo.viewmodel.ProductDetailViewModel
import com.hodowo.viewmodel.ProductViewModel
import com.hodowo.viewmodel.MessagesViewModel
import com.hodowo.viewmodel.NotificationsViewModel
import com.hodowo.viewmodel.OrdersViewModel
import com.hodowo.viewmodel.ProductForumViewModel
import com.hodowo.viewmodel.ProductReviewsViewModel
import com.hodowo.viewmodel.greetingName
import java.io.File

/**
 * Chooses which AI service the app uses and provides singletons for Auth and Firebase.
 */
object AiServiceProvider {

    val authManager by lazy { AuthManager() }
    val firebaseRepository by lazy { FirebaseRepository() }
    /**
     * The real cart (Backend#42), shared by the badge, the marketplace screens and the
     * cart screen. Without a backend URL the cart stays empty and refuses changes.
     */
    /**
     * AR auto-alignment (`POST /api/guide/locate`); null without a backend URL,
     * and then the AR guide only offers manual aiming.
     */
    val guideLocateService: GuideLocateService? by lazy {
        val backendUrl = BuildConfig.BACKEND_URL
        if (backendUrl.isBlank()) null else RemoteGuideLocateService(backendUrl, FirebaseTokenProvider()::token)
    }

    /** AR tab scan (`POST /api/ar/scan`); null without a backend URL, and then the tab offers no scan. */
    val arScanService: ArScanService? by lazy {
        val backendUrl = BuildConfig.BACKEND_URL
        if (backendUrl.isBlank()) null else RemoteArScanService(backendUrl, FirebaseTokenProvider()::token)
    }

    /** Remaining chat/AR quota (`GET /api/ai/limits`); null without a backend URL. */
    val aiQuotaService: RemoteAiQuotaService? by lazy {
        val backendUrl = BuildConfig.BACKEND_URL
        if (backendUrl.isBlank()) null else RemoteAiQuotaService(backendUrl, FirebaseTokenProvider()::token)
    }

    val cartStore by lazy {
        val backendUrl = BuildConfig.BACKEND_URL
        CartStore(
            if (backendUrl.isBlank()) UnavailableCartService
            else RemoteCartService(backendUrl, FirebaseTokenProvider()::token)
        )
    }

    /**
     * The listings service, kept as a singleton so edits/mark-as-sold/delete
     * survive navigating away from the screen.
     *
     * Without a backend URL there is no data source, so
     * [UnavailableListingsService] reports an error instead of fake listings.
     */
    val listingsService: ListingsService by lazy {
        val backendUrl = BuildConfig.BACKEND_URL
        if (backendUrl.isNotBlank()) {
            RemoteListingsService(
                backendUrl = backendUrl,
                tokenProvider = FirebaseTokenProvider()::token
            )
        } else {
            UnavailableListingsService()
        }
    }

    /** Off-peak electricity for the Home card (#16). */
    val energyService: EnergyService by lazy {
        val backendUrl = BuildConfig.BACKEND_URL
        if (backendUrl.isBlank()) UnavailableEnergyService
        else RemoteEnergyService(backendUrl, FirebaseTokenProvider()::token)
    }

    /** Test shipping: pickup points for the buyer, sales and labels for the seller. */
    val salesService: SalesService by lazy {
        val backendUrl = BuildConfig.BACKEND_URL
        if (backendUrl.isBlank()) UnavailableSalesService
        else RemoteSalesService(backendUrl, FirebaseTokenProvider()::token)
    }

    /** The seller's IBAN and balance (test mode). */
    val payoutsService: PayoutsService by lazy {
        val backendUrl = BuildConfig.BACKEND_URL
        if (backendUrl.isBlank()) UnavailablePayoutsService
        else RemotePayoutsService(backendUrl, FirebaseTokenProvider()::token)
    }

    /** "Support us": one-off donations (#20). */
    val donationsService: DonationsService by lazy {
        val backendUrl = BuildConfig.BACKEND_URL
        if (backendUrl.isBlank()) UnavailableDonationsService
        else RemoteDonationsService(backendUrl, FirebaseTokenProvider()::token)
    }

    /** Energy efficiency and running cost of an appliance model (#22). */
    val applianceEfficiencyService: ApplianceEfficiencyService by lazy {
        val backendUrl = BuildConfig.BACKEND_URL
        if (backendUrl.isBlank()) UnavailableApplianceEfficiencyService
        else RemoteApplianceEfficiencyService(backendUrl, FirebaseTokenProvider()::token)
    }

    /** "My sales": the seller's sold listings with label and drop-off. */
    fun salesViewModelFactory(): ViewModelProvider.Factory =
        viewModelFactory {
            initializer { SalesViewModel(salesService) }
        }

    /** Payouts: IBAN and balance. */
    fun payoutsViewModelFactory(): ViewModelProvider.Factory =
        viewModelFactory {
            initializer { PayoutsViewModel(payoutsService) }
        }

    /** Messages and offers between buyers and sellers, shared by the inbox and the product pages. */
    val messagesService: MessagesService by lazy {
        val backendUrl = BuildConfig.BACKEND_URL
        if (backendUrl.isBlank()) UnavailableMessagesService
        else RemoteMessagesService(backendUrl, FirebaseTokenProvider()::token)
    }

    /** Factory that builds [MessagesViewModel]: inbox, conversations and offers. */
    fun messagesViewModelFactory(): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                MessagesViewModel(service = messagesService, cartStore = cartStore)
            }
        }

    private var sponsoredTracker: SponsoredEventTracker? = null

    /**
     * Sponsored impressions and clicks (#275), shared by every Market screen.
     * Batches are sent every 30 seconds and when the app goes to the background.
     * Without a backend URL, or for an anonymous account, nothing is recorded.
     */
    @Synchronized
    fun sponsoredEventTracker(context: Context): SponsoredEventTracker {
        sponsoredTracker?.let { return it }
        val appContext = context.applicationContext
        val backendUrl = BuildConfig.BACKEND_URL
        val tracker = if (backendUrl.isBlank()) {
            SponsoredEventTracker(
                sender = NoSponsoredEventSender,
                store = InMemorySponsoredEventStore(),
                isEnabled = { false }
            )
        } else {
            SponsoredEventTracker(
                sender = RemoteSponsoredEventsService(backendUrl, FirebaseTokenProvider()::token),
                store = PrefsSponsoredEventStore(
                    appContext.getSharedPreferences("sponsored_events", Context.MODE_PRIVATE)
                ),
                isEnabled = { !authManager.isAnonymous }
            ).also { it.start() }
        }
        sponsoredTracker = tracker
        return tracker
    }

    private object NoSponsoredEventSender : SponsoredEventSender {
        override suspend fun send(events: List<SponsoredEvent>) = Unit
    }

    /** Signs out: drops anything still queued for the previous account (#275). */
    suspend fun clearSponsoredEvents() {
        sponsoredTracker?.clear()
    }

    /** Factory of the bell: messages, offers, price changes in the cart and a sponsored product. */
    fun notificationsViewModelFactory(context: Context): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                val backendUrl = BuildConfig.BACKEND_URL
                NotificationsViewModel(
                    service = if (backendUrl.isBlank()) {
                        UnavailableNotificationsService
                    } else {
                        RemoteNotificationsService(backendUrl, FirebaseTokenProvider()::token)
                    },
                    seenStore = PrefsNotificationSeenStore(
                        context.applicationContext.getSharedPreferences("notifications", Context.MODE_PRIVATE)
                    ),
                    country = { offPeakCountry() },
                    searches = {
                        PrefsRecentSearches(
                            context.applicationContext.getSharedPreferences(PrefsRecentSearches.PREFS, Context.MODE_PRIVATE)
                        ).recent()
                    }
                )
            }
        }

    fun create(context: Context): HoDoWoAiService {
        val backendUrl = BuildConfig.BACKEND_URL

        if (backendUrl.isBlank()) {
            return DemoHoDoWoAiService()
        }

        val compressor = ImageCompressor(context.applicationContext)
        val tokens = FirebaseTokenProvider()

        return RemoteHoDoWoAiService(
            backendUrl = backendUrl,
            loadImage = { uri -> compressor.compress(uri) },
            tokenProvider = { tokens.token() }
        )
    }

    /**
     * The marketplace service.
     *
     * Unlike [create], this does not switch on [BuildConfig.BACKEND_URL]: that URL only
     * means the AI chat backend is deployed, not that its marketplace routes exist yet
     * (Backend#38, Backend#40 are not shipped). [RemoteMarketplaceService] is ready to use
     * once they are: switch the line below when that happens.
     */
    fun marketplaceService(): MarketplaceService = DemoMarketplaceService()

    /** Factory that builds [ChatViewModel] with the service and Firebase repos. */
    fun chatViewModelFactory(context: Context): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                val compressor = ImageCompressor(context.applicationContext)
                ChatViewModel(
                    aiService = create(context),
                    firebaseRepository = firebaseRepository,
                    authManager = authManager,
                    chatHistory = SyncedChatHistoryStore(
                        local = FileChatHistoryStore(
                            directory = File(context.filesDir, "chat_history"),
                            openImage = { uri -> context.applicationContext.contentResolver.openInputStream(uri) }
                        ),
                        remote = FirestoreChatHistory(),
                        uploader = FirebaseChatImageUploader(compress = { uri -> compressor.compress(uri) })
                    ),
                    profilePhotoStore = ProfilePhotoStore(context.applicationContext),
                    aiQuotaService = aiQuotaService,
                    encodeProfilePhoto = { uri ->
                        try {
                            val bytes = compressor.compress(uri, maxSide = 512, quality = 75)
                            val base64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                            "data:image/jpeg;base64,$base64"
                        } catch (_: Exception) {
                            null
                        }
                    }
                )
            }
        }

    /** Factory that builds [HomeViewModel]: same AI service, name of the signed-in user. */
    fun homeViewModelFactory(context: Context): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                HomeViewModel(
                    aiService = create(context),
                    userName = {
                        val user = authManager.currentUser.value
                        greetingName(user?.displayName, user?.email)
                    },
                    cache = FileManualsCache(File(context.filesDir, "home_cache")),
                    userId = { authManager.currentUserId },
                    energy = energyService,
                    country = { offPeakCountry() }
                )
            }

        }

    fun marketplaceViewModelFactory(): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                MarketplaceViewModel(
                    MarketplaceService(BuildConfig.BACKEND_URL, FirebaseTokenProvider()::token),
                    cartStore
                )
            }
        }

    /** Factory of the product search screen: the marketplace search, with the shared cart. */
    /** [context] keeps the last searches on the phone, for the sponsored notifications. */
    fun productViewModelFactory(context: Context? = null): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                ProductViewModel(
                    repository = MarketplaceProductSearchService(
                        MarketplaceService(BuildConfig.BACKEND_URL, FirebaseTokenProvider()::token)
                    ),
                    cart = cartStore,
                    recentSearches = context?.let {
                        PrefsRecentSearches(
                            it.applicationContext.getSharedPreferences(PrefsRecentSearches.PREFS, Context.MODE_PRIVATE)
                        )
                    } ?: NoRecentSearches
                )
            }
        }

    fun postProductViewModelFactory(context: Context): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                val compressor = ImageCompressor(context.applicationContext)
                PostProductViewModel(
                    service = MarketplaceService(
                        BuildConfig.BACKEND_URL, FirebaseTokenProvider()::token
                    ),
                    aiService = create(context),
                    loadImage = { uri -> compressor.compress(uri) },
                    listingsService = listingsService
                )
            }
        }

    /**
     * Factory that builds [ProductDetailViewModel] for a product tapped in the marketplace:
     * the page is built from the search result (no detail endpoint yet, Backend#38) and
     * "Add" / "Buy now" use the real cart.
     */
    fun productDetailViewModelFactory(product: MarketplaceProduct): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                ProductDetailViewModel(
                    productId = product.id,
                    marketplaceService = SelectedProductService(product),
                    cartRepository = StoreCartRepository(cartStore, product.cartProductType())
                )
            }
        }

    /** Factory that builds [ProductForumViewModel] (app #150) for one product's questions. */
    fun productForumViewModelFactory(productType: String, productId: String): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                ProductForumViewModel(
                    service = RemoteForumService(BuildConfig.BACKEND_URL, FirebaseTokenProvider()::token),
                    productType = productType,
                    productId = productId
                )
            }
        }

    /** Factory of the reviews of one product: read by everyone, written by its buyers. */
    fun productReviewsViewModelFactory(productType: String, productId: String): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                ProductReviewsViewModel(
                    service = RemoteReviewsService(BuildConfig.BACKEND_URL, FirebaseTokenProvider()::token),
                    productType = productType,
                    productId = productId
                )
            }
        }

    /** Factory that builds [SponsoredPartnersViewModel] (#141). */
    fun sponsoredPartnersViewModelFactory(): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                SponsoredPartnersViewModel(
                    MarketplaceService(BuildConfig.BACKEND_URL, FirebaseTokenProvider()::token)
                )
            }
        }

    /** Factory that builds [CartViewModel] on the shared [cartStore]. */
    fun cartViewModelFactory(): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                CartViewModel(cartStore, salesService)
            }
        }

    /**
     * Factory that builds [CheckoutViewModel] (#143): orders from the backend checkout,
     * payment in the Stripe PaymentSheet with the publishable test key of local.properties.
     */
    fun checkoutViewModelFactory(): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                CheckoutViewModel(
                    checkout = RemoteCheckoutService(BuildConfig.BACKEND_URL, FirebaseTokenProvider()::token),
                    cart = cartStore,
                    publishableKey = BuildConfig.STRIPE_PUBLISHABLE_KEY
                )
            }
        }

    /** Order confirmation and purchase history (#144). */
    fun ordersViewModelFactory(): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                OrdersViewModel(RemoteOrdersService(BuildConfig.BACKEND_URL, FirebaseTokenProvider()::token))
            }
        }

    /** Factory that builds [MyListingsViewModel] with the shared listings service. */
    fun myListingsViewModelFactory(): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                MyListingsViewModel(service = listingsService)
            }
        }

    /** Factory that builds [DonationsViewModel] (#20) with the Stripe publishable test key. */
    fun donationsViewModelFactory(): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                DonationsViewModel(
                    service = donationsService,
                    publishableKey = BuildConfig.STRIPE_PUBLISHABLE_KEY
                )
            }
        }

    /** Factory that builds [ApplianceEfficiencyViewModel] (#22) with the stored tariff. */
    fun applianceEfficiencyViewModelFactory(context: Context): ViewModelProvider.Factory =
        viewModelFactory {
            initializer {
                ApplianceEfficiencyViewModel(
                    service = applianceEfficiencyService,
                    priceStore = SharedPreferencesEfficiencyPriceStore(context.applicationContext)
                )
            }
        }
}