package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.MediaItem
import com.example.i18n.LocalizedCopy
import com.example.ui.theme.KalarBlack
import com.example.ui.theme.KalarTheme
import com.example.ui.theme.KalarWhite

@Composable
fun MediaArtwork(
    imageUrl: String?,
    @DrawableRes localFallbackRes: Int?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val colors = KalarTheme.colors
    when {
        !imageUrl.isNullOrBlank() -> {
            AsyncImage(
                model = imageUrl,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
        localFallbackRes != null -> {
            Image(
                painter = painterResource(id = localFallbackRes),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
        else -> {
            Box(
                modifier = modifier.background(colors.cardElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Movie,
                    contentDescription = contentDescription,
                    tint = colors.accent.copy(alpha = 0.72f),
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

@Composable
fun KalarTopBar(
    title: String,
    onBack: () -> Unit,
    trailing: @Composable () -> Unit = {}
) {
    val colors = KalarTheme.colors
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.navBarTop,
                            colors.navBarBottom
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.accent.copy(alpha = if (colors.isDark) 0.16f else 0.10f))
                    .border(1.dp, colors.borderSubtle, CircleShape)
                    .testTag("top_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = if (colors.isDark) colors.gold else colors.accent
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .shadow(8.dp, CircleShape, ambientColor = colors.accentGlow, spotColor = colors.accentGlow)
                    .clip(CircleShape)
                    .border(1.2.dp, colors.gold.copy(alpha = 0.8f), CircleShape)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.kalar_flix_logo_icon_1796025750097),
                    contentDescription = stringResource(R.string.cd_app_logo),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            trailing()
        }
        HorizontalDivider(thickness = 1.dp, color = colors.borderSubtle)
    }
}

enum class BottomNavDestination {
    SETTINGS, MY_LIST, SEARCH, HOME
}

@Composable
fun KalarBottomBar(
    active: BottomNavDestination,
    copy: LocalizedCopy,
    onNavigateHome: () -> Unit,
    onNavigateSearch: () -> Unit,
    onNavigateMyList: () -> Unit,
    onNavigateSettings: () -> Unit
) {
    val colors = KalarTheme.colors
    val corner = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    Surface(
        color = colors.navBarBottom,
        tonalElevation = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (colors.isDark) 18.dp else 14.dp,
                shape = corner,
                ambientColor = if (colors.isDark) colors.accentGlow else Color(0x33111318)
            )
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        colors.borderSubtle,
                        colors.accent.copy(alpha = 0.55f),
                        colors.borderSubtle
                    )
                ),
                shape = corner
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(colors.navBarTop, colors.navBarBottom)
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomBarItem(
                label = copy.home,
                icon = Icons.Filled.Home,
                selected = active == BottomNavDestination.HOME,
                tag = "nav_home",
                onClick = onNavigateHome
            )
            BottomBarItem(
                label = copy.search,
                icon = Icons.Filled.Search,
                selected = active == BottomNavDestination.SEARCH,
                tag = "nav_search",
                onClick = onNavigateSearch
            )
            BottomBarItem(
                label = copy.myList,
                icon = Icons.Filled.Bookmark,
                selected = active == BottomNavDestination.MY_LIST,
                tag = "nav_my_list",
                onClick = onNavigateMyList
            )
            BottomBarItem(
                label = copy.settings,
                icon = Icons.Filled.Settings,
                selected = active == BottomNavDestination.SETTINGS,
                tag = "nav_settings",
                onClick = onNavigateSettings
            )
        }
    }
}

@Composable
private fun BottomBarItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val colors = KalarTheme.colors
    val tint = if (selected) colors.accent else colors.textSecondary
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) Brush.verticalGradient(
                    listOf(
                        colors.accent.copy(alpha = if (colors.isDark) 0.28f else 0.16f),
                        colors.accent.copy(alpha = 0.05f)
                    )
                ) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .then(
                if (selected) Modifier.border(
                    0.9.dp,
                    colors.accent.copy(alpha = if (colors.isDark) 0.55f else 0.40f),
                    RoundedCornerShape(14.dp)
                ) else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = if (selected) colors.textPrimary else tint,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MediaPosterCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors = KalarTheme.colors
    AnimatedPosterEntrance {
        Cinematic3DCard(
            modifier = modifier.testTag("media_card_${item.id}"),
            shape = RoundedCornerShape(if (compact) 14.dp else 16.dp),
            glowColor = colors.accentGlow,
            onClick = onClick,
            contentPadding = PaddingValues(0.dp)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(if (compact) 0.72f else 0.68f)
                        .background(colors.cardElevated),
                    contentAlignment = Alignment.Center
                ) {
                    MediaArtwork(
                        imageUrl = item.posterUrl,
                        localFallbackRes = item.localPosterRes,
                        contentDescription = item.title,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Transparent,
                                        Color.Transparent,
                                        KalarBlack.copy(alpha = 0.55f)
                                    )
                                )
                            )
                    )
                    item.rating?.let { rating ->
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(7.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(KalarBlack.copy(alpha = 0.86f))
                                .border(0.8.dp, colors.gold.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = colors.gold,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = String.format(java.util.Locale.US, "%.1f", rating),
                                color = KalarWhite,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier.padding(
                        horizontal = if (compact) 8.dp else 10.dp,
                        vertical = if (compact) 7.dp else 9.dp
                    )
                ) {
                    Text(
                        text = item.title,
                        style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = listOfNotNull(
                        item.releaseYear?.toString(),
                        item.genres.firstOrNull()
                    ).joinToString(" • ")
                    if (meta.isNotEmpty()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
