// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.data.sync

import com.ferlagod.mistareas.data.local.AppDatabase
import com.ferlagod.mistareas.data.local.withTransaction
import com.ferlagod.mistareas.data.pref.SyncAccount
import com.ferlagod.mistareas.data.pref.SyncMode
import com.ferlagod.mistareas.data.pref.SyncPreferences
import com.ferlagod.mistareas.data.remote.DavAuthException
import com.ferlagod.mistareas.data.remote.DavClient
import com.ferlagod.mistareas.data.remote.DavException
import com.ferlagod.mistareas.util.SafeLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean

interface SyncEngine {
    suspend fun sync()
}

enum class SyncError { AUTH, NETWORK, NOT_FOUND, INVALID_URL, HTTPS_REQUIRED, INVALID_FOLDER, SERVER, UNKNOWN }

sealed interface SyncState {
    data object Disabled : SyncState
    data object Idle : SyncState
    data object Syncing : SyncState
    data class Failed(val error: SyncError, val code: Int? = null) : SyncState
}

fun Throwable.toSyncError(): SyncError = when (this) {
    is DavAuthException -> SyncError.AUTH
    is ServiceNotFoundException -> SyncError.NOT_FOUND
    is InvalidUrlException -> SyncError.INVALID_URL
    is InvalidFolderException -> SyncError.INVALID_FOLDER
    is HttpsRequiredException -> SyncError.HTTPS_REQUIRED
    is DavException -> if (code == 404 || code == 409) SyncError.NOT_FOUND else SyncError.SERVER
    is javax.net.ssl.SSLException -> SyncError.NETWORK
    is IOException -> SyncError.NETWORK
    else -> SyncError.UNKNOWN
}

interface SyncTrigger {
    fun requestSync(delayMs: Long = 1500)
}

class SyncRepository private constructor() : SyncTrigger {

    private val db = AppDatabase.getInstance()
    private val prefs = SyncPreferences.getInstance()
    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pending: Job? = null
    private val queued = AtomicBoolean(false)

    private val _state = MutableStateFlow<SyncState>(if (prefs.account.value == null) SyncState.Disabled else SyncState.Idle)
    val state: StateFlow<SyncState> = _state.asStateFlow()

    val account: StateFlow<SyncAccount?> get() = prefs.account
    val lastSync: StateFlow<Long?> get() = prefs.lastSync

    private fun engineFor(account: SyncAccount): SyncEngine {
        val client = DavClient(account.username, account.password, listOf(account.endpoint, account.serverUrl))
        return when (account.mode) {
            SyncMode.CALDAV -> CalDavSyncEngine(db, client, account.endpoint)
            SyncMode.WEBDAV -> WebDavSyncEngine(db, client, account.endpoint)
            SyncMode.NONE -> error("No sync")
        }
    }

    suspend fun synchronize(onLocked: () -> Unit = {}): Result<Unit> = mutex.withLock {
        onLocked()
        val account = prefs.account.value ?: run {
            _state.value = SyncState.Disabled
            return Result.success(Unit)
        }
        _state.value = SyncState.Syncing
        try {
            engineFor(account).sync()
            prefs.setLastSync(System.currentTimeMillis())
            _state.value = SyncState.Idle
            Result.success(Unit)
        } catch (e: CancellationException) {
            _state.value = SyncState.Idle
            throw e
        } catch (e: Exception) {
            SafeLog.w(TAG, "Error de sincronización", e)
            _state.value = SyncState.Failed(e.toSyncError(), (e as? DavException)?.code)
            Result.failure(e)
        }
    }

    override fun requestSync(delayMs: Long) {
        if (prefs.account.value == null) return
        pending?.cancel()
        pending = scope.launch {
            delay(delayMs)
            if (!queued.compareAndSet(false, true)) return@launch
            withContext(NonCancellable) {
                val result = try {
                    synchronize(onLocked = { queued.set(false) })
                } finally {
                    queued.set(false)
                }
                val error = result.exceptionOrNull()?.toSyncError()
                if (error != null && SyncWorker.isRetryable(error)) SyncWorker.enqueueRetry()
            }
        }
    }

    /** Al cerrar la ventana, intenta terminar cualquier cambio pendiente sin bloquear más de [timeoutMs]. */
    suspend fun awaitPendingSync(timeoutMs: Long = 5000L) {
        if (prefs.account.value == null) return
        val hasPending = pending?.isActive == true
        pending?.cancel()
        pending = null
        if (hasPending || mutex.isLocked) {
            withTimeoutOrNull(timeoutMs) {
                synchronize()
            }
        }
    }

    suspend fun connect(mode: SyncMode, server: String, username: String, password: String, folder: String): Result<Unit> {
        val account = try {
            AccountConnector.connect(mode, server, username, password, folder)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SafeLog.w(TAG, "No se pudo conectar", e)
            return Result.failure(e)
        }
        mutex.withLock {
            val previous = prefs.account.value
            val sameTarget = previous != null && previous.mode == account.mode && previous.endpoint == account.endpoint &&
                previous.username == account.username
            if (!sameTarget) {
                resetRemoteState()
                removePlaceholderLists()
            }
            prefs.saveAccount(account)
            _state.value = SyncState.Idle
        }
        SyncWorker.schedulePeriodic()
        return synchronize()
    }

    suspend fun disconnect() = mutex.withLock {
        pending?.cancel()
        prefs.clearAccount()
        SyncWorker.cancelAll()
        resetRemoteState()
        _state.value = SyncState.Disabled
    }

    private suspend fun resetRemoteState() = db.withTransaction {
        val listDao = db.listDao()
        val taskDao = db.taskDao()
        for (list in listDao.getAll()) {
            if (list.deleted) {
                taskDao.hardDeleteForList(list.id)
                listDao.hardDelete(list.id)
                continue
            }
            listDao.upsert(SyncReconcile.detachedList(list))
            for (task in taskDao.getAllForList(list.id)) {
                if (task.deleted) taskDao.hardDelete(task.id)
                else taskDao.upsert(SyncReconcile.detachedTask(task))
            }
        }
    }

    private suspend fun removePlaceholderLists() = db.withTransaction {
        val lists = db.listDao().getAll()
        val allEmpty = lists.all { db.taskDao().getAllForList(it.id).isEmpty() }
        if (allEmpty) lists.forEach { db.listDao().hardDelete(it.id) }
    }

    companion object {
        private const val TAG = "SyncRepository"

        @Volatile
        private var INSTANCE: SyncRepository? = null

        fun getInstance(): SyncRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: SyncRepository().also { INSTANCE = it }
            }
    }
}
