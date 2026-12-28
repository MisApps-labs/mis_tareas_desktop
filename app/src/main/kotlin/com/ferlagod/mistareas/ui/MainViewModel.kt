// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ferlagod.mistareas.BuildConfig
import com.ferlagod.mistareas.R
import com.ferlagod.mistareas.data.TaskRepository
import com.ferlagod.mistareas.data.local.ListSummary
import com.ferlagod.mistareas.data.local.SortMode
import com.ferlagod.mistareas.data.local.TaskEntity
import com.ferlagod.mistareas.data.local.TaskListEntity
import com.ferlagod.mistareas.data.local.TaskWithList
import com.ferlagod.mistareas.data.model.ListColor
import com.ferlagod.mistareas.data.pref.AppSettings
import com.ferlagod.mistareas.data.pref.SyncAccountSummary
import com.ferlagod.mistareas.data.pref.SyncMode
import com.ferlagod.mistareas.data.pref.ThemeMode
import com.ferlagod.mistareas.data.remote.DavException
import com.ferlagod.mistareas.data.sync.SharingService
import com.ferlagod.mistareas.data.sync.SharingUnavailable
import com.ferlagod.mistareas.data.sync.SyncError
import com.ferlagod.mistareas.data.sync.SyncRepository
import com.ferlagod.mistareas.data.sync.toSyncError
import com.ferlagod.mistareas.data.update.ReleaseInfo
import com.ferlagod.mistareas.data.update.UpdateChecker
import com.ferlagod.mistareas.domain.QuickAddParser
import com.ferlagod.mistareas.domain.ShopCategory
import com.ferlagod.mistareas.i18n.Strings
import com.ferlagod.mistareas.platform.Clipboard
import com.ferlagod.mistareas.reminders.Reminders
import com.ferlagod.mistareas.ui.components.labelKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.CopyOnWriteArrayList

enum class SmartView { TODAY, IMPORTANT }

sealed interface UiEvent {
    data class TasksDeleted(val tasks: List<TaskEntity>) : UiEvent
    data class Message(val text: String) : UiEvent
    data class NextOccurrence(val previous: TaskEntity, val due: LocalDate?) : UiEvent
}

data class SharedText(val lines: List<String>)

sealed interface PendingAction {
    data object NewTask : PendingAction
    data object NewList : PendingAction
    data object Settings : PendingAction
    data object FocusSearch : PendingAction
    data class OpenSmart(val view: SmartView) : PendingAction
}

class MainViewModel : ViewModel() {

    private val repo = TaskRepository.getInstance()
    private val sync = SyncRepository.getInstance()
    private val appSettings = AppSettings.getInstance()
    private val sharing = SharingService.getInstance()

    val settings = appSettings.state
    val syncState = sync.state
    val account: StateFlow<SyncAccountSummary?> = sync.account
        .map { it?.summary() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, sync.account.value?.summary())
    val lastSync = sync.lastSync

