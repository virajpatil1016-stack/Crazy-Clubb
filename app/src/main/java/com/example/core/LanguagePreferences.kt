package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "crazy_club_prefs")

class LanguagePreferences(private val context: Context) {
    private val keyLang = stringPreferencesKey("preferred_lang")

    val language: Flow<AppLanguage> = context.settingsDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[keyLang])
    }

    suspend fun setLanguage(lang: AppLanguage) {
        context.settingsDataStore.edit { prefs ->
            prefs[keyLang] = lang.code
        }
    }
}
