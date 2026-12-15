package com.hodowo.data

import android.content.SharedPreferences
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Test

class RecentSearchesTest {

    @Test
    fun theNewestSearchGoesFirstWithoutRepeats() {
        val list = withRecentSearch(listOf("pump", "Bosch filter"), "  bosch   FILTER ")

        assertEquals(listOf("bosch FILTER", "pump"), list)
    }

    @Test
    fun shortQueriesAreIgnoredAndOnlyFiveAreKept() {
        assertEquals(listOf("pump"), withRecentSearch(listOf("pump"), "tv"))
        val five = listOf("a1a", "b2b", "c3c", "d4d", "e5e")

        assertEquals(listOf("new", "a1a", "b2b", "c3c", "d4d"), withRecentSearch(five, "new"))
    }

    @Test
    fun inMemoryAndNoneStores() {
        val store = InMemoryRecentSearches()
        store.add("drain pump")
        store.add("filter")
        NoRecentSearches.add("ignored")

        assertEquals(listOf("filter", "drain pump"), store.recent())
        assertEquals(emptyList<String>(), NoRecentSearches.recent())
    }

    @Test
    fun prefsKeepOneSearchPerLine() {
        val prefs = mockk<SharedPreferences>()
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)
        val saved = slot<String>()
        every { prefs.getString("queries", "") } returns "pump\n\nfilter"
        every { prefs.edit() } returns editor
        every { editor.putString("queries", capture(saved)) } returns editor
        val store = PrefsRecentSearches(prefs)

        assertEquals(listOf("pump", "filter"), store.recent())
        store.add("oven door")

        assertEquals("oven door\npump\nfilter", saved.captured)
        verify { editor.apply() }
    }
}
