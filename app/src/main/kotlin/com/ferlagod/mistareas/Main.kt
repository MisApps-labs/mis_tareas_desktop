// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.KeyShortcut
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ferlagod.mistareas.data.pref.AppSettings
import com.ferlagod.mistareas.data.pref.ThemeMode
import com.ferlagod.mistareas.data.sync.SyncWorker
import com.ferlagod.mistareas.i18n.Strings
import com.ferlagod.mistareas.i18n.stringResource
import com.ferlagod.mistareas.platform.AppLifecycle
import com.ferlagod.mistareas.platform.BackDispatcher
import com.ferlagod.mistareas.platform.DesktopNotifications
import com.ferlagod.mistareas.platform.Drawables
import com.ferlagod.mistareas.platform.LocalBackDispatcher
import com.ferlagod.mistareas.platform.Log
import com.ferlagod.mistareas.platform.Os
import com.ferlagod.mistareas.platform.SingleInstance
import com.ferlagod.mistareas.platform.painterResource
import com.ferlagod.mistareas.reminders.Reminders
import com.ferlagod.mistareas.ui.MainViewModel
import com.ferlagod.mistareas.ui.PendingAction
import com.ferlagod.mistareas.ui.SmartView
import com.ferlagod.mistareas.ui.theme.MisTareasTheme
import com.ferlagod.mistareas.util.LanguageManager
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import java.awt.Dimension
import java.awt.GraphicsEnvironment
import java.awt.Rectangle
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import kotlin.system.exitProcess

private const val FOCUS_SYNC_MIN_INTERVAL_MS = 60_000L
private const val FOREGROUND_TICK_MS = 60_000L

@OptIn(FlowPreview::class)
fun main() {
    if (Os.current == Os.MAC) {
        System.setProperty("apple.laf.useScreenMenuBar", "true")
        System.setProperty("apple.awt.application.name", "Mis Tareas")
        System.setProperty("apple.awt.application.appearance", "system")
    }
    Thread.setDefaultUncaughtExceptionHandler { _, e -> Log.e("MisTareas", "Error no controlado", e) }
    if (Os.current == Os.LINUX) {
        runCatching { javax.swing.UIManager.setLookAndFeel(javax.swing.UIManager.getSystemLookAndFeelClassName()) }
    }
    LanguageManager.apply()

    if (!SingleInstance.acquire()) {
        javax.swing.JOptionPane.showMessageDialog(
            null,
            Strings.get(R.string.already_running),
            "Mis Tareas",
            javax.swing.JOptionPane.INFORMATION_MESSAGE
        )
        exitProcess(0)
    }

    val viewModel = MainViewModel()
    val settingsStore = AppSettings.store
    Reminders.start()
    if (viewModel.account.value != null) {
        SyncWorker.schedulePeriodic()
    }

    application {
        val windowState = rememberWindowState(
            placement = if (settingsStore.getBoolean(KEY_WIN_MAXIMIZED, false)) WindowPlacement.Maximized else WindowPlacement.Floating,
            size = DpSize(settingsStore.getInt(KEY_WIN_W, 1180).dp, settingsStore.getInt(KEY_WIN_H, 780).dp),
            position = settingsStore.getInt(KEY_WIN_X, Int.MIN_VALUE).let { x ->
                val y = settingsStore.getInt(KEY_WIN_Y, Int.MIN_VALUE)
                if (x == Int.MIN_VALUE || y == Int.MIN_VALUE || !isOnScreen(x, y)) WindowPosition(Alignment.Center)
                else WindowPosition(x.dp, y.dp)
            }
        )
        val scope = rememberCoroutineScope()
        var closing by remember { mutableStateOf(false) }

        fun requestClose() {
            if (closing) return
            closing = true
            AppLifecycle.notifyBackground()
            scope.launch {
                try {
                    viewModel.awaitPendingWrites()
                } finally {
                    Reminders.stop()
                    SyncWorker.cancelAll()
                    DesktopNotifications.dispose()
                    SingleInstance.release()
                    exitApplication()
                    exitProcess(0)
                }
            }
        }

        LaunchedEffect(windowState) {
            snapshotFlow { Triple(windowState.size, windowState.position, windowState.placement) }
                .debounce(500)
                .collect { (size, position, placement) ->
                    settingsStore.edit {
                        putBoolean(KEY_WIN_MAXIMIZED, placement == WindowPlacement.Maximized)
                        if (placement == WindowPlacement.Floating) {
                            putInt(KEY_WIN_W, size.width.value.toInt())
                            putInt(KEY_WIN_H, size.height.value.toInt())
                            if (position is WindowPosition.Absolute) {
                                putInt(KEY_WIN_X, position.x.value.toInt())
                                putInt(KEY_WIN_Y, position.y.value.toInt())
                            }
                        }
                    }
                }
        }

        // Ticker cada minuto: cambio de día (medianoche) + polling rápido para listas compartidas.
        LaunchedEffect(Unit) {
            var minute = 0L
            while (true) {
                delay(FOREGROUND_TICK_MS)
                viewModel.foregroundTick(++minute)
            }
        }

        val backDispatcher = remember { BackDispatcher() }

        DisposableEffect(Unit) {
            if (Os.current == Os.MAC && java.awt.Desktop.isDesktopSupported()) {
                val desktop = java.awt.Desktop.getDesktop()
                runCatching {
                    desktop.setQuitHandler { _, response ->
                        response.cancelQuit()
                        requestClose()
                    }
                }
                runCatching {
                    desktop.setPreferencesHandler { viewModel.pendingAction.value = PendingAction.Settings }
                }
            }
            onDispose { }
        }

        Window(
            onCloseRequest = ::requestClose,
            state = windowState,
            title = "Mis Tareas",
            icon = painterResource(Drawables.LOGO_ROUND),
            onKeyEvent = { event ->
                event.type == KeyEventType.KeyDown && event.key == Key.Escape && backDispatcher.dispatch()
            }
        ) {
            window.minimumSize = Dimension(640, 540)
            CompositionLocalProvider(LocalBackDispatcher provides backDispatcher) {
                MisTareasWindowContent(viewModel = viewModel, onQuit = ::requestClose)
            }
        }
    }
}

