package com.hodowo.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.hodowo.data.UserPreferences
import com.hodowo.data.appFontScale
import com.hodowo.data.isDark
import com.hodowo.ui.components.LocalAppDensity

/** The app theme from the stored choices (#212): theme mode, dynamic colour and text size. */
@Composable
fun HoDoWoTheme(preferences: UserPreferences, content: @Composable () -> Unit) {
    HoDoWoTheme(
        darkTheme = preferences.themeMode.isDark(isSystemInDarkTheme()),
        dynamicColor = preferences.dynamicColour,
        highContrast = preferences.highContrast,
        fontScale = preferences.fontScale,
        content = content
    )
}

/**
 * The app theme. [fontScale] is the in-app text size: it multiplies the system's, so
 * every `sp` in the app follows it, and changes apply at once without a restart.
 * The defaults keep previews and tests as they were.
 */
@Composable
fun HoDoWoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    highContrast: Boolean = false,
    fontScale: Float = 1f,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        // High contrast wins over wallpaper colours, which give no contrast guarantee.
        highContrast -> colorSchemeFor(darkTheme, highContrast = true)
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> colorSchemeFor(darkTheme, highContrast = false)
    }

    val density = LocalDensity.current
    val scaled = Density(density.density, appFontScale(density.fontScale, fontScale))
    CompositionLocalProvider(
        LocalDensity provides scaled,
        LocalAppDensity provides scaled,
        LocalHighContrast provides highContrast
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography
        ) {
            if (highContrast) StrongStates(content) else content()
        }
    }
}

/**
 * High contrast (#213): pressed, focused and dragged states twice as strong as Material's,
 * so every tappable element shows clearly that it is pressed or has the keyboard focus.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StrongStates(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalRippleConfiguration provides RippleConfiguration(rippleAlpha = HighContrastStates)) {
        content()
    }
}

/** State-layer opacities in high contrast (Material: pressed 0.10, focused 0.10, dragged 0.16, hovered 0.08). */
internal val HighContrastStates = RippleAlpha(
    draggedAlpha = 0.32f,
    focusedAlpha = 0.24f,
    hoveredAlpha = 0.16f,
    pressedAlpha = 0.24f
)