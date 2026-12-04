package com.hodowo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/*
 * Colours Material 3 has no role for (#214): success, ratings and the kinds of control
 * on a panel. Each has a light and a dark value, picked from the current surface.
 */

private const val DARK_SURFACE_LUMINANCE = 0.5f

/** Whether the current scheme is dark (also with dynamic colour or high contrast). */
val isDarkScheme: Boolean
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surface.luminance() < DARK_SURFACE_LUMINANCE

/**
 * Whether the high-contrast schemes (#213) are on: the tokens below take stronger values,
 * so their text reaches 7:1 on the high-contrast surfaces. Provided by [HoDoWoTheme].
 */
val LocalHighContrast = staticCompositionLocalOf { false }

/** The values of the tokens below for a scheme, so they can be tested without Compose. */
internal data class ExtendedPalette(
    val success: Color,
    val rating: Color,
    val controlButton: Color,
    val controlDial: Color,
    val controlSwitch: Color,
    val controlDisplay: Color,
    val controlOther: Color,
    val primaryFixed: Color,
    val primaryFixedDim: Color,
    val secondaryFixed: Color
)

private val LightExtended = ExtendedPalette(
    success = Color(0xFF146E35),
    rating = Color(0xFFB86E00),
    controlButton = Color(0xFF1976D2),
    controlDial = Color(0xFFE65100),
    controlSwitch = Color(0xFF8E24AA),
    controlDisplay = Color(0xFF2E7D32),
    controlOther = Color(0xFF757575),
    primaryFixed = Color(0xFFE5DEFF),
    primaryFixedDim = Color(0xFFC8BFFF),
    secondaryFixed = Color(0xFFDAE2FD)
)

private val DarkExtended = ExtendedPalette(
    success = Color(0xFF7DDC93),
    rating = Color(0xFFFFC14D),
    controlButton = Color(0xFF90CAF9),
    controlDial = Color(0xFFFFB74D),
    controlSwitch = Color(0xFFCE93D8),
    controlDisplay = Color(0xFFA5D6A7),
    controlOther = Color(0xFFBDBDBD),
    primaryFixed = Color(0xFF33296E),
    primaryFixedDim = Color(0xFF4126C9),
    secondaryFixed = Color(0xFF2E3549)
)

/** High contrast, light: darker text colours (7:1 on white) and tints that stand out from the surface. */
private val LightHighContrastExtended = ExtendedPalette(
    success = Color(0xFF0B5A23),
    rating = Color(0xFF7A4500),
    controlButton = Color(0xFF0D47A1),
    controlDial = Color(0xFF7F2E00),
    controlSwitch = Color(0xFF6A1B9A),
    controlDisplay = Color(0xFF1B5E20),
    controlOther = Color(0xFF424242),
    primaryFixed = Color(0xFFC8BFFF),
    primaryFixedDim = Color(0xFFC8BFFF),
    secondaryFixed = Color(0xFFB9C3E6)
)

/** High contrast, dark: the dark colours already reach 7:1 on black; the tints are stronger. */
private val DarkHighContrastExtended = DarkExtended.copy(
    primaryFixed = Color(0xFF4126C9),
    secondaryFixed = Color(0xFF3E465C)
)

internal fun extendedPalette(dark: Boolean, highContrast: Boolean): ExtendedPalette = when {
    dark && highContrast -> DarkHighContrastExtended
    dark -> DarkExtended
    highContrast -> LightHighContrastExtended
    else -> LightExtended
}

private val current: ExtendedPalette
    @Composable @ReadOnlyComposable get() = extendedPalette(isDarkScheme, LocalHighContrast.current)

/** "It fits", "In stock" and the like. */
val Success: Color @Composable @ReadOnlyComposable get() = current.success

/** Filled rating stars. */
val Rating: Color @Composable @ReadOnlyComposable get() = current.rating

/** Panel controls by kind (panel overlay legend). */
val ControlButton: Color @Composable @ReadOnlyComposable get() = current.controlButton
val ControlDial: Color @Composable @ReadOnlyComposable get() = current.controlDial
val ControlSwitch: Color @Composable @ReadOnlyComposable get() = current.controlSwitch
val ControlDisplay: Color @Composable @ReadOnlyComposable get() = current.controlDisplay
val ControlOther: Color @Composable @ReadOnlyComposable get() = current.controlOther
