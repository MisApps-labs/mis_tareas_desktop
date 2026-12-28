// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.util

import com.ferlagod.mistareas.data.pref.AppSettings
import com.ferlagod.mistareas.i18n.Strings
import java.util.Locale

enum class AppLanguage(val tag: String, val nativeName: String) {
    SYSTEM("", ""),
    SPANISH("es", "Español"),
    ENGLISH("en", "English"),
    FRENCH("fr", "Français"),
    GERMAN("de", "Deutsch"),
    ITALIAN("it", "Italiano");

    companion object {
        fun fromTag(tag: String?): AppLanguage {
            if (tag.isNullOrBlank()) return SYSTEM
            val language = Locale.forLanguageTag(tag).language
            return entries.firstOrNull { it != SYSTEM && it.tag == language } ?: SYSTEM
        }
    }
}

object LanguageManager {
    private const val KEY_LANGUAGE = "app_language"
    private val systemLocale: Locale = Locale.getDefault()

    fun current(): AppLanguage = AppLanguage.fromTag(AppSettings.store.getString(KEY_LANGUAGE))

    fun apply() = Strings.applyLocale(localeFor(current()))

    fun set(language: AppLanguage) {
        AppSettings.store.edit { putString(KEY_LANGUAGE, language.tag) }
        Strings.applyLocale(localeFor(language))
    }

    private fun localeFor(language: AppLanguage): Locale =
        if (language == AppLanguage.SYSTEM) systemLocale else Locale.forLanguageTag(language.tag)
}
