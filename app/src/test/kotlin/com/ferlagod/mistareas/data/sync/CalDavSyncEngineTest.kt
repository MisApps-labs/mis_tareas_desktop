// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.data.sync

import com.ferlagod.mistareas.data.local.AppDatabase
import com.ferlagod.mistareas.data.local.TaskEntity
import com.ferlagod.mistareas.data.local.TaskListEntity
import com.ferlagod.mistareas.data.remote.DavClient
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

/**
 * Prueba completa del motor CalDAV (Nextcloud Tasks) contra un servidor en memoria:
 * - descarga inicial y subida de nuevas tareas
 * - salto por CTag cuando no hay cambios
 * - sincronización incremental con sync-collection (RFC 6578)
 * - conservación de subtareas, etiquetas, RRULE y recordatorios
 * - protección de listas compartidas de solo lectura
 * - resolución de conflictos con ETag / If-Match
 */
class CalDavSyncEngineTest {

    private val base = "https://cloud.example"
    private val home = "/remote.php/dav/calendars/ana/"
    private lateinit var db: AppDatabase
    private lateinit var server: FakeCalDav
    private lateinit var engine: CalDavSyncEngine

    @Before
    fun setUp() {
        db = AppDatabase.buildInMemory()
        server = FakeCalDav(home).apply {
            addCalendar("personal", "Personal", "#B8501A", canWrite = true)
            addCalendar("lectura", "Compartida", "#007AFF", canWrite = false, owner = "luis", ownerName = "Luis")
        }
        engine = CalDavSyncEngine(db, DavClient("ana", "app-pass", listOf(base), server.client), base + home)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun syncPullsCalendarsPushesTasksAndPreservesMetadata() = runBlocking {
        val ics = """
            BEGIN:VCALENDAR
            VERSION:2.0
            PRODID:-//Nextcloud Tasks//EN
            BEGIN:VTODO
            UID:parent-1
            SUMMARY:Preparar viaje
            DESCRIPTION:Reservar vuelos
            CATEGORIES:viaje,familia
            DUE;VALUE=DATE:20261230
            RRULE:FREQ=YEARLY
            PRIORITY:1
            LAST-MODIFIED:20261220T100000Z
            END:VTODO
            END:VCALENDAR
        """.trimIndent()
        server.putIcs("personal", "parent-1.ics", ics)
        server.putIcs("lectura", "ro-1.ics", """
            BEGIN:VCALENDAR
            VERSION:2.0
            BEGIN:VTODO
            UID:ro-1
            SUMMARY:Solo lectura
            LAST-MODIFIED:20261220T100000Z
            END:VTODO
            END:VCALENDAR
        """.trimIndent())

        engine.sync()

        val lists = db.listDao().getActive()
        assertEquals(2, lists.size)
        val personal = lists.first { it.name == "Personal" }
        val shared = lists.first { it.name == "Compartida" }
        assertFalse(personal.readOnly)
        assertTrue(shared.readOnly)
        assertEquals("Luis", shared.sharedBy)

        val pulled = db.taskDao().get("parent-1")!!
        assertEquals("Preparar viaje", pulled.title)
        assertEquals("Reservar vuelos", pulled.notes)
        assertTrue(pulled.important)
        assertEquals(LocalDate.of(2026, 12, 30).toEpochDay(), pulled.dueDay)
        assertEquals("FREQ=YEARLY", pulled.rrule)
        assertEquals(listOf("viaje", "familia"), pulled.tagList)

        // Subir una subtarea local
        db.taskDao().upsert(
            TaskEntity(
                id = "sub-1",
                listId = personal.id,
                title = "Maleta",
                parentId = "parent-1",
                tags = "ropa",
                dirty = true,
                synced = false
            )
        )
        server.reportCount = 0
        engine.sync()
        assertTrue(server.hasIcs("personal", "sub-1.ics"))
        val uploaded = server.readIcs("personal", "sub-1.ics")!!
        assertTrue(uploaded.contains("RELATED-TO"))
        assertTrue(uploaded.contains("parent-1"))
        assertTrue(uploaded.contains("CATEGORIES:ropa"))
        // CTag no cambió antes de subir, así que no se lanzó REPORT de descarga.
        assertEquals(0, server.reportCount)
    }

    @Test
    fun syncCollectionIncrementalPullHandlesUpdatesAndDeletions() = runBlocking {
        server.putIcs("personal", "t1.ics", vtodo("t1", "Uno", 1000))
        server.putIcs("personal", "t2.ics", vtodo("t2", "Dos", 1000))
        engine.sync()
        assertEquals(2, db.taskDao().getAllForList(db.listDao().getActive().first { it.name == "Personal" }.id).size)

        // Cambia t1 y se borra t2 en el servidor.
        server.putIcs("personal", "t1.ics", vtodo("t1", "Uno editado", 2000))
        server.deleteIcs("personal", "t2.ics")
        engine.sync()

        assertEquals("Uno editado", db.taskDao().get("t1")!!.title)
        assertEquals(null, db.taskDao().get("t2"))
        assertTrue(server.usedSyncCollection)
    }

    @Test
    fun conflictWithNewerRemoteWinsOverLocalDirty() = runBlocking {
        server.putIcs("personal", "c1.ics", vtodo("c1", "Original", 1000))
        engine.sync()
        val task = db.taskDao().get("c1")!!
        // Editada localmente con timestamp antiguo
        db.taskDao().upsert(task.copy(title = "Local vieja", updatedAt = 1500L, dirty = true))
        // Editada en el servidor más recientemente (timestamp futuro)
        server.putIcs("personal", "c1.ics", vtodo("c1", "Remota nueva", 9_999_999_000L))

        engine.sync()

        val after = db.taskDao().get("c1")!!
        assertEquals("Remota nueva", after.title)
        assertFalse(after.dirty)
    }

    private fun vtodo(uid: String, summary: String, lastModEpochSec: Long): String {
        val instant = java.time.Instant.ofEpochSecond(lastModEpochSec)
        val stamp = java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
            .withZone(java.time.ZoneOffset.UTC)
            .format(instant)
        return """
            BEGIN:VCALENDAR
            VERSION:2.0
            BEGIN:VTODO
            UID:$uid
            SUMMARY:$summary
            LAST-MODIFIED:$stamp
            END:VTODO
            END:VCALENDAR
        """.trimIndent()
    }

    private class FakeCalDav(private val home: String) {
        data class Item(var body: String, var etag: String, var version: Int)
        class Cal(
            val slug: String,
            var name: String,
            var color: String,
            val canWrite: Boolean,
            val owner: String,
            val ownerName: String,
            var version: Int = 1,
            val items: LinkedHashMap<String, Item> = LinkedHashMap(),
            val changes: MutableList<Pair<Int, String>> = mutableListOf()
        )

        private val cals = LinkedHashMap<String, Cal>()
        private var seq = 1
        var reportCount = 0
        var usedSyncCollection = false

        fun addCalendar(slug: String, name: String, color: String, canWrite: Boolean, owner: String = "ana", ownerName: String = "Ana") {
            cals[slug] = Cal(slug, name, color, canWrite, owner, ownerName)
        }

        fun putIcs(slug: String, file: String, body: String) {
            val cal = cals[slug]!!
            val v = ++seq
            cal.version = v
            cal.items[file] = Item(body, "e$v", v)
            cal.changes += v to file
        }

        fun deleteIcs(slug: String, file: String) {
            val cal = cals[slug]!!
            val v = ++seq
            cal.version = v
            cal.items.remove(file)
            cal.changes += v to file
        }

        fun hasIcs(slug: String, file: String) = cals[slug]?.items?.containsKey(file) == true
        fun readIcs(slug: String, file: String) = cals[slug]?.items?.get(file)?.body

        val client: OkHttpClient = OkHttpClient.Builder().addInterceptor(Interceptor { chain ->
            val req = chain.request()
            val path = req.url.encodedPath
            val bodyText = req.body?.let { b -> Buffer().also { b.writeTo(it) }.readUtf8() }.orEmpty()

            fun resp(code: Int, content: String = "", etag: String? = null, type: String = "application/xml; charset=utf-8"): Response =
                Response.Builder()
                    .request(req).protocol(Protocol.HTTP_1_1).code(code).message(if (code < 400) "OK" else "ERR")
                    .apply { if (etag != null) header("ETag", "\"$etag\"") }
                    .body(content.toResponseBody(type.toMediaType()))
                    .build()

            when (req.method) {
                "PROPFIND" -> {
                    val xml = buildString {
                        append("""<?xml version="1.0" encoding="utf-8"?>""")
                        append("""<d:multistatus xmlns:d="DAV:" xmlns:c="urn:ietf:params:xml:ns:caldav" xmlns:cs="http://calendarserver.org/ns/" xmlns:a="http://apple.com/ns/ical/" xmlns:oc="http://owncloud.org/ns" xmlns:nc="http://nextcloud.com/ns">""")
                        cals.values.forEach { cal ->
                            val priv = if (cal.canWrite) "<d:write/><d:all/>" else "<d:read/>"
                            append("""
                                <d:response>
                                  <d:href>$home${cal.slug}/</d:href>
                                  <d:propstat><d:prop>
                                    <d:resourcetype><d:collection/><c:calendar/></d:resourcetype>
                                    <d:displayname>${cal.name}</d:displayname>
                                    <a:calendar-color>${cal.color}</a:calendar-color>
                                    <cs:getctag>ctag-${cal.version}</cs:getctag>
                                    <d:sync-token>tok-${cal.version}</d:sync-token>
                                    <d:current-user-privilege-set><d:privilege>$priv</d:privilege></d:current-user-privilege-set>
                                    <oc:owner-principal>principals/users/${cal.owner}</oc:owner-principal>
                                    <nc:owner-displayname>${cal.ownerName}</nc:owner-displayname>
                                    <c:supported-calendar-component-set><c:comp name="VTODO"/></c:supported-calendar-component-set>
                                  </d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat>
                                </d:response>
                            """.trimIndent())
                        }
                        append("</d:multistatus>")
                    }
                    resp(207, xml)
                }
                "REPORT" -> {
                    reportCount++
                    val slug = path.removePrefix(home).trim('/').substringBefore('/')
                    val cal = cals[slug] ?: return@Interceptor resp(404)
                    when {
                        bodyText.contains("sync-collection") -> {
                            usedSyncCollection = true
                            val since = Regex("<d:sync-token>tok-(\\d+)</d:sync-token>").find(bodyText)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                            val changedFiles = cal.changes.filter { it.first > since }.map { it.second }.distinct()
                            val xml = buildString {
                                append("""<?xml version="1.0" encoding="utf-8"?><d:multistatus xmlns:d="DAV:">""")
                                changedFiles.forEach { file ->
                                    val item = cal.items[file]
                                    if (item == null) {
                                        append("<d:response><d:href>$home$slug/$file</d:href><d:status>HTTP/1.1 404 Not Found</d:status></d:response>")
                                    } else {
                                        append("<d:response><d:href>$home$slug/$file</d:href><d:propstat><d:prop><d:getetag>\"${item.etag}\"</d:getetag></d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>")
                                    }
                                }
                                append("<d:sync-token>tok-${cal.version}</d:sync-token></d:multistatus>")
                            }
                            resp(207, xml)
                        }
                        bodyText.contains("calendar-multiget") -> {
                            val hrefs = Regex("<d:href>([^<]+)</d:href>").findAll(bodyText).map { it.groupValues[1] }.toList()
                            val xml = buildString {
                                append("""<?xml version="1.0" encoding="utf-8"?><d:multistatus xmlns:d="DAV:" xmlns:c="urn:ietf:params:xml:ns:caldav">""")
                                hrefs.forEach { href ->
                                    val file = href.substringAfterLast('/')
                                    val item = cal.items[file] ?: return@forEach
                                    val esc = item.body.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                                    append("<d:response><d:href>$href</d:href><d:propstat><d:prop><d:getetag>\"${item.etag}\"</d:getetag><c:calendar-data>$esc</c:calendar-data></d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>")
                                }
                                append("</d:multistatus>")
                            }
                            resp(207, xml)
                        }
                        else -> {
                            val xml = buildString {
                                append("""<?xml version="1.0" encoding="utf-8"?><d:multistatus xmlns:d="DAV:">""")
                                cal.items.forEach { (file, item) ->
                                    append("<d:response><d:href>$home$slug/$file</d:href><d:propstat><d:prop><d:getetag>\"${item.etag}\"</d:getetag></d:prop><d:status>HTTP/1.1 200 OK</d:status></d:propstat></d:response>")
                                }
                                append("</d:multistatus>")
                            }
                            resp(207, xml)
                        }
                    }
                }
                "GET" -> {
                    val parts = path.removePrefix(home).split('/')
                    val item = cals[parts[0]]?.items?.get(parts[1]) ?: return@Interceptor resp(404)
                    resp(200, item.body, etag = item.etag, type = "text/calendar; charset=utf-8")
                }
                "PUT" -> {
                    val parts = path.removePrefix(home).split('/')
                    val cal = cals[parts[0]] ?: return@Interceptor resp(404)
                    val file = parts[1]
                    val current = cal.items[file]
                    val ifMatch = req.header("If-Match")?.trim('"')
                    if (ifMatch != null && current?.etag != ifMatch) return@Interceptor resp(412)
                    if (req.header("If-None-Match") == "*" && current != null) return@Interceptor resp(412)
                    putIcs(cal.slug, file, bodyText)
                    resp(if (current == null) 201 else 204, etag = cal.items[file]!!.etag)
                }
                "DELETE" -> {
                    val parts = path.removePrefix(home).split('/')
                    val cal = cals[parts[0]] ?: return@Interceptor resp(404)
                    val file = parts[1]
                    val current = cal.items[file] ?: return@Interceptor resp(404)
                    val ifMatch = req.header("If-Match")?.trim('"')
                    if (ifMatch != null && current.etag != ifMatch) return@Interceptor resp(412)
                    deleteIcs(cal.slug, file)
                    resp(204)
                }
                else -> resp(405)
            }
        }).build()
    }
}
