package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppSettings
import com.example.domain.model.BtcUnits
import com.example.domain.model.FeeTier
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "bitcoin_splitter_prefs")

class PreferencesManager(private val context: Context) {

    private object Keys {
        val BTC_PRECISION = intPreferencesKey("btc_precision")
        val SHOW_SATOSHIS = booleanPreferencesKey("show_satoshis")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_FEE_TIER = stringPreferencesKey("default_fee_tier")
        val AVAILABLE_BALANCE_SATS = longPreferencesKey("available_balance_sats")
        val HAS_SEEDED_DEMO_DATA = booleanPreferencesKey("has_seeded_demo_data")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val precision = (prefs[Keys.BTC_PRECISION] ?: 8).coerceIn(2, 8)
        val showSatoshis = prefs[Keys.SHOW_SATOSHIS] ?: true
        val themeMode = prefs[Keys.THEME_MODE]?.let { raw ->
            runCatching { AppThemeMode.valueOf(raw) }.getOrNull()
        } ?: AppThemeMode.DARK_FINTECH
        val feeTier = prefs[Keys.DEFAULT_FEE_TIER]?.let { raw ->
            runCatching { FeeTier.valueOf(raw) }.getOrNull()
        } ?: FeeTier.STANDARD
        val balance = prefs[Keys.AVAILABLE_BALANCE_SATS] ?: BtcUnits.DEFAULT_DEMO_BALANCE_SATS

        AppSettings(
            btcPrecision = precision,
            showSatoshis = showSatoshis,
            themeMode = themeMode,
            defaultFeeTier = feeTier,
            availableBalanceSats = balance
        )
    }

    suspend fun hasSeededDemoData(): Boolean {
        return context.dataStore.data.first()[Keys.HAS_SEEDED_DEMO_DATA] ?: false
    }

    suspend fun markDemoDataSeeded(seeded: Boolean = true) {
        context.dataStore.edit { it[Keys.HAS_SEEDED_DEMO_DATA] = seeded }
    }

    suspend fun setBtcPrecision(precision: Int) {
        context.dataStore.edit { it[Keys.BTC_PRECISION] = precision.coerceIn(2, 8) }
    }

    suspend fun setShowSatoshis(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_SATOSHIS] = show }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultFeeTier(tier: FeeTier) {
        context.dataStore.edit { it[Keys.DEFAULT_FEE_TIER] = tier.name }
    }

    suspend fun setAvailableBalanceSats(balanceSats: Long) {
        context.dataStore.edit { it[Keys.AVAILABLE_BALANCE_SATS] = balanceSats.coerceAtLeast(0L) }
    }

    suspend fun resetDemoBalance() {
        setAvailableBalanceSats(BtcUnits.DEFAULT_DEMO_BALANCE_SATS)
    }
}
