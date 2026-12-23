package com.shivavashi.prana

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Every text of every module, in each language the app offers. */
class TranslationsTest {

    private val languages = listOf("hi", "te")

    private val english = File("..").canonicalFile.let { root ->
        root.walk()
            .onEnter { it.name != "build" && !it.name.startsWith(".") }
            .filter { it.name == "strings.xml" && it.parentFile?.name == "values" && "debug" !in it.path }
            .toList()
    }

    @Test
    fun everyTextIsTranslated() {
        assertTrue(english.size > 1, "No texts found")
        english.forEachTranslation { file, original, translated ->
            // The privacy policy is in English in every language.
            val expected = original.keys.filterNot { it.startsWith("privacy_") && it !in policyPageTexts }
            assertEquals(expected.toSet(), translated.keys, "$file")
        }
    }

    /** A text that loses a placeholder drops a number or a name from the screen. */
    @Test
    fun translationsKeepThePlaceholders() = english.forEachTranslation { file, original, translated ->
        translated.forEach { (name, text) ->
            assertEquals(placeholders(original.getValue(name)), placeholders(text), "$name in $file")
        }
    }

    private fun List<File>.forEachTranslation(
        check: (file: File, original: Map<String, String>, translated: Map<String, String>) -> Unit,
    ) = forEach { file ->
        languages.forEach { language ->
            val translation = file.parentFile!!.resolveSibling("values-$language").resolve(file.name)
            check(translation, texts(file), texts(translation))
        }
    }

    /** By name; a plural has one text for each quantity. */
    private fun texts(file: File): Map<String, String> {
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        val strings = root.elements("string").associate { it.getAttribute("name") to it.textContent }
        val plurals = root.elements("item").associate {
            "${(it.parentNode as Element).getAttribute("name")}#${it.getAttribute("quantity")}" to it.textContent
        }
        return strings + plurals
    }

    private fun Element.elements(tag: String): List<Element> =
        getElementsByTagName(tag).let { nodes -> List(nodes.length) { nodes.item(it) as Element } }

    private fun placeholders(text: String): Set<String> = Regex("""%\d\$[sd]""").findAll(text).map { it.value }.toSet()
}

private val policyPageTexts = setOf("privacy_updated", "privacy_read_online")
