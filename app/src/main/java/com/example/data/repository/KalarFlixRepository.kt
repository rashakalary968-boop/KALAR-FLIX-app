package com.example.data.repository

import android.content.Context
import com.example.data.model.CatalogBundle
import com.example.data.model.CatalogResult
import com.example.data.model.EpisodeItem
import com.example.data.model.LoginResult
import com.example.data.model.MediaCategory
import com.example.data.model.MediaItem
import com.example.data.model.PreviewCatalogFactory
import com.example.data.model.buildSupabaseCatalogBundle
import com.example.data.model.toDomain
import com.example.data.network.KalarFlixNetworkClient
import com.example.data.network.ServerConfig
import com.example.data.network.SupabaseApiService
import com.example.data.network.SupabaseFavoriteUpsert
import com.example.data.network.SupabaseIncrementViewsRpcRequest
import com.example.data.network.SupabasePasswordGrantRequest
import com.example.data.network.SupabaseProfileDto
import com.example.data.network.SupabaseRefreshTokenRequest
import com.example.data.network.SupabaseResolveEmailRpcRequest
import com.example.data.network.SupabaseWatchHistoryDto
import com.example.data.network.SupabaseWatchHistoryUpsert
import com.example.data.prefs.AccentPreset
import com.example.data.prefs.AppPreferencesManager
import com.example.data.prefs.ContentDisplayMode
import com.example.data.prefs.SubtitleLanguageOption
import com.example.data.prefs.TextSizeOption
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserSettings
import com.example.data.security.SecureSessionManager
import com.example.data.security.TestModeConfig
import com.example.data.security.UserSession
import com.example.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import retrofit2.Response
import java.time.Instant

