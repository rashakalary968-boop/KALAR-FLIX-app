package com.example.data.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface KalarFlixApiService {

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @GET("auth/verify")
    suspend fun verifyAccount(): Response<AccountProfileResponse>

    @GET("auth/profile")
    suspend fun getProfile(): Response<AccountProfileResponse>

    @POST("auth/logout")
    suspend fun logout(): Response<Unit>

    @GET("catalog")
    suspend fun getCatalog(
        @Query("category") category: String? = null,
        @Query("lang") language: String? = null
    ): Response<CatalogResponse>

    @GET("catalog/search")
    suspend fun searchCatalog(
        @Query("q") query: String,
        @Query("category") category: String? = null,
        @Query("lang") language: String? = null
    ): Response<CatalogResponse>

    @GET("catalog/{id}")
    suspend fun getMediaDetails(
        @Path("id") id: String,
        @Query("lang") language: String? = null
    ): Response<MediaItemDto>

    @GET("user/favorites")
    suspend fun getFavorites(@Query("lang") language: String? = null): Response<FavoritesResponse>

    @POST("user/favorites")
    suspend fun addFavorite(@Body request: FavoriteRequest): Response<FavoritesResponse>

    @DELETE("user/favorites/{mediaId}")
    suspend fun removeFavorite(@Path("mediaId") mediaId: String): Response<FavoritesResponse>

    @DELETE("user/favorites")
    suspend fun clearFavorites(): Response<FavoritesResponse>

    @GET("user/history")
    suspend fun getWatchHistory(@Query("lang") language: String? = null): Response<WatchHistoryResponse>

    @POST("user/history")
    suspend fun recordWatchHistory(@Body request: WatchHistoryRequest): Response<Unit>

    @DELETE("user/history")
    suspend fun clearWatchHistory(): Response<Unit>

    @DELETE("user/history/continue")
    suspend fun clearContinueWatching(): Response<Unit>
}
