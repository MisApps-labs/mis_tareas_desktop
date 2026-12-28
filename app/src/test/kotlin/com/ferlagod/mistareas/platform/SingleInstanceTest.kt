// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.platform

import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.file.Files

class SingleInstanceTest {
    @Test
    fun acquireAndReleaseLock() {
        val dir = Files.createTempDirectory("mt-lock").toFile()
        try {
            assertTrue(SingleInstance.acquire(dir))
            assertTrue(dir.resolve("instance.lock").exists())
            SingleInstance.release()
            assertTrue(SingleInstance.acquire(dir))
            SingleInstance.release()
        } finally {
            dir.deleteRecursively()
        }
    }
}
