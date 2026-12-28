// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.platform

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object Log {
    private val time = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")

    private fun print(level: Char, tag: String, message: String, error: Throwable?) {
        System.err.println("${LocalDateTime.now().format(time)} $level/$tag: $message")
        error?.printStackTrace()
    }

    fun d(tag: String, message: String) {
        if (System.getProperty("mistareas.debug") != null) print('D', tag, message, null)
    }

    fun i(tag: String, message: String, error: Throwable? = null) = print('I', tag, message, error)
    fun w(tag: String, message: String, error: Throwable? = null) = print('W', tag, message, error)
    fun e(tag: String, message: String, error: Throwable? = null) = print('E', tag, message, error)
}
