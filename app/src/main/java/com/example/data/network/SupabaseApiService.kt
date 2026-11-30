package com.example.data.network

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * Retrofit contract for Supabase Auth (`/auth/v1/...`) and PostgREST (`/rest/v1/...`).
 */
interface SupabaseApiService {

    @POST("auth/v1/token?grant_type=password")
    suspend fun signInWithPassword(
        @Body request: SupabasePasswordGrantRequest
    ): Response<SupabaseAuthResponse>

    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refreshSessionToken(
        @Body request: SupabaseRefreshTokenRequest
    ): Response<SupabaseAuthResponse>

    @GET("auth/v1/user")
    suspend fun getAuthUser(
        @Header("Authorization") bearerToken: String
    ): Response<SupabaseUserDto>

    @POST("auth/v1/logout")
    suspend fun logout(
        @Header("Authorization") bearerToken: String
    ): Response<Unit>

    @POST("rest/v1/rpc/resolve_login_email")
    suspend fun resolveLoginEmail(
        @Body request: SupabaseResolveEmailRpcRequest
    ): Response<String?>

    @GET("rest/v1/profiles")
    suspend fun getProfilesById(
        @Header("Authorization") bearerToken: String,
        @Query("id") idFilter: String,
        @Query("select") select: String = "*",
        @Query("limit") limit: Int = 1
    ): Response<List<SupabaseProfileDto>>

    @GET("rest/v1/profiles")
    suspend fun getProfilesByUsername(
        @Header("Authorization") bearerToken: String? = null,
        @Query("username") usernameFilter: String,
        @Query("select") select: String = "*",
        @Query("limit") limit: Int = 1
    ): Response<List<SupabaseProfileDto>>

    @GET("rest/v1/movies")
    suspend fun getMovies(
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc",
        @Query("or") orFilter: String? = null
    ): Response<List<SupabaseMovieDto>>

    @GET("rest/v1/movies")
    suspend fun getMovieById(
        @Query("id") idFilter: String,
        @Query("select") select: String = "*",
        @Query("limit") limit: Int = 1
    ): Response<List<SupabaseMovieDto>>

    @GET("rest/v1/episodes")
    suspend fun getEpisodes(
        @Query("select") select: String = "*",
        @Query("movie_id") movieIdFilter: String? = null,
        @Query("order") order: String = "season.asc,episode_number.asc"
    ): Response<List<SupabaseEpisodeDto>>

    @POST("rest/v1/rpc/increment_movie_views")
    suspend fun incrementMovieViews(
        @Body request: SupabaseIncrementViewsRpcRequest
    ): Response<Unit>

    @GET("rest/v1/favorites")
    suspend fun getFavorites(
        @Query("user_id") userIdFilter: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "created_at.desc"
    ): Response<List<SupabaseFavoriteDto>>

    @Headers("Prefer: resolution=merge-duplicates,return=minimal")
    @POST("rest/v1/favorites")
    suspend fun addFavorite(
        @Query("on_conflict") onConflict: String = "user_id,movie_id",
        @Body favorite: SupabaseFavoriteUpsert
    ): Response<Unit>

    @DELETE("rest/v1/favorites")
    suspend fun removeFavorite(
        @Query("user_id") userIdFilter: String,
        @Query("movie_id") movieIdFilter: String
    ): Response<Unit>

    @DELETE("rest/v1/favorites")
    suspend fun clearFavorites(
        @Query("user_id") userIdFilter: String
    ): Response<Unit>

    @GET("rest/v1/watch_history")
    suspend fun getWatchHistory(
        @Query("user_id") userIdFilter: String,
        @Query("select") select: String = "*",
        @Query("order") order: String = "updated_at.desc"
    ): Response<List<SupabaseWatchHistoryDto>>

    @Headers("Prefer: resolution=merge-duplicates,return=minimal")
    @POST("rest/v1/watch_history")
    suspend fun upsertWatchHistory(
        @Query("on_conflict") onConflict: String = "user_id,movie_id",
        @Body entry: SupabaseWatchHistoryUpsert
    ): Response<Unit>

    @DELETE("rest/v1/watch_history")
    suspend fun clearWatchHistory(
        @Query("user_id") userIdFilter: String
    ): Response<Unit>
}
