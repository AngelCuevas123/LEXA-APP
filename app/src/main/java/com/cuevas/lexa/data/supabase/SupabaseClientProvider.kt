package com.cuevas.lexa.data.supabase

import com.cuevas.lexa.BuildConfig
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.FlowType
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

/**
 * Central Supabase client configuration.
 *
 * Credentials are injected from the developer's local.properties file and are
 * deliberately not stored in source control.
 */
object SupabaseClientProvider {
    val isConfigured: Boolean
        get() = BuildConfig.SUPABASE_URL.isNotBlank() &&
            BuildConfig.SUPABASE_PUBLISHABLE_KEY.isNotBlank()

    val client by lazy {
        check(isConfigured) {
            "Configura supabase.url y supabase.publishableKey en local.properties."
        }

        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
        ) {
            install(Auth) {
                host = "auth-callback"
                scheme = "lexa"
                flowType = FlowType.PKCE
            }
            install(Postgrest)
            install(Storage)
        }
    }
}
