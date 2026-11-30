package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.kalarDataStore: DataStore<Preferences> by preferencesDataStore(name = "kalar_flix_prefs")

class AppPreferencesManager(private val context: Context) {

    val userSettingsFlow: Flow<UserSettings> = context.kalarDataStore.data.map { prefs ->
        UserSettings(
            language = AppLanguage.fromCode(prefs[KEY_LANGUAGE]),
            themeMode = ThemeMode.fromKey(prefs[KEY_THEME_MODE]),
            accentPreset = AccentPreset.fromKey(prefs[KEY_ACCENT_PRESET]),
            textSize = TextSizeOption.fromKey(prefs[KEY_TEXT_SIZE]),
            subtitleLanguage = SubtitleLanguageOption.fromKey(prefs[KEY_SUBTITLE_LANG]),
            contentDisplayMode = ContentDisplayMode.fromKey(prefs[KEY_CONTENT_DISPLAY]),
            notificationsEnabled = prefs[KEY_NOTIF_MASTER] ?: true,
            notifyNewMovies = prefs[KEY_NOTIF_MOVIES] ?: true,
            notifyNewEpisodes = prefs[KEY_NOTIF_EPISODES] ?: true,
            notifyAppUpdates = prefs[KEY_NOTIF_UPDATES] ?: true,
            resumePlaybackEnabled = prefs[KEY_RESUME_PLAYBACK] ?: true
        )
    }

