package io.github.heliokii.campustrackr.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.heliokii.campustrackr.theme.ThemeSetting
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

private val Context.settingsStore by preferencesDataStore(name = "campustrackr_settings")

class SettingsStore(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme")
    private val seenHomeKey = booleanPreferencesKey("seen_home")

    private val _themeMode = MutableStateFlow(ThemeSetting.SYSTEM)
    val themeMode: StateFlow<ThemeSetting> = _themeMode.asStateFlow()

    @Volatile
    var seenHome: Boolean = false
        private set

    suspend fun load() {
        runCatching {
            val prefs = context.settingsStore.data.first()
            val raw = prefs[themeKey]
            _themeMode.value = ThemeSetting.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ThemeSetting.SYSTEM
            seenHome = prefs[seenHomeKey] ?: false
        }
    }

    suspend fun setThemeMode(mode: ThemeSetting) {
        _themeMode.value = mode
        context.settingsStore.edit { it[themeKey] = mode.name }
    }

    suspend fun markHomeSeen() {
        if (seenHome) return
        seenHome = true
        context.settingsStore.edit { it[seenHomeKey] = true }
    }
}
