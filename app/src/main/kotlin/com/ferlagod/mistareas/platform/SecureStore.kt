// SPDX-License-Identifier: GPL-3.0-or-later
// Copyright (C) 2026 ferlagod
// Mis Tareas — https://github.com/MisApps-labs/mis_tareas_desktop

package com.ferlagod.mistareas.platform

import com.github.javakeyring.Keyring
import org.json.JSONObject
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermissions
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Almacén cifrado para credenciales de Nextcloud (sustituye a EncryptedSharedPreferences).
 *
 * Los valores se guardan en `secure.dat`, cifrado con AES-256-GCM. La clave vive en el
 * llavero del sistema (Keychain en macOS, Credential Manager en Windows, Secret Service en Linux).
 * Si no hay llavero disponible, se usa `secure.key` legible solo por el usuario (`rw-------`).
 */
class SecureStore(private val dir: File, private val useKeyring: Boolean = true) {

    private val dataFile = File(dir, DATA_FILE)
    private val keyFile = File(dir, KEY_FILE)
    private val values = LinkedHashMap<String, String>()
    private val key: SecretKey = loadOrCreateKey()

    init {
        load()
    }

    @Synchronized
    fun getString(name: String): String? = values[name]

    @Synchronized
    fun getLong(name: String, default: Long): Long = values[name]?.toLongOrNull() ?: default

    @Synchronized
    fun edit(block: MutableMap<String, String>.() -> Unit) {
        values.block()
        save()
    }

    @Synchronized
    fun clear() {
        values.clear()
        save()
    }

    private fun load() {
        if (!dataFile.isFile) return
        try {
            val plain = decryptBytes(dataFile.readBytes(), key, AAD)
            val json = JSONObject(String(plain, Charsets.UTF_8))
            json.keys().forEach { values[it] = json.getString(it) }
        } catch (e: Exception) {
            Log.w(TAG, "Almacén seguro ilegible (¿se perdió la clave del llavero?); se reinicia", e)
            dataFile.delete()
            values.clear()
        }
    }

    private fun save() {
        try {
            dir.mkdirs()
            val json = JSONObject()
            values.forEach { (k, v) -> json.put(k, v) }
            val encrypted = encryptBytes(json.toString().toByteArray(Charsets.UTF_8), key, AAD)
            val tmp = File(dir, "$DATA_FILE.tmp")
            tmp.writeBytes(encrypted)
            restrictToOwner(tmp)
            try {
                Files.move(tmp.toPath(), dataFile.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(tmp.toPath(), dataFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } catch (e: Exception) {
            Log.e(TAG, "No se pudo guardar el almacén seguro", e)
        }
    }

    private fun loadOrCreateKey(): SecretKey {
        if (keyFile.isFile) {
            decodeKey(keyFile.readText().trim())?.let { return it }
        }

        val keyring = if (!useKeyring) null else try {
            Keyring.create()
        } catch (e: Throwable) {
            Log.w(TAG, "Llavero del sistema no disponible", e)
            null
        }

        if (keyring != null) {
            try {
                decodeKey(keyring.getPassword(KEYRING_SERVICE, KEYRING_ACCOUNT))?.let { return it }
            } catch (_: Throwable) {
                // Todavía no existe la entrada.
            }
        }

        val raw = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val encoded = Base64.getEncoder().encodeToString(raw)
        val storedInKeyring = keyring != null && try {
            keyring.setPassword(KEYRING_SERVICE, KEYRING_ACCOUNT, encoded)
            true
        } catch (e: Throwable) {
            Log.w(TAG, "No se pudo guardar la clave en el llavero", e)
            false
        }
        if (!storedInKeyring) {
            Log.w(TAG, "La clave del almacén seguro se guarda en ${keyFile.path} (solo legible por el usuario)")
            dir.mkdirs()
            keyFile.writeText(encoded)
            restrictToOwner(keyFile)
        }
        dataFile.delete()
        return SecretKeySpec(raw, "AES")
    }

    private fun decodeKey(encoded: String?): SecretKey? = try {
        encoded?.let { Base64.getDecoder().decode(it) }?.takeIf { it.size == 32 }?.let { SecretKeySpec(it, "AES") }
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun restrictToOwner(file: File) {
        try {
            Files.setPosixFilePermissions(file.toPath(), PosixFilePermissions.fromString("rw-------"))
        } catch (_: UnsupportedOperationException) {
            file.setReadable(false, false); file.setReadable(true, true)
            file.setWritable(false, false); file.setWritable(true, true)
        } catch (_: Exception) {
        }
    }

    private companion object {
        const val TAG = "SecureStore"
        const val DATA_FILE = "secure.dat"
        const val KEY_FILE = "secure.key"
        const val AAD = "mistareas-secure-store-v1"
        const val KEYRING_SERVICE = "Mis Tareas"
        const val KEYRING_ACCOUNT = "local-storage-key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_LENGTH = 12
        const val TAG_BITS = 128

        val random = SecureRandom()

        fun encryptBytes(plain: ByteArray, key: SecretKey, aad: String): ByteArray {
            val iv = ByteArray(IV_LENGTH).also(random::nextBytes)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            cipher.updateAAD(aad.toByteArray(Charsets.UTF_8))
            return iv + cipher.doFinal(plain)
        }

        fun decryptBytes(combined: ByteArray, key: SecretKey, aad: String): ByteArray {
            require(combined.size >= IV_LENGTH + TAG_BITS / 8) { "Payload demasiado corto" }
            val iv = combined.copyOfRange(0, IV_LENGTH)
            val body = combined.copyOfRange(IV_LENGTH, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            cipher.updateAAD(aad.toByteArray(Charsets.UTF_8))
            return cipher.doFinal(body)
        }
    }
}
