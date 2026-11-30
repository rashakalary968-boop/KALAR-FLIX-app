package com.example.data.network

import com.example.data.prefs.AppPreferencesManager
import com.example.data.security.SecureSessionManager
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class KalarFlixNetworkClient(
    private val sessionManager: SecureSessionManager
) {
    private val moshi: Moshi = Moshi.Builder()
        .add(FlexibleStringListAdapter())
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val anonKey = ServerConfig.resolvedSupabaseAnonKey()
        val sessionToken = sessionManager.getSession()?.token
        val hasExplicitAuth = !original.header("Authorization").isNullOrBlank()
        val isPasswordGrant = original.url.encodedPath == "/auth/v1/token"

        val builder = original.newBuilder()
            .header("Accept", "application/json")
            .header("X-App-Version", "9.0")

        if (anonKey.isNotBlank() && original.header("apikey").isNullOrBlank()) {
            builder.header("apikey", anonKey)
        }

        if (!hasExplicitAuth) {
            // Password/refresh grants use the public apikey only, never a stale user token.
            // A sb_publishable_* key belongs in apikey, not as a JWT bearer.
            val bearer = if (isPasswordGrant) null else sessionToken?.takeIf { it.isNotBlank() }
            if (bearer != null) builder.header("Authorization", "Bearer $bearer")
            else builder.removeHeader("Authorization")
        }
        chain.proceed(builder.build())
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        // Only log basic request/response lines; never log sensitive headers or credential bodies.
        level = HttpLoggingInterceptor.Level.BASIC
        redactHeader("Authorization")
        redactHeader("apikey")
        redactHeader("Cookie")
    }

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .build()

    @Volatile
    private var cachedBaseUrl: String? = null

    @Volatile
    private var cachedService: KalarFlixApiService? = null

    @Volatile
    private var cachedSupabaseService: SupabaseApiService? = null

    private fun getOrCreateRetrofit(baseUrl: String): Retrofit? {
        val safeUrl = AppPreferencesManager.normalizeHttpsUrl(baseUrl) ?: return null
        return Retrofit.Builder()
            .baseUrl(safeUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    fun getService(baseUrl: String): KalarFlixApiService? {
        val safeUrl = AppPreferencesManager.normalizeHttpsUrl(baseUrl) ?: return null
        val current = cachedService
        if (current != null && cachedBaseUrl == safeUrl) return current

        synchronized(this) {
            val rechecked = cachedService
            if (rechecked != null && cachedBaseUrl == safeUrl) return rechecked

            val retrofit = getOrCreateRetrofit(safeUrl) ?: return null
            val created = retrofit.create(KalarFlixApiService::class.java)
            cachedBaseUrl = safeUrl
            cachedService = created
            cachedSupabaseService = retrofit.create(SupabaseApiService::class.java)
            return created
        }
    }

    fun getSupabaseService(baseUrl: String = ServerConfig.resolvedSupabaseUrl()): SupabaseApiService? {
        val safeUrl = AppPreferencesManager.normalizeHttpsUrl(baseUrl) ?: return null
        val current = cachedSupabaseService
        if (current != null && cachedBaseUrl == safeUrl) return current

        synchronized(this) {
            val rechecked = cachedSupabaseService
            if (rechecked != null && cachedBaseUrl == safeUrl) return rechecked

            val retrofit = getOrCreateRetrofit(safeUrl) ?: return null
            val created = retrofit.create(SupabaseApiService::class.java)
            cachedBaseUrl = safeUrl
            cachedSupabaseService = created
            cachedService = retrofit.create(KalarFlixApiService::class.java)
            return created
        }
    }

    fun parseError(rawBody: String?): ApiErrorResponse? {
        if (rawBody.isNullOrBlank()) return null
        return runCatching {
            moshi.adapter(ApiErrorResponse::class.java).fromJson(rawBody)
        }.getOrNull()
    }
}
