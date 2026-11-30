package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.prefs.AccentPreset
import com.example.data.prefs.ContentDisplayMode
import com.example.data.prefs.SubtitleLanguageOption
import com.example.data.prefs.TextSizeOption
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserSettings
import com.example.data.repository.KalarFlixRepository
import com.example.data.security.UserSession
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.ui.components.BottomNavDestination
import com.example.ui.components.Cinematic3DButton
import com.example.ui.components.Cinematic3DCard
import com.example.ui.components.KalarBottomBar
import com.example.ui.components.KalarTopBar
import com.example.ui.components.MovingCinemaLightOverlay
import com.example.ui.theme.KalarError
import com.example.ui.theme.KalarSuccess
import com.example.ui.theme.KalarTheme
import com.example.ui.theme.KalarWhite

private enum class ActiveInfoDialog {
    NONE, SUPPORT, HELP_CENTER, ABOUT, PRIVACY_POLICY, TERMS_OF_USE
}

private enum class ActiveConfirmDialog {
    NONE, LOGOUT, CLEAR_FAVORITES, CLEAR_HISTORY, CLEAR_CONTINUE, RESET_SETTINGS
}

@Composable
fun SettingsScreen(
    settings: UserSettings,
    session: UserSession?,
    favoritesCount: Int,
    telegramUrl: String,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectAccentPreset: (AccentPreset) -> Unit,
    onSelectTextSize: (TextSizeOption) -> Unit,
    onSelectSubtitleLanguage: (SubtitleLanguageOption) -> Unit,
    onSelectContentDisplayMode: (ContentDisplayMode) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleNotifyMovies: (Boolean) -> Unit,
    onToggleNotifyEpisodes: (Boolean) -> Unit,
    onToggleNotifyUpdates: (Boolean) -> Unit,
    onToggleResumePlayback: (Boolean) -> Unit,
    onClearFavorites: () -> Unit,
    onClearWatchHistory: () -> Unit,
    onClearContinueWatching: () -> Unit,
    onResetSettings: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenMyList: () -> Unit,
    onOpenWatchHistory: () -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateSearch: () -> Unit
) {
    val colors = KalarTheme.colors
    val context = LocalContext.current
    val copy = remember(settings.language) { AppStrings.forLanguage(settings.language) }
    val highlight = if (colors.isDark) colors.gold else colors.accent

    var activeInfoDialog by remember { mutableStateOf(ActiveInfoDialog.NONE) }
    var activeConfirmDialog by remember { mutableStateOf(ActiveConfirmDialog.NONE) }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(modifier = Modifier.background(colors.navBarTop).statusBarsPadding()) {
                KalarTopBar(title = copy.settings, onBack = onBack)
            }
        },
        bottomBar = {
            KalarBottomBar(
                active = BottomNavDestination.SETTINGS,
                copy = copy,
                onNavigateHome = onNavigateHome,
                onNavigateSearch = onNavigateSearch,
                onNavigateMyList = onOpenMyList,
                onNavigateSettings = {}
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        if (colors.isDark) listOf(Color(0xFF1A070A), colors.background)
                        else listOf(colors.surface, colors.background)
                    )
                )
        ) {
            MovingCinemaLightOverlay(intensity = 0.85f)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .testTag("settings_screen"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1) APPEARANCE
                Cinematic3DCard(
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsSectionHeader(
                            icon = Icons.Filled.Palette,
                            title = copy.appearanceSectionTitle
                        )

                        Text(
                            text = copy.themeModeTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SettingsChoicePill(
                                label = copy.themeDark,
                                icon = Icons.Filled.DarkMode,
                                selected = settings.themeMode == ThemeMode.DARK,
                                onClick = { onSelectThemeMode(ThemeMode.DARK) },
                                modifier = Modifier.weight(1f),
                                testTagName = "theme_dark_pill"
                            )
                            SettingsChoicePill(
                                label = copy.themeLight,
                                icon = Icons.Filled.LightMode,
                                selected = settings.themeMode == ThemeMode.LIGHT,
                                onClick = { onSelectThemeMode(ThemeMode.LIGHT) },
                                modifier = Modifier.weight(1f),
                                testTagName = "theme_light_pill"
                            )
                            SettingsChoicePill(
                                label = copy.themeSystem,
                                icon = Icons.Filled.BrightnessAuto,
                                selected = settings.themeMode == ThemeMode.SYSTEM,
                                onClick = { onSelectThemeMode(ThemeMode.SYSTEM) },
                                modifier = Modifier.weight(1f),
                                testTagName = "theme_system_pill"
                            )
                        }

                        HorizontalDivider(color = colors.borderSubtle)

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.ColorLens, contentDescription = null, tint = highlight, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = copy.accentColorTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textSecondary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val accentLabels = mapOf(
                                AccentPreset.KALAR_RED to copy.accentKalarRed,
                                AccentPreset.RUBY_CRIMSON to copy.accentRubyCrimson,
                                AccentPreset.NEON_SCARLET to copy.accentNeonScarlet,
                                AccentPreset.CRIMSON_GOLD to copy.accentCrimsonGold
                            )
                            AccentPreset.entries.forEach { preset ->
                                AccentSwatchChip(
                                    label = accentLabels[preset].orEmpty(),
                                    swatchColor = Color(preset.primaryHex),
                                    selected = settings.accentPreset == preset,
                                    onClick = { onSelectAccentPreset(preset) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        HorizontalDivider(color = colors.borderSubtle)

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.FormatSize, contentDescription = null, tint = highlight, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = copy.textSizeTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textSecondary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SettingsChoicePill(
                                label = copy.textSmall,
                                selected = settings.textSize == TextSizeOption.SMALL,
                                onClick = { onSelectTextSize(TextSizeOption.SMALL) },
                                modifier = Modifier.weight(1f),
                                testTagName = "text_size_small"
                            )
                            SettingsChoicePill(
                                label = copy.textMedium,
                                selected = settings.textSize == TextSizeOption.MEDIUM,
                                onClick = { onSelectTextSize(TextSizeOption.MEDIUM) },
                                modifier = Modifier.weight(1f),
                                testTagName = "text_size_medium"
                            )
                            SettingsChoicePill(
                                label = copy.textLarge,
                                selected = settings.textSize == TextSizeOption.LARGE,
                                onClick = { onSelectTextSize(TextSizeOption.LARGE) },
                                modifier = Modifier.weight(1f),
                                testTagName = "text_size_large"
                            )
                        }
                    }
                }

                // 2) LANGUAGE & CONTENT
                Cinematic3DCard(
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingsSectionHeader(
                            icon = Icons.Filled.Language,
                            title = copy.languageContentSectionTitle
                        )

                        Text(
                            text = copy.languageTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                SettingsChoicePill(
                                    label = lang.label,
                                    selected = lang == settings.language,
                                    onClick = { onSelectLanguage(lang) },
                                    modifier = Modifier.weight(1f),
                                    testTagName = "settings_lang_${lang.code}"
                                )
                            }
                        }

                        HorizontalDivider(color = colors.borderSubtle)

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.ClosedCaption, contentDescription = null, tint = highlight, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = copy.subtitleLanguageTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textSecondary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val subChoices = listOf(
                                SubtitleLanguageOption.AUTO to copy.subtitleAuto,
                                SubtitleLanguageOption.KU to "KU",
                                SubtitleLanguageOption.AR to "AR",
                                SubtitleLanguageOption.EN to "EN",
                                SubtitleLanguageOption.OFF to copy.subtitleOff
                            )
                            subChoices.forEach { (option, label) ->
                                SettingsChoicePill(
                                    label = label,
                                    selected = settings.subtitleLanguage == option,
                                    onClick = { onSelectSubtitleLanguage(option) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        HorizontalDivider(color = colors.borderSubtle)

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.GridView, contentDescription = null, tint = highlight, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = copy.contentDisplayTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textSecondary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SettingsChoicePill(
                                label = copy.displayComfortable,
                                selected = settings.contentDisplayMode == ContentDisplayMode.COMFORTABLE,
                                onClick = { onSelectContentDisplayMode(ContentDisplayMode.COMFORTABLE) },
                                modifier = Modifier.weight(1f)
                            )
                            SettingsChoicePill(
                                label = copy.displayCompact,
                                selected = settings.contentDisplayMode == ContentDisplayMode.COMPACT,
                                onClick = { onSelectContentDisplayMode(ContentDisplayMode.COMPACT) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 3) NOTIFICATIONS
                Cinematic3DCard(
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SettingsSectionHeader(
                            icon = Icons.Filled.Notifications,
                            title = copy.notificationsTitle
                        )

                        SettingsSwitchRow(
                            icon = Icons.Filled.NotificationsActive,
                            title = copy.notificationsMasterTitle,
                            subtitle = copy.notificationsMasterSubtitle,
                            checked = settings.notificationsEnabled,
                            onCheckedChange = onToggleNotifications,
                            testTagName = "switch_notifications_master"
                        )
                        HorizontalDivider(color = colors.borderSubtle)
                        SettingsSwitchRow(
                            icon = Icons.Filled.Movie,
                            title = copy.notifyNewMoviesTitle,
                            checked = settings.notifyNewMovies,
                            enabled = settings.notificationsEnabled,
                            onCheckedChange = onToggleNotifyMovies
                        )
                        SettingsSwitchRow(
                            icon = Icons.Filled.Tv,
                            title = copy.notifyNewEpisodesTitle,
                            checked = settings.notifyNewEpisodes,
                            enabled = settings.notificationsEnabled,
                            onCheckedChange = onToggleNotifyEpisodes
                        )
                        SettingsSwitchRow(
                            icon = Icons.Filled.SystemUpdate,
                            title = copy.notifyAppUpdatesTitle,
                            checked = settings.notifyAppUpdates,
                            enabled = settings.notificationsEnabled,
                            onCheckedChange = onToggleNotifyUpdates
                        )
                    }
                }

                // 4) ACCOUNT
                Cinematic3DCard(
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsSectionHeader(
                            icon = Icons.Filled.Person,
                            title = copy.accountSectionTitle
                        )

                        if (session != null) {
                            val isActive = session.isActiveAndValid()
                            val isPreview = session.token == KalarFlixRepository.TEST_PREVIEW_TOKEN
                            val statusColor = if (isActive) KalarSuccess else KalarError
                            val statusText = when {
                                isPreview -> copy.testModeBadge
                                session.status.equals("active", ignoreCase = true) && isActive -> copy.statusActive
                                session.status.equals("blocked", ignoreCase = true) -> copy.statusBlocked
                                else -> copy.statusExpired
                            }
                            val daysLeft = session.daysRemaining()

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.cardBottom,
                                border = BorderStroke(1.dp, colors.borderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = session.username,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(99.dp),
                                            color = statusColor.copy(alpha = 0.16f),
                                            border = BorderStroke(1.dp, statusColor)
                                        ) {
                                            Text(
                                                text = statusText,
                                                color = statusColor,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${copy.expiresAtLabel}: ${session.expiresAt}" +
                                            if (daysLeft != null) " (${daysLeft}d)" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }

                        SettingsActionRow(
                            icon = Icons.Filled.VerifiedUser,
                            title = copy.viewAccountDetails,
                            onClick = onOpenProfile,
                            testTagName = "settings_profile_row"
                        )

                        Cinematic3DButton(
                            onClick = { activeConfirmDialog = ActiveConfirmDialog.LOGOUT },
                            height = 48.dp,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_logout_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = KalarWhite)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(copy.logout, color = KalarWhite, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 5) FAVORITES & WATCH HISTORY
                Cinematic3DCard(
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SettingsSectionHeader(
                            icon = Icons.Filled.Bookmark,
                            title = copy.favoritesHistorySectionTitle
                        )

                        SettingsActionRow(
                            icon = Icons.Filled.Bookmark,
                            title = copy.manageFavoritesTitle,
                            badge = favoritesCount.toString(),
                            onClick = onOpenMyList,
                            testTagName = "settings_manage_favorites_row"
                        )
                        SettingsActionRow(
                            icon = Icons.Filled.DeleteSweep,
                            title = copy.clearFavoritesTitle,
                            destructive = true,
                            onClick = { activeConfirmDialog = ActiveConfirmDialog.CLEAR_FAVORITES },
                            testTagName = "settings_clear_favorites_row"
                        )
                        HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                        SettingsActionRow(
                            icon = Icons.Filled.History,
                            title = copy.watchHistory,
                            onClick = onOpenWatchHistory,
                            testTagName = "settings_history_row"
                        )
                        SettingsActionRow(
                            icon = Icons.Filled.DeleteSweep,
                            title = copy.clearWatchHistoryTitle,
                            destructive = true,
                            onClick = { activeConfirmDialog = ActiveConfirmDialog.CLEAR_HISTORY },
                            testTagName = "settings_clear_history_row"
                        )
                        HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                        SettingsSwitchRow(
                            icon = Icons.Filled.PlayCircleOutline,
                            title = copy.resumePlaybackTitle,
                            subtitle = copy.resumePlaybackSubtitle,
                            checked = settings.resumePlaybackEnabled,
                            onCheckedChange = onToggleResumePlayback,
                            testTagName = "switch_resume_playback"
                        )
                        SettingsActionRow(
                            icon = Icons.Filled.DeleteSweep,
                            title = copy.clearContinueWatchingTitle,
                            destructive = true,
                            onClick = { activeConfirmDialog = ActiveConfirmDialog.CLEAR_CONTINUE },
                            testTagName = "settings_clear_continue_row"
                        )
                    }
                }

                // 6) HELP & ABOUT
                Cinematic3DCard(
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SettingsSectionHeader(
                            icon = Icons.Filled.Info,
                            title = copy.helpAboutSectionTitle
                        )

                        SettingsActionRow(
                            icon = Icons.AutoMirrored.Filled.HelpOutline,
                            title = copy.helpCenterTitle,
                            onClick = { activeInfoDialog = ActiveInfoDialog.HELP_CENTER }
                        )
                        SettingsActionRow(
                            icon = Icons.Filled.SupportAgent,
                            title = copy.contactSupportTitle,
                            subtitle = copy.contactSupportSubtitle,
                            onClick = { activeInfoDialog = ActiveInfoDialog.SUPPORT },
                            testTagName = "settings_support_row"
                        )
                        SettingsActionRow(
                            icon = Icons.Filled.Info,
                            title = copy.aboutAppTitle,
                            badge = "v9.0",
                            onClick = { activeInfoDialog = ActiveInfoDialog.ABOUT }
                        )
                        SettingsActionRow(
                            icon = Icons.Filled.PrivacyTip,
                            title = copy.privacyPolicyTitle,
                            onClick = { activeInfoDialog = ActiveInfoDialog.PRIVACY_POLICY }
                        )
                        SettingsActionRow(
                            icon = Icons.Filled.Description,
                            title = copy.termsOfUseTitle,
                            onClick = { activeInfoDialog = ActiveInfoDialog.TERMS_OF_USE }
                        )
                    }
                }

                // 7) RESET SETTINGS
                Cinematic3DCard(
                    shape = RoundedCornerShape(20.dp),
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsSectionHeader(
                            icon = Icons.Filled.RestartAlt,
                            title = copy.resetSettingsSectionTitle
                        )
                        Text(
                            text = copy.resetSettingsSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        OutlinedButton(
                            onClick = { activeConfirmDialog = ActiveConfirmDialog.RESET_SETTINGS },
                            border = BorderStroke(1.2.dp, colors.accent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_reset_button")
                        ) {
                            Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = colors.accent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(copy.resetSettingsButton, color = colors.accent, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    when (activeInfoDialog) {
        ActiveInfoDialog.NONE -> Unit
        ActiveInfoDialog.SUPPORT -> {
            AlertDialog(
                onDismissRequest = { activeInfoDialog = ActiveInfoDialog.NONE },
                containerColor = colors.cardSurface,
                titleContentColor = highlight,
                textContentColor = colors.textSecondary,
                icon = { Icon(Icons.Filled.SupportAgent, contentDescription = null, tint = highlight) },
                title = { Text(copy.contactSupportTitle, style = MaterialTheme.typography.titleLarge) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(copy.contactSupportBody, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = copy.appVersionText,
                            style = MaterialTheme.typography.labelMedium,
                            color = highlight
                        )
                    }
                },
                confirmButton = {
                    if (telegramUrl.isNotBlank()) {
                        Cinematic3DButton(
                            onClick = {
                                activeInfoDialog = ActiveInfoDialog.NONE
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(telegramUrl)))
                                }.onFailure {
                                    Toast.makeText(context, copy.telegramNotConfigured, Toast.LENGTH_SHORT).show()
                                }
                            },
                            height = 42.dp
                        ) {
                            Text(copy.openTelegram, color = KalarWhite, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Cinematic3DButton(onClick = { activeInfoDialog = ActiveInfoDialog.NONE }, height = 42.dp) {
                            Text(copy.close, color = KalarWhite, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                dismissButton = {
                    if (telegramUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = { activeInfoDialog = ActiveInfoDialog.NONE },
                            border = BorderStroke(1.dp, highlight.copy(alpha = 0.5f))
                        ) {
                            Text(copy.close, color = highlight)
                        }
                    }
                }
            )
        }
        ActiveInfoDialog.HELP_CENTER,
        ActiveInfoDialog.ABOUT,
        ActiveInfoDialog.PRIVACY_POLICY,
        ActiveInfoDialog.TERMS_OF_USE -> {
            val (title, body) = when (activeInfoDialog) {
                ActiveInfoDialog.HELP_CENTER -> copy.helpCenterTitle to copy.helpCenterBody
                ActiveInfoDialog.ABOUT -> copy.aboutAppTitle to "${copy.aboutAppBody}\n\n${copy.appVersionText}"
                ActiveInfoDialog.PRIVACY_POLICY -> copy.privacyPolicyTitle to copy.privacyPolicyBody
                ActiveInfoDialog.TERMS_OF_USE -> copy.termsOfUseTitle to copy.termsOfUseBody
                else -> "" to ""
            }
            AlertDialog(
                onDismissRequest = { activeInfoDialog = ActiveInfoDialog.NONE },
                containerColor = colors.cardSurface,
                titleContentColor = highlight,
                textContentColor = colors.textSecondary,
                title = { Text(title, style = MaterialTheme.typography.titleLarge) },
                text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
                confirmButton = {
                    Cinematic3DButton(onClick = { activeInfoDialog = ActiveInfoDialog.NONE }, height = 42.dp) {
                        Text(copy.close, color = KalarWhite, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    }

    when (activeConfirmDialog) {
        ActiveConfirmDialog.NONE -> Unit
        ActiveConfirmDialog.LOGOUT -> {
            SettingsConfirmDialog(
                title = copy.logoutConfirmTitle,
                body = copy.logoutConfirmBody,
                confirmLabel = copy.logout,
                cancelLabel = copy.cancel,
                onConfirm = {
                    activeConfirmDialog = ActiveConfirmDialog.NONE
                    onLogout()
                },
                onDismiss = { activeConfirmDialog = ActiveConfirmDialog.NONE }
            )
        }
        ActiveConfirmDialog.CLEAR_FAVORITES -> {
            SettingsConfirmDialog(
                title = copy.clearFavoritesTitle,
                body = copy.clearFavoritesConfirmBody,
                confirmLabel = copy.confirm,
                cancelLabel = copy.cancel,
                onConfirm = {
                    activeConfirmDialog = ActiveConfirmDialog.NONE
                    onClearFavorites()
                    Toast.makeText(context, copy.favoritesClearedToast, Toast.LENGTH_SHORT).show()
                },
                onDismiss = { activeConfirmDialog = ActiveConfirmDialog.NONE }
            )
        }
        ActiveConfirmDialog.CLEAR_HISTORY -> {
            SettingsConfirmDialog(
                title = copy.clearWatchHistoryTitle,
                body = copy.clearWatchHistoryConfirmBody,
                confirmLabel = copy.confirm,
                cancelLabel = copy.cancel,
                onConfirm = {
                    activeConfirmDialog = ActiveConfirmDialog.NONE
                    onClearWatchHistory()
                    Toast.makeText(context, copy.historyClearedToast, Toast.LENGTH_SHORT).show()
                },
                onDismiss = { activeConfirmDialog = ActiveConfirmDialog.NONE }
            )
        }
        ActiveConfirmDialog.CLEAR_CONTINUE -> {
            SettingsConfirmDialog(
                title = copy.clearContinueWatchingTitle,
                body = copy.clearContinueConfirmBody,
                confirmLabel = copy.confirm,
                cancelLabel = copy.cancel,
                onConfirm = {
                    activeConfirmDialog = ActiveConfirmDialog.NONE
                    onClearContinueWatching()
                    Toast.makeText(context, copy.continueClearedToast, Toast.LENGTH_SHORT).show()
                },
                onDismiss = { activeConfirmDialog = ActiveConfirmDialog.NONE }
            )
        }
        ActiveConfirmDialog.RESET_SETTINGS -> {
            SettingsConfirmDialog(
                title = copy.resetSettingsConfirmTitle,
                body = copy.resetSettingsConfirmBody,
                confirmLabel = copy.confirm,
                cancelLabel = copy.cancel,
                onConfirm = {
                    activeConfirmDialog = ActiveConfirmDialog.NONE
                    onResetSettings()
                    Toast.makeText(context, copy.settingsResetToast, Toast.LENGTH_SHORT).show()
                },
                onDismiss = { activeConfirmDialog = ActiveConfirmDialog.NONE }
            )
        }
    }
}
