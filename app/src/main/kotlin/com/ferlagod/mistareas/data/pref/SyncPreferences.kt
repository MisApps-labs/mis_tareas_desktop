// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.data.pref

import com.ferlagod.mistareas.platform.AppDirs
import com.ferlagod.mistareas.platform.SecureStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SyncMode {
    NONE,
    CALDAV,
    WEBDAV
}

data class SyncAccount(
    val mode: SyncMode,
    val serverUrl: String,
    val username: String,
    val password: String,
    val folder: String,
    val endpoint: String
) {
    override fun toString(): String =
        "SyncAccount(mode=$mode, serverUrl=$serverUrl, username=$username, password=***, folder=$folder, endpoint=$endpoint)"

    fun summary() = SyncAccountSummary(mode, serverUrl, username, folder)
}

data class SyncAccountSummary(
    val mode: SyncMode,
    val serverUrl: String,
    val username: String,
    val folder: String
)

class SyncPreferences(private val store: SecureStore = SecureStore(AppDirs.dataDir)) {

    private val _account = MutableStateFlow(readAccount())
    val account: StateFlow<SyncAccount?> = _account.asStateFlow()

    private val _lastSync = MutableStateFlow(store.getLong(KEY_LAST_SYNC, 0L).takeIf { it > 0 })
    val lastSync: StateFlow<Long?> = _lastSync.asStateFlow()

    private fun readAccount(): SyncAccount? {
        val mode = SyncMode.entries.firstOrNull { it.name == store.getString(KEY_MODE) } ?: return null
        if (mode == SyncMode.NONE) return null
        return SyncAccount(
            mode = mode,
            serverUrl = store.getString(KEY_SERVER) ?: return null,
            username = store.getString(KEY_USER) ?: return null,
            password = store.getString(KEY_PASSWORD) ?: return null,
            folder = store.getString(KEY_FOLDER) ?: DEFAULT_FOLDER,
            endpoint = store.getString(KEY_ENDPOINT) ?: return null
        )
    }

    fun saveAccount(account: SyncAccount) {
        store.edit {
            put(KEY_MODE, account.mode.name)
            put(KEY_SERVER, account.serverUrl)
            put(KEY_USER, account.username)
            put(KEY_PASSWORD, account.password)
            put(KEY_FOLDER, account.folder)
            put(KEY_ENDPOINT, account.endpoint)
            remove(KEY_LAST_SYNC)
        }
        _account.value = readAccount()
        _lastSync.value = null
    }

    fun clearAccount() {
        store.edit {
            remove(KEY_MODE); remove(KEY_SERVER); remove(KEY_USER); remove(KEY_PASSWORD)
            remove(KEY_FOLDER); remove(KEY_ENDPOINT); remove(KEY_LAST_SYNC)
        }
        _account.value = null
        _lastSync.value = null
    }

    fun setLastSync(timestamp: Long) {
        store.edit { put(KEY_LAST_SYNC, timestamp.toString()) }
        _lastSync.value = timestamp
    }

    companion object {
        private const val KEY_MODE = "mode"
        private const val KEY_SERVER = "server_url"
        private const val KEY_USER = "username"
        private const val KEY_PASSWORD = "app_password"
        private const val KEY_FOLDER = "folder"
        private const val KEY_ENDPOINT = "endpoint"
        private const val KEY_LAST_SYNC = "last_sync"
        const val DEFAULT_FOLDER = "MisTareas"

        @Volatile
        private var INSTANCE: SyncPreferences? = null

        fun getInstance(): SyncPreferences =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: SyncPreferences().also { INSTANCE = it }
            }
    }
}
