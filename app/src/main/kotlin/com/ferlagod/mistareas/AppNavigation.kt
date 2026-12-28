// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ferlagod.mistareas.R
import com.ferlagod.mistareas.data.local.ListSummary
import com.ferlagod.mistareas.data.local.SortMode
import com.ferlagod.mistareas.data.local.TaskEntity
import com.ferlagod.mistareas.data.local.TaskListEntity
import com.ferlagod.mistareas.data.local.TaskWithList
import com.ferlagod.mistareas.data.model.ListColor
import com.ferlagod.mistareas.data.sync.SyncState
import com.ferlagod.mistareas.data.update.ReleaseInfo
import com.ferlagod.mistareas.domain.ShopCategorizer
import com.ferlagod.mistareas.domain.ShopCategory
import com.ferlagod.mistareas.i18n.Strings
import com.ferlagod.mistareas.i18n.pluralStringResource
import com.ferlagod.mistareas.i18n.stringResource
import com.ferlagod.mistareas.platform.BackHandler
import com.ferlagod.mistareas.platform.DateFormats
import com.ferlagod.mistareas.platform.Drawables
import com.ferlagod.mistareas.platform.onSecondaryClick
import com.ferlagod.mistareas.platform.painterResource
import com.ferlagod.mistareas.ui.MainViewModel
import com.ferlagod.mistareas.ui.PendingAction
import com.ferlagod.mistareas.ui.SmartView
import com.ferlagod.mistareas.ui.UiEvent
import com.ferlagod.mistareas.ui.components.ConfirmDestructiveDialog
import com.ferlagod.mistareas.ui.components.EmptyState
import com.ferlagod.mistareas.ui.components.GroupLabel
import com.ferlagod.mistareas.ui.components.ListBadge
import com.ferlagod.mistareas.ui.components.ListDialog
import com.ferlagod.mistareas.ui.components.NewTaskDialog
import com.ferlagod.mistareas.ui.components.QuickAddBar
import com.ferlagod.mistareas.ui.components.READABLE_MAX_WIDTH
import com.ferlagod.mistareas.ui.components.RowDivider
import com.ferlagod.mistareas.ui.components.ShareToListDialog
import com.ferlagod.mistareas.ui.components.SyncStatusIconButton
import com.ferlagod.mistareas.ui.components.TaskRow
import com.ferlagod.mistareas.ui.components.groupShape
import com.ferlagod.mistareas.ui.components.label
import com.ferlagod.mistareas.ui.components.listIconFor
import com.ferlagod.mistareas.ui.components.rememberReorderState
import com.ferlagod.mistareas.ui.components.reorderable
import com.ferlagod.mistareas.ui.screen.SettingsScreen
import com.ferlagod.mistareas.ui.screen.ShareDialog
import com.ferlagod.mistareas.ui.screen.TaskDetailPane
import com.ferlagod.mistareas.ui.theme.AccentRed
import com.ferlagod.mistareas.ui.theme.AccentStar
import com.ferlagod.mistareas.ui.theme.isAppInDarkTheme
import com.ferlagod.mistareas.ui.theme.toColor
import com.ferlagod.mistareas.util.AppLanguage
import kotlinx.coroutines.launch
import java.text.Collator
import java.time.LocalDate

private sealed interface SelectedDest {
    data class Smart(val view: SmartView) : SelectedDest
    data class TaskList(val listId: String) : SelectedDest
}

private val WIDE_DESKTOP_MIN_WIDTH = 760.dp

