// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.reminders

import com.ferlagod.mistareas.R
import com.ferlagod.mistareas.data.local.AppDatabase
import com.ferlagod.mistareas.data.local.TaskEntity
import com.ferlagod.mistareas.data.pref.AppSettings
import com.ferlagod.mistareas.i18n.Strings
import com.ferlagod.mistareas.platform.AppDirs
import com.ferlagod.mistareas.platform.DesktopNotifications
import com.ferlagod.mistareas.platform.PropertiesStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Programador de recordatorios y resumen diario para escritorio.
 */
object Reminders {

    private const val KEY_FIRED = "fired"
    private const val KEY_LAST_DIGEST_DAY = "last_digest_day"
    private const val MISSED_WINDOW_MS = 24 * 60 * 60 * 1000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val store by lazy { PropertiesStore(File(AppDirs.dataDir, "reminders.properties")) }

    private var watchJob: Job? = null
    private var timerJob: Job? = null
    private var digestJob: Job? = null
    private var started = false

    /** Cuándo avisa una tarea: su recordatorio o, si no tiene y está activado, su hora límite. */
    fun triggerAt(task: TaskEntity, notifyAtDue: Boolean, zone: ZoneId = ZoneId.systemDefault()): Long? {
        if (task.done || task.deleted) return null
        task.reminderAt?.let { return it }
        if (!notifyAtDue) return null
        val day = task.dueDay ?: return null
        val minutes = task.dueMinutes ?: return null
        val m = minutes.coerceIn(0, 24 * 60 - 1)
        return LocalDate.ofEpochDay(day).atTime(m / 60, m % 60).atZone(zone).toInstant().toEpochMilli()
    }

    private fun firedKey(taskId: String, at: Long) = "$taskId@${at / 60_000}"

    /**
     * Claves de avisos mostrados ("id@minuto") cuya tarea ya no está pendiente o ya no avisa a esa
     * hora. [current] son las tareas pendientes con su hora de aviso.
     */
    fun staleFired(fired: Set<String>, current: Map<String, Long?>): Set<String> = fired.filterTo(HashSet()) { key ->
        val at = current[key.substringBefore('@')]
        at == null || firedKey(key.substringBefore('@'), at) != key
    }

    @Synchronized
    fun start() {
        if (started) return
        started = true
        val db = AppDatabase.getInstance()
        val settings = AppSettings.getInstance().state

        watchJob = scope.launch {
            combine(
                db.taskDao().observeWithReminder(),
                settings.map { it.notifyAtDue to it.desktopNotifications }.distinctUntilChanged()
            ) { tasks, (notifyAtDue, enabled) -> Triple(tasks, notifyAtDue, enabled) }
                .collect { (tasks, notifyAtDue, enabled) ->
                    reschedule(db, tasks, notifyAtDue, enabled)
                }
        }

        digestJob = scope.launch {
            settings.map { Triple(it.dailyDigest, it.digestMinutes, it.desktopNotifications) }
                .distinctUntilChanged()
                .collect { (dailyDigest, digestMinutes, enabled) ->
                    scheduleDigestLoop(db, dailyDigest && enabled, digestMinutes)
                }
        }
    }

    @Synchronized
    fun stop() {
        watchJob?.cancel()
        timerJob?.cancel()
        digestJob?.cancel()
        digestLoopJob?.cancel()
        watchJob = null
        timerJob = null
        digestJob = null
        digestLoopJob = null
        started = false
    }

    fun sendTestNotification() {
        DesktopNotifications.show("Mis Tareas", Strings.get(R.string.test_notification_body))
    }

