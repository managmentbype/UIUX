package com.chatvault.app.data.local

import android.content.Context
import java.security.MessageDigest

class BackupPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("chatvault_settings", Context.MODE_PRIVATE)

    var backupAllChats: Boolean
        get() = prefs.getBoolean(KEY_BACKUP_ALL_CHATS, true)
        set(value) = prefs.edit().putBoolean(KEY_BACKUP_ALL_CHATS, value).apply()

    var consentAccepted: Boolean
        get() = prefs.getBoolean(KEY_CONSENT_ACCEPTED, false)
        set(value) = prefs.edit().putBoolean(KEY_CONSENT_ACCEPTED, value).apply()

    fun hasPin(): Boolean = !prefs.getString(KEY_PIN_HASH, null).isNullOrEmpty()

    fun setPin(pin: String) {
        prefs.edit().putString(KEY_PIN_HASH, sha256(pin)).apply()
    }

    fun verifyPin(pin: String): Boolean {
        val saved = prefs.getString(KEY_PIN_HASH, null) ?: return false
        return saved == sha256(pin)
    }

    private fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val KEY_BACKUP_ALL_CHATS = "backup_all_chats"
        private const val KEY_CONSENT_ACCEPTED = "consent_accepted"
        private const val KEY_PIN_HASH = "pin_hash"
    }
}