@Composable
internal fun AppNavigationHost(
    viewModel: MainViewModel,
    currentLanguage: AppLanguage,
    onLanguageSelected: (AppLanguage) -> Unit,
    initialListId: String? = null,
    initialTaskId: String? = null,
    initialShowSettings: Boolean = false
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val summaries by viewModel.summaries.collectAsStateWithLifecycle()
    val lists by viewModel.lists.collectAsStateWithLifecycle()
    val todayTasks by viewModel.todayTasks.collectAsStateWithLifecycle()
    val importantTasks by viewModel.importantTasks.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val account by viewModel.account.collectAsStateWithLifecycle()
    val today by viewModel.today.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val overrides by viewModel.categoryOverrides.collectAsStateWithLifecycle()
    val pendingShare by viewModel.pendingShare.collectAsStateWithLifecycle()
    val pendingAction by viewModel.pendingAction.collectAsStateWithLifecycle()
    val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()

    var selected by remember {
        mutableStateOf<SelectedDest>(
            if (initialListId != null) SelectedDest.TaskList(initialListId) else SelectedDest.Smart(SmartView.TODAY)
        )
    }
    var searchQuery by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(initialShowSettings) }
    var compactShowingContent by remember { mutableStateOf(false) }
    var showNewList by remember { mutableStateOf(false) }
    var showNewTask by remember { mutableStateOf(false) }
    var listToEdit by remember { mutableStateOf<TaskListEntity?>(null) }
    var listToDelete by remember { mutableStateOf<ListSummary?>(null) }
    var listToShare by remember { mutableStateOf<TaskListEntity?>(null) }

    val detailStack = remember {
        mutableStateListOf<String>().apply {
            if (initialTaskId != null) add(initialTaskId)
        }
    }
    val activeTaskId = detailStack.lastOrNull()
    val searchFocusRequester = remember { FocusRequester() }

    // Si la lista seleccionada desaparece (borrada o desconectada), se vuelve a Hoy.
    LaunchedEffect(lists, selected) {
        val currentList = (selected as? SelectedDest.TaskList)?.listId ?: return@LaunchedEffect
        if (lists.isNotEmpty() && lists.none { it.id == currentList }) {
            selected = SelectedDest.Smart(SmartView.TODAY)
            compactShowingContent = false
        }
    }

    // Eventos (deshacer borrado, repetición avanzada, mensajes).
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            scope.launch {
                when (event) {
                    is UiEvent.TasksDeleted -> {
                        val result = snackbarHostState.showSnackbar(
                            message = Strings.quantity(R.plurals.tasks_deleted, event.tasks.size),
                            actionLabel = Strings.get(R.string.undo),
                            withDismissAction = true,
                            duration = SnackbarDuration.Long
                        )
                        if (result == SnackbarResult.ActionPerformed) viewModel.restoreTasks(event.tasks)
                    }
                    is UiEvent.Message -> snackbarHostState.showSnackbar(event.text, withDismissAction = true)
                    is UiEvent.NextOccurrence -> {
                        val message = event.due?.let {
                            Strings.get(R.string.repeat_next, DateFormats.formatDayMonthWeekday(it, Strings.locale))
                        } ?: Strings.get(R.string.repeats)
                        val result = snackbarHostState.showSnackbar(
                            message = message,
                            actionLabel = Strings.get(R.string.undo),
                            withDismissAction = true,
                            duration = SnackbarDuration.Long
                        )
                        if (result == SnackbarResult.ActionPerformed) viewModel.undoAdvance(event.previous)
                    }
                }
            }
        }
    }

    // Acciones desde el menú de la ventana y atajos de teclado.
    LaunchedEffect(pendingAction) {
        val action = pendingAction ?: return@LaunchedEffect
        viewModel.consumeAction()
        when (action) {
            PendingAction.NewTask -> if (lists.isNotEmpty()) showNewTask = true
            PendingAction.NewList -> showNewList = true
            PendingAction.Settings -> showSettings = true
            PendingAction.FocusSearch -> {
                showSettings = false
                runCatching { searchFocusRequester.requestFocus() }
            }
            is PendingAction.OpenSmart -> {
                showSettings = false
                searchQuery = ""
                selected = SelectedDest.Smart(action.view)
                compactShowingContent = true
            }
        }
    }

    val searchResults by remember(searchQuery) {
        if (searchQuery.isBlank()) kotlinx.coroutines.flow.flowOf(emptyList()) else viewModel.searchFlow(searchQuery.trim())
    }.collectAsStateWithLifecycle(emptyList())

    fun openTask(id: String) {
        if (detailStack.lastOrNull() != id) {
            detailStack.clear()
            detailStack.add(id)
        }
    }

    fun pushNestedTask(id: String) {
        if (detailStack.lastOrNull() != id) detailStack.add(id)
    }

    fun popTask() {
        if (detailStack.isNotEmpty()) detailStack.removeAt(detailStack.lastIndex)
    }

    if (showSettings) {
        SettingsScreen(
            viewModel = viewModel,
            snackbarHostState = snackbarHostState,
            currentLanguage = currentLanguage,
            onLanguageSelected = onLanguageSelected,
            onBack = { showSettings = false }
        )
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= WIDE_DESKTOP_MIN_WIDTH

            if (isWide) {
                Row(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    // Panel izquierdo: barra lateral
                    SidebarPane(
                        summaries = summaries,
                        todayCount = todayTasks.size,
                        todayHasOverdue = todayTasks.any { (it.task.dueDay ?: 0) < today.toEpochDay() },
                        importantCount = importantTasks.size,
                        selected = selected.takeIf { searchQuery.isBlank() },
                        syncState = syncState,
                        hasAccount = account != null,
                        searchQuery = searchQuery,
                        searchFocusRequester = searchFocusRequester,
                        availableUpdate = availableUpdate,
                        onSearchQueryChange = { searchQuery = it },
                        onSelectSmart = {
                            searchQuery = ""
                            selected = SelectedDest.Smart(it)
                        },
                        onSelectList = {
                            searchQuery = ""
                            selected = SelectedDest.TaskList(it)
                        },
                        onNewList = { showNewList = true },
                        onEditList = { listToEdit = it },
                        onShareList = { listToShare = it },
                        onMoveList = { index, delta ->
                            val ids = summaries.map { it.list.id }.toMutableList()
                            val target = (index + delta).coerceIn(0, ids.lastIndex)
                            ids.add(target, ids.removeAt(index))
                            viewModel.reorderLists(ids)
                        },
                        onDeleteList = { listToDelete = it },
                        onSyncClick = { if (account != null) viewModel.triggerSync() else showSettings = true },
                        onOpenSettings = { showSettings = true },
                        onSkipUpdate = viewModel::skipUpdate,
                        onPasteClipboard = viewModel::pasteTasksFromClipboard,
                        modifier = Modifier.width(280.dp).fillMaxHeight()
                    )
                    VerticalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                    // Panel central: búsqueda, vista inteligente o lista de tareas
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        containerColor = MaterialTheme.colorScheme.background,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    ) { padding ->
                        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                            if (searchQuery.isNotBlank()) {
                                SearchResultsPane(
                                    query = searchQuery,
                                    results = searchResults,
                                    today = today,
                                    selectedTaskId = activeTaskId,
                                    viewModel = viewModel,
                                    onSelectTask = ::openTask
                                )
                            } else {
                                when (val dest = selected) {
                                    is SelectedDest.Smart -> SmartPane(
                                        view = dest.view,
                                        tasks = if (dest.view == SmartView.TODAY) todayTasks else importantTasks,
                                        hasLists = lists.isNotEmpty(),
                                        today = today,
                                        smartInput = settings.smartInput,
                                        selectedTaskId = activeTaskId,
                                        showBack = false,
                                        onBack = {},
                                        viewModel = viewModel,
                                        onSelectTask = ::openTask
                                    )
                                    is SelectedDest.TaskList -> {
                                        val list = lists.firstOrNull { it.id == dest.listId }
                                        if (list != null) {
                                            ListPane(
                                                list = list,
                                                today = today,
                                                smartInput = settings.smartInput,
                                                overrides = overrides,
                                                selectedTaskId = activeTaskId,
                                                showBack = false,
                                                onBack = {},
                                                viewModel = viewModel,
                                                onSelectTask = ::openTask,
                                                onEditList = { listToEdit = list },
                                                onShareList = { listToShare = list },
                                                onDeleteList = {
                                                    summaries.firstOrNull { it.list.id == list.id }?.let { listToDelete = it }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Panel derecho: inspector de detalle de tarea
                    if (activeTaskId != null) {
                        VerticalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Box(modifier = Modifier.width(380.dp).fillMaxHeight()) {
                            TaskDetailPane(
                                taskId = activeTaskId,
                                viewModel = viewModel,
                                lists = lists,
                                today = today,
                                overrides = overrides,
                                canNavigateBack = detailStack.size > 1,
                                onNavigateBack = ::popTask,
                                onOpenTask = ::pushNestedTask,
                                onClose = { detailStack.clear() }
                            )
                        }
                    }
                }
            } else {
                // Modo compacto (ventana estrecha)
                BackHandler(enabled = compactShowingContent || searchQuery.isNotBlank()) {
                    if (searchQuery.isNotBlank()) searchQuery = "" else compactShowingContent = false
                }
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    containerColor = MaterialTheme.colorScheme.background
                ) { padding ->
                    Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                        if (!compactShowingContent && searchQuery.isBlank()) {
                            SidebarPane(
                                summaries = summaries,
                                todayCount = todayTasks.size,
                                todayHasOverdue = todayTasks.any { (it.task.dueDay ?: 0) < today.toEpochDay() },
                                importantCount = importantTasks.size,
                                selected = null,
                                syncState = syncState,
                                hasAccount = account != null,
                                searchQuery = searchQuery,
                                searchFocusRequester = searchFocusRequester,
                                availableUpdate = availableUpdate,
                                onSearchQueryChange = { searchQuery = it },
                                onSelectSmart = {
                                    selected = SelectedDest.Smart(it)
                                    compactShowingContent = true
                                },
                                onSelectList = {
                                    selected = SelectedDest.TaskList(it)
                                    compactShowingContent = true
                                },
                                onNewList = { showNewList = true },
                                onEditList = { listToEdit = it },
                                onShareList = { listToShare = it },
                                onMoveList = { index, delta ->
                                    val ids = summaries.map { it.list.id }.toMutableList()
                                    val target = (index + delta).coerceIn(0, ids.lastIndex)
                                    ids.add(target, ids.removeAt(index))
                                    viewModel.reorderLists(ids)
                                },
                                onDeleteList = { listToDelete = it },
                                onSyncClick = { if (account != null) viewModel.triggerSync() else showSettings = true },
                                onOpenSettings = { showSettings = true },
                                onSkipUpdate = viewModel::skipUpdate,
                                onPasteClipboard = viewModel::pasteTasksFromClipboard,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else if (searchQuery.isNotBlank()) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                                    }
                                    SearchField(
                                        query = searchQuery,
                                        focusRequester = searchFocusRequester,
                                        onQueryChange = { searchQuery = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                SearchResultsPane(
                                    query = searchQuery,
                                    results = searchResults,
                                    today = today,
                                    selectedTaskId = activeTaskId,
                                    viewModel = viewModel,
                                    onSelectTask = ::openTask
                                )
                            }
                        } else {
                            when (val dest = selected) {
                                is SelectedDest.Smart -> SmartPane(
                                    view = dest.view,
                                    tasks = if (dest.view == SmartView.TODAY) todayTasks else importantTasks,
                                    hasLists = lists.isNotEmpty(),
                                    today = today,
                                    smartInput = settings.smartInput,
                                    selectedTaskId = activeTaskId,
                                    showBack = true,
                                    onBack = { compactShowingContent = false },
                                    viewModel = viewModel,
                                    onSelectTask = ::openTask
                                )
                                is SelectedDest.TaskList -> {
                                    val list = lists.firstOrNull { it.id == dest.listId }
                                    if (list != null) {
                                        ListPane(
                                            list = list,
                                            today = today,
                                            smartInput = settings.smartInput,
                                            overrides = overrides,
                                            selectedTaskId = activeTaskId,
                                            showBack = true,
                                            onBack = { compactShowingContent = false },
                                            viewModel = viewModel,
                                            onSelectTask = ::openTask,
                                            onEditList = { listToEdit = list },
                                            onShareList = { listToShare = list },
                                            onDeleteList = {
                                                summaries.firstOrNull { it.list.id == list.id }?.let { listToDelete = it }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // En ventana estrecha, el detalle se abre como diálogo modal.
                if (activeTaskId != null) {
                    Dialog(onDismissRequest = { detailStack.clear() }) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.widthIn(min = 340.dp, max = 520.dp).heightIn(max = 700.dp)
                        ) {
                            TaskDetailPane(
                                taskId = activeTaskId,
                                viewModel = viewModel,
                                lists = lists,
                                today = today,
                                overrides = overrides,
                                canNavigateBack = detailStack.size > 1,
                                onNavigateBack = ::popTask,
                                onOpenTask = ::pushNestedTask,
                                onClose = { detailStack.clear() }
                            )
                        }
                    }
                }
            }
        }
    }

    // Diálogos globales
    if (showNewList) {
        ListDialog(
            title = stringResource(R.string.new_list),
            initialName = "",
            initialColor = ListColor.forIndex(summaries.size),
            onDismiss = { showNewList = false },
            onConfirm = { name, color ->
                showNewList = false
                viewModel.createList(name, color) { newId ->
                    selected = SelectedDest.TaskList(newId)
                    compactShowingContent = true
                }
            }
        )
    }

    listToEdit?.let { list ->
        ListDialog(
            title = stringResource(R.string.edit_list),
            initialName = list.name,
            initialColor = ListColor.fromKey(list.color),
            onDismiss = { listToEdit = null },
            onConfirm = { name, color ->
                viewModel.updateList(list.id, name, color)
                listToEdit = null
            }
        )
    }

    listToDelete?.let { summary ->
        val sharedBy = summary.list.sharedBy
        ConfirmDestructiveDialog(
            title = stringResource(if (sharedBy != null) R.string.leave_list_title else R.string.delete_list_title),
            message = if (sharedBy != null) stringResource(R.string.leave_list_message, summary.list.name, sharedBy)
            else pluralStringResource(R.plurals.delete_list_message, summary.total, summary.list.name, summary.total),
            confirmLabel = stringResource(if (sharedBy != null) R.string.leave_list else R.string.delete),
            onDismiss = { listToDelete = null },
            onConfirm = {
                viewModel.deleteList(summary.list.id)
                listToDelete = null
            }
        )
    }

    listToShare?.let { list ->
        val listTasks by remember(list.id) { viewModel.tasksFlow(list.id) }.collectAsStateWithLifecycle(emptyList())
        val pending = remember(listTasks) { listTasks.filter { !it.done }.sortedBy { it.position } }
        val sections = remember(pending, overrides, list.sort) {
            if (list.sort != SortMode.CATEGORY) emptyList()
            else pending.groupBy { ShopCategorizer.categorize(it.title, overrides) }.toSortedMap(compareBy { it.ordinal }).toList()
        }
        ShareDialog(
            list = list,
            viewModel = viewModel,
            onCopyAsText = {
                viewModel.copyListAsText(list.name, pending, sections)
                listToShare = null
            },
            onDismiss = { listToShare = null }
        )
    }

    if (showNewTask && lists.isNotEmpty()) {
        val currentListId = (selected as? SelectedDest.TaskList)?.listId
        val initialList = currentListId?.takeIf { id -> lists.any { it.id == id && !it.readOnly } } ?: viewModel.defaultListId()
        NewTaskDialog(
            lists = lists.filter { !it.readOnly },
            initialListId = initialList,
            today = today,
            smartInput = settings.smartInput,
            onAdd = { listId, text, smart -> viewModel.quickAdd(listId, text, smart) },
            onDismiss = { showNewTask = false }
        )
    }

    pendingShare?.let { shared ->
        if (lists.isNotEmpty()) {
            ShareToListDialog(
                lines = shared.lines,
                lists = lists.filter { !it.readOnly },
                initialListId = viewModel.defaultListId(),
                onDismiss = { viewModel.pendingShare.value = null },
                onConfirm = { listId -> viewModel.addShared(listId, shared.lines) }
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Barra lateral
// ---------------------------------------------------------------------------------------------

@Composable
private fun SidebarPane(
    summaries: List<ListSummary>,
    todayCount: Int,
    todayHasOverdue: Boolean,
    importantCount: Int,
    selected: SelectedDest?,
    syncState: SyncState,
    hasAccount: Boolean,
    searchQuery: String,
    searchFocusRequester: FocusRequester,
    availableUpdate: ReleaseInfo?,
    onSearchQueryChange: (String) -> Unit,
    onSelectSmart: (SmartView) -> Unit,
    onSelectList: (String) -> Unit,
    onNewList: () -> Unit,
    onEditList: (TaskListEntity) -> Unit,
    onShareList: (TaskListEntity) -> Unit,
    onMoveList: (index: Int, delta: Int) -> Unit,
    onDeleteList: (ListSummary) -> Unit,
    onSyncClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onSkipUpdate: () -> Unit,
    onPasteClipboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        // Cabecera de marca
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
            Image(
                painter = painterResource(Drawables.LOGO_ROUND),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f), CircleShape)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Mis Tareas",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            SyncStatusIconButton(syncState, onSyncClick)
            IconButton(onClick = onOpenSettings) {
                Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.cd_settings), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
        }

        if (availableUpdate != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NewReleases, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.update_available, availableUpdate.version),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { uriHandler.openUri(availableUpdate.url) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)) {
                            Text(stringResource(R.string.update_download), fontSize = 12.sp)
                        }
                        TextButton(onClick = onSkipUpdate, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)) {
                            Text(stringResource(R.string.update_skip), fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        SearchField(query = searchQuery, focusRequester = searchFocusRequester, onQueryChange = onSearchQueryChange)
        Spacer(modifier = Modifier.height(14.dp))

        GroupLabel(stringResource(R.string.smart_views), modifier = Modifier.padding(start = 4.dp))
        SidebarSmartItem(
            title = stringResource(R.string.smart_today),
            icon = Icons.Rounded.WbSunny,
            tint = MaterialTheme.colorScheme.primary,
            count = todayCount,
            highlight = todayHasOverdue,
            selected = selected == SelectedDest.Smart(SmartView.TODAY),
            onClick = { onSelectSmart(SmartView.TODAY) }
        )
        Spacer(modifier = Modifier.height(2.dp))
        SidebarSmartItem(
            title = stringResource(R.string.smart_important),
            icon = Icons.Rounded.Star,
            tint = AccentStar,
            count = importantCount,
            highlight = false,
            selected = selected == SelectedDest.Smart(SmartView.IMPORTANT),
            onClick = { onSelectSmart(SmartView.IMPORTANT) }
        )

        Spacer(modifier = Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            GroupLabel(stringResource(R.string.my_lists), modifier = Modifier.weight(1f).padding(start = 4.dp))
            IconButton(onClick = onNewList, modifier = Modifier.size(30.dp)) {
                Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = stringResource(R.string.new_list), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (summaries.isEmpty()) {
                item(key = "empty") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        onClick = onNewList,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(stringResource(R.string.no_lists), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                itemsIndexed(summaries, key = { _, it -> it.list.id }) { index, summary ->
                    SidebarListItem(
                        summary = summary,
                        selected = selected == SelectedDest.TaskList(summary.list.id),
                        canMoveUp = index > 0,
                        canMoveDown = index < summaries.lastIndex,
                        onClick = { onSelectList(summary.list.id) },
                        onEdit = { onEditList(summary.list) },
                        onShare = { onShareList(summary.list) },
                        onMove = { delta -> onMoveList(index, delta) },
                        onDelete = { onDeleteList(summary) }
                    )
                }
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        ) {
            TextButton(onClick = onNewList, modifier = Modifier.weight(1f)) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.new_list), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onPasteClipboard) {
                Icon(
                    Icons.Rounded.ContentPaste,
                    contentDescription = stringResource(R.string.import_from_clipboard),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        modifier = modifier.fillMaxWidth().heightIn(min = 38.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp)
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {}),
                modifier = Modifier.weight(1f).focusRequester(focusRequester).padding(vertical = 8.dp),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            stringResource(R.string.search_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                        )
                    }
                    inner()
                }
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Clear, contentDescription = stringResource(R.string.cd_clear_search), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun SidebarSmartItem(
    title: String,
    icon: ImageVector,
    tint: Color,
    count: Int,
    highlight: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else Color.Transparent
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Box(
            modifier = Modifier.size(28.dp).clip(CircleShape).background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = if (highlight) AccentRed else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SidebarListItem(
    summary: ListSummary,
    selected: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onMove: (Int) -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else Color.Transparent
    val sharing = summary.list.sharedBy?.let { stringResource(R.string.shared_by, it) }
        ?: summary.list.sharedWith?.let { stringResource(R.string.shared_with, it) }

    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(bg)
                .onSecondaryClick { showMenu = true }
                .clickable(onClick = onClick)
                .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
        ) {
            ListBadge(ListColor.fromKey(summary.list.color), listIconFor(summary.list.name), size = 28.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.list.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (sharing != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.People, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(sharing, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Text(text = summary.pending.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            IconButton(onClick = { showMenu = true }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.cd_list_options, summary.list.name), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            }
        }
        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            if (!summary.list.readOnly) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.edit_list)) },
                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                    onClick = { showMenu = false; onEdit() }
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.share_list)) },
                leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                onClick = { showMenu = false; onShare() }
            )
            if (canMoveUp) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.move_up)) },
                    leadingIcon = { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null) },
                    onClick = { showMenu = false; onMove(-1) }
                )
            }
            if (canMoveDown) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.move_down)) },
                    leadingIcon = { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null) },
                    onClick = { showMenu = false; onMove(1) }
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(if (summary.list.sharedBy != null) R.string.leave_list else R.string.delete_list), color = AccentRed) },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = AccentRed) },
                onClick = { showMenu = false; onDelete() }
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Panel de búsqueda
// ---------------------------------------------------------------------------------------------

