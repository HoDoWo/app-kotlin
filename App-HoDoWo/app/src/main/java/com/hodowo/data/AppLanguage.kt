package com.hodowo.data

import java.util.Locale

/** The languages the app is translated into (#169); "" means the system language. */
val SUPPORTED_LANGUAGE_TAGS = listOf("en", "it", "es", "ca")

/**
 * The app language for a locale list as Android reports it ("it-IT,en" or ""): the
 * first locale if the app supports its language, else "" (the system language).
 */
fun appLanguageTag(locales: String): String {
    val language = locales.substringBefore(',').substringBefore('-').substringBefore('_').trim().lowercase()
    return language.takeIf { it in SUPPORTED_LANGUAGE_TAGS }.orEmpty()
}

/**
 * Where the per-app language lives, as BCP 47 tags ("it", "" for the system language).
 * An interface so the logic of [AppLanguage] is tested without Android.
 */
interface AppLocales {
    fun get(): String
    fun set(tags: String)
}

/** The per-app language (#235). */
object AppLanguage {

    /** Where the language is kept; tests replace it. */
    var locales: AppLocales = AppCompatLocales

    /** Shows the app in [tag] ("" follows the system language). */
    fun apply(tag: String) {
        // Setting the same language again would recreate the activity for nothing.
        if (locales.get() != tag) locales.set(tag)
    }

    /** The language the app shows now, also when chosen in the system settings. */
    fun current(): String = appLanguageTag(locales.get())
}

/**
 * The language the app shows, sent to the backend so the AI answers in it (#237): the
 * language chosen in Settings, else the system language when the app is translated into
 * it, else English (the app falls back to English too).
 */
fun requestLanguage(
    chosen: String = runCatching { AppLanguage.current() }.getOrDefault(""),
    system: Locale = Locale.getDefault(),
): String = chosen.ifEmpty { appLanguageTag(system.toLanguageTag()) }.ifEmpty { "en" }