@Composable
private fun FrameWindowScope.MisTareasWindowContent(viewModel: MainViewModel, onQuit: () -> Unit) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val account by viewModel.account.collectAsStateWithLifecycle()
    val locale = Strings.locale
    var lastFocusSync by remember { mutableStateOf(System.currentTimeMillis()) }

    DisposableEffect(window) {
        val listener = object : WindowAdapter() {
            override fun windowLostFocus(e: WindowEvent?) {
                AppLifecycle.notifyBackground()
            }

            override fun windowGainedFocus(e: WindowEvent?) {
                viewModel.refreshToday()
                val now = System.currentTimeMillis()
                if (now - lastFocusSync > FOCUS_SYNC_MIN_INTERVAL_MS) {
                    lastFocusSync = now
                    viewModel.triggerSync()
                }
            }
        }
        window.addWindowFocusListener(listener)
        onDispose { window.removeWindowFocusListener(listener) }
    }

    DisposableEffect(Unit) {
        DesktopNotifications.onInAppNotification = { title, body ->
            viewModel.emitMessage("$title — $body")
        }
        onDispose { DesktopNotifications.onInAppNotification = null }
    }

    MenuBar {
        Menu(stringResource(R.string.menu_file), mnemonic = 'F') {
            Item(
                stringResource(R.string.new_task),
                shortcut = shortcut(Key.N),
                onClick = { viewModel.pendingAction.value = PendingAction.NewTask }
            )
            Item(
                stringResource(R.string.menu_new_list),
                shortcut = shortcut(Key.N, shift = true),
                onClick = { viewModel.pendingAction.value = PendingAction.NewList }
            )
            Item(
                stringResource(R.string.menu_paste_tasks),
                shortcut = shortcut(Key.V, shift = true),
                onClick = viewModel::pasteTasksFromClipboard
            )
            Separator()
            Item(
                stringResource(R.string.sync_now),
                enabled = account != null,
                shortcut = shortcut(Key.R),
                onClick = viewModel::triggerSync
            )
            Separator()
            Item(
                stringResource(R.string.settings_title),
                shortcut = shortcut(Key.Comma),
                onClick = { viewModel.pendingAction.value = PendingAction.Settings }
            )
            Separator()
            Item(stringResource(R.string.menu_quit), shortcut = shortcut(Key.Q), onClick = onQuit)
        }
        Menu(stringResource(R.string.menu_view), mnemonic = 'V') {
            Item(
                stringResource(R.string.smart_today),
                shortcut = shortcut(Key.One),
                onClick = { viewModel.pendingAction.value = PendingAction.OpenSmart(SmartView.TODAY) }
            )
            Item(
                stringResource(R.string.smart_important),
                shortcut = shortcut(Key.Two),
                onClick = { viewModel.pendingAction.value = PendingAction.OpenSmart(SmartView.IMPORTANT) }
            )
            Separator()
            Item(
                stringResource(R.string.menu_search),
                shortcut = shortcut(Key.F),
                onClick = { viewModel.pendingAction.value = PendingAction.FocusSearch }
            )
        }
    }

    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MisTareasTheme(darkTheme = darkTheme, amoled = settings.amoled) {
        Surface(modifier = Modifier.fillMaxSize()) {
            key(locale) {
                AppNavigationHost(
                    viewModel = viewModel,
                    currentLanguage = LanguageManager.current(),
                    onLanguageSelected = { language -> LanguageManager.set(language) }
                )
            }
        }
    }
}

private fun isOnScreen(x: Int, y: Int): Boolean = try {
    GraphicsEnvironment.getLocalGraphicsEnvironment().screenDevices.any { device ->
        device.defaultConfiguration.bounds.intersects(Rectangle(x, y, 120, 40))
    }
} catch (_: Exception) {
    false
}

private fun shortcut(key: Key, shift: Boolean = false) =
    if (Os.current == Os.MAC) KeyShortcut(key, meta = true, shift = shift)
    else KeyShortcut(key, ctrl = true, shift = shift)

private const val KEY_WIN_W = "window_width"
private const val KEY_WIN_H = "window_height"
private const val KEY_WIN_X = "window_x"
private const val KEY_WIN_Y = "window_y"
private const val KEY_WIN_MAXIMIZED = "window_maximized"
