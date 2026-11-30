package com.example.data.model

import com.example.R
import com.example.i18n.AppLanguage

/**
 * Generates localized preview catalog entries strictly for Debug Test Mode
 * when running locally before connecting a live KALAR FLIX HTTPS backend in ServerConfig.
 */
object PreviewCatalogFactory {
    fun build(language: AppLanguage): CatalogBundle {
        val crimsonHorizon = MediaItem(
            id = "preview_crimson_horizon",
            title = when (language) {
                AppLanguage.KU -> "ئاسۆی سوور"
                AppLanguage.AR -> "الأفق القرمزي"
                AppLanguage.EN -> "Crimson Horizon"
            },
            subtitle = when (language) {
                AppLanguage.KU -> "ژێرنووسی کوردی • 4K HDR"
                AppLanguage.AR -> "مترجم للعربية • 4K HDR"
                AppLanguage.EN -> "Kurdish & English • 4K HDR"
            },
            description = when (language) {
                AppLanguage.KU -> "لێکۆڵەرێک لە شەوێکی باراناوی شاری نیۆن ڕاستییە شاراوەکانی پشت تۆڕێکی نهێنی دەدۆزێتەوە."
                AppLanguage.AR -> "محقق في مدينة نيون ممطرة يكشف أسرار شبكة غامضة تهدد مصير المدينة."
                AppLanguage.EN -> "In a rain-soaked neon metropolis, a lone investigator uncovers the secret behind a shadow syndicate."
            },
            category = MediaCategory.MOVIES,
            genres = when (language) {
                AppLanguage.KU -> listOf("ئەکشن", "زانستی خەیاڵی", "نهێنی")
                AppLanguage.AR -> listOf("أكشن", "خيال علمي", "غموض")
                AppLanguage.EN -> listOf("Action", "Sci-Fi", "Neo-Noir")
            },
            releaseYear = 2026,
            rating = 9.1,
            quality = "4K HDR",
            posterUrl = null,
            backdropUrl = null,
            streamUrl = "preview://crimson_horizon",
            progress = 0.68f,
            episodes = emptyList(),
            localPosterRes = R.drawable.img_poster_crimson_horizon_1796027358756,
            localBackdropRes = R.drawable.img_poster_crimson_horizon_1796027358756
        )

        val ancientEmpire = MediaItem(
            id = "preview_ancient_empire",
            title = when (language) {
                AppLanguage.KU -> "ئیمپراتۆری بیابان"
                AppLanguage.AR -> "إمبراطورية الصحراء"
                AppLanguage.EN -> "Empire of Sand"
            },
            subtitle = when (language) {
                AppLanguage.KU -> "زنجیرەی مێژوویی • وەرزی ١"
                AppLanguage.AR -> "مسلسل ملحمي • الموسم ١"
                AppLanguage.EN -> "Epic Series • Season 1"
            },
            description = when (language) {
                AppLanguage.KU -> "شەڕێکی داستانئامێز لە نێوان جەنگاوەرانی بیابان بۆ پاراستنی شارستانیەتە کۆنەکەیان."
                AppLanguage.AR -> "ملحمة تاريخية تخوضها نخبة المحاربين عبر الصحراء للدفاع عن مملكتهم."
                AppLanguage.EN -> "Outnumbered desert guardians unite under a crimson storm to defend an ancient realm."
            },
            category = MediaCategory.SERIES,
            genres = when (language) {
                AppLanguage.KU -> listOf("دراما", "مێژوویی", "سەرکێشی")
                AppLanguage.AR -> listOf("دراما", "تاريخي", "مغامرة")
                AppLanguage.EN -> listOf("Drama", "Historical", "Adventure")
            },
            releaseYear = 2026,
            rating = 8.9,
            quality = "1080p FHD",
            posterUrl = null,
            backdropUrl = null,
            streamUrl = "preview://ancient_empire",
            progress = 0.42f,
            episodes = listOf(
                EpisodeItem("ep_1", 1, 1, "Storm Over the Ridge", 52, "preview://ep1"),
                EpisodeItem("ep_2", 1, 2, "Oath of Iron", 49, "preview://ep2"),
                EpisodeItem("ep_3", 1, 3, "Crimson Dawn", 55, "preview://ep3")
            ),
            localPosterRes = R.drawable.img_poster_ancient_empire_1796027358243,
            localBackdropRes = R.drawable.img_poster_ancient_empire_1796027358243
        )

        val cyberSamurai = MediaItem(
            id = "preview_cyber_samurai",
            title = when (language) {
                AppLanguage.KU -> "سامۆرای سێبەر"
                AppLanguage.AR -> "ساموراي الظل"
                AppLanguage.EN -> "Cyber Ronin"
            },
            subtitle = when (language) {
                AppLanguage.KU -> "ئەنیمەیشن • ژێرنووسی کوردی"
                AppLanguage.AR -> "أنمي • مترجم"
                AppLanguage.EN -> "Anime • Subbed & Dubbed"
            },
            description = when (language) {
                AppLanguage.KU -> "جەنگاوەرێکی دیجیتاڵی بە شمشێرێکی ئاگرین ڕووبەڕووی کۆنترۆڵی ئامێرەکان دەبێتەوە."
                AppLanguage.AR -> "محارب سايبر يحمل سيفاً متوهجاً في مواجهة إمبراطورية الآلات."
                AppLanguage.EN -> "A cybernetic ronin wields a plasma katana above neon rooftops to reclaim humanity's future."
            },
            category = MediaCategory.ANIME,
            genres = when (language) {
                AppLanguage.KU -> listOf("ئەنیمەیشن", "ئەکشن", "سایبەرپانک")
                AppLanguage.AR -> listOf("أنمي", "أكشن", "سايبربانك")
                AppLanguage.EN -> listOf("Anime", "Action", "Cyberpunk")
            },
            releaseYear = 2026,
            rating = 9.4,
            quality = "1080p HD",
            posterUrl = null,
            backdropUrl = null,
            streamUrl = "preview://cyber_ronin",
            progress = 0.85f,
            episodes = listOf(
                EpisodeItem("ae_1", 1, 1, "Neon Blade", 24, "preview://ae1"),
                EpisodeItem("ae_2", 1, 2, "Embers in the Mist", 24, "preview://ae2")
            ),
            localPosterRes = R.drawable.img_poster_cyber_anime_1796027373878,
            localBackdropRes = R.drawable.img_poster_cyber_anime_1796027373878
        )

        val cinemaChronicles = MediaItem(
            id = "preview_cinema_chronicles",
            title = when (language) {
                AppLanguage.KU -> "نهێنییەکانی سینەما"
                AppLanguage.AR -> "أسرار السينما"
                AppLanguage.EN -> "Lights of Cinema"
            },
            subtitle = when (language) {
                AppLanguage.KU -> "دۆکیومێنتاری • تایبەت"
                AppLanguage.AR -> "وثائقي • حصري"
                AppLanguage.EN -> "Documentary • Special"
            },
            description = when (language) {
                AppLanguage.KU -> "گەشتێک بە ناو مێژووی هونەری سینەما و دەنگ و ڕووناکی لە جیهاندا."
                AppLanguage.AR -> "رحلة بصرية داخل كواليس صناعة السينما والإضاءة الدرامية."
                AppLanguage.EN -> "An intimate visual documentary exploring the craft of dramatic lighting and cinema sound."
            },
            category = MediaCategory.DOCUMENTARY,
            genres = when (language) {
                AppLanguage.KU -> listOf("دۆکیومێنتاری", "هونەر")
                AppLanguage.AR -> listOf("وثائقي", "فن")
                AppLanguage.EN -> listOf("Documentary", "Cinema")
            },
            releaseYear = 2025,
            rating = 8.6,
            quality = "HD",
            posterUrl = null,
            backdropUrl = null,
            streamUrl = "preview://lights_of_cinema",
            progress = 0.25f,
            episodes = emptyList(),
            localPosterRes = R.drawable.img_cinema_theater_bg_1796027359071,
            localBackdropRes = R.drawable.img_cinema_theater_bg_1796027359071
        )

        val all = listOf(crimsonHorizon, ancientEmpire, cyberSamurai, cinemaChronicles)
        return CatalogBundle(
            featured = listOf(crimsonHorizon, ancientEmpire, cyberSamurai, cinemaChronicles),
            continueWatching = listOf(crimsonHorizon, ancientEmpire, cyberSamurai),
            recentlyAdded = listOf(ancientEmpire, crimsonHorizon, cyberSamurai, cinemaChronicles),
            mostWatched = listOf(cyberSamurai, crimsonHorizon, ancientEmpire, cinemaChronicles),
            recommended = listOf(crimsonHorizon, cyberSamurai, cinemaChronicles, ancientEmpire),
            topWeek = listOf(cyberSamurai, crimsonHorizon, ancientEmpire, cinemaChronicles),
            latest = listOf(ancientEmpire, cyberSamurai, crimsonHorizon, cinemaChronicles),
            allItems = all,
            isPreviewCatalog = true
        )
    }
}
