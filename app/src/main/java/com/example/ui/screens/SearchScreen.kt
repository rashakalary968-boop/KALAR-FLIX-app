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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.data.prefs.ContentDisplayMode
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.ui.components.BottomNavDestination
import com.example.ui.components.Cinematic3DCard
import com.example.ui.components.KalarBottomBar
import com.example.ui.components.KalarLoadingIndicator
import com.example.ui.components.KalarTopBar
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.MovingCinemaLightOverlay
import com.example.ui.theme.KalarTheme
import com.example.ui.theme.KalarWhite
import com.example.ui.viewmodel.SearchUiState

@Composable
fun SearchScreen(
    language: AppLanguage,
    searchState: SearchUiState,
    contentDisplayMode: ContentDisplayMode = ContentDisplayMode.COMFORTABLE,
    onQueryChange: (String) -> Unit,
    onCategoryChange: (MediaCategory) -> Unit,
    onOpenDetails: (String) -> Unit,
    onBack: () -> Unit,
    onNavigateHome: () -> Unit,
    onNavigateMyList: () -> Unit,
    onNavigateSettings: () -> Unit
) {
    val colors = KalarTheme.colors
    val copy = remember(language) { AppStrings.forLanguage(language) }
    val compact = contentDisplayMode == ContentDisplayMode.COMPACT
    val highlight = if (colors.isDark) colors.gold else colors.accent

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(
                modifier = Modifier
                    .background(colors.navBarTop)
                    .statusBarsPadding()
            ) {
                KalarTopBar(title = copy.search, onBack = onBack)

                OutlinedTextField(
                    value = searchState.query,
                    onValueChange = onQueryChange,
                    placeholder = { Text(copy.searchPlaceholder, color = colors.textMuted) },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = highlight)
                    },
                    trailingIcon = {
                        if (searchState.query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear", tint = colors.textSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.borderSubtle,
                        focusedContainerColor = colors.cardSurface,
                        unfocusedContainerColor = colors.cardSurface,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("search_query_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 8.dp),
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
                        val active = cat == searchState.category
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (active) colors.accent else colors.cardSurface,
                            border = BorderStroke(
                                1.dp,
                                if (active) colors.gold else colors.borderSubtle
                            ),
                            modifier = Modifier
                                .then(
                                    if (active) Modifier.shadow(8.dp, RoundedCornerShape(99.dp), ambientColor = colors.accentGlow)
                                    else Modifier
                                )
                                .clip(RoundedCornerShape(99.dp))
                                .clickable { onCategoryChange(cat) }
                                .testTag("search_filter_${cat.name.lowercase()}")
                        ) {
                            Text(
                                text = label,
                                color = if (active) KalarWhite else colors.textSecondary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            KalarBottomBar(
                active = BottomNavDestination.SEARCH,
                copy = copy,
                onNavigateHome = onNavigateHome,
                onNavigateSearch = {},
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
                searchState.isSearching && searchState.results.isEmpty() -> {
                    KalarLoadingIndicator(
                        showBrandLabel = false,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                searchState.results.isEmpty() -> {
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
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = highlight,
                                modifier = Modifier.size(50.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = searchState.errorMessage ?: copy.noContentMessage,
                                color = colors.textSecondary,
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center
                            )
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
                        items(searchState.results, key = { it.id }) { item ->
                            MediaPosterCard(
                                item = item,
                                onClick = { onOpenDetails(item.id) },
                                compact = compact
                            )
                        }
                    }
                }
            }
        }
    }
}
