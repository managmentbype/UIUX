package com.chatvault.app

import android.app.Application
import com.chatvault.app.data.local.AppDatabase
import com.chatvault.app.data.local.BackupPreferences
import com.chatvault.app.data.repository.ChatRepository

class ChatVaultApp : Application() {

    lateinit var database: AppDatabase
        private set
    lateinit var preferences: BackupPreferences
        private set
    lateinit var repository: ChatRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        preferences = BackupPreferences(this)
        repository = ChatRepository(database.chatDao(), preferences)
    }
}
