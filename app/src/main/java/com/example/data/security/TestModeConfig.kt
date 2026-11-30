package com.example.data.security

import com.example.BuildConfig
import com.example.data.network.ServerConfig

/**
 * Isolated internal Test Mode configuration for local Debug exploration ONLY
 * when `SUPABASE_ANON_KEY` has not yet been provided in AI Studio Secrets.
 *
 * SECURITY RULES:
 * - Only works in Debug builds (`BuildConfig.DEBUG == true`) AND when [ServerConfig.resolvedSupabaseAnonKey] is blank.
 * - Completely disabled in all Release builds (`BuildConfig.DEBUG == false`) or once `SUPABASE_ANON_KEY` is configured.
 * - Never accepted by the live Supabase database.
 */
object TestModeConfig {
    const val INTERNAL_TEST_USERNAME = "kalar_test"
    const val INTERNAL_TEST_KEY = "KALAR-INTERNAL-TEST-KEY"

    fun isInternalTestAllowed(
        supabaseAnonKey: String = ServerConfig.resolvedSupabaseAnonKey(),
        isDebugBuild: Boolean = BuildConfig.DEBUG
    ): Boolean {
        return isDebugBuild && supabaseAnonKey.isBlank()
    }

    fun matchesInternalCredentials(username: String, passwordOrKey: String): Boolean {
        return username.trim().equals(INTERNAL_TEST_USERNAME, ignoreCase = true) &&
            passwordOrKey.trim() == INTERNAL_TEST_KEY
    }
}
