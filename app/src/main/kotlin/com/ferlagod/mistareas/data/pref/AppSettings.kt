// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.data.pref

import com.ferlagod.mistareas.platform.AppDirs
import com.ferlagod.mistareas.platform.PropertiesStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppSettingsState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val amoled: Boolean = false,
    val smartInput: Boolean = true,
    val defaultListId: String? = null,
    val notifyAtDue: Boolean = true,
    val dailyDigest: Boolean = true,
    val digestMinutes: Int = 9 * 60,
    val desktopNotifications: Boolean = true,
    val checkUpdates: Boolean = true,
    val skippedUpdateVersion: String? = null
)

class AppSettings(val prefs: PropertiesStore = store) {

    private val _state = MutableStateFlow(read())
    val state: StateFlow<AppSettingsState> = _state.asStateFlow()

    private fun read() = AppSettingsState(
        themeMode = ThemeMode.entries.firstOrNull { it.name == prefs.getString(KEY_THEME, null) } ?: ThemeMode.SYSTEM,
        amoled = prefs.getBoolean(KEY_AMOLED, false),
        smartInput = prefs.getBoolean(KEY_SMART_INPUT, true),
        defaultListId = prefs.getString(KEY_DEFAULT_LIST, null),
        notifyAtDue = prefs.getBoolean(KEY_NOTIFY_AT_DUE, true),
        dailyDigest = prefs.getBoolean(KEY_DAILY_DIGEST, true),
        digestMinutes = prefs.getInt(KEY_DIGEST_MINUTES, 9 * 60).coerceIn(0, 24 * 60 - 1),
        desktopNotifications = prefs.getBoolean(KEY_DESKTOP_NOTIFICATIONS, true),
        checkUpdates = prefs.getBoolean(KEY_CHECK_UPDATES, true),
        skippedUpdateVersion = prefs.getString(KEY_SKIPPED_UPDATE, null)?.takeIf { it.isNotBlank() }
    )

    private fun update(block: PropertiesStore.Editor.() -> Unit) {
        prefs.edit(block)
        _state.value = read()
    }

    fun setThemeMode(mode: ThemeMode) = update { putString(KEY_THEME, mode.name) }
    fun setAmoled(enabled: Boolean) = update { putBoolean(KEY_AMOLED, enabled) }
    fun setSmartInput(enabled: Boolean) = update { putBoolean(KEY_SMART_INPUT, enabled) }
    fun setNotifyAtDue(enabled: Boolean) = update { putBoolean(KEY_NOTIFY_AT_DUE, enabled) }
    fun setDailyDigest(enabled: Boolean) = update { putBoolean(KEY_DAILY_DIGEST, enabled) }
    fun setDigestMinutes(minutes: Int) = update { putInt(KEY_DIGEST_MINUTES, minutes.coerceIn(0, 24 * 60 - 1)) }
    fun setDesktopNotifications(enabled: Boolean) = update { putBoolean(KEY_DESKTOP_NOTIFICATIONS, enabled) }
    fun setCheckUpdates(enabled: Boolean) = update { putBoolean(KEY_CHECK_UPDATES, enabled) }
    fun setSkippedUpdateVersion(version: String?) = update { putString(KEY_SKIPPED_UPDATE, version) }
    fun setDefaultListId(id: String?) = update { if (id == null) remove(KEY_DEFAULT_LIST) else putString(KEY_DEFAULT_LIST, id) }

    fun claimOnce(key: String): Boolean {
        if (prefs.getBoolean("once_$key", false)) return false
        prefs.edit { putBoolean("once_$key", true) }
        return true
    }

    fun claimStarterLists(): Boolean {
        if (prefs.getBoolean(KEY_STARTER_CREATED, false)) return false
        prefs.edit { putBoolean(KEY_STARTER_CREATED, true) }
        return true
    }

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_AMOLED = "amoled"
        private const val KEY_SMART_INPUT = "smart_input"
        private const val KEY_DEFAULT_LIST = "default_list"
        private const val KEY_NOTIFY_AT_DUE = "notify_at_due"
        private const val KEY_DAILY_DIGEST = "daily_digest"
        private const val KEY_DIGEST_MINUTES = "digest_minutes"
        private const val KEY_DESKTOP_NOTIFICATIONS = "desktop_notifications"
        private const val KEY_CHECK_UPDATES = "check_updates"
        private const val KEY_SKIPPED_UPDATE = "skipped_update_version"
        private const val KEY_STARTER_CREATED = "starter_lists_created"

        val store: PropertiesStore by lazy { PropertiesStore(File(AppDirs.dataDir, "settings.properties")) }

        @Volatile
        private var INSTANCE: AppSettings? = null

        fun getInstance(): AppSettings =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppSettings(store).also { INSTANCE = it }
            }
    }
}
