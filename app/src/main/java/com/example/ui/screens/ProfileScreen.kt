package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.repository.KalarFlixRepository
import com.example.data.security.UserSession
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.ui.components.Cinematic3DButton
import com.example.ui.components.Cinematic3DCard
import com.example.ui.components.KalarTopBar
import com.example.ui.components.MovingCinemaLightOverlay
import com.example.ui.theme.KalarError
import com.example.ui.theme.KalarSuccess
import com.example.ui.theme.KalarTheme
import com.example.ui.theme.KalarWhite

@Composable
fun ProfileScreen(
    language: AppLanguage,
    session: UserSession,
    onRefreshProfile: () -> Unit,
    onOpenWatchHistory: () -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit
) {
    val colors = KalarTheme.colors
    val copy = remember(language) { AppStrings.forLanguage(language) }
    var confirmLogout by remember { mutableStateOf(false) }

    val isActive = session.isActiveAndValid()
    val isPreviewMode = session.token == KalarFlixRepository.TEST_PREVIEW_TOKEN
    val statusColor = if (isActive) KalarSuccess else KalarError
    val statusText = when {
        isPreviewMode -> copy.testModeBadge
        session.status.equals("active", ignoreCase = true) && isActive -> copy.statusActive
        session.status.equals("blocked", ignoreCase = true) -> copy.statusBlocked
        else -> copy.statusExpired
    }
    val daysRemaining = session.daysRemaining()
    val iconTint = if (colors.isDark) colors.gold else colors.accent

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(modifier = Modifier.background(colors.navBarTop).statusBarsPadding()) {
                KalarTopBar(
                    title = copy.profileTitle,
                    onBack = onBack,
                    trailing = {
                        IconButton(onClick = onRefreshProfile, modifier = Modifier.testTag("profile_refresh_button")) {
                            Icon(Icons.Filled.Refresh, contentDescription = copy.refresh, tint = iconTint)
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        if (colors.isDark) listOf(Color(0xFF1D070B), colors.background)
                        else listOf(colors.surface, colors.background)
                    )
                )
        ) {
            MovingCinemaLightOverlay(intensity = 0.9f)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(20.dp)
                    .testTag("profile_screen"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .shadow(18.dp, CircleShape, ambientColor = colors.accentGlow, spotColor = colors.accent)
                        .clip(CircleShape)
                        .border(2.dp, Brush.linearGradient(listOf(colors.gold, colors.accentGlow)), CircleShape)
                        .background(colors.cardElevated),
                    contentAlignment = Alignment.Center
                ) {
                    if (!session.avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = session.avatarUrl,
                            contentDescription = session.username,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.kalar_flix_logo_icon_1796025750097),
                            contentDescription = session.username,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = session.displayName?.takeIf { it.isNotBlank() } ?: session.username,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = statusColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, statusColor)
                ) {
                    Text(
                        text = statusText,
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                Cinematic3DCard(
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        ProfileDetailRow(
                            icon = Icons.Filled.Person,
                            label = copy.usernameLabel,
                            value = session.username
                        )
                        HorizontalDivider(
                            color = colors.borderSubtle,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                        ProfileDetailRow(
                            icon = Icons.Filled.VerifiedUser,
                            label = copy.accountStatusLabel,
                            value = statusText,
                            valueColor = statusColor
                        )
                        HorizontalDivider(
                            color = colors.borderSubtle,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                        ProfileDetailRow(
                            icon = Icons.Filled.CalendarMonth,
                            label = copy.expiresAtLabel,
                            value = session.expiresAt.ifBlank { copy.unlimitedLabel }
                        )
                        if (daysRemaining != null) {
                            HorizontalDivider(
                                color = colors.borderSubtle,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                            ProfileDetailRow(
                                icon = Icons.Filled.CalendarMonth,
                                label = copy.daysRemainingLabel,
                                value = "$daysRemaining",
                                valueColor = iconTint
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Cinematic3DCard(
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(16.dp),
                    onClick = onOpenWatchHistory,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_watch_history_row")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = iconTint)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(copy.watchHistory, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Cinematic3DButton(
                    onClick = { confirmLogout = true },
                    height = 54.dp,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_logout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = KalarWhite)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(copy.logout, color = KalarWhite, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            containerColor = colors.cardSurface,
            titleContentColor = iconTint,
            textContentColor = colors.textSecondary,
            title = { Text(copy.logoutConfirmTitle, style = MaterialTheme.typography.titleLarge) },
            text = { Text(copy.logoutConfirmBody, style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                Cinematic3DButton(
                    onClick = {
                        confirmLogout = false
                        onLogout()
                    },
                    height = 42.dp,
                    modifier = Modifier.testTag("confirm_logout_button")
                ) {
                    Text(copy.confirm, color = KalarWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { confirmLogout = false },
                    border = BorderStroke(1.dp, iconTint.copy(alpha = 0.5f))
                ) {
                    Text(copy.cancel, color = iconTint)
                }
            }
        )
    }
}

@Composable
private fun ProfileDetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color = KalarTheme.colors.textPrimary
) {
    val colors = KalarTheme.colors
    val iconTint = if (colors.isDark) colors.gold else colors.accent
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = valueColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
