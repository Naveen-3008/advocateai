package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.NyayaLanguage
import com.example.model.ResponseMode
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nyayaPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "nyaya_user_prefs"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_preference")
        val LANGUAGE = stringPreferencesKey("language_code")
        val RESPONSE_MODE = stringPreferencesKey("response_mode")
    }

    val themePreference: Flow<ThemePreference> = context.nyayaPrefsDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME]
        ThemePreference.entries.firstOrNull { it.name == raw } ?: ThemePreference.LIGHT
    }

    val preferredLanguage: Flow<NyayaLanguage> = context.nyayaPrefsDataStore.data.map { prefs ->
        NyayaLanguage.fromCode(prefs[Keys.LANGUAGE])
    }

    val responseMode: Flow<ResponseMode> = context.nyayaPrefsDataStore.data.map { prefs ->
        ResponseMode.fromCode(prefs[Keys.RESPONSE_MODE])
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.nyayaPrefsDataStore.edit { prefs ->
            prefs[Keys.THEME] = theme.name
        }
    }

    suspend fun setPreferredLanguage(language: NyayaLanguage) {
        context.nyayaPrefsDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun setResponseMode(mode: ResponseMode) {
        context.nyayaPrefsDataStore.edit { prefs ->
            prefs[Keys.RESPONSE_MODE] = mode.code
        }
    }
}
