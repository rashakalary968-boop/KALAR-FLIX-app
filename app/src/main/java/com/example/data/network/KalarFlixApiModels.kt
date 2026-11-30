package com.example.data.network

import com.squareup.moshi.FromJson
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.JsonReader
import com.squareup.moshi.ToJson

/**
 * Accepts either a JSON array of strings (e.g. ["Action", "Drama"]) OR
 * a single delimited string (e.g. "Action, Drama") from Supabase columns.
 */
class FlexibleStringListAdapter {
    @FromJson
    fun fromJson(reader: JsonReader): List<String> {
        return when (reader.peek()) {
            JsonReader.Token.NULL -> {
                reader.nextNull<Unit>()
                emptyList()
            }
            JsonReader.Token.BEGIN_ARRAY -> {
                val list = mutableListOf<String>()
                reader.beginArray()
                while (reader.hasNext()) {
                    if (reader.peek() == JsonReader.Token.STRING) {
                        val s = reader.nextString().trim()
                        if (s.isNotEmpty()) list.add(s)
                    } else {
                        reader.skipValue()
                    }
                }
                reader.endArray()
                list
            }
            JsonReader.Token.STRING -> {
                reader.nextString()
                    .split(",", "|", "/")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
            }
            else -> {
                reader.skipValue()
                emptyList()
            }
        }
    }

    @ToJson
    fun toJson(value: List<String>?): List<String> = value ?: emptyList()
}

// =============================================================================
// SUPABASE AUTH & PROFILE DTOs
// =============================================================================

@JsonClass(generateAdapter = true)
data class SupabasePasswordGrantRequest(
    @Json(name = "email") val email: String,
    @Json(name = "password") val password: String
)

@JsonClass(generateAdapter = true)
data class SupabaseRefreshTokenRequest(
    @Json(name = "refresh_token") val refreshToken: String
)

@JsonClass(generateAdapter = true)
data class SupabaseUserDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "email") val email: String? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthResponse(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "expires_in") val expiresIn: Long? = null,
    @Json(name = "token_type") val tokenType: String? = null,
    @Json(name = "user") val user: SupabaseUserDto? = null,
    @Json(name = "error") val error: String? = null,
    @Json(name = "error_description") val errorDescription: String? = null,
    @Json(name = "msg") val msg: String? = null,
    @Json(name = "message") val message: String? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseResolveEmailRpcRequest(
    @Json(name = "p_username") val username: String
)

@JsonClass(generateAdapter = true)
data class SupabaseProfileDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "username") val username: String? = null,
    @Json(name = "email") val email: String? = null,
    @Json(name = "display_name") val displayName: String? = null,
    @Json(name = "full_name") val fullName: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "is_active") val isActive: Boolean? = null,
    @Json(name = "expires_at") val expiresAt: String? = null,
    @Json(name = "expiration_date") val expirationDate: String? = null,
    @Json(name = "expired_at") val expiredAt: String? = null
) {
    fun resolvedDisplayName(): String? =
        displayName?.takeIf { it.isNotBlank() }
            ?: fullName?.takeIf { it.isNotBlank() }
            ?: name?.takeIf { it.isNotBlank() }

    fun resolvedExpiresAt(): String =
        expiresAt?.takeIf { it.isNotBlank() }
            ?: expirationDate?.takeIf { it.isNotBlank() }
            ?: expiredAt?.takeIf { it.isNotBlank() }
            ?: ""

    fun resolvedStatus(): String {
        if (isActive == false) return "blocked"
        val raw = status?.trim()?.lowercase()
        return when (raw) {
            null, "" -> "active"
            "enabled", "approved", "verified" -> "active"
            "disabled", "suspended", "inactive", "banned", "blocked" -> "blocked"
            else -> raw
        }
    }
}

// =============================================================================
// SUPABASE CATALOG, EPISODES, FAVORITES & WATCH HISTORY DTOs
// =============================================================================

