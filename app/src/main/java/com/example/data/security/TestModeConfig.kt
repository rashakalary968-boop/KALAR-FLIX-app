
package com.example.data.security

import com.example.BuildConfig
import com.example.data.network.ServerConfig

/** Local preview authentication is intentionally disabled in production and debug builds. */
object TestModeConfig {
    const val INTERNAL_TEST_USERNAME = ""
    const val INTERNAL_TEST_KEY = ""

    fun isInternalTestAllowed(
        supabaseAnonKey: String = ServerConfig.resolvedSupabaseAnonKey(),
        isDebugBuild: Boolean = BuildConfig.DEBUG
    ): Boolean = false

    fun matchesInternalCredentials(username: String, passwordOrKey: String): Boolean = false
}
