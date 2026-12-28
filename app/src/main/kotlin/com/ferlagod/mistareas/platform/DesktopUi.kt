// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.onPointerEvent
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.chrono.IsoChronology
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.FormatStyle
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

// -------------------------------------------------------------------------------------------
// "Atrás": en escritorio lo dispara la tecla Esc.
// -------------------------------------------------------------------------------------------

class BackDispatcher {
    internal class Entry(var enabled: Boolean, var onBack: () -> Unit)
    private val entries = CopyOnWriteArrayList<Entry>()

    internal fun add(entry: Entry) = entries.add(entry)
    internal fun remove(entry: Entry) = entries.remove(entry)

    fun dispatch(): Boolean {
        val entry = entries.lastOrNull { it.enabled } ?: return false
        entry.onBack()
        return true
    }
}

val LocalBackDispatcher = staticCompositionLocalOf { BackDispatcher() }

@Composable
fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    val dispatcher = LocalBackDispatcher.current
    val currentOnBack by rememberUpdatedState(onBack)
    val entry = remember { BackDispatcher.Entry(enabled) { currentOnBack() } }
    SideEffect { entry.enabled = enabled }
    DisposableEffect(dispatcher) {
        dispatcher.add(entry)
        onDispose { dispatcher.remove(entry) }
    }
}

// -------------------------------------------------------------------------------------------
// Ciclo de vida de la ventana
// -------------------------------------------------------------------------------------------

object AppLifecycle {
    private val listeners = CopyOnWriteArrayList<() -> Unit>()
    fun addBackgroundListener(listener: () -> Unit) = listeners.add(listener)
    fun removeBackgroundListener(listener: () -> Unit) = listeners.remove(listener)
    fun notifyBackground() = listeners.forEach { it() }
}

@Composable
fun OnAppBackground(onBackground: () -> Unit) {
    val current by rememberUpdatedState(onBackground)
    DisposableEffect(Unit) {
        val listener = { current() }
        AppLifecycle.addBackgroundListener(listener)
        onDispose { AppLifecycle.removeBackgroundListener(listener) }
    }
}

// -------------------------------------------------------------------------------------------
// Recursos
// -------------------------------------------------------------------------------------------

private val imageCache = ConcurrentHashMap<String, ImageBitmap>()

fun loadResourceImage(path: String): ImageBitmap = imageCache.getOrPut(path) {
    val bytes = AppDirs::class.java.getResourceAsStream("/$path")?.use { it.readBytes() }
        ?: error("Recurso no encontrado: $path")
    org.jetbrains.skia.Image.makeFromEncoded(bytes).toComposeImageBitmap()
}

@Composable
fun painterResource(path: String): Painter = remember(path) { BitmapPainter(loadResourceImage(path)) }

object Drawables {
    const val LOGO_ROUND = "drawable/ic_logo_round.png"
}

// -------------------------------------------------------------------------------------------
// Portapapeles
// -------------------------------------------------------------------------------------------

object Clipboard {
    fun copyText(text: String) {
        try {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
        } catch (e: Exception) {
            Log.w("Clipboard", "No se pudo copiar al portapapeles", e)
        }
    }

    fun readText(): String? = try {
        val clipboard = Toolkit.getDefaultToolkit().systemClipboard
        if (clipboard.isDataFlavorAvailable(DataFlavor.stringFlavor)) {
            clipboard.getData(DataFlavor.stringFlavor) as? String
        } else null
    } catch (e: Exception) {
        Log.w("Clipboard", "No se pudo leer el portapapeles", e)
        null
    }
}

// -------------------------------------------------------------------------------------------
// Ratón
// -------------------------------------------------------------------------------------------

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
fun Modifier.onSecondaryClick(action: () -> Unit): Modifier =
    this.onPointerEvent(PointerEventType.Press) { event ->
        if (event.buttons.isSecondaryPressed) {
            event.changes.forEach { it.consume() }
            action()
        }
    }

// -------------------------------------------------------------------------------------------
// Formato de fechas y horas según idioma del usuario
// -------------------------------------------------------------------------------------------

object DateFormats {
    private val formatterCache = ConcurrentHashMap<Pair<Locale, String>, DateTimeFormatter>()

    fun is24HourFormat(locale: Locale = Locale.getDefault()): Boolean {
        val pattern = DateTimeFormatterBuilder.getLocalizedDateTimePattern(
            null,
            FormatStyle.SHORT,
            IsoChronology.INSTANCE,
            locale
        )
        return pattern.contains('H') || pattern.contains('k')
    }

    fun formatDateTime(timestamp: Long, locale: Locale): String =
        formatterCache.getOrPut(locale to "dt") {
            DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale)
        }.format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()))

    fun formatShortDate(day: LocalDate, includeYear: Boolean, locale: Locale): String {
        val key = if (includeYear) "dMMMyyyy" else "dMMM"
        val pattern = if (includeYear) "d MMM yyyy" else "d MMM"
        return formatterCache.getOrPut(locale to key) {
            DateTimeFormatter.ofPattern(pattern, locale)
        }.format(day)
    }

    fun formatDayMonthWeekday(day: LocalDate, locale: Locale): String =
        formatterCache.getOrPut(locale to "EEEdMMM") {
            DateTimeFormatter.ofPattern("EEE, d MMM", locale)
        }.format(day)

    fun formatTime(time: LocalTime, locale: Locale): String {
        val pattern = if (is24HourFormat(locale)) "HH:mm" else "h:mm a"
        return formatterCache.getOrPut(locale to "t:$pattern") {
            DateTimeFormatter.ofPattern(pattern, locale)
        }.format(time)
    }
}
