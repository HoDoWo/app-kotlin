package com.hodowo.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

/*
 * The colour pairs the screens really draw (#228), for the WCAG AA contrast audit.
 *
 * Each pair is a foreground and the background it sits on, with any transparency already
 * composited, as the user sees it. Text needs 4.5:1; icons, borders and other parts of a
 * control that identify it need 3:1 (WCAG 1.4.3 and 1.4.11). ContrastAuditTest checks every
 * pair in the four schemes and through every colour filter, and keeps docs/contrast-audit.md
 * up to date. TintSafety caps the colour tint so these pairs keep AA.
 *
 * When a screen draws a new colour combination, add it here.
 */

internal enum class ContrastKind(val minimum: Float, val label: String) {
    TEXT(4.5f, "Text"),
    NON_TEXT(3f, "UI")
}

internal data class ContrastPair(
    val name: String,
    val foreground: Color,
    val background: Color,
    val kind: ContrastKind = ContrastKind.TEXT
)

internal object ContrastPairs {

    /** Photos and the camera can be any colour: overlay pairs are checked on both extremes. */
    private val PHOTO_EXTREMES = listOf("white" to Color.White, "black" to Color.Black)

    private const val PILL_TINT = 0.12f
    private const val BADGE_TINT = 0.1f
    private const val OFF_PEAK_PILL_TINT = 0.15f
    private const val OEM_TAG_ALPHA = 0.85f

    /** Every pair for a scheme: [dark] and [highContrast] as chosen in Settings. */
    fun forScheme(dark: Boolean, highContrast: Boolean): List<ContrastPair> {
        val s = colorSchemeFor(dark, highContrast)
        val e = extendedPalette(dark, highContrast)
        return text(s, e) + pills(s, e) + fixed(s, dark) + overlays(s) + nonText(s, e)
    }

    private fun text(s: ColorScheme, e: ExtendedPalette) = listOf(
        ContrastPair("Body text on the screen (onSurface / surface)", s.onSurface, s.surface),
        ContrastPair("Body text on a card (onSurface / surfaceContainerLowest)", s.onSurface, s.surfaceContainerLowest),
        ContrastPair("Secondary text, timestamps (onSurfaceVariant / surface)", s.onSurfaceVariant, s.surface),
        ContrastPair("Secondary text on a card (onSurfaceVariant / surfaceContainerLowest)", s.onSurfaceVariant, s.surfaceContainerLowest),
        ContrastPair("Secondary text on the darkest container (onSurfaceVariant / surfaceContainerHighest)", s.onSurfaceVariant, s.surfaceContainerHighest),
        ContrastPair("Search hint, old price, section header (outline / surfaceContainer)", s.outline, s.surfaceContainer),
        ContrastPair("Search hint on the search field (outline / surfaceContainerLow)", s.outline, s.surfaceContainerLow),
        ContrastPair("Price and links (primary / surfaceContainerLowest)", s.primary, s.surfaceContainerLowest),
        ContrastPair("Links on a raised container (primary / surfaceContainerHigh)", s.primary, s.surfaceContainerHigh),
        ContrastPair("Order details (secondary / surfaceContainerLowest)", s.secondary, s.surfaceContainerLowest),
        ContrastPair("Warning text (tertiary / surfaceContainerLowest)", s.tertiary, s.surfaceContainerLowest),
        ContrastPair("Error message (error / surfaceContainerLowest)", s.error, s.surfaceContainerLowest),
        ContrastPair("Success message (success / surfaceContainerLowest)", e.success, s.surfaceContainerLowest),
        ContrastPair("Their message bubble (onSurface / surfaceContainerLow)", s.onSurface, s.surfaceContainerLow),
        ContrastPair("My message bubble (onPrimary / primary)", s.onPrimary, s.primary),
        ContrastPair("Filled button (onPrimary / primary)", s.onPrimary, s.primary),
        ContrastPair("AI avatar, tonal button (onPrimaryContainer / primaryContainer)", s.onPrimaryContainer, s.primaryContainer),
        ContrastPair("Chip (onSecondaryContainer / secondaryContainer)", s.onSecondaryContainer, s.secondaryContainer),
        ContrastPair("Tertiary container (onTertiaryContainer / tertiaryContainer)", s.onTertiaryContainer, s.tertiaryContainer),
        ContrastPair("Error banner (onErrorContainer / errorContainer)", s.onErrorContainer, s.errorContainer),
        ContrastPair("Error button (onError / error)", s.onError, s.error),
        ContrastPair("Snackbar (inverseOnSurface / inverseSurface)", s.inverseOnSurface, s.inverseSurface),
        ContrastPair("Recommended badge, selected row (primary / primaryFixed)", s.primary, e.primaryFixed),
        ContrastPair("Selected row text (onSurface / primaryFixed)", s.onSurface, e.primaryFixed),
        ContrastPair("Factory-box badge, published button (secondary / secondaryFixed)", s.secondary, e.secondaryFixed)
    )

