package com.hodowo.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hodowo.ui.components.AppNavTab
import com.hodowo.ui.components.AppTopBar
import com.hodowo.ui.components.BottomNavBar
import com.hodowo.ui.theme.HoDoWoTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The shared bars at 200 % in-app text on a small phone width (#217): every label
 * is shown and none is cut by the bar around it.
 *
 * Run on a device: ./gradlew connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class LargeFontLayoutTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun bottomBarKeepsEveryLabelInside() {
        rule.setContent {
            HoDoWoTheme(fontScale = LARGE_TEXT) {
                Box(Modifier.width(SMALL_PHONE).testTag(BAR)) {
                    BottomNavBar(currentTab = AppNavTab.HOME, onTabSelected = {})
                }
            }
        }
        val bar = rule.onNodeWithTag(BAR).getUnclippedBoundsInRoot()
        AppNavTab.values().forEach { tab ->
            val label = rule.onNodeWithText(tab.label).assertIsDisplayed().getUnclippedBoundsInRoot()
            assertTrue("${tab.label} below the bar", label.bottom <= bar.bottom)
            assertTrue("${tab.label} above the bar", label.top >= bar.top)
        }
    }

    @Test
    fun topBarGrowsWithTitleAndSubtitle() {
        rule.setContent {
            HoDoWoTheme(fontScale = LARGE_TEXT) {
                Box(Modifier.width(SMALL_PHONE).testTag(BAR)) {
                    AppTopBar(subtitle = "APPLIANCE HELP", title = "Howdowo")
                }
            }
        }
        val bar = rule.onNodeWithTag(BAR).getUnclippedBoundsInRoot()
        listOf("Howdowo", "APPLIANCE HELP").forEach { text ->
            val bounds = rule.onNodeWithText(text).assertIsDisplayed().getUnclippedBoundsInRoot()
            assertTrue("$text cut at the bottom", bounds.bottom <= bar.bottom)
        }
    }

    private companion object {
        const val LARGE_TEXT = 2f
        val SMALL_PHONE = 360.dp
        const val BAR = "bar"
    }
}
