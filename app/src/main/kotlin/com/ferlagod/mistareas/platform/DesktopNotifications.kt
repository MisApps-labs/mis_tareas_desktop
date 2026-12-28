// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.platform

import java.awt.GraphicsEnvironment
import java.awt.SystemTray
import java.awt.Toolkit
import java.awt.TrayIcon
import java.io.File
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO

/**
 * Notificaciones nativas multiplataforma:
 * - macOS: `osascript` (Notification Center)
 * - Linux: `notify-send` (si está instalado)
 * - Windows / alternativa: `SystemTray`
 */
object DesktopNotifications {

    @Volatile
    private var trayIcon: TrayIcon? = null

    /** Callback opcional para mostrar también un aviso en la interfaz cuando la ventana está activa. */
    @Volatile
    var onInAppNotification: ((title: String, body: String) -> Unit)? = null

    fun show(title: String, body: String) {
        onInAppNotification?.invoke(title, body)
        try {
            when (Os.current) {
                Os.MAC -> showMac(title, body)
                Os.LINUX -> if (!showLinux(title, body)) showTray(title, body)
                Os.WINDOWS -> showTray(title, body)
            }
        } catch (e: Exception) {
            Log.w("Notifications", "No se pudo mostrar la notificación del sistema", e)
        }
    }

    private fun showMac(title: String, body: String) {
        val script = """display notification "${escapeAppleScript(body)}" with title "${escapeAppleScript(title)}""""
        val proc = ProcessBuilder("osascript", "-e", script).redirectErrorStream(true).start()
        proc.waitFor(5, TimeUnit.SECONDS)
    }

    private fun escapeAppleScript(text: String): String =
        text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", "")

    private fun showLinux(title: String, body: String): Boolean {
        val notifySend = findExecutable("notify-send") ?: return false
        val proc = ProcessBuilder(
            notifySend,
            "--app-name=Mis Tareas",
            title,
            body
        ).redirectErrorStream(true).start()
        return proc.waitFor(5, TimeUnit.SECONDS) && proc.exitValue() == 0
    }

    private fun findExecutable(name: String): String? {
        val path = System.getenv("PATH") ?: return null
        return path.split(File.pathSeparator).asSequence()
            .map { File(it, name) }
            .firstOrNull { it.isFile && it.canExecute() }
            ?.absolutePath
    }

    private fun showTray(title: String, body: String) {
        if (GraphicsEnvironment.isHeadless() || !SystemTray.isSupported()) return
        val icon = trayIcon ?: synchronized(this) {
            trayIcon ?: runCatching {
                val img = DesktopNotifications::class.java.getResourceAsStream("/${Drawables.LOGO_ROUND}")
                    ?.use { ImageIO.read(it) }
                    ?: Toolkit.getDefaultToolkit().createImage(ByteArray(0))
                TrayIcon(img, "Mis Tareas").apply {
                    isImageAutoSize = true
                    SystemTray.getSystemTray().add(this)
                }
            }.getOrNull()?.also { trayIcon = it }
        }
        icon?.displayMessage(title, body, TrayIcon.MessageType.INFO)
    }

    fun dispose() {
        trayIcon?.let { icon ->
            runCatching { SystemTray.getSystemTray().remove(icon) }
        }
        trayIcon = null
    }
}
