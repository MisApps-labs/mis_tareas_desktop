// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.platform

import java.io.File

enum class Os {
    MAC, WINDOWS, LINUX;

    companion object {
        val current: Os by lazy {
            val name = System.getProperty("os.name").orEmpty().lowercase()
            when {
                name.contains("mac") || name.contains("darwin") -> MAC
                name.contains("win") -> WINDOWS
                else -> LINUX
            }
        }
    }
}

/**
 * Carpetas de la app según las convenciones de cada sistema:
 * - macOS: `~/Library/Application Support/Mis Tareas`
 * - Windows: `%APPDATA%\Mis Tareas`
 * - Linux: `$XDG_DATA_HOME/mis-tareas` (por defecto `~/.local/share/mis-tareas`)
 *
 * Se puede forzar otra carpeta con `-Dmistareas.dataDir=…` o `MISTAREAS_DATA_DIR`.
 */
object AppDirs {
    private val home: File get() = File(System.getProperty("user.home"))

    val dataDir: File by lazy {
        val override = System.getProperty("mistareas.dataDir") ?: System.getenv("MISTAREAS_DATA_DIR")
        val dir = when {
            !override.isNullOrBlank() -> File(override)
            Os.current == Os.MAC -> File(home, "Library/Application Support/Mis Tareas")
            Os.current == Os.WINDOWS -> File(System.getenv("APPDATA")?.takeIf { it.isNotBlank() } ?: home.path, "Mis Tareas")
            else -> File(System.getenv("XDG_DATA_HOME")?.takeIf { it.isNotBlank() } ?: File(home, ".local/share").path, "mis-tareas")
        }
        dir.apply { mkdirs() }
    }

    val databaseFile: File get() = File(dataDir, "mistareas.db")
}
