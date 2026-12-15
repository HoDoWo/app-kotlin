package com.hodowo.data

import android.content.SharedPreferences

/**
 * The user's last market searches, kept on the phone. The hourly notifications send them
 * to the backend, which uses them to choose a sponsored product when none of the user's
 * appliances fits (Backend docs/notifications.md).
 */
interface RecentSearchesStore {
    /** Newest first, at most [MAX_RECENT_SEARCHES]. */
    fun recent(): List<String>
    fun add(query: String)
}

const val MAX_RECENT_SEARCHES = 5

/** Shorter queries ("tv", "a") say nothing about what the user is looking for. */
const val MIN_RECENT_SEARCH_LENGTH = 3

/** [query] on top of [recent]: trimmed, without repeats (any case), at most [MAX_RECENT_SEARCHES]. */
fun withRecentSearch(recent: List<String>, query: String): List<String> {
    val clean = query.trim().replace(Regex("\\s+"), " ")
    if (clean.length < MIN_RECENT_SEARCH_LENGTH) return recent
    return (listOf(clean) + recent.filterNot { it.equals(clean, ignoreCase = true) }).take(MAX_RECENT_SEARCHES)
}

/** Nothing kept (tests, previews). */
object NoRecentSearches : RecentSearchesStore {
    override fun recent(): List<String> = emptyList()
    override fun add(query: String) = Unit
}

/** Kept in memory (tests). */
class InMemoryRecentSearches : RecentSearchesStore {
    private var items: List<String> = emptyList()
    override fun recent(): List<String> = items
    override fun add(query: String) {
        items = withRecentSearch(items, query)
    }
}

/** Kept in SharedPreferences, one search per line. */
class PrefsRecentSearches(private val prefs: SharedPreferences) : RecentSearchesStore {
    override fun recent(): List<String> =
        prefs.getString(KEY, "").orEmpty().lines().filter { it.isNotBlank() }.take(MAX_RECENT_SEARCHES)

    override fun add(query: String) {
        val next = withRecentSearch(recent(), query)
        prefs.edit().putString(KEY, next.joinToString("\n")).apply()
    }

    companion object {
        const val PREFS = "recent_searches"
        private const val KEY = "queries"
    }
}