@JsonClass(generateAdapter = true)
data class SupabaseMovieDto(
    @Json(name = "id") val id: String,
    @Json(name = "title") val title: String,
    @Json(name = "subtitle") val subtitle: String? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "overview") val overview: String? = null,
    @Json(name = "category") val category: String? = null,
    @Json(name = "type") val type: String? = null,
    @Json(name = "media_type") val mediaType: String? = null,
    @Json(name = "genre") val genre: String? = null,
    @Json(name = "genres") val genres: List<String> = emptyList(),
    @Json(name = "release_year") val releaseYear: Int? = null,
    @Json(name = "year") val year: Int? = null,
    @Json(name = "rating") val rating: Double? = null,
    @Json(name = "quality") val quality: String? = null,
    @Json(name = "video_quality") val videoQuality: String? = null,
    @Json(name = "poster_url") val posterUrl: String? = null,
    @Json(name = "poster") val poster: String? = null,
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "backdrop_url") val backdropUrl: String? = null,
    @Json(name = "banner_url") val bannerUrl: String? = null,
    @Json(name = "video_url") val videoUrl: String? = null,
    @Json(name = "stream_url") val streamUrl: String? = null,
    @Json(name = "subtitle_url") val subtitleUrl: String? = null,
    @Json(name = "subtitles_url") val subtitlesUrl: String? = null,
    @Json(name = "views_count") val viewsCount: Long? = null,
    @Json(name = "views") val views: Long? = null,
    @Json(name = "watch_count") val watchCount: Long? = null,
    @Json(name = "is_featured") val isFeatured: Boolean? = null,
    @Json(name = "featured") val featured: Boolean? = null,
    @Json(name = "is_recommended") val isRecommended: Boolean? = null,
    @Json(name = "recommended") val recommended: Boolean? = null,
    @Json(name = "is_published") val isPublished: Boolean? = null,
    // The Admin website's live schema uses is_active (not is_published).
    @Json(name = "is_active") val isActive: Boolean? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseEpisodeDto(
    @Json(name = "id") val id: String,
    @Json(name = "movie_id") val movieId: String? = null,
    @Json(name = "series_id") val seriesId: String? = null,
    @Json(name = "season") val season: Int = 1,
    @Json(name = "episode_number") val episodeNumber: Int = 1,
    @Json(name = "title") val title: String = "",
    @Json(name = "duration_minutes") val durationMinutes: Int? = null,
    @Json(name = "video_url") val videoUrl: String? = null,
    @Json(name = "stream_url") val streamUrl: String? = null,
    @Json(name = "subtitle_url") val subtitleUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseFavoriteDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "user_id") val userId: String? = null,
    @Json(name = "movie_id") val movieId: String
)

@JsonClass(generateAdapter = true)
data class SupabaseFavoriteUpsert(
    @Json(name = "user_id") val userId: String,
    @Json(name = "movie_id") val movieId: String
)

@JsonClass(generateAdapter = true)
data class SupabaseWatchHistoryDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "user_id") val userId: String? = null,
    @Json(name = "movie_id") val movieId: String,
    @Json(name = "episode_id") val episodeId: String? = null,
    @Json(name = "position_ms") val positionMs: Long = 0L,
    @Json(name = "duration_ms") val durationMs: Long = 0L,
    @Json(name = "progress") val progress: Float = 0f,
    @Json(name = "updated_at") val updatedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseWatchHistoryUpsert(
    @Json(name = "user_id") val userId: String,
    @Json(name = "movie_id") val movieId: String,
    @Json(name = "episode_id") val episodeId: String? = null,
    @Json(name = "position_ms") val positionMs: Long,
    @Json(name = "duration_ms") val durationMs: Long,
    @Json(name = "progress") val progress: Float,
    @Json(name = "updated_at") val updatedAt: String
)

@JsonClass(generateAdapter = true)
data class SupabaseIncrementViewsRpcRequest(
    @Json(name = "p_movie_id") val movieId: String
)

// =============================================================================
// LEGACY / SHARED API CONTRACT DTOs (Retained for compatibility & tests)
// =============================================================================

@JsonClass(generateAdapter = true)
data class LoginRequest(
    @Json(name = "username") val username: String,
    @Json(name = "password") val password: String,
    @Json(name = "device_id") val deviceId: String,
    @Json(name = "app_version") val appVersion: String = "9.0"
)

@JsonClass(generateAdapter = true)
data class LoginResponse(
    @Json(name = "success") val success: Boolean = true,
    @Json(name = "token") val token: String? = null,
    @Json(name = "username") val username: String? = null,
    @Json(name = "display_name") val displayName: String? = null,
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "expires_at") val expiresAt: String? = null,
    @Json(name = "telegram_url") val telegramUrl: String? = null,
    @Json(name = "message") val message: String? = null
)

