// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.data.update

import com.ferlagod.mistareas.data.remote.DavClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ReleaseInfo(
    val version: String,
    val url: String
)

object UpdateChecker {

    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/MisApps-labs/mis_tareas_desktop/releases/latest"
    private const val RELEASES_PAGE = "https://github.com/MisApps-labs/mis_tareas_desktop/releases"

    private val client: OkHttpClient by lazy {
        DavClient.sharedHttpClient.newBuilder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    suspend fun fetchLatest(apiUrl: String = LATEST_RELEASE_API): ReleaseInfo = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(apiUrl)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "MisTareas-Desktop")
            .build()
        client.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "HTTP ${response.code}" }
            val json = JSONObject(response.body.string())
            ReleaseInfo(
                version = json.getString("tag_name").removePrefix("v").removePrefix("V"),
                url = json.optString("html_url").ifBlank { RELEASES_PAGE }
            )
        }
    }

    fun isNewer(candidate: String, current: String): Boolean {
        val a = parts(candidate)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    private fun parts(version: String): List<Int> =
        version.trim().removePrefix("v").substringBefore('-').substringBefore('+')
            .split('.').map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
}