    private val _today = MutableStateFlow(LocalDate.now())
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    val summaries: StateFlow<List<ListSummary>> = repo.observeSummaries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lists: StateFlow<List<TaskListEntity>> = repo.observeLists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val todayTasks: StateFlow<List<TaskWithList>> = _today.flatMapLatest { repo.observeToday(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val importantTasks: StateFlow<List<TaskWithList>> = repo.observeImportant()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    val pendingShare = MutableStateFlow<SharedText?>(null)
    val pendingAction = MutableStateFlow<PendingAction?>(null)

    private val _availableUpdate = MutableStateFlow<ReleaseInfo?>(null)
    val availableUpdate: StateFlow<ReleaseInfo?> = _availableUpdate.asStateFlow()

    private val _checkingUpdates = MutableStateFlow(false)
    val checkingUpdates: StateFlow<Boolean> = _checkingUpdates.asStateFlow()

    val categoryOverrides: StateFlow<Map<String, ShopCategory>> = repo.observeCategoryOverrides()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val allTags: StateFlow<List<String>> = repo.observeAllTags()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val pendingWrites = CopyOnWriteArrayList<Job>()

    init {
        if (appSettings.claimOnce("shopping_sections_default")) {
            launchWrite { repo.applyShoppingSectionsDefault() }
        }
        if (sync.account.value == null && appSettings.claimStarterLists()) {
            launchWrite {
                repo.ensureStarterLists(
                    Strings.get(R.string.starter_list_shopping),
                    Strings.get(R.string.starter_list_tasks)
                )
            }
        }
        if (settings.value.checkUpdates) {
            checkForUpdates(manual = false)
        }
    }

    private fun launchWrite(block: suspend () -> Unit): Job {
        val job = viewModelScope.launch { block() }
        pendingWrites.add(job)
        job.invokeOnCompletion { pendingWrites.remove(job) }
        return job
    }

    suspend fun awaitPendingWrites() {
        pendingWrites.toList().joinAll()
        sync.awaitPendingSync(timeoutMs = 5000L)
    }

    fun consumeAction() {
        pendingAction.value = null
    }

    fun onAppForeground() {
        refreshToday()
        sync.requestSync(delayMs = 0)
    }

    fun refreshToday() {
        _today.value = LocalDate.now()
    }

    fun triggerSync() = sync.requestSync(delayMs = 0)

    fun foregroundTick(minute: Long) {
        refreshToday()
        val anyShared = lists.value.any { it.sharedBy != null || it.sharedWith != null }
        if (shouldPollNow(minute, account.value?.mode, anyShared)) triggerSync()
    }

    fun listFlow(id: String): Flow<TaskListEntity?> = repo.observeList(id)
    fun tasksFlow(listId: String): Flow<List<TaskEntity>> = repo.observeTasks(listId)
    fun taskFlow(id: String): Flow<TaskEntity?> = repo.observeTask(id)
    fun searchFlow(query: String): Flow<List<TaskWithList>> = repo.search(query)

    fun defaultListId(): String? {
        val all = lists.value.filter { !it.readOnly }
        return settings.value.defaultListId?.takeIf { id -> all.any { it.id == id } } ?: all.firstOrNull()?.id
    }

    // ------------------------------------------------------------------
    // Tareas
    // ------------------------------------------------------------------

    fun quickAdd(listId: String, text: String, smart: Boolean, forceDue: LocalDate? = null, forceImportant: Boolean = false) {
        val lines = splitLines(text)
        if (lines.isEmpty()) return
        launchWrite {
            if (lines.size > 1 && !smart && forceDue == null && !forceImportant) {
                repo.addTasks(listId, lines)
                return@launchWrite
            }
            val now = LocalTime.now()
            val tasks = lines.map { line ->
                val parsed = if (smart && settings.value.smartInput) QuickAddParser.parse(line, today.value) else QuickAddParser.Result(line)
                val reminder = parsed.reminder(today.value, now)?.atZone(ZoneId.systemDefault())?.toInstant()?.toEpochMilli()
                val due = parsed.effectiveDue(today.value, now) ?: forceDue
                TaskRepository.NewTask(parsed.title, due, parsed.important || forceImportant, reminder, parsed.rrule, parsed.tags)
            }
            repo.addNewTasks(listId, tasks)
        }
    }

    fun setDone(id: String, done: Boolean) = launchWrite {
        repo.setDone(id, done)?.let { _events.emit(UiEvent.NextOccurrence(it.previous, it.nextDue)) }
    }

    fun undoAdvance(previous: TaskEntity) = launchWrite { repo.undoAdvance(previous) }
    fun addSubtask(parentId: String, title: String) = launchWrite { repo.addSubtask(parentId, title.trim()) }
    fun setTags(id: String, tags: List<String>) = launchWrite { repo.setTags(id, tags) }
    fun childrenFlow(task: TaskEntity): Flow<List<TaskEntity>> = repo.observeChildren(task)
    fun parentFlow(task: TaskEntity): Flow<TaskEntity?> = repo.observeParent(task)
    fun setRepeat(id: String, rrule: String?) = launchWrite { repo.setRepeat(id, rrule) }
    fun setDueTime(id: String, minutes: Int?) = launchWrite { repo.setDueTime(id, minutes) }
    fun setImportant(id: String, important: Boolean) = launchWrite { repo.setImportant(id, important) }
    fun setDue(id: String, due: LocalDate?) = launchWrite { repo.setDue(id, due) }
    fun setReminder(id: String, at: Long?) = launchWrite { repo.setReminder(id, at) }
    fun setShopCategory(title: String, category: ShopCategory) = launchWrite { repo.setShopCategory(title, category) }

    fun saveTaskText(id: String, title: String, notes: String) = launchWrite {
        repo.getTask(id)?.let { repo.updateTask(it.copy(title = title, notes = notes)) }
    }

    fun moveTask(id: String, listId: String) = launchWrite { repo.moveTask(id, listId) }
    fun reorderTasks(ids: List<String>) = launchWrite { repo.reorderTasks(ids) }

    fun deleteTasks(ids: List<String>) = launchWrite {
        val removed = repo.deleteTasks(ids)
        if (removed.isNotEmpty()) _events.emit(UiEvent.TasksDeleted(removed))
    }

    fun clearCompleted(listId: String) = launchWrite {
        val removed = repo.clearCompleted(listId)
        if (removed.isNotEmpty()) _events.emit(UiEvent.TasksDeleted(removed))
    }

    fun restoreTasks(tasks: List<TaskEntity>) = launchWrite { repo.restoreTasks(tasks) }

    fun addShared(listId: String, lines: List<String>) = launchWrite {
        repo.addTasks(listId, lines)
        pendingShare.value = null
        val name = lists.value.firstOrNull { it.id == listId }?.name.orEmpty()
        _events.emit(UiEvent.Message(Strings.quantity(R.plurals.tasks_added_to, lines.size, lines.size, name)))
    }

    fun receiveSharedText(text: String?) {
        if (text.isNullOrEmpty()) return
        viewModelScope.launch(Dispatchers.Default) {
            val lines = sharedLines(text)
            if (lines.isNotEmpty()) pendingShare.value = SharedText(lines)
            else _events.emit(UiEvent.Message(Strings.get(R.string.no_clipboard_tasks)))
        }
    }

    fun pasteTasksFromClipboard() {
        val text = Clipboard.readText()
        if (text.isNullOrBlank()) {
            _events.tryEmit(UiEvent.Message(Strings.get(R.string.no_clipboard_tasks)))
            return
        }
        receiveSharedText(text)
    }

    fun copyListAsText(
        name: String,
        pending: List<TaskEntity>,
        sections: List<Pair<ShopCategory, List<TaskEntity>>> = emptyList()
    ) {
        val text = buildString {
            append(name).append('\n')
            if (sections.isEmpty()) {
                pending.forEach { append("☐ ").append(it.title).append('\n') }
            } else {
                sections.forEach { (category, items) ->
                    append('\n').append(category.emoji).append(' ').append(Strings.get(category.labelKey())).append('\n')
                    items.forEach { append("☐ ").append(it.title).append('\n') }
                }
            }
        }.trimEnd()
        Clipboard.copyText(text)
        _events.tryEmit(UiEvent.Message(Strings.get(R.string.list_copied)))
    }

    fun emitMessage(text: String) {
        _events.tryEmit(UiEvent.Message(text))
    }

    // ------------------------------------------------------------------
    // Listas
    // ------------------------------------------------------------------

    fun createList(name: String, color: ListColor, onCreated: (String) -> Unit = {}) = launchWrite {
        onCreated(repo.createList(name, color))
    }

    fun updateList(id: String, name: String, color: ListColor) = launchWrite { repo.updateList(id, name, color) }

    fun deleteList(id: String) = launchWrite {
        repo.deleteList(id)
        if (settings.value.defaultListId == id) appSettings.setDefaultListId(null)
    }

    fun setSortMode(id: String, mode: SortMode) = launchWrite { repo.setSortMode(id, mode) }
    fun reorderLists(ids: List<String>) = launchWrite { repo.reorderLists(ids) }

    // ------------------------------------------------------------------
    // Ajustes, cuenta y actualizaciones
    // ------------------------------------------------------------------

    fun setThemeMode(mode: ThemeMode) = appSettings.setThemeMode(mode)
    fun setAmoled(enabled: Boolean) = appSettings.setAmoled(enabled)
    fun setSmartInput(enabled: Boolean) = appSettings.setSmartInput(enabled)
    fun setDefaultList(id: String?) = appSettings.setDefaultListId(id)
    fun setNotifyAtDue(enabled: Boolean) = appSettings.setNotifyAtDue(enabled)
    fun setDailyDigest(enabled: Boolean) = appSettings.setDailyDigest(enabled)
    fun setDigestMinutes(minutes: Int) = appSettings.setDigestMinutes(minutes)
    fun setDesktopNotifications(enabled: Boolean) = appSettings.setDesktopNotifications(enabled)
    fun sendTestNotification() = Reminders.sendTestNotification()

    fun setCheckUpdates(enabled: Boolean) {
        appSettings.setCheckUpdates(enabled)
        if (enabled) checkForUpdates(manual = false) else _availableUpdate.value = null
    }

    fun checkForUpdatesNow() = checkForUpdates(manual = true)

    fun skipUpdate() {
        _availableUpdate.value?.let { appSettings.setSkippedUpdateVersion(it.version) }
        _availableUpdate.value = null
    }

    private fun checkForUpdates(manual: Boolean) {
        if (_checkingUpdates.value) return
        _checkingUpdates.value = true
        viewModelScope.launch {
            runCatching { UpdateChecker.fetchLatest() }
                .onSuccess { release ->
                    val newer = UpdateChecker.isNewer(release.version, BuildConfig.VERSION_NAME)
                    val skipped = !manual && settings.value.skippedUpdateVersion == release.version
                    if (newer && !skipped) {
                        _availableUpdate.value = release
                    } else {
                        _availableUpdate.value = null
                        if (manual) _events.emit(UiEvent.Message(Strings.get(R.string.update_up_to_date)))
                    }
                }
                .onFailure {
                    if (manual) _events.emit(UiEvent.Message(Strings.get(R.string.update_check_failed)))
                }
            _checkingUpdates.value = false
        }
    }

    fun connect(mode: SyncMode, server: String, user: String, password: String, folder: String, onResult: (SyncError?, Int?) -> Unit) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            val result = sync.connect(mode, server, user, password, folder)
            _busy.value = false
            val error = result.exceptionOrNull()
            onResult(error?.toSyncError(), (error as? DavException)?.code)
        }
    }