@Composable
private fun SearchResultsPane(
    query: String,
    results: List<TaskWithList>,
    today: LocalDate,
    selectedTaskId: String?,
    viewModel: MainViewModel,
    onSelectTask: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Text(
            stringResource(R.string.search_hint) + ": \"$query\"",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(14.dp))
        if (results.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                EmptyState(icon = Icons.Rounded.SearchOff, title = stringResource(R.string.search_no_results))
            }
            return@Column
        }
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            itemsIndexed(results, key = { _, it -> "s:" + it.task.id }) { index, item ->
                val color = ListColor.fromKey(item.listColor).toColor(isAppInDarkTheme())
                TaskContextRow(
                    task = item.task,
                    accent = color,
                    today = today,
                    shape = groupShape(index, results.size),
                    showDivider = index < results.lastIndex,
                    enabled = !item.listReadOnly,
                    selected = selectedTaskId == item.task.id,
                    listName = item.listName,
                    listColor = color,
                    onToggleDone = { viewModel.setDone(item.task.id, it) },
                    onToggleImportant = { viewModel.setImportant(item.task.id, !item.task.important) },
                    onClick = { onSelectTask(item.task.id) },
                    onDelete = { viewModel.deleteTasks(listOf(item.task.id)) }
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Vistas inteligentes ("Hoy" e "Importantes")
// ---------------------------------------------------------------------------------------------

@Composable
private fun SmartPane(
    view: SmartView,
    tasks: List<TaskWithList>,
    hasLists: Boolean,
    today: LocalDate,
    smartInput: Boolean,
    selectedTaskId: String?,
    showBack: Boolean,
    onBack: () -> Unit,
    viewModel: MainViewModel,
    onSelectTask: (String) -> Unit
) {
    val accent = if (view == SmartView.TODAY) MaterialTheme.colorScheme.primary else AccentStar
    val title = stringResource(if (view == SmartView.TODAY) R.string.smart_today else R.string.smart_important)
    val overdueLabel = stringResource(R.string.group_overdue)
    val todayLabel = stringResource(R.string.group_today)

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = if (showBack) 8.dp else 24.dp, end = 24.dp, top = 16.dp, bottom = 10.dp)
        ) {
            if (showBack) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = accent)
                }
            }
            Text(title, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = accent)
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (tasks.isEmpty()) {
                EmptyState(
                    icon = if (view == SmartView.TODAY) Icons.Rounded.WbSunny else Icons.Rounded.StarBorder,
                    title = stringResource(if (view == SmartView.TODAY) R.string.today_empty_title else R.string.important_empty_title),
                    message = stringResource(if (view == SmartView.TODAY) R.string.today_empty_message else R.string.important_empty_message),
                    tint = accent,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 4.dp)
                ) {
                    if (view == SmartView.TODAY) {
                        val overdue = tasks.filter { (it.task.dueDay ?: 0) < today.toEpochDay() }
                        val dueToday = tasks.filter { it.task.dueDay == today.toEpochDay() }
                        if (overdue.isNotEmpty()) {
                            item(key = "label_overdue") { GroupLabel(overdueLabel) }
                            itemsIndexed(overdue, key = { _, it -> "overdue:" + it.task.id }) { index, item ->
                                val color = ListColor.fromKey(item.listColor).toColor(isAppInDarkTheme())
                                TaskContextRow(
                                    task = item.task, accent = color, today = today,
                                    shape = groupShape(index, overdue.size), showDivider = index < overdue.lastIndex,
                                    enabled = !item.listReadOnly, selected = selectedTaskId == item.task.id,
                                    listName = item.listName, listColor = color,
                                    onToggleDone = { viewModel.setDone(item.task.id, it) },
                                    onToggleImportant = { viewModel.setImportant(item.task.id, !item.task.important) },
                                    onClick = { onSelectTask(item.task.id) },
                                    onDelete = { viewModel.deleteTasks(listOf(item.task.id)) }
                                )
                            }
                            item(key = "sp_overdue") { Spacer(modifier = Modifier.height(14.dp)) }
                        }
                        if (dueToday.isNotEmpty()) {
                            item(key = "label_today") { GroupLabel(todayLabel) }
                            itemsIndexed(dueToday, key = { _, it -> "today:" + it.task.id }) { index, item ->
                                val color = ListColor.fromKey(item.listColor).toColor(isAppInDarkTheme())
                                TaskContextRow(
                                    task = item.task, accent = color, today = today,
                                    shape = groupShape(index, dueToday.size), showDivider = index < dueToday.lastIndex,
                                    enabled = !item.listReadOnly, selected = selectedTaskId == item.task.id,
                                    listName = item.listName, listColor = color,
                                    onToggleDone = { viewModel.setDone(item.task.id, it) },
                                    onToggleImportant = { viewModel.setImportant(item.task.id, !item.task.important) },
                                    onClick = { onSelectTask(item.task.id) },
                                    onDelete = { viewModel.deleteTasks(listOf(item.task.id)) }
                                )
                            }
                        }
                    } else {
                        itemsIndexed(tasks, key = { _, it -> "imp:" + it.task.id }) { index, item ->
                            val color = ListColor.fromKey(item.listColor).toColor(isAppInDarkTheme())
                            TaskContextRow(
                                task = item.task, accent = color, today = today,
                                shape = groupShape(index, tasks.size), showDivider = index < tasks.lastIndex,
                                enabled = !item.listReadOnly, selected = selectedTaskId == item.task.id,
                                listName = item.listName, listColor = color,
                                onToggleDone = { viewModel.setDone(item.task.id, it) },
                                onToggleImportant = { viewModel.setImportant(item.task.id, !item.task.important) },
                                onClick = { onSelectTask(item.task.id) },
                                onDelete = { viewModel.deleteTasks(listOf(item.task.id)) }
                            )
                        }
                    }
                    item(key = "bottom_pad") { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }

        if (hasLists) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                QuickAddBar(
                    accent = accent,
                    today = today,
                    smartInput = smartInput,
                    placeholder = stringResource(if (view == SmartView.TODAY) R.string.quick_add_today_hint else R.string.quick_add_important_hint),
                    onAdd = { text, smart ->
                        viewModel.defaultListId()?.let { listId ->
                            viewModel.quickAdd(
                                listId, text, smart,
                                forceDue = if (view == SmartView.TODAY) today else null,
                                forceImportant = view == SmartView.IMPORTANT
                            )
                        }
                    },
                    modifier = Modifier.widthIn(max = READABLE_MAX_WIDTH)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Panel de lista de tareas
// ---------------------------------------------------------------------------------------------

@Composable
private fun ListPane(
    list: TaskListEntity,
    today: LocalDate,
    smartInput: Boolean,
    overrides: Map<String, ShopCategory>,
    selectedTaskId: String?,
    showBack: Boolean,
    onBack: () -> Unit,
    viewModel: MainViewModel,
    onSelectTask: (String) -> Unit,
    onEditList: () -> Unit,
    onShareList: () -> Unit,
    onDeleteList: () -> Unit
) {
    val loadedTasks by remember(list.id) { viewModel.tasksFlow(list.id) }.collectAsStateWithLifecycle(null)
    val tasks = loadedTasks.orEmpty()
    val accent = ListColor.fromKey(list.color).toColor(isAppInDarkTheme())
    val readOnly = list.readOnly

    var showCompleted by remember(list.id) { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    val collator = remember { Collator.getInstance().apply { strength = Collator.PRIMARY } }
    val pendingAll = remember(tasks) { tasks.filter { !it.done } }
    val pendingUids = remember(pendingAll) { pendingAll.mapTo(HashSet()) { it.uid } }
    val childrenOf = remember(pendingAll, pendingUids) {
        pendingAll.filter { it.parentId != null && it.parentId in pendingUids && it.parentId != it.uid }
            .sortedWith(compareBy<TaskEntity> { it.position }.thenBy { it.createdAt })
            .groupBy { it.parentId!! }
    }
    val subtaskCounts = remember(tasks) {
        tasks.filter { it.parentId != null }.groupBy { it.parentId!! }.mapValues { (_, c) -> c.count { it.done } to c.size }
    }
    val pendingSorted = remember(pendingAll, childrenOf, list.sort) {
        val childIds = childrenOf.values.flatten().mapTo(HashSet()) { it.id }
        val pending = if (list.sort == SortMode.CATEGORY) pendingAll else pendingAll.filter { it.id !in childIds }
        when (list.sort) {
            SortMode.MANUAL -> pending.sortedWith(compareBy<TaskEntity> { it.position }.thenBy { it.createdAt })
            SortMode.DUE -> pending.sortedWith(compareBy<TaskEntity, Long?>(nullsLast()) { it.dueDay }.thenBy { it.dueMinutes ?: -1 }.thenBy { it.position })
            SortMode.ALPHA -> pending.sortedWith { a, b -> collator.compare(a.title, b.title) }
            SortMode.CATEGORY -> pending.sortedWith(compareBy<TaskEntity> { it.position }.thenBy { it.createdAt })
        }
    }
    val sections = remember(pendingSorted, overrides, list.sort) {
        if (list.sort != SortMode.CATEGORY) emptyList()
        else pendingSorted.groupBy { ShopCategorizer.categorize(it.title, overrides) }.toSortedMap(compareBy { it.ordinal }).toList()
    }
    val completed = remember(tasks) { tasks.filter { it.done }.sortedByDescending { it.completedAt ?: it.updatedAt } }

    var dragOrder by remember { mutableStateOf<List<TaskEntity>?>(null) }
    val pending = dragOrder ?: pendingSorted
    val rows = remember(pending, childrenOf) {
        val out = mutableListOf<Pair<TaskEntity, Int>>()
        val seen = HashSet<String>()
        fun add(task: TaskEntity, depth: Int) {
            if (!seen.add(task.id)) return
            out += task to depth
            childrenOf[task.uid]?.forEach { add(it, depth + 1) }
        }
        pending.forEach { add(it, 0) }
        out
    }

    val listState = rememberLazyListState()
    val pendingIds = remember(pending) { pending.mapTo(HashSet()) { it.id } }
    val reorderState = rememberReorderState(
        listState = listState,
        canSwapWith = { it in pendingIds },
        onMove = { from, to ->
            val current = (dragOrder ?: pendingSorted).toMutableList()
            val i = current.indexOfFirst { it.id == from }
            val j = current.indexOfFirst { it.id == to }
            if (i >= 0 && j >= 0) {
                current.add(j, current.removeAt(i))
                dragOrder = current
            }
        }
    )
    LaunchedEffect(tasks) { if (reorderState.draggingKey == null) dragOrder = null }

    Column(modifier = Modifier.fillMaxSize()) {
        // Cabecera
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = if (showBack) 8.dp else 24.dp, end = 16.dp, top = 16.dp, bottom = 10.dp)
        ) {
            if (showBack) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = accent)
                }
            }
            Text(
                list.name,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onShareList) {
                Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.share_list))
            }
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.cd_more))
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    if (!readOnly) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.edit_list)) },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = { showMenu = false; onEditList() }
                        )
                        HorizontalDivider()
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 4.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.sort_by), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    SortMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(
                                        when (mode) {
                                            SortMode.MANUAL -> R.string.sort_manual
                                            SortMode.DUE -> R.string.sort_due
                                            SortMode.ALPHA -> R.string.sort_alpha
                                            SortMode.CATEGORY -> R.string.sort_category
                                        }
                                    )
                                )
                            },
                            leadingIcon = { RadioButton(selected = mode == list.sort, onClick = null) },
                            onClick = { viewModel.setSortMode(list.id, mode); showMenu = false }
                        )
                    }
                    HorizontalDivider()
                    if (completed.isNotEmpty() && !readOnly) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.clear_completed)) },
                            leadingIcon = { Icon(Icons.Rounded.CleaningServices, contentDescription = null) },
                            onClick = { showMenu = false; viewModel.clearCompleted(list.id) }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(if (list.sharedBy != null) R.string.leave_list else R.string.delete_list), color = AccentRed) },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = AccentRed) },
                        onClick = { showMenu = false; onDeleteList() }
                    )
                }
            }
        }

        // Contenido
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (loadedTasks == null) return@Box
            if (pending.isEmpty() && completed.isEmpty()) {
                EmptyState(
                    icon = listIconFor(list.name),
                    title = stringResource(R.string.list_empty_title),
                    message = stringResource(R.string.list_empty_message),
                    tint = accent,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 4.dp)
                ) {
                    if (pending.isEmpty()) {
                        item(key = "all_done") {
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                                EmptyState(icon = Icons.Rounded.Inbox, title = stringResource(R.string.all_done_title), tint = accent)
                            }
                        }
                    }

                    sections.forEach { (category, items) ->
                        item(key = "section:" + category.name) {
                            SectionHeader(category, items.size)
                        }
                        itemsIndexed(items, key = { _, task -> task.id }) { index, task ->
                            TaskContextRow(
                                task = task,
                                accent = accent,
                                today = today,
                                shape = groupShape(index, items.size),
                                showDivider = index < items.lastIndex,
                                enabled = !readOnly,
                                selected = selectedTaskId == task.id,
                                subtasks = subtaskCounts[task.uid],
                                onToggleDone = { viewModel.setDone(task.id, it) },
                                onToggleImportant = { viewModel.setImportant(task.id, !task.important) },
                                onClick = { onSelectTask(task.id) },
                                onDelete = { viewModel.deleteTasks(listOf(task.id)) }
                            )
                        }
                    }

                    if (list.sort != SortMode.CATEGORY) {
                        itemsIndexed(rows, key = { _, row -> row.first.id }) { index, (task, depth) ->
                            val topIndex = if (list.sort == SortMode.MANUAL && !readOnly && depth == 0) pendingSorted.indexOfFirst { it.id == task.id } else -1
                            fun move(by: Int) {
                                val order = pendingSorted.map { it.id }.toMutableList()
                                java.util.Collections.swap(order, topIndex, topIndex + by)
                                viewModel.reorderTasks(order)
                            }
                            TaskContextRow(
                                task = task,
                                accent = accent,
                                today = today,
                                shape = groupShape(index, rows.size),
                                showDivider = index < rows.lastIndex,
                                enabled = !readOnly,
                                selected = selectedTaskId == task.id,
                                indent = depth,
                                subtasks = subtaskCounts[task.uid],
                                onToggleDone = { viewModel.setDone(task.id, it) },
                                onToggleImportant = { viewModel.setImportant(task.id, !task.important) },
                                onClick = { onSelectTask(task.id) },
                                onMoveUp = if (topIndex > 0) ({ move(-1) }) else null,
                                onMoveDown = if (topIndex >= 0 && topIndex < pendingSorted.lastIndex) ({ move(1) }) else null,
                                onDelete = { viewModel.deleteTasks(listOf(task.id)) },
                                modifier = Modifier.reorderable(
                                    state = reorderState,
                                    key = task.id,
                                    enabled = list.sort == SortMode.MANUAL && !readOnly && depth == 0,
                                    onDragEnd = { dragOrder?.let { order -> viewModel.reorderTasks(order.map { it.id }) } }
                                )
                            )
                        }
                    }

                    if (completed.isNotEmpty()) {
                        item(key = "completed_header") {
                            CompletedHeader(
                                count = completed.size,
                                expanded = showCompleted,
                                onToggle = { showCompleted = !showCompleted },
                                onClear = if (readOnly) null else ({ viewModel.clearCompleted(list.id) })
                            )
                        }
                        if (showCompleted) {
                            itemsIndexed(completed, key = { _, task -> "done:" + task.id }) { index, task ->
                                TaskContextRow(
                                    task = task,
                                    accent = accent,
                                    today = today,
                                    shape = groupShape(index, completed.size),
                                    showDivider = index < completed.lastIndex,
                                    enabled = !readOnly,
                                    selected = selectedTaskId == task.id,
                                    onToggleDone = { viewModel.setDone(task.id, it) },
                                    onToggleImportant = { viewModel.setImportant(task.id, !task.important) },
                                    onClick = { onSelectTask(task.id) },
                                    onDelete = { viewModel.deleteTasks(listOf(task.id)) }
                                )
                            }
                        }
                    }
                    item(key = "bottom_pad") { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }

        // Barra inferior para añadir tareas
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            if (readOnly) {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.widthIn(max = READABLE_MAX_WIDTH).fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(14.dp)) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(stringResource(R.string.read_only_banner, list.sharedBy.orEmpty()), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                QuickAddBar(
                    accent = accent,
                    today = today,
                    smartInput = smartInput,
                    onAdd = { text, smart -> viewModel.quickAdd(list.id, text, smart) },
                    modifier = Modifier.widthIn(max = READABLE_MAX_WIDTH)
                )
            }
        }
    }
}

