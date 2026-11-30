package com.example

import com.example.data.model.MediaCategory
import com.example.data.model.PreviewCatalogFactory
import com.example.data.model.buildSupabaseCatalogBundle
import com.example.data.model.toDomain
import com.example.data.network.CatalogResponse
import com.example.data.network.FlexibleStringListAdapter
import com.example.data.network.MediaItemDto
import com.example.data.network.ServerConfig
import com.example.data.network.SupabaseEpisodeDto
import com.example.data.network.SupabaseMovieDto
import com.example.data.network.SupabaseProfileDto
import com.example.data.network.SupabaseWatchHistoryDto
import com.example.data.prefs.AccentPreset
import com.example.data.prefs.AppPreferencesManager
import com.example.data.prefs.ContentDisplayMode
import com.example.data.prefs.SubtitleLanguageOption
import com.example.data.prefs.TextSizeOption
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserSettings
import com.example.data.repository.KalarFlixRepository
import com.example.data.security.TestModeConfig
import com.example.data.security.UserSession
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun activeSessionSupportsOptionalAndPostgresExpiresAtAndRejectsExpiredOrBlocked() {
        val futureIso = java.time.Instant.now().plusSeconds(86_400).toString()
        val pastPostgresIso = "2020-01-15T12:30:00+00:00"

        val validWithFutureExpiry = UserSession(
            token = "jwt_123",
            username = "kalar_user",
            status = "active",
            expiresAt = futureIso
        )
        assertTrue(validWithFutureExpiry.isActiveAndValid())

        val validWithoutExpiry = validWithFutureExpiry.copy(expiresAt = "")
        assertTrue(validWithoutExpiry.isActiveAndValid())

        val expired = validWithFutureExpiry.copy(expiresAt = pastPostgresIso)
        assertFalse(expired.isActiveAndValid())

        val blocked = validWithFutureExpiry.copy(status = "blocked")
        assertFalse(blocked.isActiveAndValid())
    }

    @Test
    fun supabaseUrlsAreConfiguredAndHttpsNormalizationBlocksCleartext() {
        assertEquals("https://ynygmmewrvfhnrzhiihn.supabase.co", ServerConfig.SUPABASE_URL)
        assertEquals("https://kalar-flix-admin.netlify.app", ServerConfig.ADMIN_WEBSITE_URL)
        assertEquals("https://ynygmmewrvfhnrzhiihn.supabase.co/", ServerConfig.resolvedSupabaseUrl())

        assertNull(AppPreferencesManager.normalizeHttpsUrl("http://api.kalarflix.com"))
        assertNull(AppPreferencesManager.normalizeHttpsUrl("https://localhost/api"))
        assertEquals(
            "https://ynygmmewrvfhnrzhiihn.supabase.co/",
            AppPreferencesManager.normalizeHttpsUrl(ServerConfig.SUPABASE_URL)
        )
    }

    @Test
    fun supabaseProfileDtoResolvesStatusAndExpirationAliases() {
        val activeProfile = SupabaseProfileDto(
            id = "u1",
            username = "zanyar",
            email = "zanyar@kalarflix.app",
            displayName = "Zanyar",
            status = "active",
            isActive = true,
            expiresAt = "2030-05-01T00:00:00+00:00"
        )
        assertEquals("active", activeProfile.resolvedStatus())
        assertEquals("2030-05-01T00:00:00+00:00", activeProfile.resolvedExpiresAt())

        val disabledByFlag = activeProfile.copy(isActive = false)
        assertEquals("blocked", disabledByFlag.resolvedStatus())

        val expiredStatus = activeProfile.copy(status = "expired")
        assertEquals("expired", expiredStatus.resolvedStatus())
    }

    @Test
    fun supabaseCatalogBundleMapsMoviesSeriesSectionsQualityAndSubtitles() {
        val movies = listOf(
            SupabaseMovieDto(
                id = "m1",
                title = "Desert Storm",
                description = "Action film",
                category = "movie",
                genres = listOf("Action", "Thriller"),
                releaseYear = 2026,
                rating = 8.7,
                quality = "4K",
                posterUrl = "https://cdn.example.com/p1.jpg",
                videoUrl = "https://cdn.example.com/v1.m3u8",
                subtitleUrl = "https://cdn.example.com/s1.vtt",
                viewsCount = 200,
                isFeatured = true,
                isRecommended = false,
                createdAt = "2026-11-29T10:00:00+00:00"
            ),
            SupabaseMovieDto(
                id = "s1",
                title = "Kurdistan Chronicles",
                description = "Historical drama series",
                type = "series",
                genre = "Drama, History",
                year = 2025,
                rating = 9.3,
                quality = "FHD",
                poster = "https://cdn.example.com/p2.jpg",
                streamUrl = "https://cdn.example.com/ep1.mp4",
                subtitlesUrl = "https://cdn.example.com/ep1.srt",
                views = 950,
                isRecommended = true,
                createdAt = "2026-11-30T10:00:00+00:00"
            )
        )
        val episodes = mapOf(
            "s1" to listOf(
                SupabaseEpisodeDto(
                    id = "e1",
                    movieId = "s1",
                    season = 1,
                    episodeNumber = 1,
                    title = "Pilot",
                    durationMinutes = 48,
                    videoUrl = "https://cdn.example.com/ep1.mp4",
                    subtitleUrl = "https://cdn.example.com/ep1.srt"
                ).toDomain()
            )
        )
        val history = listOf(
            SupabaseWatchHistoryDto(
                movieId = "m1",
                positionMs = 30_000L,
                durationMs = 100_000L,
                progress = 0.30f,
                updatedAt = "2026-11-30T11:00:00+00:00"
            )
        )

        val bundle = buildSupabaseCatalogBundle(movies, episodes, history)

        assertEquals(2, bundle.allItems.size)
        assertEquals(1, bundle.itemsForCategory(MediaCategory.MOVIES).size)
        assertEquals(1, bundle.itemsForCategory(MediaCategory.SERIES).size)
        assertEquals("s1", bundle.recentlyAdded.first().id)
        assertEquals("s1", bundle.mostWatched.first().id)
        assertEquals("s1", bundle.recommended.first().id)
        assertEquals("m1", bundle.featured.first().id)
        assertEquals("m1", bundle.continueWatching.first().id)
        assertEquals("4K", bundle.findById("m1")?.quality)
        assertEquals("https://cdn.example.com/s1.vtt", bundle.findById("m1")?.subtitleUrl)
        assertEquals(listOf("Drama", "History"), bundle.findById("s1")?.genres)
        assertEquals(1, bundle.findById("s1")?.episodes?.size)

        val searchByGenre = KalarFlixRepository.filterMediaList(bundle.allItems, "thriller", MediaCategory.ALL)
        assertEquals(listOf("m1"), searchByGenre.map { it.id })

        val searchByTitle = KalarFlixRepository.filterMediaList(bundle.allItems, "chronicles", MediaCategory.SERIES)
        assertEquals(listOf("s1"), searchByTitle.map { it.id })
    }

    @Test
    fun moshiParsesBothStringAndArrayGenresSafely() {
        val moshi = Moshi.Builder()
            .add(FlexibleStringListAdapter())
            .addLast(KotlinJsonAdapterFactory())
            .build()
        val adapter = moshi.adapter(SupabaseMovieDto::class.java)

        val fromArray = adapter.fromJson("""{"id":"1","title":"A","genres":["Action","Sci-Fi"]}""")
        val fromString = adapter.fromJson("""{"id":"2","title":"B","genres":"Drama, Mystery"}""")

        assertEquals(listOf("Action", "Sci-Fi"), fromArray?.genres)
        assertEquals(listOf("Drama", "Mystery"), fromString?.genres)
    }

    @Test
    fun previewCatalogAndStringsSupportKurdishArabicAndEnglish() {
        val kuBundle = PreviewCatalogFactory.build(AppLanguage.KU)
        val arBundle = PreviewCatalogFactory.build(AppLanguage.AR)
        val enBundle = PreviewCatalogFactory.build(AppLanguage.EN)

        assertTrue(kuBundle.isPreviewCatalog)
        assertTrue(kuBundle.featured.isNotEmpty())
        assertTrue(kuBundle.recentlyAdded.isNotEmpty())
        assertTrue(kuBundle.mostWatched.isNotEmpty())
        assertTrue(kuBundle.recommended.isNotEmpty())
        assertTrue(kuBundle.itemsForCategory(MediaCategory.MOVIES).isNotEmpty())
        assertTrue(kuBundle.itemsForCategory(MediaCategory.SERIES).isNotEmpty())
        assertTrue(kuBundle.itemsForCategory(MediaCategory.ANIME).isNotEmpty())
        assertTrue(kuBundle.itemsForCategory(MediaCategory.DOCUMENTARY).isNotEmpty())

        assertNotEquals(kuBundle.featured.first().title, enBundle.featured.first().title)
        assertNotEquals(arBundle.featured.first().title, enBundle.featured.first().title)

        assertTrue(AppLanguage.KU.isRtl)
        assertTrue(AppLanguage.AR.isRtl)
        assertFalse(AppLanguage.EN.isRtl)
        assertNotEquals(AppStrings.forLanguage(AppLanguage.KU).home, AppStrings.forLanguage(AppLanguage.EN).home)
    }

    @Test
    fun internalTestModeOnlyAllowedInDebugWhenSupabaseKeyIsBlank() {
        assertTrue(TestModeConfig.isInternalTestAllowed(supabaseAnonKey = "", isDebugBuild = true))
        assertFalse(TestModeConfig.isInternalTestAllowed(supabaseAnonKey = "", isDebugBuild = false))
        assertFalse(TestModeConfig.isInternalTestAllowed(supabaseAnonKey = "sb_anon_real_key", isDebugBuild = true))
        assertFalse(TestModeConfig.isInternalTestAllowed(supabaseAnonKey = "sb_anon_real_key", isDebugBuild = false))

        assertTrue(
            TestModeConfig.matchesInternalCredentials(
                TestModeConfig.INTERNAL_TEST_USERNAME,
                TestModeConfig.INTERNAL_TEST_KEY
            )
        )
        assertFalse(TestModeConfig.matchesInternalCredentials("customer", "wrong"))
    }

    @Test
    fun catalogResponseMapsRecentlyAddedMostWatchedAndRecommendedSections() {
        val dto = CatalogResponse(
            featured = listOf(MediaItemDto(id = "f1", title = "Featured")),
            recentlyAdded = listOf(MediaItemDto(id = "r1", title = "Recent")),
            mostWatched = listOf(MediaItemDto(id = "m1", title = "Most Watched")),
            recommended = listOf(MediaItemDto(id = "p1", title = "Recommended"))
        )
        val domain = dto.toDomain()

        assertEquals("Recent", domain.recentlyAdded.first().title)
        assertEquals("Most Watched", domain.mostWatched.first().title)
        assertEquals("Recommended", domain.recommended.first().title)
    }

    @Test
    fun userSettingsDefaultsAndEnumsParseCleanly() {
        val defaults = UserSettings()
        assertEquals(ThemeMode.DARK, defaults.themeMode)
        assertEquals(AccentPreset.KALAR_RED, defaults.accentPreset)
        assertEquals(TextSizeOption.MEDIUM, defaults.textSize)
        assertEquals(SubtitleLanguageOption.AUTO, defaults.subtitleLanguage)
        assertEquals(ContentDisplayMode.COMFORTABLE, defaults.contentDisplayMode)
        assertTrue(defaults.notificationsEnabled)
        assertTrue(defaults.resumePlaybackEnabled)

        assertEquals(ThemeMode.LIGHT, ThemeMode.fromKey("light"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("SYSTEM"))
        assertEquals(AccentPreset.NEON_SCARLET, AccentPreset.fromKey("neon_scarlet"))
        assertEquals(TextSizeOption.LARGE, TextSizeOption.fromKey("large"))
        assertEquals(SubtitleLanguageOption.OFF, SubtitleLanguageOption.fromKey("off"))
        assertEquals(ContentDisplayMode.COMPACT, ContentDisplayMode.fromKey("compact"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromKey("unknown"))
    }
}
