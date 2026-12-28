// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.platform

import java.io.File
import java.io.RandomAccessFile
import java.nio.channels.FileChannel
import java.nio.channels.FileLock

object SingleInstance {
    private var channel: FileChannel? = null
    private var lock: FileLock? = null

    @Synchronized
    fun acquire(dir: File = AppDirs.dataDir): Boolean {
        if (lock != null) return true
        return try {
            dir.mkdirs()
            val ch = RandomAccessFile(File(dir, "instance.lock"), "rw").channel
            val l = ch.tryLock()
            if (l == null) {
                ch.close()
                false
            } else {
                channel = ch
                lock = l
                true
            }
        } catch (e: Exception) {
            Log.w("SingleInstance", "No se pudo comprobar si la app ya está abierta", e)
            true
        }
    }

    @Synchronized
    fun release() {
        runCatching { lock?.release() }
        runCatching { channel?.close() }
        lock = null
        channel = null
    }
}
