package com.hodowo.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified

/*
 * Helpers for layouts that must survive large text (#217, #218).
 *
 * The font scale here is the one the app draws with: the system setting times
 * the in-app "Text size" (see appFontScale), so up to 3x.
 */

/**
 * How much round number badges and image pins may grow with the text. Past it a
 * pin would cover the picture it marks; the step text next to it keeps growing.
 */
const val MAX_BADGE_SCALE = 1.5f

/** How much the labels of the navigation bar may grow: five of them share one row. */
const val MAX_NAV_LABEL_SCALE = 1.3f

/** How much a scrollable text box with a height limit may grow before it scrolls. */
const val MAX_BOX_SCALE = 2f

/** From this font scale on, rows of small cards are laid out in two columns. */
const val LARGE_FONT_SCALE = 1.5f

/** The scale for a size that follows the text up to [maxScale] and never shrinks. */
fun growthScale(fontScale: Float, maxScale: Float): Float = fontScale.coerceIn(1f, maxScale)

/**
 * [size] for a text that should grow at most [maxScale] times. A size in sp is
 * multiplied by the font scale when drawn, so past the limit the excess is divided out.
 */
fun cappedFontSize(size: TextUnit, fontScale: Float, maxScale: Float): TextUnit =
    if (!size.isSpecified || fontScale <= maxScale) size else size * (maxScale / fontScale)

/** True when the text is so large that rows of small cards no longer fit. */
fun isLargeFontScale(fontScale: Float): Boolean = fontScale >= LARGE_FONT_SCALE

/** [base] grown with the current text, up to [maxScale]. */
@Composable
@ReadOnlyComposable
fun scaledWithText(base: Dp, maxScale: Float = MAX_BADGE_SCALE): Dp =
    base * growthScale(LocalDensity.current.fontScale, maxScale)

/** [size] limited to grow at most [maxScale] times with the current text. */
@Composable
@ReadOnlyComposable
fun cappedFontSize(size: TextUnit, maxScale: Float = MAX_BADGE_SCALE): TextUnit =
    cappedFontSize(size, LocalDensity.current.fontScale, maxScale)

/** True when the current text is so large that rows of small cards no longer fit. */
@Composable
@ReadOnlyComposable
fun isLargeFontScale(): Boolean = isLargeFontScale(LocalDensity.current.fontScale)

/** This style with its size and line height limited to grow at most [maxScale] times. */
@Composable
@ReadOnlyComposable
fun TextStyle.cappedTo(maxScale: Float = MAX_BADGE_SCALE): TextStyle =
    copy(fontSize = cappedFontSize(fontSize, maxScale), lineHeight = cappedFontSize(lineHeight, maxScale))

/** The density with the in-app "Text size", set by the theme; null outside it. */
val LocalAppDensity = staticCompositionLocalOf<Density?> { null }

/**
 * Content of a bottom sheet or dialog with the in-app "Text size" (#218). Such a window
 * starts again from the system's density, so without this its text ignored the setting
 * and stayed small while the rest of the app was at 200%.
 */
@Composable
fun WithAppTextSize(content: @Composable () -> Unit) {
    val density = LocalAppDensity.current
    if (density == null) content() else CompositionLocalProvider(LocalDensity provides density, content = content)
}
