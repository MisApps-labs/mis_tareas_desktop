// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

class StringsTest {

    private fun keysIn(folder: String): Pair<Set<String>, Set<String>> {
        val stream = Strings::class.java.getResourceAsStream("/i18n/$folder/strings.xml")!!
        val doc = stream.use { DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(it) }
        val strings = (0 until doc.getElementsByTagName("string").length)
            .map { doc.getElementsByTagName("string").item(it).attributes.getNamedItem("name").nodeValue }
            .toSet()
        val plurals = (0 until doc.getElementsByTagName("plurals").length)
            .map { doc.getElementsByTagName("plurals").item(it).attributes.getNamedItem("name").nodeValue }
            .toSet()
        return strings to plurals
    }

    @Test
    fun allLocalesLoadAndCoverBaseKeys() {
        val (baseStrings, basePlurals) = keysIn("values")
        assertTrue(baseStrings.isNotEmpty())
        assertTrue(basePlurals.isNotEmpty())
        val original = Strings.locale
        try {
            for ((lang, folder) in listOf("es" to "values-es", "fr" to "values-fr", "de" to "values-de", "it" to "values-it")) {
                val (s, p) = keysIn(folder)
                val missing = (baseStrings - "app_name") - s
                assertTrue("Missing string keys in $folder: $missing", missing.isEmpty())
                val missingPlurals = basePlurals - p
                assertTrue("Missing plural keys in $folder: $missingPlurals", missingPlurals.isEmpty())
                Strings.applyLocale(Locale.forLanguageTag(lang))
                assertFalse(Strings.get("menu_file").isBlank())
                assertFalse(Strings.quantity("tasks_deleted", 1).isBlank())
                assertFalse(Strings.quantity("tasks_deleted", 3).isBlank())
            }
        } finally {
            Strings.applyLocale(original)
        }
    }

    @Test
    fun unescapeHandlesEscapesAndWhitespace() {
        assertEquals("a\nb", Strings.unescape("a\\nb"))
        assertEquals("it's ok", Strings.unescape("it\\'s   ok"))
        assertEquals("  spaced  ", Strings.unescape("\"  spaced  \""))
    }
}
