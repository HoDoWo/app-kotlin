package com.hodowo.viewmodel

import kotlin.math.abs

/** Quick text sizes (#210), next to the slider (#216). */
enum class TextSizeOption(val scale: Float) {
    SMALL(0.85f),
    DEFAULT(1f),
    LARGE(1.15f),
    EXTRA_LARGE(1.3f)
}

private const val SCALE_TOLERANCE = 0.005f

/** The option a stored scale matches, or null for a custom value (shown as a percentage). */
fun textSizeOptionFor(scale: Float): TextSizeOption? =
    TextSizeOption.entries.firstOrNull { abs(it.scale - scale) < SCALE_TOLERANCE }

/** The stored scale as a percentage, e.g. 1.2 → 120. */
fun textSizePercent(scale: Float): Int = Math.round(scale * PERCENT)

private const val PERCENT = 100f

/** The text size slider (#216): 85 % to 200 % in 5 % steps. */
const val MIN_TEXT_SCALE = 0.85f
const val MAX_TEXT_SCALE = 2f
const val TEXT_SCALE_STEP = 0.05f

/** Positions between the ends of the slider (Compose counts only the inner ones). */
val TEXT_SCALE_SLIDER_STEPS: Int = Math.round((MAX_TEXT_SCALE - MIN_TEXT_SCALE) / TEXT_SCALE_STEP) - 1

/** The default size, for Reset. */
const val DEFAULT_TEXT_SCALE = 1f

/** [scale] on the nearest 5 % step, kept between 85 % and 200 %. */
fun snapTextScale(scale: Float): Float {
    if (!scale.isFinite()) return DEFAULT_TEXT_SCALE
    val steps = Math.round((scale.coerceIn(MIN_TEXT_SCALE, MAX_TEXT_SCALE) - MIN_TEXT_SCALE) / TEXT_SCALE_STEP)
    // Rounded to two decimals so 0.85 + 3 × 0.05 is stored as 1.0, not 0.99999.
    return Math.round((MIN_TEXT_SCALE + steps * TEXT_SCALE_STEP) * PERCENT) / PERCENT
}

/**
 * An app language: its BCP 47 tag ("" follows the system) and its name in itself,
 * which is how language lists are written so anyone can find their own.
 */
data class LanguageOption(val tag: String, val nativeName: String?)

val APP_LANGUAGES = listOf(
    LanguageOption("", null),
    LanguageOption("en", "English"),
    LanguageOption("it", "Italiano"),
    LanguageOption("es", "Español"),
    LanguageOption("ca", "Català")
)

/** The option for a stored tag; an unknown tag counts as the system language. */
fun languageOptionFor(tag: String): LanguageOption =
    APP_LANGUAGES.firstOrNull { it.tag == tag } ?: APP_LANGUAGES.first()