    val languageFlow: Flow<AppLanguage> = context.kalarDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[KEY_LANGUAGE])
    }

    val myListIdsFlow: Flow<Set<String>> = context.kalarDataStore.data.map { prefs ->
        prefs[KEY_MY_LIST_IDS] ?: emptySet()
    }

    val previewHistoryOrderFlow: Flow<List<String>> = context.kalarDataStore.data.map { prefs ->
        val raw = prefs[KEY_PREVIEW_HISTORY_ORDER].orEmpty()
        if (raw.isBlank()) emptyList() else raw.split(",").filter { it.isNotBlank() }
    }

    val previewContinueClearedFlow: Flow<Boolean> = context.kalarDataStore.data.map { prefs ->
        prefs[KEY_PREVIEW_CONTINUE_CLEARED] ?: false
    }

    val previewHistoryClearedFlow: Flow<Boolean> = context.kalarDataStore.data.map { prefs ->
        prefs[KEY_PREVIEW_HISTORY_CLEARED] ?: false
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.kalarDataStore.edit { it[KEY_LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.kalarDataStore.edit { it[KEY_THEME_MODE] = mode.key }
    }

    suspend fun setAccentPreset(preset: AccentPreset) {
        context.kalarDataStore.edit { it[KEY_ACCENT_PRESET] = preset.key }
    }

    suspend fun setTextSize(option: TextSizeOption) {
        context.kalarDataStore.edit { it[KEY_TEXT_SIZE] = option.key }
    }

    suspend fun setSubtitleLanguage(option: SubtitleLanguageOption) {
        context.kalarDataStore.edit { it[KEY_SUBTITLE_LANG] = option.key }
    }

    suspend fun setContentDisplayMode(mode: ContentDisplayMode) {
        context.kalarDataStore.edit { it[KEY_CONTENT_DISPLAY] = mode.key }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.kalarDataStore.edit { it[KEY_NOTIF_MASTER] = enabled }
    }

    suspend fun setNotifyNewMovies(enabled: Boolean) {
        context.kalarDataStore.edit { it[KEY_NOTIF_MOVIES] = enabled }
    }

    suspend fun setNotifyNewEpisodes(enabled: Boolean) {
        context.kalarDataStore.edit { it[KEY_NOTIF_EPISODES] = enabled }
    }

    suspend fun setNotifyAppUpdates(enabled: Boolean) {
        context.kalarDataStore.edit { it[KEY_NOTIF_UPDATES] = enabled }
    }

    suspend fun setResumePlaybackEnabled(enabled: Boolean) {
        context.kalarDataStore.edit { it[KEY_RESUME_PLAYBACK] = enabled }
    }

    suspend fun resetSettingsToDefaults() {
        context.kalarDataStore.edit { prefs ->
            prefs.remove(KEY_THEME_MODE)
            prefs.remove(KEY_ACCENT_PRESET)
            prefs.remove(KEY_TEXT_SIZE)
            prefs.remove(KEY_SUBTITLE_LANG)
            prefs.remove(KEY_CONTENT_DISPLAY)
            prefs.remove(KEY_NOTIF_MASTER)
            prefs.remove(KEY_NOTIF_MOVIES)
            prefs.remove(KEY_NOTIF_EPISODES)
            prefs.remove(KEY_NOTIF_UPDATES)
            prefs.remove(KEY_RESUME_PLAYBACK)
        }
    }

    suspend fun toggleMyList(mediaId: String) {
        context.kalarDataStore.edit { prefs ->
            val current = prefs[KEY_MY_LIST_IDS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(mediaId)) {
                current.remove(mediaId)
            }
            prefs[KEY_MY_LIST_IDS] = current
        }
    }

    suspend fun setMyListIds(ids: Set<String>) {
        context.kalarDataStore.edit { prefs ->
            prefs[KEY_MY_LIST_IDS] = ids
        }
    }

    suspend fun clearMyListIds() {
        context.kalarDataStore.edit { prefs ->
            prefs.remove(KEY_MY_LIST_IDS)
        }
    }

    suspend fun recordPreviewHistory(mediaId: String) {
        if (mediaId.isBlank()) return
        context.kalarDataStore.edit { prefs ->
            val existing = prefs[KEY_PREVIEW_HISTORY_ORDER].orEmpty()
                .split(",")
                .filter { it.isNotBlank() && it != mediaId }
            val updated = (listOf(mediaId) + existing).take(25)
            prefs[KEY_PREVIEW_HISTORY_ORDER] = updated.joinToString(",")
            prefs[KEY_PREVIEW_HISTORY_CLEARED] = false
            prefs[KEY_PREVIEW_CONTINUE_CLEARED] = false
        }
    }

    suspend fun clearPreviewHistory() {
        context.kalarDataStore.edit { prefs ->
            prefs.remove(KEY_PREVIEW_HISTORY_ORDER)
            prefs[KEY_PREVIEW_HISTORY_CLEARED] = true
            prefs[KEY_PREVIEW_CONTINUE_CLEARED] = true
        }
    }

    suspend fun clearPreviewContinueWatching() {
        context.kalarDataStore.edit { prefs ->
            prefs[KEY_PREVIEW_CONTINUE_CLEARED] = true
        }
    }

    suspend fun clearUserData() {
        context.kalarDataStore.edit { prefs ->
            prefs.remove(KEY_MY_LIST_IDS)
            prefs.remove(KEY_PREVIEW_HISTORY_ORDER)
            prefs.remove(KEY_PREVIEW_CONTINUE_CLEARED)
            prefs.remove(KEY_PREVIEW_HISTORY_CLEARED)
        }
    }

    companion object {
        private val KEY_LANGUAGE = stringPreferencesKey("app_language")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_ACCENT_PRESET = stringPreferencesKey("accent_preset")
        private val KEY_TEXT_SIZE = stringPreferencesKey("text_size")
        private val KEY_SUBTITLE_LANG = stringPreferencesKey("subtitle_language")
        private val KEY_CONTENT_DISPLAY = stringPreferencesKey("content_display_mode")
        private val KEY_NOTIF_MASTER = booleanPreferencesKey("notif_master")
        private val KEY_NOTIF_MOVIES = booleanPreferencesKey("notif_new_movies")
        private val KEY_NOTIF_EPISODES = booleanPreferencesKey("notif_new_episodes")
        private val KEY_NOTIF_UPDATES = booleanPreferencesKey("notif_app_updates")
        private val KEY_RESUME_PLAYBACK = booleanPreferencesKey("resume_playback_enabled")

        private val KEY_MY_LIST_IDS = stringSetPreferencesKey("my_list_ids")
        private val KEY_PREVIEW_HISTORY_ORDER = stringPreferencesKey("preview_history_order")
        private val KEY_PREVIEW_CONTINUE_CLEARED = booleanPreferencesKey("preview_continue_cleared")
        private val KEY_PREVIEW_HISTORY_CLEARED = booleanPreferencesKey("preview_history_cleared")

        fun normalizeHttpsUrl(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return null
            if (!trimmed.startsWith("https://", ignoreCase = true)) return null
            val parsed = runCatching { java.net.URI(trimmed) }.getOrNull() ?: return null
            val host = parsed.host ?: return null
            if (host.equals("localhost", ignoreCase = true) || host == "127.0.0.1") return null
            return if (trimmed.endsWith("/")) trimmed else "$trimmed/"
        }
    }
}
