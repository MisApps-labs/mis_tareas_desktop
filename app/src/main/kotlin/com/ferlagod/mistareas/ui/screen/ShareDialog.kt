// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.ferlagod.mistareas.R
import com.ferlagod.mistareas.data.local.TaskListEntity
import com.ferlagod.mistareas.data.remote.Sharee
import com.ferlagod.mistareas.data.sync.ShareCandidate
import com.ferlagod.mistareas.data.sync.SharingUnavailable
import com.ferlagod.mistareas.i18n.stringResource
import com.ferlagod.mistareas.ui.MainViewModel
import com.ferlagod.mistareas.ui.components.GroupLabel
import com.ferlagod.mistareas.ui.components.RowDivider
import com.ferlagod.mistareas.ui.components.SheetAction
import com.ferlagod.mistareas.ui.theme.AccentRed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ShareDialog(list: TaskListEntity, viewModel: MainViewModel, onCopyAsText: () -> Unit, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val unavailable = remember(list) { viewModel.sharingUnavailable(list) }

    var sharees by remember { mutableStateOf<List<Sharee>?>(null) }
    var query by remember { mutableStateOf("") }
    var candidates by remember { mutableStateOf<List<ShareCandidate>>(emptyList()) }
    var canEdit by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }

    LaunchedEffect(list.id, unavailable) {
        if (unavailable != null) return@LaunchedEffect
        busy = true
        viewModel.loadSharees(list.id).onSuccess { sharees = it }.onFailure { error = true }
        busy = false
    }
    LaunchedEffect(query) {
        if (query.trim().length < 2) {
            candidates = emptyList()
            return@LaunchedEffect
        }
        delay(300)
        viewModel.searchPeople(query).onSuccess { found ->
            val already = sharees.orEmpty().map { it.href.removePrefix("principal:").trimEnd('/') }.toSet()
            candidates = found.filter { it.principal.removePrefix("principal:") !in already }
        }
    }

    fun run(block: suspend () -> Result<List<Sharee>>) = scope.launch {
        busy = true
        error = false
        block().onSuccess {
            sharees = it
            query = ""
        }.onFailure { error = true }
        busy = false
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 6.dp,
            modifier = Modifier.widthIn(min = 420.dp, max = 560.dp).heightIn(max = 640.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.share_title, list.name),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (busy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cancel))
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                if (unavailable != null) {
                    InfoCard(
                        when (unavailable) {
                            SharingUnavailable.NOT_CONNECTED -> stringResource(R.string.share_unavailable_not_connected)
                            SharingUnavailable.NOT_NEXTCLOUD -> stringResource(R.string.share_unavailable_not_nextcloud)
                            SharingUnavailable.NOT_OWNER -> stringResource(R.string.share_unavailable_not_owner, list.sharedBy.orEmpty())
                        }
                    )
                } else {
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                BasicTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    modifier = Modifier.weight(1f),
                                    decorationBox = { inner ->
                                        if (query.isEmpty()) {
                                            Text(stringResource(R.string.share_search_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        inner()
                                    }
                                )
                            }
                            candidates.forEach { candidate ->
                                RowDivider(start = 14.dp)
                                PersonRow(
                                    icon = if (candidate.isGroup) Icons.Rounded.Group else Icons.Rounded.Person,
                                    name = candidate.name,
                                    detail = candidate.detail,
                                    trailing = { Icon(Icons.Rounded.PersonAdd, contentDescription = stringResource(R.string.add), tint = MaterialTheme.colorScheme.primary) },
                                    onClick = { run { viewModel.shareList(list.id, candidate.principal, canEdit) } }
                                )
                            }
                            RowDivider(start = 14.dp)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .toggleable(value = canEdit, role = Role.Switch, onValueChange = { canEdit = it })
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(stringResource(R.string.share_can_edit), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Switch(checked = canEdit, onCheckedChange = null)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    GroupLabel(stringResource(R.string.share_people_with_access))
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            val current = sharees
                            when {
                                current == null -> Spacer(modifier = Modifier.height(40.dp))
                                current.isEmpty() -> Text(
                                    stringResource(R.string.share_nobody),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp)
                                )
                                else -> current.forEachIndexed { index, sharee ->
                                    if (index > 0) RowDivider(start = 58.dp)
                                    PersonRow(
                                        icon = if (sharee.isGroup) Icons.Rounded.Group else Icons.Rounded.Person,
                                        name = sharee.name,
                                        detail = stringResource(if (sharee.canEdit) R.string.share_role_edit else R.string.share_role_view),
                                        trailing = {
                                            IconButton(onClick = { run { viewModel.unshareList(list.id, sharee.href) } }) {
                                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.share_remove_cd, sharee.name), tint = AccentRed)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                    if (error) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(stringResource(R.string.share_error), style = MaterialTheme.typography.bodySmall, color = AccentRed)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                SheetAction(Icons.Rounded.ContentCopy, stringResource(R.string.copy_as_text), onClick = onCopyAsText)
            }
        }
    }
}

@Composable
private fun PersonRow(icon: ImageVector, name: String, detail: String?, trailing: @Composable () -> Unit, onClick: (() -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        trailing()
    }
}

@Composable
private fun InfoCard(text: String) {
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
