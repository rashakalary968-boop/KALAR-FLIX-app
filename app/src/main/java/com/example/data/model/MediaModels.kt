package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.data.network.CatalogResponse
import com.example.data.network.EpisodeDto
import com.example.data.network.MediaItemDto
import com.example.data.network.SupabaseEpisodeDto
import com.example.data.network.SupabaseMovieDto
import com.example.data.network.SupabaseWatchHistoryDto
import com.example.data.security.UserSession

enum class MediaCategory(val apiKey: String?) {
    ALL(null),
    MOVIES("movie"),
    SERIES("series"),
    ANIME("anime"),
    DOCUMENTARY("documentary");

    companion object {
        fun fromApiKey(raw: String?): MediaCategory = when (raw?.trim()?.lowercase()) {
            "movie", "movies", "film", "films" -> MOVIES
            "series", "tv", "show", "shows", "tv_show", "tvshow" -> SERIES
            "anime", "animation" -> ANIME
            "documentary", "doc", "docs" -> DOCUMENTARY
            else -> MOVIES
        }
    }
}

data class EpisodeItem(
    val id: String,
    val season: Int,
    val episodeNumber: Int,
    val title: String,
    val durationMinutes: Int?,
    val streamUrl: String?,
    val subtitleUrl: String? = null
)

data class MediaItem(
    val id: String,
    val title: String,
    val subtitle: String?,
    val description: String,
    val category: MediaCategory,
    val genres: List<String>,
    val releaseYear: Int?,
    val rating: Double?,
    val quality: String? = null,
    val posterUrl: String?,
    val backdropUrl: String?,
    val streamUrl: String?,
    val subtitleUrl: String? = null,
    val viewsCount: Long = 0L,
    val createdAt: String? = null,
    val isFeatured: Boolean = false,
    val isRecommended: Boolean = false,
    val progress: Float = 0f,
    val episodes: List<EpisodeItem> = emptyList(),
    @DrawableRes val localPosterRes: Int? = null,
    @DrawableRes val localBackdropRes: Int? = null
)

data class CatalogBundle(
    val featured: List<MediaItem> = emptyList(),
    val continueWatching: List<MediaItem> = emptyList(),
    val recentlyAdded: List<MediaItem> = emptyList(),
    val mostWatched: List<MediaItem> = emptyList(),
    val recommended: List<MediaItem> = emptyList(),
    val topWeek: List<MediaItem> = emptyList(),
    val latest: List<MediaItem> = emptyList(),
    val allItems: List<MediaItem> = emptyList(),
    val isPreviewCatalog: Boolean = false
) {
    fun itemsForCategory(category: MediaCategory): List<MediaItem> {
        val combined = (featured + continueWatching + recentlyAdded + mostWatched + recommended + topWeek + latest + allItems)
            .distinctBy { it.id }
        return if (category == MediaCategory.ALL) combined
        else combined.filter { it.category == category }
    }

    fun findById(id: String): MediaItem? =
        (featured + continueWatching + recentlyAdded + mostWatched + recommended + topWeek + latest + allItems)
            .firstOrNull { it.id == id }
}

sealed class LoginResult {
    data class Success(val session: UserSession) : LoginResult()
    data object ServerNotConfigured : LoginResult()
    data class AccountDenied(
        val status: String,
        val expiresAt: String?,
        val serverMessage: String?
    ) : LoginResult()
    data class Error(val message: String) : LoginResult()
}

sealed class CatalogResult {
    data class Success(val bundle: CatalogBundle) : CatalogResult()
    data object ServerNotConfigured : CatalogResult()
    data object Unauthorized : CatalogResult()
    data class Error(val message: String) : CatalogResult()
}

fun EpisodeDto.toDomain() = EpisodeItem(
    id = id,
    season = season,
    episodeNumber = episodeNumber,
    title = title,
    durationMinutes = durationMinutes,
    streamUrl = streamUrl,
    subtitleUrl = subtitleUrl
)

fun SupabaseEpisodeDto.toDomain() = EpisodeItem(
    id = id,
    season = season,
    episodeNumber = episodeNumber,
    title = title.ifBlank { "Episode $episodeNumber" },
    durationMinutes = durationMinutes,
    streamUrl = videoUrl?.takeIf { it.isNotBlank() } ?: streamUrl?.takeIf { it.isNotBlank() },
    subtitleUrl = subtitleUrl?.takeIf { it.isNotBlank() }
)

fun MediaItemDto.toDomain() = MediaItem(
    id = id,
    title = title,
    subtitle = subtitle,
    description = description,
    category = MediaCategory.fromApiKey(category),
    genres = genres,
    releaseYear = releaseYear,
    rating = rating,
    quality = quality,
    posterUrl = posterUrl,
    backdropUrl = backdropUrl,
    streamUrl = streamUrl,
    subtitleUrl = subtitleUrl,
    progress = progress.coerceIn(0f, 1f),
    episodes = episodes.map { it.toDomain() }
)

