package com.example

import android.app.Application
import com.example.data.BackupRestoreManager
import com.example.data.GasRepository
import com.example.data.local.GasDatabase
import com.example.data.prefs.UserPreferencesManager

class GasBardashtYarApp : Application() {
    lateinit var database: GasDatabase
        private set
    lateinit var repository: GasRepository
        private set
    lateinit var preferencesManager: UserPreferencesManager
        private set
    lateinit var backupRestoreManager: BackupRestoreManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = GasDatabase.getInstance(this)
        repository = GasRepository(database)
        preferencesManager = UserPreferencesManager(this)
        backupRestoreManager = BackupRestoreManager(database)
    }
}
