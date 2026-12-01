package com.example.asanquran.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.asanquran.domain.model.AppLanguage
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "asan_quran_prefs")

/**
 * The chosen app language.
 *
 * Reading it back happens through [com.example.asanquran.presentation.utils.LocalePreferenceManager],
 * which is tied to `AppCompatDelegate`'s per-app locale — that is the value the whole UI
 * actually inflates with. Keeping a second read path here would mean two sources for one
 * setting, so this class only writes.
 */
@Singleton
class PreferencesDataSource @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val dataStore = context.dataStore

    suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { it[LANGUAGE_KEY] = language.code }
    }

    private companion object {
        val LANGUAGE_KEY = stringPreferencesKey("language")
    }
}
