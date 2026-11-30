package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object SplashRoute

@Serializable
object LoginRoute

@Serializable
object HomeRoute

@Serializable
data class CategoryBrowseRoute(val categoryKey: String)

@Serializable
object SearchRoute

@Serializable
data class MovieDetailsRoute(val mediaId: String)

@Serializable
data class PlayerRoute(
    val mediaId: String,
    val title: String,
    val streamUrl: String,
    val episodeId: String? = null,
    val subtitleUrl: String? = null
)

@Serializable
object ProfileRoute

@Serializable
object MyListRoute

@Serializable
object WatchHistoryRoute

@Serializable
object SettingsRoute
