// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.util

import com.ferlagod.mistareas.BuildConfig
import com.ferlagod.mistareas.data.remote.DavException
import com.ferlagod.mistareas.platform.Log

object SafeLog {
    fun w(tag: String, message: String, error: Throwable) {
        if (BuildConfig.DEBUG) Log.w(tag, message, error) else Log.w(tag, "$message: ${summary(error)}")
    }

    fun i(tag: String, message: String, error: Throwable) {
        if (BuildConfig.DEBUG) Log.i(tag, message, error) else Log.i(tag, "$message: ${summary(error)}")
    }

    fun summary(error: Throwable): String =
        error::class.java.simpleName + ((error as? DavException)?.code?.let { " ($it)" } ?: "")
}