    /**
     * Status pills on a light wash of their colour, over a card. Listing pills keep coloured
     * text; the part-fit and off-peak pills use neutral text with a coloured icon or bars,
     * because green or red text on its own wash drops below AA through the colour filters.
     */
    private fun pills(s: ColorScheme, e: ExtendedPalette): List<ContrastPair> {
        fun wash(colour: Color, tint: Float) = colour.copy(alpha = tint).compositeOver(s.surfaceContainerLowest)
        fun icon(name: String, colour: Color) =
            ContrastPair(name, colour, wash(colour, PILL_TINT), ContrastKind.NON_TEXT)
        return listOf(
            ContrastPair("Listing status pill, active (primary on 12% primary)", s.primary, wash(s.primary, PILL_TINT)),
            ContrastPair("Listing status pill, sold (secondary on 12% secondary)", s.secondary, wash(s.secondary, PILL_TINT)),
            ContrastPair("Manuals badge, own appliance (primary on 10% primary)", s.primary, wash(s.primary, BADGE_TINT)),
            ContrastPair("Manuals badge, other appliance (secondary on 10% secondary)", s.secondary, wash(s.secondary, BADGE_TINT)),
            ContrastPair("Part fits pill text (onSurface on 12% success)", s.onSurface, wash(e.success, PILL_TINT)),
            ContrastPair("Part does not fit pill text (onSurface on 12% error)", s.onSurface, wash(s.error, PILL_TINT)),
            ContrastPair("Part fit unknown pill text (onSurface on 12% onSurfaceVariant)", s.onSurface, wash(s.onSurfaceVariant, PILL_TINT)),
            icon("Part fits icon (success on 12% success)", e.success),
            icon("Part does not fit icon (error on 12% error)", s.error),
            icon("Part fit unknown icon (onSurfaceVariant on 12% onSurfaceVariant)", s.onSurfaceVariant),
            ContrastPair("Off-peak pill, cheap (onSurface on 15% success)", s.onSurface, wash(e.success, OFF_PEAK_PILL_TINT)),
            ContrastPair("Off-peak pill, normal (onSurface on 15% tertiary)", s.onSurface, wash(s.tertiary, OFF_PEAK_PILL_TINT)),
            ContrastPair("Off-peak pill, expensive (onSurface on 15% error)", s.onSurface, wash(s.error, OFF_PEAK_PILL_TINT))
        )
    }

    /** Colours that are the same in every theme, and the sponsored strip (ProductSearchScreen). */
    private fun fixed(s: ColorScheme, dark: Boolean) = listOf(
        ContrastPair("Second-hand and pending tags (onTertiaryFixed / tertiaryFixed)", OnTertiaryFixed, TertiaryFixed),
        ContrastPair(
            "Sponsored strip label (light: tertiaryFixed / primary; dark: onPrimaryContainer / primaryContainer)",
            if (dark) s.onPrimaryContainer else TertiaryFixed,
            if (dark) s.primaryContainer else s.primary
        ),
        ContrastPair("Promoted ribbon label (tertiaryFixed / brandDeepContainer)", TertiaryFixed, BrandDeepContainer),
        ContrastPair("Promoted ribbon guarantee (onBrandDeep / brandDeepContainer)", OnBrandDeep, BrandDeepContainer),
        ContrastPair("Promoted ribbon centre (tertiaryFixed / brandDeep)", TertiaryFixed, BrandDeep),
        ContrastPair("Sign-in header text (onOverlay / overlayBrandLight)", OnOverlay, OverlayBrandLight),
        ContrastPair("Sign-in header text (onOverlay / overlayBrand)", OnOverlay, OverlayBrand)
    )

    /** Labels drawn over photos: worst case on a white and on a black picture. */
    private fun overlays(s: ColorScheme) = PHOTO_EXTREMES.flatMap { (photo, colour) ->
        listOf(
            ContrastPair("Label on the scrim, $photo photo (onOverlay / overlayScrim)", OnOverlay, OverlayScrim.compositeOver(colour)),
            ContrastPair(
                "OEM tag, $photo photo (inverseOnSurface / 85% inverseSurface)",
                s.inverseOnSurface,
                s.inverseSurface.copy(alpha = OEM_TAG_ALPHA).compositeOver(colour)
            )
        )
    }

    private fun nonText(s: ColorScheme, e: ExtendedPalette): List<ContrastPair> {
        fun ui(name: String, foreground: Color, background: Color) =
            ContrastPair(name, foreground, background, ContrastKind.NON_TEXT)
        return listOf(
            ui("Text field and chip border (outline / surface)", s.outline, s.surface),
            ui("Text field border on a card (outline / surfaceContainerLowest)", s.outline, s.surfaceContainerLowest),
            ui("Focused field, selected chip (primary / surface)", s.primary, s.surface),
            ui("Empty rating star (outline / surfaceContainerLowest)", s.outline, s.surfaceContainerLowest),
            ui("Filled rating star (rating / surfaceContainerLowest)", e.rating, s.surfaceContainerLowest),
            ui("Rating bar (rating / surfaceContainerHigh)", e.rating, s.surfaceContainerHigh),
            ui("Status icons (success / surfaceContainerLowest)", e.success, s.surfaceContainerLowest),
            ui("Status icons (error / surfaceContainerLowest)", s.error, s.surfaceContainerLowest)
        )
    }
}
