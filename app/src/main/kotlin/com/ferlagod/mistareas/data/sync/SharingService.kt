// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.data.sync

import com.ferlagod.mistareas.data.local.AppDatabase
import com.ferlagod.mistareas.data.local.TaskListEntity
import com.ferlagod.mistareas.data.pref.SyncAccount
import com.ferlagod.mistareas.data.pref.SyncMode
import com.ferlagod.mistareas.data.pref.SyncPreferences
import com.ferlagod.mistareas.data.remote.DavClient
import com.ferlagod.mistareas.data.remote.DavException
import com.ferlagod.mistareas.data.remote.Sharee
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

data class ShareCandidate(
    val principal: String,
    val name: String,
    val detail: String?,
    val isGroup: Boolean
)

enum class SharingUnavailable { NOT_CONNECTED, NOT_NEXTCLOUD, NOT_OWNER }

class SharingService private constructor() {

    private val db = AppDatabase.getInstance()
    private val prefs = SyncPreferences.getInstance()
    private val sync = SyncRepository.getInstance()

    private fun account(): SyncAccount? = prefs.account.value

    fun unavailableReason(list: TaskListEntity): SharingUnavailable? {
        val account = account() ?: return SharingUnavailable.NOT_CONNECTED
        if (account.mode != SyncMode.CALDAV || !account.endpoint.contains("/remote.php/dav/calendars/")) return SharingUnavailable.NOT_NEXTCLOUD
        if (list.sharedBy != null) return SharingUnavailable.NOT_OWNER
        return null
    }

    private fun client(account: SyncAccount) = DavClient(account.username, account.password, listOf(account.endpoint, account.serverUrl))

    private suspend fun calendarUrl(listId: String): String {
        db.listDao().get(listId)?.remoteHref?.let { return it }
        sync.synchronize().getOrThrow()
        return db.listDao().get(listId)?.remoteHref ?: throw DavException(404, "List not synced")
    }

    suspend fun sharees(listId: String): List<Sharee> {
        val account = account() ?: return emptyList()
        val url = calendarUrl(listId)
        val body = """
            <?xml version="1.0" encoding="utf-8"?>
            <d:propfind xmlns:d="DAV:" xmlns:oc="http://owncloud.org/ns"><d:prop><oc:invite/></d:prop></d:propfind>
        """.trimIndent()
        val sharees = client(account).propfind(url, 0, body)?.firstOrNull()?.sharees().orEmpty()
        saveSharedWith(listId, sharees)
        return sharees
    }

    suspend fun search(query: String): List<ShareCandidate> {
        val account = account() ?: return emptyList()
        if (query.isBlank()) return emptyList()
        val base = account.serverUrl.substringBefore("/remote.php").trimEnd('/')
        val url = "$base/ocs/v2.php/apps/files_sharing/api/v1/sharees?format=json&perPage=20&itemType=principals&lookup=false&search=" +
            URLEncoder.encode(query.trim(), "UTF-8")
        return parseCandidates(client(account).ocsGet(url), account.username)
    }

    suspend fun share(listId: String, principal: String, canEdit: Boolean): List<Sharee> {
        val account = account() ?: return emptyList()
        client(account).share(calendarUrl(listId), principal, canEdit)
        return sharees(listId)
    }

    suspend fun unshare(listId: String, principal: String): List<Sharee> {
        val account = account() ?: return emptyList()
        client(account).unshare(calendarUrl(listId), principal)
        return sharees(listId)
    }

    private suspend fun saveSharedWith(listId: String, sharees: List<Sharee>) {
        val list = db.listDao().get(listId) ?: return
        val names = sharees.takeIf { it.isNotEmpty() }?.joinToString(", ") { it.name }
        if (list.sharedWith != names) db.listDao().upsert(list.copy(sharedWith = names))
    }

    companion object {
        @Volatile
        private var INSTANCE: SharingService? = null

        fun getInstance(): SharingService =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: SharingService().also { INSTANCE = it }
            }

        fun parseCandidates(json: String, myUser: String): List<ShareCandidate> {
            val data = JSONObject(json).optJSONObject("ocs")?.optJSONObject("data") ?: return emptyList()
            val result = LinkedHashMap<String, ShareCandidate>()
            fun read(array: JSONArray?, group: Boolean) {
                if (array == null) return
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val id = item.optJSONObject("value")?.optString("shareWith").orEmpty()
                    if (id.isEmpty() || (!group && id.equals(myUser, ignoreCase = true))) continue
                    val principal = "principal:principals/${if (group) "groups" else "users"}/$id"
                    val label = item.optString("label").ifBlank { id }
                    val detail = item.optString("shareWithDisplayNameUnique").takeIf { it.isNotBlank() && it != label } ?: id.takeIf { it != label }
                    result.putIfAbsent(principal, ShareCandidate(principal, label, detail, group))
                }
            }
            val exact = data.optJSONObject("exact")
            read(exact?.optJSONArray("users"), false)
            read(exact?.optJSONArray("groups"), true)
            read(data.optJSONArray("users"), false)
            read(data.optJSONArray("groups"), true)
            return result.values.toList()
        }
    }
}
