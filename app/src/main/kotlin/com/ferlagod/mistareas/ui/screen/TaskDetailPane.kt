// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ferlagod.mistareas.R
import com.ferlagod.mistareas.data.local.SortMode
import com.ferlagod.mistareas.data.local.TaskEntity
import com.ferlagod.mistareas.data.local.TaskListEntity
import com.ferlagod.mistareas.data.model.ListColor
import com.ferlagod.mistareas.domain.ShopCategorizer
import com.ferlagod.mistareas.domain.ShopCategory
import com.ferlagod.mistareas.i18n.stringResource
import com.ferlagod.mistareas.platform.BackHandler
import com.ferlagod.mistareas.platform.OnAppBackground
import com.ferlagod.mistareas.ui.MainViewModel
import com.ferlagod.mistareas.ui.components.CheckCircle
import com.ferlagod.mistareas.ui.components.DueState
import com.ferlagod.mistareas.ui.components.ListChips
import com.ferlagod.mistareas.ui.components.SheetAction
import com.ferlagod.mistareas.ui.components.dueLabel
import com.ferlagod.mistareas.ui.components.dueState
import com.ferlagod.mistareas.ui.theme.AccentRed
import com.ferlagod.mistareas.ui.theme.AccentStar
import com.ferlagod.mistareas.ui.theme.isAppInDarkTheme
import com.ferlagod.mistareas.ui.theme.toColor
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.TemporalAdjusters

