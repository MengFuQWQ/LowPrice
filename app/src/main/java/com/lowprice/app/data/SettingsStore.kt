package com.lowprice.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lowprice.app.domain.AppSettings
import com.lowprice.app.domain.Platform
import com.lowprice.app.domain.SortOption
import com.lowprice.app.domain.ThemeMode
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "lowprice_settings"
)

class SettingsStore(context: Context) {

    private val dataStore = context.applicationContext.settingsDataStore

    val settings: Flow<AppSettings> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            AppSettings(
                defaultPlatform = preferences[KEY_DEFAULT_PLATFORM]
                    ?.let(Platform::fromStorage)
                    ?: Platform.TAOBAO,
                defaultSort = preferences[KEY_DEFAULT_SORT]
                    ?.let(SortOption::fromStorage)
                    ?: SortOption.RECENT,
                themeMode = preferences[KEY_THEME_MODE]
                    ?.let(ThemeMode::fromStorage)
                    ?: ThemeMode.SYSTEM
            )
        }

    suspend fun setDefaultPlatform(platform: Platform) {
        dataStore.edit { it[KEY_DEFAULT_PLATFORM] = platform.storageKey }
    }

    suspend fun setDefaultSort(sort: SortOption) {
        dataStore.edit { it[KEY_DEFAULT_SORT] = sort.storageKey }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[KEY_THEME_MODE] = mode.storageKey }
    }

    val customTags: Flow<List<String>> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences ->
            preferences[KEY_CUSTOM_TAGS].orEmpty().sorted()
        }

    suspend fun addCustomTag(raw: String) {
        val tag = raw.trim().take(MAX_TAG_LENGTH)
        if (tag.isEmpty()) return
        dataStore.edit { preferences ->
            preferences[KEY_CUSTOM_TAGS] = preferences[KEY_CUSTOM_TAGS].orEmpty() + tag
        }
    }

    private companion object {
        const val MAX_TAG_LENGTH = 8
        val KEY_DEFAULT_PLATFORM = stringPreferencesKey("default_platform")
        val KEY_DEFAULT_SORT = stringPreferencesKey("default_sort")
        val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        val KEY_CUSTOM_TAGS = stringSetPreferencesKey("custom_tags")
    }
}
