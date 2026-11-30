package com.example

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.model.MediaCategory
import com.example.data.prefs.ThemeMode
import com.example.data.security.UserSession
import com.example.i18n.AppStrings
import com.example.ui.navigation.CategoryBrowseRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.LoginRoute
import com.example.ui.navigation.MovieDetailsRoute
import com.example.ui.navigation.MyListRoute
import com.example.ui.navigation.PlayerRoute
import com.example.ui.navigation.ProfileRoute
import com.example.ui.navigation.SearchRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.SplashRoute
import com.example.ui.navigation.WatchHistoryRoute
import com.example.ui.screens.CategoryBrowseScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MovieDetailsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.KalarFlixTheme
import com.example.ui.theme.KalarTheme
import com.example.ui.viewmodel.AuthUiState
import com.example.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mainViewModel: MainViewModel = viewModel()
            val userSettings by mainViewModel.userSettings.collectAsStateWithLifecycle()

            val systemDark = isSystemInDarkTheme()
            val useDark = when (userSettings.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
            }
            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val window = (view.context as? Activity)?.window
                    if (window != null) {
                        val insetsController = WindowCompat.getInsetsController(window, view)
                        insetsController.isAppearanceLightStatusBars = !useDark
                        insetsController.isAppearanceLightNavigationBars = !useDark
                    }
                }
            }

            KalarFlixTheme(settings = userSettings) {
                KalarFlixApp(viewModel = mainViewModel)
            }
        }
    }
}