fun SupabaseMovieDto.toDomain(
    episodes: List<EpisodeItem> = emptyList(),
    progress: Float = 0f
): MediaItem {
    val resolvedGenres = genres.ifEmpty {
        genre.orEmpty()
            .split(",", "|", "/")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }
    val resolvedQuality = quality?.takeIf { it.isNotBlank() } ?: videoQuality?.takeIf { it.isNotBlank() }
    val resolvedYear = releaseYear ?: year
    val resolvedCategoryRaw = category?.takeIf { it.isNotBlank() }
        ?: type?.takeIf { it.isNotBlank() }
        ?: mediaType
    val resolvedCategory = MediaCategory.fromApiKey(resolvedCategoryRaw)
    val resolvedPoster = posterUrl?.takeIf { it.isNotBlank() }
        ?: poster?.takeIf { it.isNotBlank() }
        ?: imageUrl?.takeIf { it.isNotBlank() }
    val resolvedBackdrop = backdropUrl?.takeIf { it.isNotBlank() }
        ?: bannerUrl?.takeIf { it.isNotBlank() }
        ?: resolvedPoster
    val resolvedVideo = videoUrl?.takeIf { it.isNotBlank() } ?: streamUrl?.takeIf { it.isNotBlank() }
    val resolvedSubtitleUrl = subtitleUrl?.takeIf { it.isNotBlank() } ?: subtitlesUrl?.takeIf { it.isNotBlank() }
    val resolvedSubtitle = subtitle?.takeIf { it.isNotBlank() }
        ?: listOfNotNull(resolvedQuality, resolvedYear?.toString()).joinToString(" • ").takeIf { it.isNotBlank() }

    return MediaItem(
        id = id,
        title = title,
        subtitle = resolvedSubtitle,
        description = description?.takeIf { it.isNotBlank() } ?: overview.orEmpty(),
        category = resolvedCategory,
        genres = resolvedGenres,
        releaseYear = resolvedYear,
        rating = rating,
        quality = resolvedQuality,
        posterUrl = resolvedPoster,
        backdropUrl = resolvedBackdrop,
        streamUrl = resolvedVideo,
        subtitleUrl = resolvedSubtitleUrl,
        viewsCount = viewsCount ?: views ?: watchCount ?: 0L,
        createdAt = createdAt,
        isFeatured = isFeatured ?: featured ?: false,
        isRecommended = isRecommended ?: recommended ?: false,
        progress = progress.coerceIn(0f, 1f),
        episodes = episodes
    )
}

fun buildSupabaseCatalogBundle(
    movies: List<SupabaseMovieDto>,
    episodesByMovieId: Map<String, List<EpisodeItem>> = emptyMap(),
    watchHistory: List<SupabaseWatchHistoryDto> = emptyList()
): CatalogBundle {
    val historyByMovieId = watchHistory.associateBy { it.movieId }
    val publishedMovies = movies.filter { it.isPublished != false && it.isActive != false }

    val allItems = publishedMovies.map { dto ->
        val historyEntry = historyByMovieId[dto.id]
        val computedProgress = when {
            historyEntry == null -> 0f
            historyEntry.progress > 0f -> historyEntry.progress
            historyEntry.durationMs > 0L -> historyEntry.positionMs.toFloat() / historyEntry.durationMs.toFloat()
            else -> 0f
        }.coerceIn(0f, 1f)

        val eps = episodesByMovieId[dto.id].orEmpty()
            .sortedWith(compareBy<EpisodeItem> { it.season }.thenBy { it.episodeNumber })
        dto.toDomain(episodes = eps, progress = computedProgress)
    }

    val byId = allItems.associateBy { it.id }

    val recentlyAdded = allItems
        .sortedByDescending { it.createdAt.orEmpty() }
        .take(20)

    val mostWatched = allItems
        .sortedWith(
            compareByDescending<MediaItem> { it.viewsCount }
                .thenByDescending { it.rating ?: 0.0 }
        )
        .take(20)

    val recommendedFlagged = allItems.filter { it.isRecommended }
    val recommended = (if (recommendedFlagged.isNotEmpty()) recommendedFlagged else allItems.sortedByDescending { it.rating ?: 0.0 })
        .take(20)

    val featuredFlagged = allItems.filter { it.isFeatured }
    val featured = (if (featuredFlagged.isNotEmpty()) featuredFlagged else recentlyAdded)
        .take(6)

    val continueWatching = watchHistory
        .sortedByDescending { it.updatedAt.orEmpty() }
        .mapNotNull { entry ->
            val item = byId[entry.movieId] ?: return@mapNotNull null
            item.takeIf { it.progress in 0.01f..0.97f } ?: item
        }
        .distinctBy { it.id }

    return CatalogBundle(
        featured = featured,
        continueWatching = continueWatching,
        recentlyAdded = recentlyAdded,
        mostWatched = mostWatched,
        recommended = recommended,
        topWeek = mostWatched,
        latest = recentlyAdded,
        allItems = allItems,
        isPreviewCatalog = false
    )
}

fun CatalogResponse.toDomain(): CatalogBundle {
    val mappedRecentlyAdded = (recentlyAdded.ifEmpty { latest }).map { it.toDomain() }
    val mappedMostWatched = (mostWatched.ifEmpty { topWeek }).map { it.toDomain() }
    val mappedRecommended = (recommended.ifEmpty { featured }).map { it.toDomain() }
    return CatalogBundle(
        featured = featured.map { it.toDomain() },
        continueWatching = continueWatching.map { it.toDomain() },
        recentlyAdded = mappedRecentlyAdded,
        mostWatched = mappedMostWatched,
        recommended = mappedRecommended,
        topWeek = topWeek.map { it.toDomain() },
        latest = latest.map { it.toDomain() },
        allItems = items.map { it.toDomain() },
        isPreviewCatalog = false
    )
}
