package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.loopPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "loop_india_prefs")

class LoopPreferences(private val context: Context) {
  private val keyThemeMode = stringPreferencesKey("theme_mode")
  private val keyLanguage = stringPreferencesKey("app_language")
  private val keyChatPrivacy = stringPreferencesKey("allow_messages_from")
  private val keyNotInterested = stringSetPreferencesKey("not_interested_videos")
  private val keyRecentSearches = stringPreferencesKey("recent_searches_csv")

  val themeMode: Flow<String> = context.loopPrefsDataStore.data.map { it[keyThemeMode] ?: "dark" }
  val appLanguage: Flow<String> = context.loopPrefsDataStore.data.map { it[keyLanguage] ?: "en" }
  val allowMessagesFrom: Flow<String> = context.loopPrefsDataStore.data.map { it[keyChatPrivacy] ?: "everyone" }
  val notInterestedVideoIds: Flow<Set<String>> = context.loopPrefsDataStore.data.map { it[keyNotInterested] ?: emptySet() }
  val recentSearches: Flow<List<String>> = context.loopPrefsDataStore.data.map { prefs ->
    prefs[keyRecentSearches]
      ?.split("|")
      ?.map { it.trim() }
      ?.filter { it.isNotBlank() }
      ?: emptyList()
  }

  suspend fun setThemeMode(mode: String) {
    context.loopPrefsDataStore.edit { it[keyThemeMode] = mode }
  }

  suspend fun setAppLanguage(langCode: String) {
    context.loopPrefsDataStore.edit { it[keyLanguage] = langCode }
  }

  suspend fun setAllowMessagesFrom(policy: String) {
    context.loopPrefsDataStore.edit { it[keyChatPrivacy] = policy }
  }

  suspend fun markNotInterested(videoId: String) {
    context.loopPrefsDataStore.edit { prefs ->
      val current = prefs[keyNotInterested] ?: emptySet()
      prefs[keyNotInterested] = (current + videoId).take(200).toSet()
    }
  }

  suspend fun addSearchHistory(query: String) {
    val clean = query.trim().replace("|", "")
    if (clean.length < 2) return
    context.loopPrefsDataStore.edit { prefs ->
      val existing = prefs[keyRecentSearches]
        ?.split("|")
        ?.map { it.trim() }
        ?.filter { it.isNotBlank() && !it.equals(clean, ignoreCase = true) }
        .orEmpty()
      prefs[keyRecentSearches] = (listOf(clean) + existing).take(10).joinToString("|")
    }
  }

  suspend fun clearSearchHistory() {
    context.loopPrefsDataStore.edit { it.remove(keyRecentSearches) }
  }
}