@Composable
fun KalarFlixApp(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val colors = KalarTheme.colors

    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()
    val loginFormState by viewModel.loginFormState.collectAsStateWithLifecycle()
    val catalogState by viewModel.catalogState.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val watchHistory by viewModel.watchHistory.collectAsStateWithLifecycle()
    val myListIds by viewModel.myListIds.collectAsStateWithLifecycle()
    val selectedMedia by viewModel.selectedMedia.collectAsStateWithLifecycle()

    LaunchedEffect(authState) {
        when (authState) {
            AuthUiState.Checking -> Unit
            AuthUiState.Unauthenticated -> {
                navController.navigate(LoginRoute) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            }
            is AuthUiState.Authenticated -> {
                val currentRoute = navController.currentDestination?.route
                if (currentRoute == null ||
                    currentRoute.contains("SplashRoute") ||
                    currentRoute.contains("LoginRoute")
                ) {
                    navController.navigate(HomeRoute) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    val activeSession: UserSession? = (authState as? AuthUiState.Authenticated)?.session
    val copy = AppStrings.forLanguage(language)
    val layoutDirection = if (language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        NavHost(
            navController = navController,
            startDestination = SplashRoute,
            enterTransition = {
                fadeIn(animationSpec = tween(280)) +
                    slideInHorizontally(
                        animationSpec = tween(280, easing = FastOutSlowInEasing),
                        initialOffsetX = { it / 14 }
                    ) +
                    scaleIn(
                        animationSpec = tween(280, easing = FastOutSlowInEasing),
                        initialScale = 0.97f
                    )
            },
            exitTransition = {
                fadeOut(animationSpec = tween(220)) +
                    slideOutHorizontally(
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        targetOffsetX = { -it / 16 }
                    )
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(260)) +
                    slideInHorizontally(
                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                        initialOffsetX = { -it / 14 }
                    )
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(220)) +
                    slideOutHorizontally(
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        targetOffsetX = { it / 14 }
                    )
            },
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            composable<SplashRoute> {
                SplashScreen()
            }

            composable<LoginRoute> {
                LoginScreen(
                    language = language,
                    telegramUrl = viewModel.telegramUrl,
                    isTestModeAllowed = viewModel.isTestModeAllowed,
                    formState = loginFormState,
                    onSelectLanguage = viewModel::setLanguage,
                    onLogin = viewModel::login,
                    onDismissError = viewModel::clearLoginError
                )
            }

            composable<HomeRoute> {
                val session = activeSession ?: return@composable
                HomeScreen(
                    language = language,
                    settings = userSettings,
                    session = session,
                    catalogState = catalogState,
                    myListIds = myListIds,
                    onRefreshCatalog = {
                        viewModel.loadCatalog(MediaCategory.ALL)
                        viewModel.loadWatchHistory()
                    },
                    onSelectCategoryInline = viewModel::selectCategory,
                    onOpenCategory = { cat ->
                        viewModel.selectCategory(cat)
                        navController.navigate(CategoryBrowseRoute(cat.name))
                    },
                    onOpenSearch = { navController.navigate(SearchRoute) },
                    onOpenDetails = { id ->
                        viewModel.openMediaDetails(id)
                        navController.navigate(MovieDetailsRoute(id))
                    },
                    onPlayMedia = { item ->
                        val firstEp = item.episodes.firstOrNull { !it.streamUrl.isNullOrBlank() }
                        val url = item.streamUrl?.takeIf { it.isNotBlank() } ?: firstEp?.streamUrl
                        val subUrl = if (item.streamUrl.isNullOrBlank()) {
                            firstEp?.subtitleUrl ?: item.subtitleUrl
                        } else {
                            item.subtitleUrl
                        }
                        if (!url.isNullOrBlank()) {
                            viewModel.recordMovieView(item.id)
                            navController.navigate(
                                PlayerRoute(
                                    mediaId = item.id,
                                    title = item.title,
                                    streamUrl = url,
                                    episodeId = if (item.streamUrl.isNullOrBlank()) firstEp?.id else null,
                                    subtitleUrl = subUrl
                                )
                            )
                        } else {
                            Toast.makeText(context, copy.noStreamUrlMessage, Toast.LENGTH_SHORT).show()
                        }
                    },
                    onToggleMyList = viewModel::toggleMyList,
                    onOpenProfile = {
                        viewModel.refreshProfile()
                        navController.navigate(ProfileRoute)
                    },
                    onOpenMyList = { navController.navigate(MyListRoute) },
                    onOpenWatchHistory = {
                        viewModel.loadWatchHistory()
                        navController.navigate(WatchHistoryRoute)
                    },
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                    onLogout = viewModel::logout
                )
            }

            composable<CategoryBrowseRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<CategoryBrowseRoute>()
                val category = runCatching { MediaCategory.valueOf(route.categoryKey) }
                    .getOrDefault(MediaCategory.MOVIES)

                CategoryBrowseScreen(
                    language = language,
                    selectedCategory = category,
                    isMyListOnly = false,
                    contentDisplayMode = userSettings.contentDisplayMode,
                    catalogState = catalogState,
                    myListIds = myListIds,
                    onSelectCategory = { cat ->
                        viewModel.selectCategory(cat)
                        navController.navigate(CategoryBrowseRoute(cat.name)) {
                            popUpTo(HomeRoute)
                        }
                    },
                    onRefresh = { viewModel.loadCatalog(category) },
                    onOpenDetails = { id ->
                        viewModel.openMediaDetails(id)
                        navController.navigate(MovieDetailsRoute(id))
                    },
                    onBack = { navController.popBackStack() },
                    onNavigateHome = { navController.popBackStack(HomeRoute, inclusive = false) },
                    onNavigateSearch = { navController.navigate(SearchRoute) },
                    onNavigateMyList = { navController.navigate(MyListRoute) },
                    onNavigateSettings = { navController.navigate(SettingsRoute) }
                )
            }

            composable<MyListRoute> {
                CategoryBrowseScreen(
                    language = language,
                    selectedCategory = MediaCategory.ALL,
                    isMyListOnly = true,
                    contentDisplayMode = userSettings.contentDisplayMode,
                    catalogState = catalogState,
                    myListIds = myListIds,
                    onSelectCategory = {},
                    onRefresh = { viewModel.loadCatalog(MediaCategory.ALL) },
                    onOpenDetails = { id ->
                        viewModel.openMediaDetails(id)
                        navController.navigate(MovieDetailsRoute(id))
                    },
                    onBack = { navController.popBackStack() },
                    onNavigateHome = { navController.popBackStack(HomeRoute, inclusive = false) },
                    onNavigateSearch = { navController.navigate(SearchRoute) },
                    onNavigateMyList = {},
                    onNavigateSettings = { navController.navigate(SettingsRoute) }
                )
            }

            composable<WatchHistoryRoute> {
                CategoryBrowseScreen(
                    language = language,
                    selectedCategory = MediaCategory.ALL,
                    isMyListOnly = false,
                    isWatchHistoryOnly = true,
                    contentDisplayMode = userSettings.contentDisplayMode,
                    catalogState = catalogState,
                    myListIds = myListIds,
                    watchHistoryItems = watchHistory,
                    onSelectCategory = {},
                    onRefresh = { viewModel.loadWatchHistory() },
                    onOpenDetails = { id ->
                        viewModel.openMediaDetails(id)
                        navController.navigate(MovieDetailsRoute(id))
                    },
                    onBack = { navController.popBackStack() },
                    onNavigateHome = { navController.popBackStack(HomeRoute, inclusive = false) },
                    onNavigateSearch = { navController.navigate(SearchRoute) },
                    onNavigateMyList = { navController.navigate(MyListRoute) },
                    onNavigateSettings = { navController.navigate(SettingsRoute) }
                )
            }

            composable<SearchRoute> {
                SearchScreen(
                    language = language,
                    searchState = searchState,
                    contentDisplayMode = userSettings.contentDisplayMode,
                    onQueryChange = { q -> viewModel.updateSearchQuery(q) },
                    onCategoryChange = viewModel::updateSearchCategory,
                    onOpenDetails = { id ->
                        viewModel.openMediaDetails(id)
                        navController.navigate(MovieDetailsRoute(id))
                    },
                    onBack = { navController.popBackStack() },
                    onNavigateHome = { navController.popBackStack(HomeRoute, inclusive = false) },
                    onNavigateMyList = { navController.navigate(MyListRoute) },
                    onNavigateSettings = { navController.navigate(SettingsRoute) }
                )
            }

            composable<MovieDetailsRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<MovieDetailsRoute>()
                val media = selectedMedia?.takeIf { it.id == route.mediaId }
                    ?: catalogState.bundle.findById(route.mediaId)
                    ?: watchHistory.firstOrNull { it.id == route.mediaId }

                MovieDetailsScreen(
                    language = language,
                    media = media,
                    isInMyList = myListIds.contains(route.mediaId),
                    onToggleMyList = viewModel::toggleMyList,
                    onPlayStream = { mediaId, episodeId, title, url, subUrl ->
                        viewModel.recordMovieView(mediaId)
                        navController.navigate(PlayerRoute(mediaId, title, url, episodeId, subUrl))
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<PlayerRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<PlayerRoute>()
                VideoPlayerScreen(
                    language = language,
                    title = route.title,
                    streamUrl = route.streamUrl,
                    subtitleUrl = route.subtitleUrl,
                    subtitleLanguage = userSettings.subtitleLanguage,
                    resumePlaybackEnabled = userSettings.resumePlaybackEnabled,
                    onSaveProgress = { posMs, durMs ->
                        viewModel.recordWatchProgress(route.mediaId, route.episodeId, posMs, durMs)
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ProfileRoute> {
                val session = activeSession ?: return@composable
                ProfileScreen(
                    language = language,
                    session = session,
                    onRefreshProfile = viewModel::refreshProfile,
                    onOpenWatchHistory = {
                        viewModel.loadWatchHistory()
                        navController.navigate(WatchHistoryRoute)
                    },
                    onLogout = viewModel::logout,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<SettingsRoute> {
                SettingsScreen(
                    settings = userSettings,
                    session = activeSession,
                    favoritesCount = myListIds.size,
                    telegramUrl = viewModel.telegramUrl,
                    onSelectLanguage = viewModel::setLanguage,
                    onSelectThemeMode = viewModel::setThemeMode,
                    onSelectAccentPreset = viewModel::setAccentPreset,
                    onSelectTextSize = viewModel::setTextSize,
                    onSelectSubtitleLanguage = viewModel::setSubtitleLanguage,
                    onSelectContentDisplayMode = viewModel::setContentDisplayMode,
                    onToggleNotifications = viewModel::setNotificationsEnabled,
                    onToggleNotifyMovies = viewModel::setNotifyNewMovies,
                    onToggleNotifyEpisodes = viewModel::setNotifyNewEpisodes,
                    onToggleNotifyUpdates = viewModel::setNotifyAppUpdates,
                    onToggleResumePlayback = viewModel::setResumePlaybackEnabled,
                    onClearFavorites = viewModel::clearFavorites,
                    onClearWatchHistory = viewModel::clearWatchHistory,
                    onClearContinueWatching = viewModel::clearContinueWatching,
                    onResetSettings = viewModel::resetSettingsToDefaults,
                    onOpenProfile = {
                        viewModel.refreshProfile()
                        navController.navigate(ProfileRoute)
                    },
                    onOpenMyList = { navController.navigate(MyListRoute) },
                    onOpenWatchHistory = {
                        viewModel.loadWatchHistory()
                        navController.navigate(WatchHistoryRoute)
                    },
                    onLogout = viewModel::logout,
                    onBack = { navController.popBackStack() },
                    onNavigateHome = { navController.popBackStack(HomeRoute, inclusive = false) },
                    onNavigateSearch = { navController.navigate(SearchRoute) }
                )
            }
        }
    }
}
