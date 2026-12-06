package com.vahanbook.app

import android.app.Application
import com.vahanbook.app.auth.AuthRepository
import com.vahanbook.app.data.backup.LocalJsonBackupManager
import com.vahanbook.app.data.remote.FirestoreDataSource
import com.vahanbook.app.data.repository.VahanBookRepository

class VahanBookApplication : Application() {

    val authRepository: AuthRepository by lazy { AuthRepository() }

    val localJsonBackupManager: LocalJsonBackupManager by lazy {
        LocalJsonBackupManager(applicationContext)
    }

    val firestoreDataSource: FirestoreDataSource by lazy { FirestoreDataSource() }

    val repository: VahanBookRepository by lazy {
        VahanBookRepository(
            firestoreDataSource = firestoreDataSource,
            authRepository = authRepository,
            backupManager = localJsonBackupManager
        )
    }
}
