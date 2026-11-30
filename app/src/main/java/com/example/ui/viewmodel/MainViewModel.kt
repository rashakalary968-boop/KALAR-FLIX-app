package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CatalogBundle
import com.example.data.model.CatalogResult
import com.example.data.model.LoginResult
import com.example.data.model.MediaCategory
import com.example.data.model.MediaItem
import com.example.data.network.KalarFlixNetworkClient
import com.example.data.prefs.AccentPreset
import com.example.data.prefs.AppPreferencesManager
import com.example.data.prefs.ContentDisplayMode
import com.example.data.prefs.SubtitleLanguageOption
import com.example.data.prefs.TextSizeOption
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserSettings
import com.example.data.repository.KalarFlixRepository
import com.example.data.security.SecureSessionManager
import com.example.data.security.UserSession
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface AuthUiState {
    data object Checking : AuthUiState
    data object Unauthenticated : AuthUiState
    data class Authenticated(val session: UserSession) : AuthUiState
}

data class LoginFormState(
    val isLoading: Boolean = false,
    val errorTitle: String? = null,
    val errorMessage: String? = null,
    val needsServerConfig: Boolean = false
)

data class CatalogUiState(
    val isLoading: Boolean = false,
    val bundle: CatalogBundle = CatalogBundle(),
    val selectedCategory: MediaCategory = MediaCategory.ALL,
    val errorMessage: String? = null,
    val serverNotConfigured: Boolean = false
)