    private suspend fun reschedule(db: AppDatabase, tasks: List<TaskEntity>, notifyAtDue: Boolean, enabled: Boolean) {
        timerJob?.cancel()
        val now = System.currentTimeMillis()
        val currentMap = tasks.associate { it.id to triggerAt(it, notifyAtDue) }
        val firedBefore = store.getStringSet(KEY_FIRED)
        val stale = staleFired(firedBefore, currentMap)
        val fired = (firedBefore - stale).filterTo(HashSet()) { it.substringBefore('@') in currentMap }

        if (enabled) {
            // Recupera avisos perdidos de las últimas 24 h mientras la app estuvo cerrada.
            for (task in tasks) {
                val at = currentMap[task.id] ?: continue
                val key = firedKey(task.id, at)
                if (at <= now && now - at < MISSED_WINDOW_MS && key !in fired) {
                    val listName = db.listDao().get(task.listId)?.name ?: "Mis Tareas"
                    showTaskNotification(task, listName)
                    fired += key
                }
            }
        }
        store.edit { putStringSet(KEY_FIRED, fired) }
        if (!enabled) return

        val nextEntry = tasks.mapNotNull { task ->
            val at = currentMap[task.id] ?: return@mapNotNull null
            if (at > now && firedKey(task.id, at) !in fired) task to at else null
        }.minByOrNull { it.second } ?: return

        timerJob = scope.launch {
            val wait = (nextEntry.second - System.currentTimeMillis()).coerceAtLeast(0L)
            delay(wait)
            val fresh = db.taskDao().get(nextEntry.first.id) ?: return@launch
            val freshAt = triggerAt(fresh, AppSettings.getInstance().state.value.notifyAtDue) ?: return@launch
            if (Math.abs(freshAt - nextEntry.second) >= 60_000L) return@launch
            if (!AppSettings.getInstance().state.value.desktopNotifications) return@launch
            val listName = db.listDao().get(fresh.listId)?.name ?: "Mis Tareas"
            showTaskNotification(fresh, listName)
            val updatedFired = store.getStringSet(KEY_FIRED).toMutableSet()
            updatedFired.removeAll { it.substringBefore('@') == fresh.id }
            updatedFired += firedKey(fresh.id, freshAt)
            store.edit { putStringSet(KEY_FIRED, updatedFired) }
            // Programa el siguiente aviso.
            reschedule(db, db.taskDao().getWithReminder(), AppSettings.getInstance().state.value.notifyAtDue, true)
        }
    }

    private fun showTaskNotification(task: TaskEntity, listName: String) {
        val body = task.notes.lineSequence().firstOrNull { it.isNotBlank() }?.let { "$listName · $it" } ?: listName
        DesktopNotifications.show(task.title, body)
    }

    private var digestLoopJob: Job? = null

    private fun scheduleDigestLoop(db: AppDatabase, enabled: Boolean, digestMinutes: Int) {
        digestLoopJob?.cancel()
        if (!enabled) return
        digestLoopJob = scope.launch {
            while (isActive) {
                val zone = ZoneId.systemDefault()
                val now = LocalDateTime.now(zone)
                var next = now.toLocalDate().atStartOfDay().plusMinutes(digestMinutes.toLong())
                if (!next.isAfter(now)) {
                    // Si hoy aún no se envió el resumen y ya pasó la hora, se envía una vez.
                    val todayEpoch = now.toLocalDate().toEpochDay()
                    if (store.getLong(KEY_LAST_DIGEST_DAY, -1L) < todayEpoch) {
                        showDigest(db)
                        store.edit { putLong(KEY_LAST_DIGEST_DAY, todayEpoch) }
                    }
                    next = next.plusDays(1)
                }
                val delayMs = ChronoUnit.MILLIS.between(now, next).coerceAtLeast(1_000L)
                delay(delayMs)
                if (!isActive) break
                val todayEpoch = LocalDate.now(zone).toEpochDay()
                if (store.getLong(KEY_LAST_DIGEST_DAY, -1L) < todayEpoch) {
                    showDigest(db)
                    store.edit { putLong(KEY_LAST_DIGEST_DAY, todayEpoch) }
                }
            }
        }
    }

    private suspend fun showDigest(db: AppDatabase) {
        val today = LocalDate.now().toEpochDay()
        val tasks = db.taskDao().getDueUntil(today)
        if (tasks.isEmpty()) return
        val overdue = tasks.count { (it.task.dueDay ?: today) < today }
        val title = Strings.quantity(R.plurals.digest_title, tasks.size)
        val body = buildString {
            if (overdue > 0) append(Strings.quantity(R.plurals.digest_overdue, overdue)).append(" · ")
            append(tasks.take(3).joinToString(", ") { it.task.title })
            if (tasks.size > 3) append(" (+${tasks.size - 3})")
        }
        DesktopNotifications.show(title, body)
    }
}