@Composable
fun TaskDetailPane(
    taskId: String,
    viewModel: MainViewModel,
    lists: List<TaskListEntity>,
    today: LocalDate,
    overrides: Map<String, ShopCategory>,
    onOpenTask: (String) -> Unit,
    onClose: () -> Unit,
    canNavigateBack: Boolean = false,
    onNavigateBack: () -> Unit = {}
) {
    var loaded by remember(taskId) { mutableStateOf(false) }
    val task by remember(taskId) { viewModel.taskFlow(taskId) }.collectAsStateWithLifecycle(null)
    LaunchedEffect(taskId, task) {
        loaded = true
    }
    val current = task?.takeIf { !it.deleted }
    if (current == null) {
        if (loaded) LaunchedEffect(taskId) { /* Wait briefly for DB read */ }
        return
    }
    val list = lists.firstOrNull { it.id == current.listId }
    val section = if (list?.sort == SortMode.CATEGORY) ShopCategorizer.categorize(current.title, overrides) else null

    TaskDetailContent(
        task = current,
        lists = lists,
        today = today,
        viewModel = viewModel,
        section = section,
        canNavigateBack = canNavigateBack,
        onNavigateBack = onNavigateBack,
        onOpenTask = onOpenTask,
        onClose = onClose
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TaskDetailContent(
    task: TaskEntity,
    lists: List<TaskListEntity>,
    today: LocalDate,
    viewModel: MainViewModel,
    section: ShopCategory?,
    canNavigateBack: Boolean,
    onNavigateBack: () -> Unit,
    onOpenTask: (String) -> Unit,
    onClose: () -> Unit
) {
    var title by remember(task.id) { mutableStateOf(task.title) }
    var notes by remember(task.id) { mutableStateOf(task.notes) }
    var baseTitle by remember(task.id) { mutableStateOf(task.title) }
    var baseNotes by remember(task.id) { mutableStateOf(task.notes) }

    LaunchedEffect(task.id, task.title) {
        if (title.trim() == baseTitle.trim()) title = task.title
        baseTitle = task.title
    }
    LaunchedEffect(task.id, task.notes) {
        if (notes.trimEnd() == baseNotes.trimEnd()) notes = task.notes
        baseNotes = task.notes
    }

    var showDatePicker by remember { mutableStateOf(false) }
    val isDark = isAppInDarkTheme()
    val accent = ListColor.fromKey(lists.firstOrNull { it.id == task.listId }?.color).toColor(isDark)
    val listReadOnly = lists.firstOrNull { it.id == task.listId }?.readOnly == true

    val subtasks by remember(task.id, task.listId) { viewModel.childrenFlow(task) }.collectAsStateWithLifecycle(emptyList())
    val parent by remember(task.id, task.listId, task.parentId) { viewModel.parentFlow(task) }.collectAsStateWithLifecycle(null)
    val allTags by viewModel.allTags.collectAsStateWithLifecycle()

    val latestTitle by rememberUpdatedState(title)
    val latestNotes by rememberUpdatedState(notes)
    val latestTask by rememberUpdatedState(task)

    fun saveText() {
        if (listReadOnly) return
        val t = latestTitle.trim()
        val n = latestNotes.trimEnd()
        if (t.isNotBlank() && (t != latestTask.title || n != latestTask.notes)) {
            viewModel.saveTaskText(latestTask.id, t, n)
        }
    }

    LaunchedEffect(task.id, title, notes) {
        delay(500)
        saveText()
    }

    OnAppBackground { saveText() }
    DisposableEffect(task.id) { onDispose { saveText() } }
    BackHandler {
        saveText()
        if (canNavigateBack) onNavigateBack() else onClose()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Cabecera del panel de detalle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            if (canNavigateBack) {
                IconButton(onClick = { saveText(); onNavigateBack() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back), tint = accent)
                }
            } else {
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                stringResource(R.string.task_details),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { saveText(); onClose() }) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close_detail))
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Título y notas
            Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(end = 12.dp, top = 4.dp, bottom = 4.dp)) {
                        CheckCircle(
                            checked = task.done,
                            color = accent,
                            onToggle = { viewModel.setDone(task.id, !task.done) },
                            size = 24.dp,
                            enabled = !listReadOnly,
                            label = task.title
                        )
                        BasicTextField(
                            value = title,
                            readOnly = listReadOnly,
                            onValueChange = { title = it.replace("\n", " ") },
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                textDecoration = if (task.done) TextDecoration.LineThrough else null
                            ),
                            cursorBrush = SolidColor(accent),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            modifier = Modifier.weight(1f).padding(top = 8.dp, bottom = 8.dp)
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(start = 42.dp))
                    Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(start = 12.dp, end = 12.dp)) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Notes,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 12.dp).size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        BasicTextField(
                            value = notes,
                            readOnly = listReadOnly,
                            onValueChange = { notes = it },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(accent),
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            modifier = Modifier.weight(1f).heightIn(min = 64.dp).padding(vertical = 12.dp),
                            decorationBox = { inner ->
                                if (notes.isEmpty()) {
                                    Text(stringResource(R.string.add_notes), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                inner()
                            }
                        )
                    }
                }
            }

            parent?.let { p ->
                ParentLink(p) { saveText(); onOpenTask(p.id) }
            }

            SubtasksCard(
                subtasks = subtasks,
                accent = accent,
                enabled = !listReadOnly,
                onToggle = { viewModel.setDone(it.id, !it.done) },
                onOpen = { saveText(); onOpenTask(it.id) },
                onAdd = { viewModel.addSubtask(task.id, it) }
            )

            // Fecha límite
            if (!listReadOnly || task.dueDate != null) LockedIf(listReadOnly) {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(stringResource(R.string.due_date), style = MaterialTheme.typography.bodyLarge)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val due = task.dueDate
                            if (due != null) {
                                val color = when (dueState(due, today)) {
                                    DueState.OVERDUE -> AccentRed
                                    DueState.TODAY -> MaterialTheme.colorScheme.primary
                                    DueState.FUTURE -> MaterialTheme.colorScheme.onSurface
                                }
                                InputChip(
                                    selected = true,
                                    onClick = { showDatePicker = true },
                                    label = { Text(dueLabel(due, task.dueMinutes, today), color = color) },
                                    leadingIcon = { Icon(Icons.Rounded.EditCalendar, contentDescription = null, tint = color, modifier = Modifier.size(16.dp)) },
                                    colors = InputChipDefaults.inputChipColors(selectedContainerColor = accent.copy(alpha = 0.16f)),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                DueTimeChip(minutes = task.dueMinutes, onSet = { viewModel.setDueTime(task.id, it) })
                                AssistChip(
                                    onClick = { viewModel.setDue(task.id, null) },
                                    label = { Text(stringResource(R.string.remove_due)) },
                                    shape = RoundedCornerShape(10.dp)
                                )
                            } else {
                                DateChip(stringResource(R.string.due_today)) { viewModel.setDue(task.id, today) }
                                DateChip(stringResource(R.string.due_tomorrow)) { viewModel.setDue(task.id, today.plusDays(1)) }
                                DateChip(stringResource(R.string.due_next_week)) {
                                    viewModel.setDue(task.id, today.with(TemporalAdjusters.next(DayOfWeek.MONDAY)))
                                }
                                AssistChip(
                                    onClick = { showDatePicker = true },
                                    label = { Text(stringResource(R.string.pick_date)) },
                                    leadingIcon = { Icon(Icons.Rounded.EditCalendar, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    shape = RoundedCornerShape(10.dp)
                                )
                            }
                        }
                    }
                }
            }

            LockedIf(listReadOnly) {
                RepeatCard(rrule = task.rrule, onSet = { viewModel.setRepeat(task.id, it) })
            }

            LockedIf(listReadOnly) {
                ReminderCard(
                    reminderAt = task.reminderAt,
                    dueDate = task.dueDate,
                    today = today,
                    onSet = { viewModel.setReminder(task.id, it) }
                )
            }

            LockedIf(listReadOnly) {
                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .toggleable(value = task.important, role = Role.Switch, onValueChange = { viewModel.setImportant(task.id, it) })
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            if (task.important) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = null,
                            tint = if (task.important) AccentStar else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(stringResource(R.string.important), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Switch(checked = task.important, onCheckedChange = null)
                    }
                }
            }

            TagsCard(tags = task.tagList, allTags = allTags, enabled = !listReadOnly, onSet = { viewModel.setTags(task.id, it) })

            if (section != null) {
                SectionCard(current = section, onSelect = { viewModel.setShopCategory(title.ifBlank { task.title }, it) })
            }

            if (lists.size > 1 && !listReadOnly) {
                Column {
                    Text(
                        stringResource(R.string.in_list),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp)
                    )
                    ListChips(lists = lists.filter { !it.readOnly || it.id == task.listId }, selectedId = task.listId, onSelect = { viewModel.moveTask(task.id, it) })
                }
            }

            if (!listReadOnly) {
                SheetAction(Icons.Rounded.DeleteOutline, stringResource(R.string.delete_task), tint = AccentRed, onClick = {
                    viewModel.deleteTasks(listOf(task.id))
                    onClose()
                })
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = (task.dueDate ?: today).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        viewModel.setDue(task.id, Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(stringResource(R.string.cancel)) } }
        ) { DatePicker(state = pickerState) }
    }
}

@Composable
private fun DateChip(label: String, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(label) },
        shape = RoundedCornerShape(10.dp),
        colors = AssistChipDefaults.assistChipColors(labelColor = MaterialTheme.colorScheme.onSurface)
    )
}

@Composable
private fun LockedIf(locked: Boolean, content: @Composable () -> Unit) {
    if (!locked) {
        content()
        return
    }
    Box(modifier = Modifier.alpha(0.6f).semantics { disabled() }) {
        content()
        Box(
            modifier = Modifier
                .matchParentSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                    }
                }
        )
    }
}