@Composable
private fun TaskContextRow(
    task: TaskEntity,
    accent: Color,
    today: LocalDate,
    shape: RoundedCornerShape,
    showDivider: Boolean,
    enabled: Boolean,
    selected: Boolean,
    onToggleDone: (Boolean) -> Unit,
    onToggleImportant: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    listName: String? = null,
    listColor: Color? = null,
    indent: Int = 0,
    subtasks: Pair<Int, Int>? = null,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null
) {
    var showMenu by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Surface(
            shape = shape,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .onSecondaryClick { if (enabled) showMenu = true }
        ) {
            Column {
                TaskRow(
                    task = task,
                    accent = accent,
                    today = today,
                    onToggleDone = onToggleDone,
                    onToggleImportant = onToggleImportant,
                    onClick = onClick,
                    listName = listName,
                    listColor = listColor,
                    enabled = enabled,
                    selected = selected,
                    indent = indent,
                    subtasks = subtasks
                )
                if (showDivider) RowDivider(start = 48.dp)
            }
        }
        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(if (task.done) R.string.cd_pending else R.string.cd_done)) },
                onClick = { showMenu = false; onToggleDone(!task.done) }
            )
            DropdownMenuItem(
                text = { Text(stringResource(if (task.important) R.string.cd_unmark_important else R.string.cd_mark_important)) },
                leadingIcon = { Icon(if (task.important) Icons.Rounded.StarBorder else Icons.Rounded.Star, contentDescription = null) },
                onClick = { showMenu = false; onToggleImportant() }
            )
            if (onMoveUp != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.move_up)) },
                    leadingIcon = { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null) },
                    onClick = { showMenu = false; onMoveUp() }
                )
            }
            if (onMoveDown != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.move_down)) },
                    leadingIcon = { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null) },
                    onClick = { showMenu = false; onMoveDown() }
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.delete_task), color = AccentRed) },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = AccentRed) },
                onClick = { showMenu = false; onDelete() }
            )
        }
    }
}

@Composable
private fun CompletedHeader(count: Int, expanded: Boolean, onToggle: () -> Unit, onClear: (() -> Unit)?) {
    val rotation by animateFloatAsState(if (expanded) 0f else -90f, label = "chevron")
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 4.dp)
            .heightIn(min = 40.dp)
            .clickable(onClick = onToggle)
    ) {
        Icon(
            Icons.Rounded.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 6.dp).size(20.dp).rotate(rotation)
        )
        GroupLabel(pluralStringResource(R.plurals.completed_count, count, count), modifier = Modifier.weight(1f).padding(top = 4.dp))
        if (onClear != null) {
            TextButton(onClick = onClear, shape = RoundedCornerShape(10.dp)) {
                Text(stringResource(R.string.clear), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SectionHeader(category: ShopCategory, count: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 12.dp, top = 14.dp, bottom = 6.dp)
            .semantics(mergeDescendants = true) { heading() }
    ) {
        Text(category.emoji, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.width(8.dp))
        Text(category.label(), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
        Text(count.toString(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