class KalarFlixRepository(
    @Suppress("UNUSED_PARAMETER") private val context: Context,
    private val sessionManager: SecureSessionManager,
    private val preferencesManager: AppPreferencesManager,
    private val networkClient: KalarFlixNetworkClient
) {
    val languageFlow: Flow<AppLanguage> = preferencesManager.languageFlow
    val userSettingsFlow: Flow<UserSettings> = preferencesManager.userSettingsFlow
    val myListIdsFlow: Flow<Set<String>> = preferencesManager.myListIdsFlow
    val previewHistoryOrderFlow: Flow<List<String>> = preferencesManager.previewHistoryOrderFlow

    fun resolvedServerBaseUrl(): String = ServerConfig.resolvedSupabaseUrl()
    fun resolvedTelegramUrl(): String = ServerConfig.resolvedTelegramUrl()
    fun isSupabaseConfigured(): Boolean = ServerConfig.isSupabaseConfigured()
    fun isInternalTestModeAllowed(): Boolean =
        TestModeConfig.isInternalTestAllowed(ServerConfig.resolvedSupabaseAnonKey())

    suspend fun setLanguage(language: AppLanguage) = preferencesManager.setLanguage(language)
    suspend fun setThemeMode(mode: ThemeMode) = preferencesManager.setThemeMode(mode)
    suspend fun setAccentPreset(preset: AccentPreset) = preferencesManager.setAccentPreset(preset)
    suspend fun setTextSize(option: TextSizeOption) = preferencesManager.setTextSize(option)
    suspend fun setSubtitleLanguage(option: SubtitleLanguageOption) = preferencesManager.setSubtitleLanguage(option)
    suspend fun setContentDisplayMode(mode: ContentDisplayMode) = preferencesManager.setContentDisplayMode(mode)
    suspend fun setNotificationsEnabled(enabled: Boolean) = preferencesManager.setNotificationsEnabled(enabled)
    suspend fun setNotifyNewMovies(enabled: Boolean) = preferencesManager.setNotifyNewMovies(enabled)
    suspend fun setNotifyNewEpisodes(enabled: Boolean) = preferencesManager.setNotifyNewEpisodes(enabled)
    suspend fun setNotifyAppUpdates(enabled: Boolean) = preferencesManager.setNotifyAppUpdates(enabled)
    suspend fun setResumePlaybackEnabled(enabled: Boolean) = preferencesManager.setResumePlaybackEnabled(enabled)
    suspend fun resetSettingsToDefaults() = preferencesManager.resetSettingsToDefaults()

    // =========================================================================
    // AUTHENTICATION (Supabase Auth + `profiles` status & expires_at checks)
    // =========================================================================

    fun getLocalSession(): UserSession? = sessionManager.getSession()

    suspend fun login(username: String, password: String): LoginResult {
        val trimmedUser = username.trim()

        // Debug Test Mode ONLY when SUPABASE_ANON_KEY has not yet been provided in Secrets
        if (!isSupabaseConfigured()) {
            if (isInternalTestModeAllowed() &&
                TestModeConfig.matchesInternalCredentials(trimmedUser, password)
            ) {
                val expiryIso = Instant.now().plusSeconds(30L * 86_400L).toString()
                val previewSession = UserSession(
                    token = TEST_PREVIEW_TOKEN,
                    username = TestModeConfig.INTERNAL_TEST_USERNAME,
                    status = "active",
                    expiresAt = expiryIso,
                    displayName = "KALAR Test Mode",
                    userId = "debug-test-user"
                )
                sessionManager.saveSession(previewSession)
                return LoginResult.Success(previewSession)
            }
            return LoginResult.ServerNotConfigured
        }

        val supabase = networkClient.getSupabaseService()
            ?: return LoginResult.ServerNotConfigured

        return try {
            val candidateEmails = resolveLoginEmails(supabase, trimmedUser)
            if (candidateEmails.isEmpty()) {
                return LoginResult.Error("No valid account email found for username \"$trimmedUser\".")
            }

            var authResponse: Response<com.example.data.network.SupabaseAuthResponse>? = null
            for (candidateEmail in candidateEmails) {
                val attempt = supabase.signInWithPassword(
                    SupabasePasswordGrantRequest(
                        email = candidateEmail,
                        password = password
                    )
                )
                authResponse = attempt
                if (attempt.isSuccessful) break
            }

            val finalAuth = authResponse
                ?: return LoginResult.Error("Unable to reach Supabase authentication service.")

            if (!finalAuth.isSuccessful) {
                val errBody = runCatching { finalAuth.errorBody()?.string() }.getOrNull()
                val parsed = networkClient.parseError(errBody)
                return LoginResult.Error(
                    parsed?.bestMessage() ?: "Invalid username or password (HTTP ${finalAuth.code()})."
                )
            }

            val authBody = finalAuth.body()
                ?: return LoginResult.Error("Empty response received from Supabase Auth.")
            val accessToken = authBody.accessToken?.trim().orEmpty()
            val refreshToken = authBody.refreshToken?.trim().orEmpty()
            val userId = authBody.user?.id?.trim().orEmpty()

            if (accessToken.isBlank() || userId.isBlank()) {
                return LoginResult.Error(
                    authBody.errorDescription ?: authBody.message ?: "Authentication token missing."
                )
            }

            val bearer = "Bearer $accessToken"
            val profile = fetchProfileForUser(supabase, bearer, userId, trimmedUser)
            if (profile == null) {
                runCatching { supabase.logout(bearer) }
                return LoginResult.AccountDenied(
                    status = "blocked",
                    expiresAt = null,
                    serverMessage = "Account profile not found or inactive."
                )
            }

            val status = profile.resolvedStatus()
            val expiresAt = profile.resolvedExpiresAt()
            val session = UserSession(
                token = accessToken,
                username = profile.username?.takeIf { it.isNotBlank() } ?: trimmedUser,
                status = status,
                expiresAt = expiresAt,
                displayName = profile.resolvedDisplayName(),
                avatarUrl = profile.avatarUrl?.takeIf { it.isNotBlank() },
                userId = userId,
                refreshToken = refreshToken
            )

            if (!session.isActiveAndValid()) {
                runCatching { supabase.logout(bearer) }
                sessionManager.clearSession()
                val denialStatus = when {
                    !status.equals("active", ignoreCase = true) -> status
                    else -> "expired"
                }
                return LoginResult.AccountDenied(
                    status = denialStatus,
                    expiresAt = expiresAt.ifBlank { null },
                    serverMessage = null
                )
            }

            sessionManager.saveSession(session)
            runCatching { syncFavoritesFromServer() }
            LoginResult.Success(session)
        } catch (e: Exception) {
            LoginResult.Error(
                e.localizedMessage ?: "Unable to connect to KALAR FLIX Supabase server."
            )
        }
    }

    private suspend fun resolveLoginEmails(
        supabase: SupabaseApiService,
        username: String
    ): List<String> {
        if (username.contains("@")) return listOf(username)

        val candidates = linkedSetOf<String>()

        // 1. Prefer SECURITY DEFINER RPC `resolve_login_email(p_username)`
        runCatching {
            val rpcRes = supabase.resolveLoginEmail(SupabaseResolveEmailRpcRequest(username))
            if (rpcRes.isSuccessful) {
                rpcRes.body()?.trim()?.takeIf { it.contains("@") }?.let { candidates.add(it) }
            }
        }

        // 2. Fallback: direct query on `profiles` if readable
        if (candidates.isEmpty()) {
            runCatching {
                val profRes = supabase.getProfilesByUsername(usernameFilter = "ilike.$username")
                if (profRes.isSuccessful) {
                    profRes.body()?.firstOrNull()?.email?.trim()
                        ?.takeIf { it.contains("@") }
                        ?.let { candidates.add(it) }
                }
            }
        }

        // 3. Fallback domain conventions if Admin Website creates username-backed auth users
        val normalized = username.lowercase().replace("\\s+".toRegex(), "")
        if (normalized.isNotBlank()) {
            candidates.add("$normalized@kalarflix.app")
            candidates.add("$normalized@kalarflix.com")
        }
        return candidates.toList()
    }

    private suspend fun fetchProfileForUser(
        supabase: SupabaseApiService,
        bearer: String,
        userId: String,
        usernameFallback: String
    ): SupabaseProfileDto? {
        if (userId.isNotBlank()) {
            val byId = runCatching {
                supabase.getProfilesById(bearerToken = bearer, idFilter = "eq.$userId")
            }.getOrNull()
            if (byId != null && byId.isSuccessful) {
                byId.body()?.firstOrNull()?.let { return it }
            }
        }

        if (usernameFallback.isNotBlank()) {
            val byUsername = runCatching {
                supabase.getProfilesByUsername(
                    bearerToken = bearer,
                    usernameFilter = "ilike.$usernameFallback"
                )
            }.getOrNull()
            if (byUsername != null && byUsername.isSuccessful) {
                byUsername.body()?.firstOrNull()?.let { return it }
            }
        }
        return null
    }

    suspend fun validateExistingSession(): UserSession? {
        val local = sessionManager.getSession() ?: return null
        if (!local.isActiveAndValid()) {
            sessionManager.clearSession()
            return null
        }

        if (local.token == TEST_PREVIEW_TOKEN) {
            return if (isInternalTestModeAllowed()) local else {
                sessionManager.clearSession()
                null
            }
        }

        if (!isSupabaseConfigured()) {
            sessionManager.clearSession()
            return null
        }

        return verifyAndRefreshAgainstSupabase(local, strictClearOnNetworkFail = false)
    }

    suspend fun refreshProfile(): UserSession? {
        val current = sessionManager.getSession() ?: return null
        if (current.token == TEST_PREVIEW_TOKEN) {
            return if (isInternalTestModeAllowed()) current else {
                sessionManager.clearSession()
                null
            }
        }
        if (!isSupabaseConfigured()) return current
        return verifyAndRefreshAgainstSupabase(current, strictClearOnNetworkFail = false)
    }

    private suspend fun verifyAndRefreshAgainstSupabase(
        current: UserSession,
        strictClearOnNetworkFail: Boolean
    ): UserSession? {
        val supabase = networkClient.getSupabaseService() ?: return current
        var activeSession = current

        return try {
            var bearer = "Bearer ${activeSession.token}"
            var userRes = supabase.getAuthUser(bearer)

            if (userRes.code() in listOf(401, 403) && activeSession.refreshToken.isNotBlank()) {
                val refreshedSession = tryRefreshToken(supabase, activeSession)
                if (refreshedSession == null) {
                    sessionManager.clearSession()
                    return null
                }
                activeSession = refreshedSession
                bearer = "Bearer ${activeSession.token}"
                userRes = supabase.getAuthUser(bearer)
            }

            if (userRes.code() in listOf(401, 403)) {
                sessionManager.clearSession()
                return null
            }

            val resolvedUserId = userRes.body()?.id?.takeIf { it.isNotBlank() } ?: activeSession.userId
            val profile = fetchProfileForUser(
                supabase = supabase,
                bearer = bearer,
                userId = resolvedUserId,
                usernameFallback = activeSession.username
            ) ?: return activeSession

            val updated = activeSession.copy(
                userId = resolvedUserId,
                username = profile.username?.takeIf { it.isNotBlank() } ?: activeSession.username,
                displayName = profile.resolvedDisplayName() ?: activeSession.displayName,
                avatarUrl = profile.avatarUrl?.takeIf { it.isNotBlank() } ?: activeSession.avatarUrl,
                status = profile.resolvedStatus(),
                expiresAt = profile.resolvedExpiresAt()
            )

            if (updated.isActiveAndValid()) {
                sessionManager.saveSession(updated)
                updated
            } else {
                runCatching { supabase.logout(bearer) }
                sessionManager.clearSession()
                null
            }
        } catch (_: Exception) {
            if (strictClearOnNetworkFail) null else activeSession
        }
    }

    private suspend fun tryRefreshToken(
        supabase: SupabaseApiService,
        current: UserSession
    ): UserSession? {
        if (current.refreshToken.isBlank()) return null
        val res = runCatching {
            supabase.refreshSessionToken(SupabaseRefreshTokenRequest(current.refreshToken))
        }.getOrNull() ?: return null
        if (!res.isSuccessful) return null
        val body = res.body() ?: return null
        val newToken = body.accessToken?.trim().orEmpty()
        if (newToken.isBlank()) return null
        val updated = current.copy(
            token = newToken,
            refreshToken = body.refreshToken?.trim()?.takeIf { it.isNotBlank() } ?: current.refreshToken,
            userId = body.user?.id?.trim()?.takeIf { it.isNotBlank() } ?: current.userId
        )
        sessionManager.saveSession(updated)
        return updated
    }

    suspend fun logout() {
        val session = sessionManager.getSession()
        if (isSupabaseConfigured() && session != null && session.token != TEST_PREVIEW_TOKEN) {
            val supabase = networkClient.getSupabaseService()
            runCatching { supabase?.logout("Bearer ${session.token}") }
        }
        sessionManager.clearSession()
        preferencesManager.clearUserData()
    }

    // =========================================================================
    // MOVIES & SERIES CATALOG (Dynamic from Supabase)
    // =========================================================================

    suspend fun fetchCatalog(@Suppress("UNUSED_PARAMETER") category: MediaCategory? = null): CatalogResult {
        val lang = preferencesManager.languageFlow.first()
        val session = sessionManager.getSession()

        if (isInternalTestModeAllowed() && session?.token == TEST_PREVIEW_TOKEN) {
            val preview = PreviewCatalogFactory.build(lang)
            val hideContinue = preferencesManager.previewContinueClearedFlow.first() ||
                preferencesManager.previewHistoryClearedFlow.first()
            val ordered = preferencesManager.previewHistoryOrderFlow.first()
                .mapNotNull { id -> preview.findById(id) }
            val resolvedContinue = if (hideContinue) {
                emptyList()
            } else if (ordered.isNotEmpty()) {
                (ordered + preview.continueWatching).distinctBy { it.id }
            } else {
                preview.continueWatching
            }
            return CatalogResult.Success(preview.copy(continueWatching = resolvedContinue))
        }

        if (!isSupabaseConfigured()) return CatalogResult.ServerNotConfigured
        val supabase = networkClient.getSupabaseService() ?: return CatalogResult.ServerNotConfigured

        return try {
            var moviesRes = supabase.getMovies(order = "created_at.desc")
            if (moviesRes.code() in listOf(401, 403) && session != null) {
                val refreshed = tryRefreshToken(supabase, session)
                if (refreshed != null) {
                    moviesRes = supabase.getMovies(order = "created_at.desc")
                }
            }

            when {
                moviesRes.isSuccessful -> {
                    val movies = moviesRes.body().orEmpty()
                    val episodesByMovie = fetchEpisodesGrouped(supabase)
                    val history = fetchRawWatchHistory(supabase, sessionManager.getSession()?.userId.orEmpty())
                    CatalogResult.Success(
                        buildSupabaseCatalogBundle(
                            movies = movies,
                            episodesByMovieId = episodesByMovie,
                            watchHistory = history
                        )
                    )
                }
                moviesRes.code() in listOf(401, 403) -> {
                    sessionManager.clearSession()
                    CatalogResult.Unauthorized
                }
                else -> {
                    val errBody = runCatching { moviesRes.errorBody()?.string() }.getOrNull()
                    val parsed = networkClient.parseError(errBody)
                    CatalogResult.Error(
                        parsed?.bestMessage() ?: "Supabase catalog error (HTTP ${moviesRes.code()})."
                    )
                }
            }
        } catch (e: Exception) {
            CatalogResult.Error(e.localizedMessage ?: "Failed to load catalog from Supabase.")
        }
    }

    suspend fun searchCatalog(query: String, category: MediaCategory? = null): CatalogResult {
        val lang = preferencesManager.languageFlow.first()
        val session = sessionManager.getSession()

        if (isInternalTestModeAllowed() && session?.token == TEST_PREVIEW_TOKEN) {
            val preview = PreviewCatalogFactory.build(lang)
            val filtered = filterMediaList(preview.itemsForCategory(category ?: MediaCategory.ALL), query, category)
            return CatalogResult.Success(CatalogBundle(allItems = filtered, isPreviewCatalog = true))
        }

        if (!isSupabaseConfigured()) return CatalogResult.ServerNotConfigured
        val supabase = networkClient.getSupabaseService() ?: return CatalogResult.ServerNotConfigured

        return try {
            val res = supabase.getMovies(order = "created_at.desc")
            when {
                res.isSuccessful -> {
                    val episodesByMovie = fetchEpisodesGrouped(supabase)
                    val allItems = res.body().orEmpty()
                        .filter { it.isPublished != false }
                        .map { dto ->
                            dto.toDomain(episodes = episodesByMovie[dto.id].orEmpty())
                        }
                    val filtered = filterMediaList(allItems, query, category)
                    CatalogResult.Success(CatalogBundle(allItems = filtered, isPreviewCatalog = false))
                }
                res.code() in listOf(401, 403) -> {
                    sessionManager.clearSession()
                    CatalogResult.Unauthorized
                }
                else -> {
                    val errBody = runCatching { res.errorBody()?.string() }.getOrNull()
                    val parsed = networkClient.parseError(errBody)
                    CatalogResult.Error(parsed?.bestMessage() ?: "Search error (HTTP ${res.code()}).")
                }
            }
        } catch (e: Exception) {
            CatalogResult.Error(e.localizedMessage ?: "Search request failed.")
        }
    }

    suspend fun fetchMediaDetails(mediaId: String): MediaItem? {
        val lang = preferencesManager.languageFlow.first()
        val session = sessionManager.getSession()

        if (isInternalTestModeAllowed() && session?.token == TEST_PREVIEW_TOKEN) {
            return PreviewCatalogFactory.build(lang).findById(mediaId)
        }
        if (!isSupabaseConfigured()) return null
        val supabase = networkClient.getSupabaseService() ?: return null

        return try {
            val movieRes = supabase.getMovieById(idFilter = "eq.$mediaId")
            if (!movieRes.isSuccessful) return null
            val dto = movieRes.body()?.firstOrNull() ?: return null

            val episodes = runCatching {
                val epRes = supabase.getEpisodes(movieIdFilter = "eq.$mediaId")
                if (epRes.isSuccessful) {
                    epRes.body().orEmpty().map { it.toDomain() }
                } else emptyList()
            }.getOrDefault(emptyList())

            dto.toDomain(episodes = episodes)
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun fetchEpisodesGrouped(supabase: SupabaseApiService): Map<String, List<EpisodeItem>> {
        return runCatching {
            val res = supabase.getEpisodes()
            if (!res.isSuccessful) return emptyMap()
            res.body().orEmpty()
                .mapNotNull { dto ->
                    val parentId = dto.movieId?.takeIf { it.isNotBlank() }
                        ?: dto.seriesId?.takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    parentId to dto.toDomain()
                }
                .groupBy(keySelector = { it.first }, valueTransform = { it.second })
        }.getOrDefault(emptyMap())
    }

    private suspend fun fetchRawWatchHistory(
        supabase: SupabaseApiService,
        userId: String
    ): List<SupabaseWatchHistoryDto> {
        if (userId.isBlank()) return emptyList()
        return runCatching {
            val res = supabase.getWatchHistory(userIdFilter = "eq.$userId")
            if (res.isSuccessful) res.body().orEmpty() else emptyList()
        }.getOrDefault(emptyList())
    }

    // =========================================================================
    // FAVORITES & WATCH HISTORY (Supabase User Scoped)
    // =========================================================================

    suspend fun toggleMyList(mediaId: String) {
        val current = preferencesManager.myListIdsFlow.first()
        val wasInList = current.contains(mediaId)
        preferencesManager.toggleMyList(mediaId)

        val session = sessionManager.getSession()
        if (isSupabaseConfigured() && session != null &&
            session.token != TEST_PREVIEW_TOKEN && session.userId.isNotBlank()
        ) {
            val supabase = networkClient.getSupabaseService() ?: return
            runCatching {
                if (wasInList) {
                    supabase.removeFavorite(
                        userIdFilter = "eq.${session.userId}",
                        movieIdFilter = "eq.$mediaId"
                    )
                } else {
                    supabase.addFavorite(
                        favorite = SupabaseFavoriteUpsert(
                            userId = session.userId,
                            movieId = mediaId
                        )
                    )
                }
            }
        }
    }

    suspend fun syncFavoritesFromServer() {
        val session = sessionManager.getSession() ?: return
        if (!isSupabaseConfigured() || session.token == TEST_PREVIEW_TOKEN || session.userId.isBlank()) return
        val supabase = networkClient.getSupabaseService() ?: return
        runCatching {
            val res = supabase.getFavorites(userIdFilter = "eq.${session.userId}")
            if (res.isSuccessful) {
                val ids = res.body().orEmpty().map { it.movieId }.toSet()
                preferencesManager.setMyListIds(ids)
            }
        }
    }

    suspend fun clearFavorites() {
        preferencesManager.clearMyListIds()
        val session = sessionManager.getSession() ?: return
        if (isSupabaseConfigured() && session.token != TEST_PREVIEW_TOKEN && session.userId.isNotBlank()) {
            val supabase = networkClient.getSupabaseService() ?: return
            runCatching { supabase.clearFavorites(userIdFilter = "eq.${session.userId}") }
        }
    }

    suspend fun clearWatchHistory() {
        preferencesManager.clearPreviewHistory()
        val session = sessionManager.getSession() ?: return
        if (isSupabaseConfigured() && session.token != TEST_PREVIEW_TOKEN && session.userId.isNotBlank()) {
            val supabase = networkClient.getSupabaseService() ?: return
            runCatching { supabase.clearWatchHistory(userIdFilter = "eq.${session.userId}") }
        }
    }

    suspend fun clearContinueWatching() {
        preferencesManager.clearPreviewContinueWatching()
        val session = sessionManager.getSession() ?: return
        if (isSupabaseConfigured() && session.token != TEST_PREVIEW_TOKEN && session.userId.isNotBlank()) {
            val supabase = networkClient.getSupabaseService() ?: return
            runCatching { supabase.clearWatchHistory(userIdFilter = "eq.${session.userId}") }
        }
    }

    suspend fun fetchWatchHistory(): List<MediaItem> {
        val lang = preferencesManager.languageFlow.first()
        val session = sessionManager.getSession() ?: return emptyList()

        if (isInternalTestModeAllowed() && session.token == TEST_PREVIEW_TOKEN) {
            if (preferencesManager.previewHistoryClearedFlow.first()) return emptyList()
            val bundle = PreviewCatalogFactory.build(lang)
            val order = preferencesManager.previewHistoryOrderFlow.first()
            if (order.isEmpty()) return bundle.continueWatching
            val ordered = order.mapNotNull { id -> bundle.findById(id) }
            return (ordered + bundle.continueWatching).distinctBy { it.id }
        }

        if (!isSupabaseConfigured() || session.userId.isBlank()) return emptyList()
        val supabase = networkClient.getSupabaseService() ?: return emptyList()
        return runCatching {
            val historyRows = fetchRawWatchHistory(supabase, session.userId)
            if (historyRows.isEmpty()) return@runCatching emptyList()
            val moviesRes = supabase.getMovies(order = "created_at.desc")
            if (!moviesRes.isSuccessful) return@runCatching emptyList()

            val byId = moviesRes.body().orEmpty().associateBy { it.id }
            historyRows.mapNotNull { entry ->
                val dto = byId[entry.movieId] ?: return@mapNotNull null
                val progress = if (entry.progress > 0f) {
                    entry.progress
                } else if (entry.durationMs > 0L) {
                    entry.positionMs.toFloat() / entry.durationMs.toFloat()
                } else 0f
                dto.toDomain(progress = progress)
            }
        }.getOrDefault(emptyList())
    }

    suspend fun recordWatchProgress(
        mediaId: String,
        episodeId: String?,
        positionMs: Long,
        durationMs: Long
    ) {
        val session = sessionManager.getSession() ?: return
        if (isInternalTestModeAllowed() && session.token == TEST_PREVIEW_TOKEN) {
            preferencesManager.recordPreviewHistory(mediaId)
            return
        }

        if (!isSupabaseConfigured() || session.userId.isBlank()) return
        val supabase = networkClient.getSupabaseService() ?: return
        val safePos = positionMs.coerceAtLeast(0L)
        val safeDur = durationMs.coerceAtLeast(0L)
        val progress = if (safeDur > 0L) (safePos.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f) else 0f

        runCatching {
            supabase.upsertWatchHistory(
                entry = SupabaseWatchHistoryUpsert(
                    userId = session.userId,
                    movieId = mediaId,
                    episodeId = episodeId,
                    positionMs = safePos,
                    durationMs = safeDur,
                    progress = progress,
                    updatedAt = Instant.now().toString()
                )
            )
        }
    }

    suspend fun recordMovieView(mediaId: String) {
        val session = sessionManager.getSession() ?: return
        if (!isSupabaseConfigured() || session.token == TEST_PREVIEW_TOKEN) return
        val supabase = networkClient.getSupabaseService() ?: return
        runCatching {
            supabase.incrementMovieViews(SupabaseIncrementViewsRpcRequest(mediaId))
        }
    }

    companion object {
        const val TEST_PREVIEW_TOKEN = "kalar_test_preview_token"

        fun filterMediaList(
            items: List<MediaItem>,
            query: String,
            category: MediaCategory?
        ): List<MediaItem> {
            val catFiltered = if (category == null || category == MediaCategory.ALL) items
            else items.filter { it.category == category }

            val q = query.trim()
            if (q.isEmpty()) return catFiltered

            return catFiltered.filter { item ->
                item.title.contains(q, ignoreCase = true) ||
                    (item.subtitle?.contains(q, ignoreCase = true) == true) ||
                    item.description.contains(q, ignoreCase = true) ||
                    item.genres.any { g -> g.contains(q, ignoreCase = true) } ||
                    (item.quality?.contains(q, ignoreCase = true) == true) ||
                    (item.releaseYear?.toString()?.contains(q) == true)
            }
        }
    }
}
