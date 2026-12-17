package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.preferences.PreferencesManager
import com.example.data.repository.BitcoinSplitterRepository

class BitcoinSplitterApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val preferencesManager: PreferencesManager by lazy { PreferencesManager(this) }
    val repository: BitcoinSplitterRepository by lazy {
        BitcoinSplitterRepository(
            walletDao = database.walletDao(),
            distributionDao = database.distributionDao(),
            preferencesManager = preferencesManager
        )
    }
}