data class SearchUiState(
    val query: String = "",
    val category: MediaCategory = MediaCategory.ALL,
    val isSearching: Boolean = false,
    val results: List<MediaItem> = emptyList(),
    val errorMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = SecureSessionManager(application)
    private val preferencesManager = AppPreferencesManager(application)
    private val networkClient = KalarFlixNetworkClient(sessionManager)
    private val repository = KalarFlixRepository(
        context = application,
        sessionManager = sessionManager,
        preferencesManager = preferencesManager,
        networkClient = networkClient
    )

    val language: StateFlow<AppLanguage> = repository.languageFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppLanguage.KU)

    val userSettings: StateFlow<UserSettings> = repository.userSettingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSettings())

    val myListIds: StateFlow<Set<String>> = repository.myListIdsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val telegramUrl: String
        get() = repository.resolvedTelegramUrl()

    val isTestModeAllowed: Boolean
        get() = repository.isInternalTestModeAllowed()

    private val _authState = MutableStateFlow<AuthUiState>(AuthUiState.Checking)
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _loginFormState = MutableStateFlow(LoginFormState())
    val loginFormState: StateFlow<LoginFormState> = _loginFormState.asStateFlow()

    private val _catalogState = MutableStateFlow(CatalogUiState())
    val catalogState: StateFlow<CatalogUiState> = _catalogState.asStateFlow()

    private val _searchState = MutableStateFlow(SearchUiState())
    val searchState: StateFlow<SearchUiState> = _searchState.asStateFlow()

    private val _watchHistory = MutableStateFlow<List<MediaItem>>(emptyList())
    val watchHistory: StateFlow<List<MediaItem>> = _watchHistory.asStateFlow()

    private val _selectedMedia = MutableStateFlow<MediaItem?>(null)
    val selectedMedia: StateFlow<MediaItem?> = _selectedMedia.asStateFlow()

    private var searchJob: Job? = null

    init {
        bootstrapSession()
    }

    private fun bootstrapSession() {
        viewModelScope.launch {
            delay(1500L) // Smooth cinematic Splash intro duration
            val validSession = repository.validateExistingSession()
            if (validSession != null) {
                _authState.value = AuthUiState.Authenticated(validSession)
                loadCatalog()
                loadWatchHistory()
            } else {
                _authState.value = AuthUiState.Unauthenticated
            }
        }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            repository.setLanguage(lang)
            if (_authState.value is AuthUiState.Authenticated) {
                loadCatalog(_catalogState.value.selectedCategory)
                loadWatchHistory()
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setAccentPreset(preset: AccentPreset) {
        viewModelScope.launch { repository.setAccentPreset(preset) }
    }

    fun setTextSize(option: TextSizeOption) {
        viewModelScope.launch { repository.setTextSize(option) }
    }

    fun setSubtitleLanguage(option: SubtitleLanguageOption) {
        viewModelScope.launch { repository.setSubtitleLanguage(option) }
    }

    fun setContentDisplayMode(mode: ContentDisplayMode) {
        viewModelScope.launch { repository.setContentDisplayMode(mode) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setNotificationsEnabled(enabled) }
    }

    fun setNotifyNewMovies(enabled: Boolean) {
        viewModelScope.launch { repository.setNotifyNewMovies(enabled) }
    }

    fun setNotifyNewEpisodes(enabled: Boolean) {
        viewModelScope.launch { repository.setNotifyNewEpisodes(enabled) }
    }

    fun setNotifyAppUpdates(enabled: Boolean) {
        viewModelScope.launch { repository.setNotifyAppUpdates(enabled) }
    }

    fun setResumePlaybackEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setResumePlaybackEnabled(enabled) }
    }

    fun clearFavorites() {
        viewModelScope.launch { repository.clearFavorites() }
    }

    fun clearWatchHistory() {
        viewModelScope.launch {
            repository.clearWatchHistory()
            _watchHistory.value = emptyList()
            _catalogState.update { state ->
                state.copy(bundle = state.bundle.copy(continueWatching = emptyList()))
            }
        }
    }

    fun clearContinueWatching() {
        viewModelScope.launch {
            repository.clearContinueWatching()
            _catalogState.update { state ->
                state.copy(bundle = state.bundle.copy(continueWatching = emptyList()))
            }
        }
    }

    fun resetSettingsToDefaults() {
        viewModelScope.launch { repository.resetSettingsToDefaults() }
    }

    fun clearLoginError() {
        _loginFormState.update { it.copy(errorTitle = null, errorMessage = null, needsServerConfig = false) }
    }

    fun login(username: String, password: String) {
        val copy = AppStrings.forLanguage(language.value)
        if (username.isBlank() || password.isBlank()) {
            _loginFormState.value = LoginFormState(
                errorTitle = copy.loginFailedTitle,
                errorMessage = copy.enterCredentialsMessage
            )
            return
        }

        viewModelScope.launch {
            _loginFormState.value = LoginFormState(isLoading = true)
            when (val result = repository.login(username, password)) {
                is LoginResult.Success -> {
                    _loginFormState.value = LoginFormState()
                    _authState.value = AuthUiState.Authenticated(result.session)
                    loadCatalog()
                    loadWatchHistory()
                }
                LoginResult.ServerNotConfigured -> {
                    _loginFormState.value = LoginFormState(
                        errorTitle = copy.serverNotConfiguredTitle,
                        errorMessage = copy.serverNotConfiguredMessage,
                        needsServerConfig = true
                    )
                }
                is LoginResult.AccountDenied -> {
                    val reason = when {
                        result.status.equals("expired", ignoreCase = true) ->
                            buildString {
                                append(copy.accountExpiredError)
                                result.expiresAt?.let { append(" ($it)") }
                            }
                        result.status.equals("blocked", ignoreCase = true) ->
                            result.serverMessage ?: copy.accountBlockedError
                        else ->
                            result.serverMessage ?: copy.loginFailedTitle
                    }
                    _loginFormState.value = LoginFormState(
                        errorTitle = copy.loginFailedTitle,
                        errorMessage = reason
                    )
                }
                is LoginResult.Error -> {
                    _loginFormState.value = LoginFormState(
                        errorTitle = copy.loginFailedTitle,
                        errorMessage = result.message
                    )
                }
            }
        }
    }

    fun loadCatalog(category: MediaCategory = _catalogState.value.selectedCategory) {
        viewModelScope.launch {
            _catalogState.update { it.copy(isLoading = true, selectedCategory = category, errorMessage = null) }
            when (val result = repository.fetchCatalog(category)) {
                is CatalogResult.Success -> {
                    _catalogState.update {
                        it.copy(
                            isLoading = false,
                            bundle = result.bundle,
                            serverNotConfigured = false,
                            errorMessage = null
                        )
                    }
                    // Pre-populate search results when user opens Search
                    if (_searchState.value.query.isBlank()) {
                        _searchState.update { s ->
                            s.copy(results = result.bundle.itemsForCategory(s.category))
                        }
                    }
                    viewModelScope.launch { repository.syncFavoritesFromServer() }
                }
                CatalogResult.ServerNotConfigured -> {
                    _catalogState.update {
                        it.copy(isLoading = false, serverNotConfigured = true)
                    }
                }
                CatalogResult.Unauthorized -> {
                    _catalogState.update { it.copy(isLoading = false) }
                    _authState.value = AuthUiState.Unauthenticated
                }
                is CatalogResult.Error -> {
                    _catalogState.update {
                        it.copy(isLoading = false, errorMessage = result.message)
                    }
                }
            }
        }
    }

    fun loadWatchHistory() {
        viewModelScope.launch {
            _watchHistory.value = repository.fetchWatchHistory()
        }
    }

    fun selectCategory(category: MediaCategory) {
        _catalogState.update { it.copy(selectedCategory = category) }
        loadCatalog(category)
    }

    fun updateSearchQuery(query: String, category: MediaCategory = _searchState.value.category) {
        // Smart instant local filter while debounced server search executes
        val instantLocal = filterLocalItems(query, category)
        _searchState.update { it.copy(query = query, category = category, results = instantLocal) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(200L)
            executeSearch(query, category)
        }
    }

    fun updateSearchCategory(category: MediaCategory) {
        val currentQuery = _searchState.value.query
        val instantLocal = filterLocalItems(currentQuery, category)
        _searchState.update { it.copy(category = category, results = instantLocal) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            executeSearch(currentQuery, category)
        }
    }

    private fun filterLocalItems(query: String, category: MediaCategory): List<MediaItem> =
        KalarFlixRepository.filterMediaList(_catalogState.value.bundle.itemsForCategory(category), query, category)

    private suspend fun executeSearch(query: String, category: MediaCategory) {
        val trimmed = query.trim()
        val localItems = _catalogState.value.bundle.itemsForCategory(category)
        if (trimmed.isEmpty()) {
            _searchState.update { it.copy(isSearching = false, results = localItems, errorMessage = null) }
            return
        }

        _searchState.update { it.copy(isSearching = true, errorMessage = null) }
        when (val result = repository.searchCatalog(trimmed, category)) {
            is CatalogResult.Success -> {
                val merged = result.bundle.itemsForCategory(category)
                _searchState.update {
                    it.copy(isSearching = false, results = merged, errorMessage = null)
                }
            }
            CatalogResult.Unauthorized -> {
                _searchState.update { it.copy(isSearching = false) }
                _authState.value = AuthUiState.Unauthenticated
            }
            CatalogResult.ServerNotConfigured, is CatalogResult.Error -> {
                val filtered = filterLocalItems(trimmed, category)
                _searchState.update {
                    it.copy(
                        isSearching = false,
                        results = filtered,
                        errorMessage = (result as? CatalogResult.Error)?.message
                    )
                }
            }
        }
    }

    fun openMediaDetails(mediaId: String) {
        val existing = _catalogState.value.bundle.findById(mediaId)
            ?: _searchState.value.results.firstOrNull { it.id == mediaId }
            ?: _watchHistory.value.firstOrNull { it.id == mediaId }
        _selectedMedia.value = existing
        viewModelScope.launch {
            repository.fetchMediaDetails(mediaId)?.let { fresh ->
                _selectedMedia.value = fresh
            }
        }
    }

    fun toggleMyList(mediaId: String) {
        viewModelScope.launch {
            repository.toggleMyList(mediaId)
        }
    }

    fun recordWatchProgress(
        mediaId: String,
        episodeId: String? = null,
        positionMs: Long,
        durationMs: Long
    ) {
        if (!userSettings.value.resumePlaybackEnabled) return
        viewModelScope.launch {
            repository.recordWatchProgress(mediaId, episodeId, positionMs, durationMs)
            loadWatchHistory()
            if (isTestModeAllowed) {
                loadCatalog(_catalogState.value.selectedCategory)
            }
        }
    }

    fun recordMovieView(mediaId: String) {
        viewModelScope.launch {
            repository.recordMovieView(mediaId)
        }
    }

    fun refreshProfile() {
        viewModelScope.launch {
            val updated = repository.refreshProfile()
            if (updated == null) {
                _authState.value = AuthUiState.Unauthenticated
            } else {
                _authState.value = AuthUiState.Authenticated(updated)
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _catalogState.value = CatalogUiState()
            _searchState.value = SearchUiState()
            _watchHistory.value = emptyList()
            _selectedMedia.value = null
            _authState.value = AuthUiState.Unauthenticated
        }
    }
}
