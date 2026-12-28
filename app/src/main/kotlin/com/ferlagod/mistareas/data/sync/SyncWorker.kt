// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.data.sync

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Sincronización periódica y reintentos en segundo plano (sustituye a WorkManager).
 */
object SyncWorker {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var periodicJob: Job? = null
    private var retryJob: Job? = null

    private val PERIOD = 30.minutes
    private val FIRST_RETRY = 2.minutes
    private val ONLINE_FIRST_RETRY = 30.seconds
    private val ONLINE_MAX_RETRY = 5.minutes

    @Synchronized
    fun schedulePeriodic() {
        if (periodicJob?.isActive == true) return
        periodicJob = scope.launch {
            delay(PERIOD)
            var retry = FIRST_RETRY
            while (isActive) {
                val error = SyncRepository.getInstance().synchronize().exceptionOrNull()?.toSyncError()
                val permanent = error != null && !isRetryable(error)
                if (error == null || permanent) {
                    retry = FIRST_RETRY
                    delay(PERIOD)
                } else {
                    delay(retry)
                    retry = (retry * 2).coerceAtMost(PERIOD)
                }
            }
        }
    }

    @Synchronized
    fun enqueueRetry() {
        if (retryJob?.isActive == true) return
        retryJob = scope.launch {
            var wait = ONLINE_FIRST_RETRY
            while (isActive) {
                delay(wait)
                val result = SyncRepository.getInstance().synchronize()
                val error = result.exceptionOrNull()?.toSyncError()
                if (error == null || !isRetryable(error)) break
                wait = (wait * 2).coerceAtMost(ONLINE_MAX_RETRY)
            }
        }
    }

    @Synchronized
    fun cancelAll() {
        periodicJob?.cancel()
        periodicJob = null
        retryJob?.cancel()
        retryJob = null
    }

    fun isRetryable(error: SyncError): Boolean =
        error == SyncError.NETWORK || error == SyncError.SERVER
}
