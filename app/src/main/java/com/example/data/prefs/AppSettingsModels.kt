package com.example.data.prefs

import com.example.i18n.AppLanguage

enum class ThemeMode(val key: String) {
    DARK("dark"),
    LIGHT("light"),
    SYSTEM("system");

    companion object {
        fun fromKey(raw: String?): ThemeMode =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: DARK
    }
}

enum class AccentPreset(
    val key: String,
    val primaryHex: Long,
    val deepHex: Long,
    val glowHex: Long
) {
    KALAR_RED("kalar_red", 0xFFE50914, 0xFF8C060D, 0xFFFF2B37),
    RUBY_CRIMSON("ruby_crimson", 0xFFC80A18, 0xFF6B040B, 0xFFF22D3C),
    NEON_SCARLET("neon_scarlet", 0xFFFF1E2D, 0xFF9C0812, 0xFFFF525D),
    CRIMSON_GOLD("crimson_gold", 0xFFE50914, 0xFF7D050C, 0xFFD9B675);

    companion object {
        fun fromKey(raw: String?): AccentPreset =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: KALAR_RED
    }
}

enum class TextSizeOption(val key: String, val scale: Float) {
    SMALL("small", 0.90f),
    MEDIUM("medium", 1.00f),
    LARGE("large", 1.15f);

    companion object {
        fun fromKey(raw: String?): TextSizeOption =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class SubtitleLanguageOption(val key: String, val isoCode: String?) {
    AUTO("auto", null),
    KU("ku", "ku"),
    AR("ar", "ar"),
    EN("en", "en"),
    OFF("off", "off");

    companion object {
        fun fromKey(raw: String?): SubtitleLanguageOption =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: AUTO
    }
}

enum class ContentDisplayMode(val key: String) {
    COMFORTABLE("comfortable"),
    COMPACT("compact");

    companion object {
        fun fromKey(raw: String?): ContentDisplayMode =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: COMFORTABLE
    }
}

data class UserSettings(
    val language: AppLanguage = AppLanguage.KU,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentPreset: AccentPreset = AccentPreset.KALAR_RED,
    val textSize: TextSizeOption = TextSizeOption.MEDIUM,
    val subtitleLanguage: SubtitleLanguageOption = SubtitleLanguageOption.AUTO,
    val contentDisplayMode: ContentDisplayMode = ContentDisplayMode.COMFORTABLE,
    val notificationsEnabled: Boolean = true,
    val notifyNewMovies: Boolean = true,
    val notifyNewEpisodes: Boolean = true,
    val notifyAppUpdates: Boolean = true,
    val resumePlaybackEnabled: Boolean = true
)