@JsonClass(generateAdapter = true)
data class AccountProfileResponse(
    @Json(name = "username") val username: String,
    @Json(name = "display_name") val displayName: String? = null,
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    @Json(name = "status") val status: String,
    @Json(name = "expires_at") val expiresAt: String,
    @Json(name = "days_remaining") val daysRemaining: Long? = null,
    @Json(name = "valid") val valid: Boolean = true,
    @Json(name = "message") val message: String? = null
)

@JsonClass(generateAdapter = true)
data class CatalogResponse(
    @Json(name = "featured") val featured: List<MediaItemDto> = emptyList(),
    @Json(name = "continue_watching") val continueWatching: List<MediaItemDto> = emptyList(),
    @Json(name = "recently_added") val recentlyAdded: List<MediaItemDto> = emptyList(),
    @Json(name = "most_watched") val mostWatched: List<MediaItemDto> = emptyList(),
    @Json(name = "recommended") val recommended: List<MediaItemDto> = emptyList(),
    @Json(name = "top_week") val topWeek: List<MediaItemDto> = emptyList(),
    @Json(name = "latest") val latest: List<MediaItemDto> = emptyList(),
    @Json(name = "items") val items: List<MediaItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MediaItemDto(
    @Json(name = "id") val id: String,
    @Json(name = "title") val title: String,
    @Json(name = "subtitle") val subtitle: String? = null,
    @Json(name = "description") val description: String = "",
    @Json(name = "category") val category: String = "movie",
    @Json(name = "genres") val genres: List<String> = emptyList(),
    @Json(name = "release_year") val releaseYear: Int? = null,
    @Json(name = "rating") val rating: Double? = null,
    @Json(name = "quality") val quality: String? = null,
    @Json(name = "poster_url") val posterUrl: String? = null,
    @Json(name = "backdrop_url") val backdropUrl: String? = null,
    @Json(name = "stream_url") val streamUrl: String? = null,
    @Json(name = "subtitle_url") val subtitleUrl: String? = null,
    @Json(name = "progress") val progress: Float = 0f,
    @Json(name = "episodes") val episodes: List<EpisodeDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class EpisodeDto(
    @Json(name = "id") val id: String,
    @Json(name = "season") val season: Int = 1,
    @Json(name = "episode_number") val episodeNumber: Int,
    @Json(name = "title") val title: String,
    @Json(name = "duration_minutes") val durationMinutes: Int? = null,
    @Json(name = "stream_url") val streamUrl: String? = null,
    @Json(name = "subtitle_url") val subtitleUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class FavoriteRequest(
    @Json(name = "media_id") val mediaId: String
)

@JsonClass(generateAdapter = true)
data class FavoritesResponse(
    @Json(name = "media_ids") val mediaIds: List<String> = emptyList(),
    @Json(name = "items") val items: List<MediaItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class WatchHistoryRequest(
    @Json(name = "media_id") val mediaId: String,
    @Json(name = "episode_id") val episodeId: String? = null,
    @Json(name = "position_ms") val positionMs: Long,
    @Json(name = "duration_ms") val durationMs: Long
)

@JsonClass(generateAdapter = true)
data class WatchHistoryEntryDto(
    @Json(name = "media_id") val mediaId: String,
    @Json(name = "episode_id") val episodeId: String? = null,
    @Json(name = "position_ms") val positionMs: Long = 0L,
    @Json(name = "duration_ms") val durationMs: Long = 0L,
    @Json(name = "progress") val progress: Float = 0f,
    @Json(name = "updated_at") val updatedAt: String? = null
)

@JsonClass(generateAdapter = true)
data class WatchHistoryResponse(
    @Json(name = "history") val history: List<WatchHistoryEntryDto> = emptyList(),
    @Json(name = "items") val items: List<MediaItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ApiErrorResponse(
    @Json(name = "message") val message: String? = null,
    @Json(name = "msg") val msg: String? = null,
    @Json(name = "error_description") val errorDescription: String? = null,
    @Json(name = "error") val error: String? = null,
    @Json(name = "status") val status: String? = null,
    @Json(name = "expires_at") val expiresAt: String? = null
) {
    fun bestMessage(): String? =
        message?.takeIf { it.isNotBlank() }
            ?: errorDescription?.takeIf { it.isNotBlank() }
            ?: msg?.takeIf { it.isNotBlank() }
            ?: error?.takeIf { it.isNotBlank() }
}
