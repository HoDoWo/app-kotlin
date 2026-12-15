package com.hodowo.i18n

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element

/**
 * Every language the app offers (Italian, Spanish #233, Catalan #234) has every
 * English text, with the same placeholders, so no screen falls back to English
 * and no format call crashes. See docs/i18n.md.
 */
class TranslationsCompleteTest {

    @Test
    fun everyLanguageHasEveryText() {
        val problems = LANGUAGES.flatMap { lang ->
            STRING_FILES.flatMap { name ->
                val english = texts(File(RES_ROOT, "values/$name"))
                val translatedFile = File(RES_ROOT, "values-$lang/$name")
                if (!translatedFile.isFile) return@flatMap listOf("values-$lang/$name is missing")
                val translated = texts(translatedFile)
                english.mapNotNull { (key, text) ->
                    val other = translated[key]
                    when {
                        other == null -> "values-$lang/$name: missing $key"
                        placeholders(other) != placeholders(text) -> "values-$lang/$name: placeholders differ in $key"
                        else -> null
                    }
                }
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    private fun texts(file: File): Map<String, String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val result = mutableMapOf<String, String>()
        val strings = doc.getElementsByTagName("string")
        for (i in 0 until strings.length) {
            val e = strings.item(i) as Element
            if (e.getAttribute("translatable") == "false") continue
            result[e.getAttribute("name")] = e.textContent
        }
        val plurals = doc.getElementsByTagName("plurals")
        for (i in 0 until plurals.length) {
            val e = plurals.item(i) as Element
            val items = e.getElementsByTagName("item")
            for (j in 0 until items.length) {
                val item = items.item(j) as Element
                if (item.getAttribute("quantity") == "other") {
                    result[e.getAttribute("name") + "#other"] = item.textContent
                }
            }
        }
        return result
    }

    private fun placeholders(text: String): List<String> =
        PLACEHOLDER.findAll(text).map { it.value }.sorted().toList()

    private companion object {
        const val RES_ROOT = "src/main/res"
        val LANGUAGES = listOf("it", "es", "ca")
        val STRING_FILES = listOf(
            "strings.xml",
            "strings_ar.xml",
            "strings_core.xml",
            "strings_energy.xml",
            "strings_market.xml",
            "strings_settings.xml",
            "strings_shipping.xml",
            "strings_notifications.xml",
        )
        val PLACEHOLDER = Regex("%(\\d+\\$)?[sd]")
    }
}
