// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.platform

import com.ferlagod.mistareas.data.pref.SyncAccount
import com.ferlagod.mistareas.data.pref.SyncMode
import com.ferlagod.mistareas.data.pref.SyncPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class StoresTest {

    @Test
    fun propertiesStorePersistsPrimitivesAndSets() {
        val dir = Files.createTempDirectory("mt-props").toFile()
        try {
            val file = dir.resolve("settings.properties")
            val store = PropertiesStore(file)
            store.edit {
                putString("k", "hola")
                putBoolean("b", true)
                putInt("i", 42)
                putLong("l", 123456789L)
                putStringSet("s", setOf("a@1", "b@2"))
            }
            val reloaded = PropertiesStore(file)
            assertEquals("hola", reloaded.getString("k"))
            assertTrue(reloaded.getBoolean("b", false))
            assertEquals(42, reloaded.getInt("i", 0))
            assertEquals(123456789L, reloaded.getLong("l", 0L))
            assertEquals(setOf("a@1", "b@2"), reloaded.getStringSet("s"))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun secureStoreEncryptsSyncCredentials() {
        val dir = Files.createTempDirectory("mt-sec").toFile()
        try {
            val prefs = SyncPreferences(SecureStore(dir, useKeyring = false))
            val account = SyncAccount(
                mode = SyncMode.CALDAV,
                serverUrl = "https://cloud.example",
                username = "ana",
                password = "super-secret-app-password",
                folder = "",
                endpoint = "https://cloud.example/remote.php/dav/calendars/ana/"
            )
            prefs.saveAccount(account)
            val raw = dir.resolve("secure.dat").readBytes().toString(Charsets.ISO_8859_1)
            assertTrue(!raw.contains("super-secret-app-password"))

            val reloaded = SyncPreferences(SecureStore(dir, useKeyring = false))
            assertEquals(account, reloaded.account.value)
            reloaded.clearAccount()
            assertNull(reloaded.account.value)
        } finally {
            dir.deleteRecursively()
        }
    }
}
