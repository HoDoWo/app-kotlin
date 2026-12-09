package com.hodowo.viewmodel

import com.hodowo.data.EnergyService
import com.hodowo.data.OffPeak
import com.hodowo.data.UnavailableEnergyService
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * A manual saved by the backend, as shown in "Recent Manuals" / "Most popular" on the Home screen.
 *
 * @param createdAtMillis creation time in epoch milliseconds, or null when unknown.
 * @param searchCount how many times users asked for this guide (only for "Most popular").
 * @param saveCount how many users saved this guide (only for "Most popular").
 */
data class RecentManual(
    val guide: ManualGuide,
    val createdAtMillis: Long?,
    val isBookmarked: Boolean = false,
    val searchCount: Int = 0,
    val saveCount: Int = 0
)

/** The two lists of the Home screen, switched next to the title. */
enum class ManualsSection(val title: String) {
    RECENT("Recent Manuals"),
    POPULAR("Most popular")
}

/**
 * Copy of the Home lists kept on the phone, so they are shown at once and offline.
 * The default keeps nothing (tests and previews).
 */
interface ManualsCache {
    suspend fun load(name: String): List<RecentManual>?
    suspend fun save(name: String, manuals: List<RecentManual>)

    object None : ManualsCache {
        override suspend fun load(name: String): List<RecentManual>? = null
        override suspend fun save(name: String, manuals: List<RecentManual>) = Unit
    }
}

/** Everything the Home screen shows. */
data class HomeUiState(
    val userName: String = DEFAULT_USER_NAME,
    val tip: String = FALLBACK_TIPS.first(),
    val section: ManualsSection = ManualsSection.RECENT,
    val recentManuals: List<RecentManual> = emptyList(),
    val isLoadingManuals: Boolean = false,
    /** True when the manuals could not be loaded (the list may be the saved copy). */
    val manualsFailed: Boolean = false,
    val popularManuals: List<RecentManual> = emptyList(),
    val isLoadingPopular: Boolean = false,
    /** True when the popular manuals could not be loaded (the list may be the saved copy). */
    val popularFailed: Boolean = false,
    val now: Long = System.currentTimeMillis(),
    /** When electricity is cheap (#16); null until loaded or when the backend cannot say. */
    val offPeak: OffPeak? = null
) {
    /** The list of the selected [section]. */
    val shownManuals: List<RecentManual>
        get() = if (section == ManualsSection.POPULAR) popularManuals else recentManuals

    val isLoadingShown: Boolean
        get() = if (section == ManualsSection.POPULAR) isLoadingPopular else isLoadingManuals

    val shownFailed: Boolean
        get() = if (section == ManualsSection.POPULAR) popularFailed else manualsFailed
}

/**
 * State of the Home screen: greeting, daily tip, the user's recent manuals and
 * the most popular manuals of all users.
 *
 * The tip and the manuals come from the backend through [aiService]. Both lists
 * are also kept in [cache]: the saved copy is shown immediately (and when the
 * phone is offline), then replaced by the fresh list from the backend. When the
 * backend cannot answer, the tip falls back to a local one and the lists show
 * an "offline" note with a retry button.
 *
 * @param userName returns the name to greet (see [greetingName]); called on every refresh,
 *   so a sign-in done on another screen is picked up when Home is shown again.
 * @param userId id of the signed-in user, so each user has their own saved recent manuals.
 * @param clock current time in epoch milliseconds (replaced in tests).
 */
