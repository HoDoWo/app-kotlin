package com.hodowo.i18n

import com.hodowo.data.SUPPORTED_LANGUAGE_TAGS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Right-to-left safety (#238). In Arabic or Hebrew, and in the ar-XB pseudolocale, Compose
 * mirrors start/end layouts by itself. These patterns would break that:
 *
 * - directional icons that do not mirror (a back arrow pointing the wrong way): use the
 *   `Icons.AutoMirrored` version (`KeyboardArrowRight` for a chevron);
 * - absolute left/right layout (`padding(left =)`, `absolutePadding`, `absoluteOffset`,
 *   `AbsoluteAlignment`, `Arrangement.Absolute`, `TextAlign.Left/Right`): use start/end.
 *
 * Check it on a phone with the pseudolocales of the debug build; see docs/i18n.md.
 */
class RtlLayoutTest {

    @Test
    fun directionalIconsMirrorInRightToLeft() {
        val problems = sources().flatMap { (path, lines) ->
            lines.mapIndexedNotNull { index, line ->
                DIRECTIONAL_ICON.find(line)?.let { "$path:${index + 1}: ${it.value} -> Icons.AutoMirrored.Filled.*" }
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun layoutsUseStartAndEndNotLeftAndRight() {
        val problems = sources().flatMap { (path, lines) ->
            lines.mapIndexedNotNull { index, line ->
                ABSOLUTE_LAYOUT.find(line)?.let { "$path:${index + 1}: ${it.value} -> start/end" }
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun theDebugBuildOffersThePseudolocales() {
        val debug = File(RES, "../../debug/res/xml/locales_config.xml").readText()
        val main = File(RES, "xml/locales_config.xml").readText()

        assertTrue("en-XA missing", "\"en-XA\"" in debug)
        assertTrue("ar-XB missing", "\"ar-XB\"" in debug)
        // The debug list is the real languages plus the pseudolocales: a new language goes in both.
        assertEquals(SUPPORTED_LANGUAGE_TAGS, LOCALE.findAll(main).map { it.groupValues[1] }.toList())
        assertEquals(
            SUPPORTED_LANGUAGE_TAGS + listOf("en-XA", "ar-XB"),
            LOCALE.findAll(debug).map { it.groupValues[1] }.toList()
        )
        assertTrue(
            "the debug build must enable pseudolocales",
            File("build.gradle.kts").readText().contains("isPseudoLocalesEnabled = true")
        )
    }

    private fun sources(): List<Pair<String, List<String>>> =
        File(SOURCE_ROOT).walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .map { it.path to it.readLines() }
            .toList()
            .also { assertTrue("no sources found in $SOURCE_ROOT", it.isNotEmpty()) }

    private companion object {
        const val SOURCE_ROOT = "src/main/java/com/hodowo/ui"
        const val RES = "src/main/res"
        val LOCALE = Regex("""android:name="([^"]+)"""")
        val DIRECTIONAL_ICON = Regex(
            """Icons\.(Default|Filled|Outlined|Rounded|Sharp|TwoTone)\.(ArrowBack|ArrowForward|ArrowBackIos|""" +
                """ArrowForwardIos|ArrowLeft|ArrowRight|KeyboardArrowLeft|KeyboardArrowRight|ChevronLeft|""" +
                """ChevronRight|NavigateBefore|NavigateNext|Send|Logout|Login|ExitToApp|List|ReceiptLong|""" +
                """MenuBook|Assignment|TrendingUp|TrendingDown|Undo|Redo|Reply|KeyboardBackspace)\b"""
        )
        val ABSOLUTE_LAYOUT = Regex(
            """padding\([^)]*\b(left|right)\s*=|absolutePadding|absoluteOffset|AbsoluteAlignment|""" +
                """Arrangement\.Absolute|TextAlign\.(Left|Right)\b"""
        )
    }
}
