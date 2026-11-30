package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.MediaCategory
import com.example.data.model.MediaItem
import com.example.data.prefs.ContentDisplayMode
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.ui.components.BottomNavDestination
import com.example.ui.components.Cinematic3DButton
import com.example.ui.components.Cinematic3DCard
import com.example.ui.components.KalarBottomBar
import com.example.ui.components.KalarLoadingIndicator
import com.example.ui.components.KalarTopBar
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.MovingCinemaLightOverlay
import com.example.ui.theme.KalarTheme
import com.example.ui.theme.KalarWhite
import com.example.ui.viewmodel.CatalogUiState

@Composable
fun CategoryBrowseScreen(
    language: AppLanguage,
    selectedCategory: MediaCategory,
    isMyListOnly: Boolean,
    isWatchHistoryOnly: Boolean = false,
    contentDisplayMode: ContentDisplayMode = ContentDisplayMode.COMFORTABLE,
    catalogState: CatalogUiState,
    myListIds: Set<String>,
    watchHistoryItems: List<MediaItem> = emptyList(),
    onSelectCategory: (MediaCategory) -> Unit,
    onRefresh: () -> Unit,
    onOpenDetails: (String) -> Unit,
    onBack: () -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateSearch: () -> Unit,
    onNavigateMyList: () -> Unit,
    onNavigateSettings: () -> Unit
) {
    val colors = KalarTheme.colors
    val copy = remember(language) { AppStrings.forLanguage(language) }
    val compact = contentDisplayMode == ContentDisplayMode.COMPACT
    val highlight = if (colors.isDark) colors.gold else colors.accent

    val title = when {
        isWatchHistoryOnly -> copy.watchHistory
        isMyListOnly -> copy.myList
        else -> when (selectedCategory) {
            MediaCategory.ALL -> copy.all
            MediaCategory.MOVIES -> copy.movies
            MediaCategory.SERIES -> copy.series
            MediaCategory.ANIME -> copy.anime
            MediaCategory.DOCUMENTARY -> copy.documentary
        }
    }

    val items: List<MediaItem> = remember(
        catalogState.bundle,
        selectedCategory,
        isMyListOnly,
        isWatchHistoryOnly,
        myListIds,
        watchHistoryItems
    ) {
        when {
            isWatchHistoryOnly -> watchHistoryItems
            isMyListOnly -> catalogState.bundle.itemsForCategory(MediaCategory.ALL).filter { myListIds.contains(it.id) }
            else -> catalogState.bundle.itemsForCategory(selectedCategory)
        }
    }

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .background(colors.navBarTop)
                    .statusBarsPadding()
            ) {
                KalarTopBar(
                    title = title,
                    onBack = onBack,
                    trailing = {
                        IconButton(onClick = onRefresh, modifier = Modifier.testTag("refresh_catalog_button")) {
                            Icon(Icons.Filled.Refresh, contentDescription = copy.refresh, tint = highlight)
                        }
                    }
                )
                if (!isMyListOnly && !isWatchHistoryOnly) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val categories = listOf(
                            MediaCategory.ALL to copy.all,
                            MediaCategory.MOVIES to copy.movies,
                            MediaCategory.SERIES to copy.series,
                            MediaCategory.ANIME to copy.anime,
                            MediaCategory.DOCUMENTARY to copy.documentary
                        )
                        categories.forEach { (cat, label) ->
                            val active = cat == selectedCategory
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (active) colors.accent else colors.cardSurface,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (active) colors.gold else colors.borderSubtle
                                ),
                                modifier = Modifier
                                    .then(
                                        if (active) Modifier.shadow(10.dp, RoundedCornerShape(99.dp), ambientColor = colors.accentGlow)
                                        else Modifier
                                    )
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable {
                                        if (cat == MediaCategory.ALL) onNavigateHome()
                                        else onSelectCategory(cat)
                                    }
                                    .testTag("browse_chip_${cat.name.lowercase()}")
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) KalarWhite else colors.textSecondary,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            KalarBottomBar(
                active = when {
                    isMyListOnly -> BottomNavDestination.MY_LIST
                    else -> BottomNavDestination.HOME
                },
                copy = copy,
                onNavigateHome = onNavigateHome,
                onNavigateSearch = onNavigateSearch,
                onNavigateMyList = onNavigateMyList,
                onNavigateSettings = onNavigateSettings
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

            when {
                catalogState.isLoading && items.isEmpty() -> {
                    KalarLoadingIndicator(
                        showBrandLabel = true,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                items.isEmpty() -> {
                    Cinematic3DCard(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(28.dp)
                            .fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MovieFilter,
                                contentDescription = null,
                                tint = highlight,
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = catalogState.errorMessage ?: copy.noContentMessage,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            Cinematic3DButton(onClick = onRefresh, height = 46.dp) {
                                Text(copy.retry, color = KalarWhite, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = if (compact) 96.dp else 116.dp),
                        contentPadding = PaddingValues(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(items, key = { it.id }) { media ->
                            MediaPosterCard(
                                item = media,
                                onClick = { onOpenDetails(media.id) },
                                compact = compact
                            )
                        }
                    }
                }
            }
        }
    }
}
