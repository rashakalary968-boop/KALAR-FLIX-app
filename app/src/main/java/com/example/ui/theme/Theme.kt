package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserSettings

@Immutable
data class KalarExtendedColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val cardSurface: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val cardElevated: Color,
    val accent: Color,
    val accentDeep: Color,
    val accentGlow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val gold: Color,
    val borderSubtle: Color,
    val navBarTop: Color,
    val navBarBottom: Color,
    val overlayScrim: Color
)

val LocalKalarColors = staticCompositionLocalOf {
    KalarExtendedColors(
        isDark = true,
        background = KalarBlack,
        surface = KalarSurfaceDark,
        cardSurface = KalarCardDark,
        cardTop = Color(0xFF242934),
        cardBottom = Color(0xFF0E1015),
        cardElevated = KalarCardElevated,
        accent = KalarCrimson,
        accentDeep = KalarBloodRed,
        accentGlow = KalarNeonRed,
        textPrimary = KalarWhite,
        textSecondary = KalarTextSecondary,
        textMuted = KalarTextMuted,
        gold = KalarGold,
        borderSubtle = Color(0x33D9B675),
        navBarTop = Color(0xFF1A1E27),
        navBarBottom = Color(0xFF0D0F14),
        overlayScrim = Color(0xCC111318)
    )
}

object KalarTheme {
    val colors: KalarExtendedColors
        @Composable get() = LocalKalarColors.current
}

@Composable
fun KalarFlixTheme(
    settings: UserSettings = UserSettings(),
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (settings.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }

    val accentTarget = Color(settings.accentPreset.primaryHex)
    val accentDeepTarget = Color(settings.accentPreset.deepHex)
    val accentGlowTarget = Color(settings.accentPreset.glowHex)

    val animSpec = tween<Color>(durationMillis = 320)

    val bg by animateColorAsState(if (useDark) KalarBlack else KalarWhite, animSpec, label = "bg")
    val surface by animateColorAsState(if (useDark) KalarSurfaceDark else KalarSurfaceLight, animSpec, label = "surface")
    val cardSurface by animateColorAsState(if (useDark) KalarCardDark else KalarCardLight, animSpec, label = "cardSurface")
    val cardTop by animateColorAsState(if (useDark) Color(0xFF242934) else Color(0xFFFFFFFF), animSpec, label = "cardTop")
    val cardBottom by animateColorAsState(if (useDark) Color(0xFF0E1015) else Color(0xFFECEFF4), animSpec, label = "cardBottom")
    val cardElevated by animateColorAsState(if (useDark) KalarCardElevated else KalarCardLightElevated, animSpec, label = "cardElev")
    val accent by animateColorAsState(accentTarget, animSpec, label = "accent")
    val accentDeep by animateColorAsState(accentDeepTarget, animSpec, label = "accentDeep")
    val accentGlow by animateColorAsState(accentGlowTarget, animSpec, label = "accentGlow")
    val textPrimary by animateColorAsState(if (useDark) KalarWhite else KalarBlack, animSpec, label = "textPrimary")
    val textSecondary by animateColorAsState(if (useDark) KalarTextSecondary else KalarTextSecondaryLight, animSpec, label = "textSecondary")
    val textMuted by animateColorAsState(if (useDark) KalarTextMuted else KalarTextMutedLight, animSpec, label = "textMuted")
    val gold by animateColorAsState(if (useDark) KalarGold else Color(0xFFB58632), animSpec, label = "gold")
    val borderSubtle by animateColorAsState(
        if (useDark) Color(0x38D9B675) else Color(0x33111318),
        animSpec,
        label = "borderSubtle"
    )
    val navBarTop by animateColorAsState(if (useDark) Color(0xFF1A1E27) else Color(0xFFFFFFFF), animSpec, label = "navTop")
    val navBarBottom by animateColorAsState(if (useDark) Color(0xFF0D0F14) else Color(0xFFEAECEF), animSpec, label = "navBottom")
    val overlayScrim by animateColorAsState(if (useDark) Color(0xCC111318) else Color(0xDDF5F5F5), animSpec, label = "scrim")

    val extended = KalarExtendedColors(
        isDark = useDark,
        background = bg,
        surface = surface,
        cardSurface = cardSurface,
        cardTop = cardTop,
        cardBottom = cardBottom,
        cardElevated = cardElevated,
        accent = accent,
        accentDeep = accentDeep,
        accentGlow = accentGlow,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textMuted = textMuted,
        gold = gold,
        borderSubtle = borderSubtle,
        navBarTop = navBarTop,
        navBarBottom = navBarBottom,
        overlayScrim = overlayScrim
    )

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = KalarWhite,
            primaryContainer = accentDeep,
            onPrimaryContainer = KalarWhite,
            secondary = gold,
            onSecondary = KalarBlack,
            secondaryContainer = cardElevated,
            onSecondaryContainer = gold,
            tertiary = KalarChrome,
            onTertiary = KalarBlack,
            background = bg,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = cardSurface,
            onSurfaceVariant = textSecondary,
            outline = borderSubtle,
            error = KalarError,
            onError = KalarBlack
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = KalarWhite,
            primaryContainer = accentDeep,
            onPrimaryContainer = KalarWhite,
            secondary = gold,
            onSecondary = KalarWhite,
            secondaryContainer = cardElevated,
            onSecondaryContainer = textPrimary,
            tertiary = Color(0xFF2B303C),
            onTertiary = KalarWhite,
            background = bg,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = cardSurface,
            onSurfaceVariant = textSecondary,
            outline = borderSubtle,
            error = KalarError,
            onError = KalarWhite
        )
    }

    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale * settings.textSize.scale
    )

    CompositionLocalProvider(
        LocalKalarColors provides extended,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KalarTypography,
            content = content
        )
    }
}