    fun disconnect() = viewModelScope.launch { sync.disconnect() }

    // ------------------------------------------------------------------
    // Compartir listas (Nextcloud)
    // ------------------------------------------------------------------

    fun sharingUnavailable(list: TaskListEntity): SharingUnavailable? = sharing.unavailableReason(list)
    suspend fun loadSharees(listId: String) = runCatching { sharing.sharees(listId) }
    suspend fun searchPeople(query: String) = runCatching { sharing.search(query) }
    suspend fun shareList(listId: String, principal: String, canEdit: Boolean) = runCatching { sharing.share(listId, principal, canEdit) }
    suspend fun unshareList(listId: String, principal: String) = runCatching { sharing.unshare(listId, principal) }

    companion object {
        private val BULLET = Regex("""^\s*(?:[-*+•·▪◦]\s*(?:\[[ xX]]\s*)?|\d+[.)]\s+|☐\s*|☑\s*|✓\s*)""")
        const val MAX_SHARED_CHARS = 200_000
        const val MAX_SHARED_LINES = 500
        private const val SLOW_POLL_MINUTES = 10L

        fun shouldPollNow(minute: Long, mode: SyncMode?, anyShared: Boolean): Boolean = when {
            mode == null -> false
            mode == SyncMode.CALDAV && anyShared -> true
            else -> minute % SLOW_POLL_MINUTES == 0L
        }

        fun sharedLines(text: String): List<String> =
            splitLines(text.take(MAX_SHARED_CHARS)).take(MAX_SHARED_LINES)

        fun splitLines(text: String): List<String> =
            text.lines().map { it.replace(BULLET, "").trim() }.filter { it.isNotEmpty() }
    }
}
