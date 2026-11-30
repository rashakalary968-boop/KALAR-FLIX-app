package com.example.data.network

import com.example.BuildConfig

/**
 * Supabase and Admin Website configuration for KALAR FLIX.
 *
 * SECURITY:
 * - Public project URLs live here; never embed a Supabase Service Role key in Android code.
 * - The public Supabase Anon Key (`SUPABASE_ANON_KEY`) is injected via `.env` / Secrets Gradle Plugin
 *   into `BuildConfig.SUPABASE_ANON_KEY`.
 */
object ServerConfig {
    const val SUPABASE_URL: String = "https://ynygmmewrvfhnrzhiihn.supabase.co"
    const val ADMIN_WEBSITE_URL: String = "https://kalar-flix-admin.netlify.app"
    const val API_BASE_URL: String = SUPABASE_URL
    const val TELEGRAM_SUPPORT_URL: String = "https://t.me/KALAR_FLIX_bot"

    private const val PLACEHOLDER_ANON_KEY = "YOUR_SUPABASE_ANON_KEY"

    fun resolvedSupabaseUrl(): String {
        val raw = SUPABASE_URL.trim()
        return if (raw.endsWith("/")) raw else "$raw/"
    }

    fun resolvedSupabaseAnonKey(): String {
        val raw = runCatching { BuildConfig.SUPABASE_ANON_KEY.trim() }.getOrDefault("")
        return if (raw.isBlank() || raw == PLACEHOLDER_ANON_KEY) "" else raw
    }

    fun isSupabaseConfigured(): Boolean =
        resolvedSupabaseUrl().startsWith("https://", ignoreCase = true) &&
            resolvedSupabaseAnonKey().isNotBlank()

    fun resolvedBaseUrl(): String = resolvedSupabaseUrl()

    fun resolvedTelegramUrl(): String =
        TELEGRAM_SUPPORT_URL.trim().ifEmpty { BuildConfig.KALAR_TELEGRAM_URL.trim() }
}
