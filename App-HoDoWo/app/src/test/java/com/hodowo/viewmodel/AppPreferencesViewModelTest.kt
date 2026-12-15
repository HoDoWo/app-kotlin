package com.hodowo.viewmodel

import android.content.Context
import com.hodowo.data.ColourVisionMode
import com.hodowo.data.FakePreferencesDataStore
import com.hodowo.data.ThemeMode
import com.hodowo.data.UserPreferences
import com.hodowo.data.UserPreferencesRepository
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppPreferencesViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** The languages the view model asked the app to show, in order. */
    private val applied = mutableListOf<String>()

    private fun createViewModel(): AppPreferencesViewModel {
        val store = FakePreferencesDataStore()
        return AppPreferencesViewModel(UserPreferencesRepository(store)) {
            synchronized(applied) { applied += it }
        }
    }

    @Test
    fun theStoredChoicesArePublishedOnceRead() = runTest(dispatcher) {
        val viewModel = createViewModel()
        assertEquals(UserPreferences(), viewModel.preferences.filterNotNull().first())
    }

    @Test
    fun aChangeIsPublishedAtOnce() = runTest(dispatcher) {
        val viewModel = createViewModel()

        viewModel.setThemeMode(ThemeMode.DARK)
        viewModel.setFontScale(1.15f)
        viewModel.setColourVisionMode(ColourVisionMode.GRAYSCALE)

        val published = viewModel.preferences.filterNotNull()
            .first { it.colourVisionMode == ColourVisionMode.GRAYSCALE }
        assertEquals(ThemeMode.DARK, published.themeMode)
        assertEquals(1.15f, published.fontScale)
        assertEquals(ColourVisionMode.GRAYSCALE, published.colourVisionMode)
    }

    @Test
    fun additionalPreferenceSettersUpdateTheStore() = runTest(dispatcher) {
        val viewModel = createViewModel()

        viewModel.setDynamicColour(true)
        viewModel.setColourTint(0xFF2196F3.toInt(), 0.5f)
        viewModel.setReduceMotion(true)

        val published = viewModel.preferences.filterNotNull()
            .first { it.reduceMotion }
        assertTrue(published.dynamicColour)
        assertEquals(0xFF2196F3.toInt(), published.colourTint)
        assertEquals(0.5f, published.tintStrength, 0.001f)
        assertTrue(published.reduceMotion)
    }

    @Test
    fun aTintPreviewIsShownAtOnceButNotStored() = runTest(dispatcher) {
        val repository = UserPreferencesRepository(FakePreferencesDataStore())
        val viewModel = AppPreferencesViewModel(repository)

        viewModel.previewColourTint(BLUE_TINT, 0.6f)

        val shown = viewModel.preferences.filterNotNull().first { it.colourTint == BLUE_TINT }
        assertEquals(0.6f, shown.tintStrength, 0f)
        assertEquals(UserPreferences.DEFAULT_TINT, repository.preferences.first().colourTint)
    }

    @Test
    fun storingTheTintEndsThePreview() = runTest(dispatcher) {
        val repository = UserPreferencesRepository(FakePreferencesDataStore())
        val viewModel = AppPreferencesViewModel(repository)
        viewModel.previewColourTint(BLUE_TINT, 0.6f)

        viewModel.setColourTint(ROSE_TINT, 0.4f)
        assertEquals(ROSE_TINT, repository.preferences.first().colourTint)
        // A later change in the store shows through: the preview is gone.
        repository.setColourTint(BLUE_TINT, 0.2f)
        val shown = viewModel.preferences.filterNotNull().first { it.tintStrength == 0.2f }
        assertEquals(BLUE_TINT, shown.colourTint)
    }

    @Test
    fun turningTheTintOffGoesBackToNoFilterAndTheDefaultTint() = runTest(dispatcher) {
        val viewModel = createViewModel()
        viewModel.setColourVisionMode(ColourVisionMode.TINT)
        viewModel.setColourTint(BLUE_TINT, 0.6f)
        viewModel.previewColourTint(ROSE_TINT, 0.5f)

        viewModel.turnOffColourTint()

        val off = viewModel.preferences.filterNotNull().first { it.colourVisionMode == ColourVisionMode.NONE }
        assertEquals(UserPreferences.DEFAULT_TINT, off.colourTint)
        assertEquals(UserPreferences.DEFAULT_TINT_STRENGTH, off.tintStrength, 0f)
    }

    @Test
    fun resetPublishesTheDefaults() = runTest(dispatcher) {
        val viewModel = createViewModel()
        viewModel.setHighContrast(true)
        viewModel.setLanguageTag("es")

        viewModel.reset()

        val reset = viewModel.preferences.filterNotNull().first { !it.highContrast }
        assertEquals(UserPreferences(), reset)
    }

    @Test
    fun aChosenLanguageIsStoredAndApplied() = runTest(dispatcher) {
        val viewModel = createViewModel()

        viewModel.setLanguageTag("it")

        assertEquals("it", viewModel.preferences.filterNotNull().first { it.languageTag == "it" }.languageTag)
        assertEquals(listOf("it"), applied.toList())
    }

    @Test
    fun resetGoesBackToTheSystemLanguage() = runTest(dispatcher) {
        val viewModel = createViewModel()
        viewModel.setLanguageTag("es")

        viewModel.reset()

        assertEquals("", viewModel.preferences.filterNotNull().first { it.languageTag.isEmpty() }.languageTag)
        assertEquals(listOf("es", ""), applied.toList())
    }

    @Test
    fun syncLanguageWhenEqualDoesNotChangeStore() = runTest(dispatcher) {
        val viewModel = createViewModel()
        viewModel.setLanguageTag("ca")

        // Syncing same language when already ca
        viewModel.syncLanguage("ca")

        assertEquals("ca", viewModel.preferences.filterNotNull().first().languageTag)
    }

    @Test
    fun theLanguageChosenInTheSystemIsStoredButNotAppliedAgain() = runTest(dispatcher) {
        val viewModel = createViewModel()

        viewModel.syncLanguage("ca")

        assertEquals("ca", viewModel.preferences.filterNotNull().first { it.languageTag == "ca" }.languageTag)
        assertEquals(emptyList<String>(), applied.toList())
    }

    @Test
    fun factoryCreatesViewModelFactoryInstance() {
        val context: Context = mockk(relaxed = true)
        val factory = AppPreferencesViewModel.factory(context)
        assertNotNull(factory)
    }

    private companion object {
        const val BLUE_TINT = 0xFF90CAF9.toInt()
        const val ROSE_TINT = 0xFFF8BBD0.toInt()
    }
}