class HomeViewModel(
    private val aiService: HoDoWoAiService = DemoHoDoWoAiService(),
    private val userName: () -> String = { DEFAULT_USER_NAME },
    private val clock: () -> Long = System::currentTimeMillis,
    private val cache: ManualsCache = ManualsCache.None,
    private val userId: () -> String? = { null },
    private val energy: EnergyService = UnavailableEnergyService,
    private val country: () -> String = { "ES" }
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HomeUiState(tip = fallbackTip(clock()), now = clock())
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var tipLoaded = false
    private var cachedRecentName: String? = null
    private var popularCacheRead = false

    /** Reloads the greeting, the tip (once per ViewModel) and both manual lists. */
    fun refresh() {
        _uiState.value = _uiState.value.copy(userName = userName(), now = clock())

        if (!tipLoaded) {
            viewModelScope.launch { loadTip() }
        }
        viewModelScope.launch { loadManuals() }
        viewModelScope.launch { loadPopular() }
        viewModelScope.launch { loadOffPeak() }
    }

    /** The band changes during the day, so it is asked again on every refresh; a failure keeps the last answer. */
    private suspend fun loadOffPeak() {
        val offPeak = try {
            energy.offPeak(country())
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return
        }
        _uiState.value = _uiState.value.copy(offPeak = offPeak)
    }

    /** Shows "Recent Manuals" or "Most popular". */
    fun selectSection(section: ManualsSection) {
        _uiState.value = _uiState.value.copy(section = section)
    }

    private suspend fun loadTip() {
        val tip = try {
            aiService.dailyTip()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

        if (!tip.isNullOrBlank()) {
            tipLoaded = true
            _uiState.value = _uiState.value.copy(tip = tip.trim())
        }
    }

    private suspend fun loadManuals() {
        val cacheName = "$RECENT_CACHE_PREFIX${userId() ?: GUEST}"

        // A different user (or the first load): start from that user's saved copy.
        if (cacheName != cachedRecentName) {
            cachedRecentName = cacheName
            val saved = cache.load(cacheName).orEmpty()
            _uiState.value = _uiState.value.copy(recentManuals = saved)
        }

        _uiState.value = _uiState.value.copy(isLoadingManuals = true)

        _uiState.value = try {
            val manuals = aiService.recentManuals(RECENT_MANUALS_LIMIT)
            cache.save(cacheName, manuals)
            _uiState.value.copy(
                recentManuals = manuals,
                isLoadingManuals = false,
                manualsFailed = false
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            _uiState.value.copy(isLoadingManuals = false, manualsFailed = true)
        }
    }

    private suspend fun loadPopular() {
        if (!popularCacheRead) {
            popularCacheRead = true
            cache.load(POPULAR_CACHE_NAME)?.let { saved ->
                _uiState.value = _uiState.value.copy(popularManuals = saved)
            }
        }

        _uiState.value = _uiState.value.copy(isLoadingPopular = true)

        _uiState.value = try {
            val manuals = aiService.popularManuals(POPULAR_MANUALS_LIMIT)
            cache.save(POPULAR_CACHE_NAME, manuals)
            _uiState.value.copy(
                popularManuals = manuals,
                isLoadingPopular = false,
                popularFailed = false
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            _uiState.value.copy(isLoadingPopular = false, popularFailed = true)
        }
    }

    companion object {
        const val RECENT_MANUALS_LIMIT = 5
        const val POPULAR_MANUALS_LIMIT = 10
        const val RECENT_CACHE_PREFIX = "recent_manuals_"
        const val POPULAR_CACHE_NAME = "popular_manuals"
        private const val GUEST = "guest"
    }
}

const val DEFAULT_USER_NAME = "there"

/** Local tips used when the backend tip cannot be loaded (one per day). */
val FALLBACK_TIPS = listOf(
    "Run the washer after 10:00 PM tonight to save on power.",
    "Wash at 30 °C: most loads come out just as clean with far less energy.",
    "Run the dishwasher only when it is full and use the eco program.",
    "Keep the fridge between 3 and 5 °C and the freezer at -18 °C.",
    "Clean the dryer lint filter after every load to dry faster.",
    "Let hot food cool down before putting it in the fridge.",
    "Descale the kettle and coffee machine regularly: limescale wastes energy."
)

private const val MILLIS_PER_DAY = 24L * 60 * 60 * 1000

/** Picks the local tip of the day, so it changes daily but not on every refresh. */
fun fallbackTip(nowMillis: Long): String {
    val day = (nowMillis / MILLIS_PER_DAY).toInt()
    return FALLBACK_TIPS[Math.floorMod(day, FALLBACK_TIPS.size)]
}

/**
 * Name used in "Hello <name>": the display name, otherwise the part of the
 * e-mail before "@" (capitalised), otherwise [DEFAULT_USER_NAME] (guests).
 */
fun greetingName(displayName: String?, email: String?): String {
    displayName?.trim()?.split(" ")?.firstOrNull()?.takeIf { it.isNotEmpty() }?.let {
        return it
    }

    val fromEmail = email
        ?.substringBefore("@")
        ?.split('.', '_', '-', '+')
        ?.firstOrNull()
        ?.trim()
        .orEmpty()

    return if (fromEmail.isNotEmpty()) {
        fromEmail.replaceFirstChar { it.titlecase(Locale.getDefault()) }
    } else {
        DEFAULT_USER_NAME
    }
}

/** How long ago something happened, in the units the "when" labels use. */
sealed interface RelativeTime {
    data object JustNow : RelativeTime
    data class Minutes(val count: Int) : RelativeTime
    data class Hours(val count: Int) : RelativeTime
    data object Yesterday : RelativeTime
    data class Days(val count: Int) : RelativeTime

    /** A week or more ago: shown as the date. */
    data class OnDate(val millis: Long) : RelativeTime
}

/** Which "when" label fits [createdAtMillis]; the UI turns it into translated text. */
fun relativeTime(createdAtMillis: Long?, nowMillis: Long): RelativeTime? {
    if (createdAtMillis == null) return null

    val minutes = (nowMillis - createdAtMillis).coerceAtLeast(0) / 60_000
    val hours = minutes / 60
    val days = hours / 24

    return when {
        minutes < 1 -> RelativeTime.JustNow
        minutes < 60 -> RelativeTime.Minutes(minutes.toInt())
        hours < 24 -> RelativeTime.Hours(hours.toInt())
        days < 2 -> RelativeTime.Yesterday
        days < 7 -> RelativeTime.Days(days.toInt())
        else -> RelativeTime.OnDate(createdAtMillis)
    }
}

/**
 * Short English "when" label of a manual: "Just now", "5 min ago", "2h ago",
 * "Yesterday", "3 days ago", then the date (e.g. "12 Oct"). The screens show the
 * translated version (ui/TimeLabels.kt); this one is for logs and tests.
 */
fun relativeTimeLabel(createdAtMillis: Long?, nowMillis: Long): String? =
    when (val time = relativeTime(createdAtMillis, nowMillis)) {
        null -> null
        RelativeTime.JustNow -> "Just now"
        is RelativeTime.Minutes -> "${time.count} min ago"
        is RelativeTime.Hours -> "${time.count}h ago"
        RelativeTime.Yesterday -> "Yesterday"
        is RelativeTime.Days -> "${time.count} days ago"
        is RelativeTime.OnDate -> SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(time.millis))
    }
