package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.MediaCategory
import com.example.data.model.MediaItem
import com.example.data.prefs.ContentDisplayMode
import com.example.data.prefs.UserSettings
import com.example.data.repository.KalarFlixRepository
import com.example.data.security.UserSession
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.ui.components.AnimatedPosterEntrance
import com.example.ui.components.BottomNavDestination
import com.example.ui.components.Cinematic3DButton
import com.example.ui.components.Cinematic3DCard
import com.example.ui.components.KalarBottomBar
import com.example.ui.components.KalarLoadingIndicator
import com.example.ui.components.MediaArtwork
import com.example.ui.components.MediaPosterCard
import com.example.ui.components.MovingCinemaLightOverlay
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.KalarBlack
import com.example.ui.theme.KalarTheme
import com.example.ui.theme.KalarWhite
import com.example.ui.viewmodel.CatalogUiState
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    language: AppLanguage,
    settings: UserSettings,
    session: UserSession,
    catalogState: CatalogUiState,
    myListIds: Set<String>,
    onRefreshCatalog: () -> Unit,
    onSelectCategoryInline: (MediaCategory) -> Unit,
    onOpenCategory: (MediaCategory) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenDetails: (String) -> Unit,
    onPlayMedia: (MediaItem) -> Unit,
    onToggleMyList: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenMyList: () -> Unit,
    onOpenWatchHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onLogout: () -> Unit
) {
    val colors = KalarTheme.colors
    val context = LocalContext.current
    val copy = remember(language) { AppStrings.forLanguage(language) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var showNotifications by remember { mutableStateOf(false) }
    var lastAutoRefreshMs by remember { mutableLongStateOf(0L) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val now = System.currentTimeMillis()
                if (now - lastAutoRefreshMs > 15_000L) {
                    lastAutoRefreshMs = now
                    onRefreshCatalog()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val activeCategory = catalogState.selectedCategory
    val isPreviewMode = session.token == KalarFlixRepository.TEST_PREVIEW_TOKEN
    val compact = settings.contentDisplayMode == ContentDisplayMode.COMPACT
    val posterWidth = if (compact) 110.dp else 130.dp
    val highlight = if (colors.isDark) colors.gold else colors.accent

    val featuredList = remember(catalogState.bundle, activeCategory) {
        val base = if (activeCategory == MediaCategory.ALL) {
            catalogState.bundle.featured
        } else {
            catalogState.bundle.itemsForCategory(activeCategory)
        }
        base.ifEmpty { catalogState.bundle.itemsForCategory(activeCategory) }
    }
    val continueList = remember(catalogState.bundle, activeCategory, settings.resumePlaybackEnabled) {
        if (!settings.resumePlaybackEnabled) emptyList()
        else if (activeCategory == MediaCategory.ALL) catalogState.bundle.continueWatching
        else catalogState.bundle.itemsForCategory(activeCategory)
    }
    val recentlyAddedList = remember(catalogState.bundle, activeCategory) {
        if (activeCategory == MediaCategory.ALL) {
            catalogState.bundle.recentlyAdded.ifEmpty { catalogState.bundle.latest }
        } else {
            catalogState.bundle.itemsForCategory(activeCategory)
        }
    }
    val mostWatchedList = remember(catalogState.bundle, activeCategory) {
        if (activeCategory == MediaCategory.ALL) {
            catalogState.bundle.mostWatched.ifEmpty { catalogState.bundle.topWeek }
        } else {
            catalogState.bundle.itemsForCategory(activeCategory)
        }
    }
    val recommendedList = remember(catalogState.bundle, activeCategory) {
        if (activeCategory == MediaCategory.ALL) {
            catalogState.bundle.recommended.ifEmpty { catalogState.bundle.featured }
        } else {
            catalogState.bundle.itemsForCategory(activeCategory)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = colors.surface,
                drawerContentColor = colors.textPrimary,
                modifier = Modifier
                    .width(292.dp)
                    .border(
                        width = 1.dp,
                        color = colors.borderSubtle,
                        shape = RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp)
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                if (colors.isDark) listOf(Color(0xFF28080D), colors.surface)
                                else listOf(colors.accent.copy(alpha = 0.10f), colors.surface)
                            )
                        )
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.kalar_flix_logo_icon_1796025750097),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, colors.gold, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "KALAR FLIX",
                            style = MaterialTheme.typography.titleLarge,
                            color = highlight
                        )
                        Text(
                            text = session.username,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                        if (isPreviewMode) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = colors.accent.copy(alpha = 0.22f),
                                border = BorderStroke(0.8.dp, colors.accent)
                            ) {
                                Text(
                                    text = copy.testModeBadge,
                                    color = highlight,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = colors.borderSubtle)
                Spacer(modifier = Modifier.height(8.dp))
                DrawerRow(copy.movies, Icons.Filled.Movie) {
                    scope.launch { drawerState.close() }
                    onOpenCategory(MediaCategory.MOVIES)
                }
                DrawerRow(copy.series, Icons.Filled.LiveTv) {
                    scope.launch { drawerState.close() }
                    onOpenCategory(MediaCategory.SERIES)
                }
                DrawerRow(copy.anime, Icons.Filled.Theaters) {
                    scope.launch { drawerState.close() }
                    onOpenCategory(MediaCategory.ANIME)
                }
                DrawerRow(copy.documentary, Icons.Filled.VideoLibrary) {
                    scope.launch { drawerState.close() }
                    onOpenCategory(MediaCategory.DOCUMENTARY)
                }
                DrawerRow(copy.search, Icons.Filled.Search) {
                    scope.launch { drawerState.close() }
                    onOpenSearch()
                }
                DrawerRow(copy.myList, Icons.Filled.Bookmark) {
                    scope.launch { drawerState.close() }
                    onOpenMyList()
                }
                DrawerRow(copy.watchHistory, Icons.Filled.History) {
                    scope.launch { drawerState.close() }
                    onOpenWatchHistory()
                }
                DrawerRow(copy.profileTitle, Icons.Filled.Person) {
                    scope.launch { drawerState.close() }
                    onOpenProfile()
                }
                DrawerRow(copy.settings, Icons.Filled.Settings) {
                    scope.launch { drawerState.close() }
                    onOpenSettings()
                }
                Spacer(modifier = Modifier.weight(1f))
                HorizontalDivider(color = colors.borderSubtle)
                DrawerRow(copy.logout, Icons.AutoMirrored.Filled.Logout) {
                    scope.launch { drawerState.close() }
                    onLogout()
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    ) {
        Scaffold(
            containerColor = colors.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                KalarBottomBar(
                    active = BottomNavDestination.HOME,
                    copy = copy,
                    onNavigateHome = onRefreshCatalog,
                    onNavigateSearch = onOpenSearch,
                    onNavigateMyList = onOpenMyList,
                    onNavigateSettings = onOpenSettings
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(
                        Brush.verticalGradient(
                            if (colors.isDark) listOf(Color(0xFF1D0609), Color(0xFF0D0B0E), colors.background)
                            else listOf(colors.surface, colors.background)
                        )
                    )
                    .testTag("home_screen")
            ) {
                MovingCinemaLightOverlay(intensity = 0.85f)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 22.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("home_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Menu,
                                    contentDescription = stringResource(R.string.cd_open_menu),
                                    tint = highlight
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = colors.cardSurface,
                                border = BorderStroke(1.dp, colors.borderSubtle),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable { onOpenSearch() }
                                    .testTag("home_search_pill")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = copy.search,
                                        color = colors.textMuted,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onRefreshCatalog()
                                        Toast.makeText(context, copy.refresh, Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(horizontal = 6.dp)
                                    .testTag("home_logo_refresh")
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.kalar_flix_logo_icon_1796025750097),
                                    contentDescription = stringResource(R.string.cd_app_logo),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .border(1.2.dp, colors.gold, CircleShape)
                                )
                                Text(
                                    text = "KALAR",
                                    fontFamily = CinzelFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = colors.textPrimary
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .shadow(8.dp, CircleShape, ambientColor = colors.accent)
                                    .clip(CircleShape)
                                    .background(colors.cardSurface)
                                    .border(1.5.dp, highlight, CircleShape)
                                    .clickable { onOpenProfile() }
                                    .testTag("home_profile_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = stringResource(R.string.cd_open_profile),
                                    tint = highlight,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            IconButton(
                                onClick = { showNotifications = true },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("home_notifications_button")
                            ) {
                                Icon(
                                    imageVector = if (settings.notificationsEnabled) {
                                        Icons.Filled.Notifications
                                    } else {
                                        Icons.Filled.NotificationsOff
                                    },
                                    contentDescription = stringResource(R.string.cd_open_notifications),
                                    tint = if (settings.notificationsEnabled) highlight else colors.textMuted
                                )
                            }
                        }
                    }

                    item {
                        val categories = listOf(
                            MediaCategory.ALL to copy.all,
                            MediaCategory.MOVIES to copy.movies,
                            MediaCategory.SERIES to copy.series,
                            MediaCategory.ANIME to copy.anime,
                            MediaCategory.DOCUMENTARY to copy.documentary
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(categories, key = { it.first.name }) { (cat, label) ->
                                val selected = cat == activeCategory
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = if (selected) colors.accent else colors.cardSurface,
                                    border = BorderStroke(
                                        width = if (selected) 1.4.dp else 1.dp,
                                        color = if (selected) colors.gold else colors.borderSubtle
                                    ),
                                    modifier = Modifier
                                        .then(
                                            if (selected) Modifier.shadow(14.dp, RoundedCornerShape(99.dp), ambientColor = colors.accentGlow)
                                            else Modifier
                                        )
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable { onSelectCategoryInline(cat) }
                                        .testTag("home_cat_${cat.name.lowercase()}")
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) KalarWhite else colors.textSecondary,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    item {
                        if (catalogState.isLoading && featuredList.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(230.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                KalarLoadingIndicator(showBrandLabel = true)
                            }
                        } else if (featuredList.isNotEmpty()) {
                            val pagerState = rememberPagerState(pageCount = { featuredList.size })
                            Column(modifier = Modifier.fillMaxWidth()) {
                                HorizontalPager(
                                    state = pagerState,
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    pageSpacing = 12.dp,
                                    modifier = Modifier.fillMaxWidth()
                                ) { page ->
                                    val item = featuredList[page]
                                    val inMyList = myListIds.contains(item.id)
                                    FeaturedHeroCard(
                                        item = item,
                                        copy = copy,
                                        inMyList = inMyList,
                                        onCardClick = { onOpenDetails(item.id) },
                                        onWatchNow = { onPlayMedia(item) },
                                        onToggleList = { onToggleMyList(item.id) }
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    repeat(featuredList.size) { index ->
                                        val active = pagerState.currentPage == index
                                        Box(
                                            modifier = Modifier
                                                .padding(horizontal = 3.dp)
                                                .width(if (active) 24.dp else 8.dp)
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(99.dp))
                                                .background(if (active) colors.accent else colors.textMuted.copy(alpha = 0.35f))
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (continueList.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = copy.continueWatching,
                                actionLabel = copy.watchHistory,
                                onAction = onOpenWatchHistory
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(continueList, key = { "cw_${it.id}" }) { item ->
                                    ContinueWatchingCard(
                                        item = item,
                                        compact = compact,
                                        onClick = { onOpenDetails(item.id) }
                                    )
                                }
                            }
                        }
                    }

                    if (recentlyAddedList.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = copy.recentlyAdded,
                                actionLabel = copy.seeAll,
                                onAction = { onOpenCategory(activeCategory.takeIf { it != MediaCategory.ALL } ?: MediaCategory.MOVIES) }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(recentlyAddedList, key = { "rec_${it.id}" }) { item ->
                                    MediaPosterCard(
                                        item = item,
                                        onClick = { onOpenDetails(item.id) },
                                        compact = compact,
                                        modifier = Modifier.width(posterWidth)
                                    )
                                }
                            }
                        }
                    }

                    if (mostWatchedList.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = copy.mostWatched,
                                actionLabel = copy.seeAll,
                                onAction = { onOpenCategory(activeCategory.takeIf { it != MediaCategory.ALL } ?: MediaCategory.SERIES) }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(mostWatchedList, key = { "most_${it.id}" }) { item ->
                                    MediaPosterCard(
                                        item = item,
                                        onClick = { onOpenDetails(item.id) },
                                        compact = compact,
                                        modifier = Modifier.width(posterWidth)
                                    )
                                }
                            }
                        }
                    }

                    if (recommendedList.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = copy.recommendedMovies,
                                actionLabel = copy.seeAll,
                                onAction = { onOpenCategory(activeCategory.takeIf { it != MediaCategory.ALL } ?: MediaCategory.ANIME) }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(recommendedList, key = { "pick_${it.id}" }) { item ->
                                    MediaPosterCard(
                                        item = item,
                                        onClick = { onOpenDetails(item.id) },
                                        compact = compact,
                                        modifier = Modifier.width(if (compact) 114.dp else 136.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNotifications) {
        AlertDialog(
            onDismissRequest = { showNotifications = false },
            containerColor = colors.cardSurface,
            titleContentColor = highlight,
            textContentColor = colors.textSecondary,
            icon = {
                Icon(
                    imageVector = if (settings.notificationsEnabled) Icons.Filled.Notifications else Icons.Filled.NotificationsOff,
                    contentDescription = null,
                    tint = highlight
                )
            },
            title = { Text(copy.notificationsTitle, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${copy.usernameLabel}: ${session.username}",
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary
                    )
                    Text("${copy.accountStatusLabel}: ${session.status.uppercase()}")
                    Text("${copy.expiresAtLabel}: ${session.expiresAt.ifBlank { copy.unlimitedLabel }}")
                    HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                    if (!settings.notificationsEnabled) {
                        Text(copy.notificationsDisabledHint, color = colors.accent, fontWeight = FontWeight.Medium)
                    } else {
                        if (settings.notifyNewMovies) {
                            Text("• ${copy.notifyNewMoviesTitle}: ${recentlyAddedList.firstOrNull()?.title ?: copy.movies}", color = colors.textPrimary)
                        }
                        if (settings.notifyNewEpisodes) {
                            Text("• ${copy.notifyNewEpisodesTitle}: ${mostWatchedList.firstOrNull()?.title ?: copy.series}", color = colors.textPrimary)
                        }
                        if (settings.notifyAppUpdates) {
                            Text("• ${copy.notifyAppUpdatesTitle}: ${copy.appVersionText}", color = colors.textPrimary)
                        }
                    }
                    if (isPreviewMode) {
                        Text(copy.testModeBadge, color = highlight, fontWeight = FontWeight.SemiBold)
                    }
                    catalogState.errorMessage?.let { err ->
                        Text(err, color = colors.accent)
                    }
                }
            },
            confirmButton = {
                Cinematic3DButton(onClick = { showNotifications = false }, height = 42.dp) {
                    Text(copy.close, color = KalarWhite, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun FeaturedHeroCard(
    item: MediaItem,
    copy: com.example.i18n.LocalizedCopy,
    inMyList: Boolean,
    onCardClick: () -> Unit,
    onWatchNow: () -> Unit,
    onToggleList: () -> Unit
) {
    val colors = KalarTheme.colors
    Cinematic3DCard(
        shape = RoundedCornerShape(22.dp),
        glowColor = colors.accentGlow,
        contentPadding = PaddingValues(0.dp),
        onClick = onCardClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(228.dp)
            .testTag("hero_card_${item.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            MediaArtwork(
                imageUrl = item.backdropUrl ?: item.posterUrl,
                localFallbackRes = item.localBackdropRes ?: item.localPosterRes,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize()
            )
            // Keep rich dark cinematic scrim over hero photo for crisp white text contrast in both modes
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xEA0B0C10),
                                Color(0xBE16080B),
                                Color(0x44000000)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = colors.accent.copy(alpha = 0.90f),
                        border = BorderStroke(0.8.dp, colors.gold.copy(alpha = 0.75f))
                    ) {
                        Text(
                            text = copy.featuredBadge,
                            color = KalarWhite,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = KalarWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    item.subtitle?.let { sub ->
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.gold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        repeat(5) { idx ->
                            val filled = (item.rating ?: 8.5) / 2.0 >= idx + 0.5
                            Icon(
                                imageVector = if (filled) Icons.Filled.Star else Icons.Filled.StarBorder,
                                contentDescription = null,
                                tint = colors.gold,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        val infoParts = listOfNotNull(
                            item.releaseYear?.toString(),
                            item.genres.take(2).joinToString(" | ").takeIf { it.isNotEmpty() }
                        ).joinToString(" • ")
                        if (infoParts.isNotEmpty()) {
                            Text(
                                text = infoParts,
                                color = Color(0xFFD0D4DE),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Cinematic3DButton(
                        onClick = onWatchNow,
                        height = 46.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hero_watch_now_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = KalarWhite)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = copy.watchNow,
                            color = KalarWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = if (inMyList) colors.accent else Color(0xCC181519),
                        border = BorderStroke(1.2.dp, colors.gold),
                        modifier = Modifier
                            .size(46.dp)
                            .shadow(10.dp, CircleShape, ambientColor = colors.gold)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleList)
                            .testTag("hero_add_to_list_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (inMyList) Icons.Filled.Check else Icons.Filled.Add,
                                contentDescription = if (inMyList) copy.addedToList else copy.addToList,
                                tint = if (inMyList) KalarWhite else colors.gold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    item: MediaItem,
    compact: Boolean,
    onClick: () -> Unit
) {
    val colors = KalarTheme.colors
    AnimatedPosterEntrance {
        Cinematic3DCard(
            shape = RoundedCornerShape(14.dp),
            glowColor = colors.accentGlow,
            contentPadding = PaddingValues(0.dp),
            onClick = onClick,
            modifier = Modifier.width(if (compact) 174.dp else 198.dp)
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 96.dp else 108.dp)
                ) {
                    MediaArtwork(
                        imageUrl = item.backdropUrl ?: item.posterUrl,
                        localFallbackRes = item.localBackdropRes ?: item.localPosterRes,
                        contentDescription = item.title,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, KalarBlack.copy(alpha = 0.85f))
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(36.dp)
                            .shadow(10.dp, CircleShape, ambientColor = colors.accentGlow)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.92f))
                            .border(1.dp, colors.gold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = KalarWhite, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        text = item.title,
                        color = KalarWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                LinearProgressIndicator(
                    progress = { item.progress.coerceIn(0.08f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = colors.accentGlow,
                    trackColor = Color(0x33FFFFFF)
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    val colors = KalarTheme.colors
    val highlight = if (colors.isDark) colors.gold else colors.accent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.labelLarge,
            color = highlight,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onAction)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun DrawerRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val colors = KalarTheme.colors
    NavigationDrawerItem(
        label = { Text(title, fontWeight = FontWeight.Medium) },
        icon = { Icon(icon, contentDescription = title) },
        selected = false,
        onClick = onClick,
        colors = NavigationDrawerItemDefaults.colors(
            unselectedContainerColor = Color.Transparent,
            unselectedTextColor = colors.textPrimary,
            unselectedIconColor = if (colors.isDark) colors.gold else colors.accent
        ),
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
    )
}
