package com.cuevas.lexa.data.supabase

import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Supabase Auth operations used by the presentation layer.
 * The SDK owns session persistence and token refresh; passwords are never saved by LEXA.
 */
class SupabaseAuthRepository {
    private val client
        get() = SupabaseClientProvider.client

    suspend fun signIn(email: String, password: String) {
        client.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
    }

    suspend fun signUp(name: String, email: String, password: String) {
        client.auth.signUpWith(Email) {
            this.email = email
            this.password = password
            data = buildJsonObject {
                put("full_name", name)
            }
        }
    }

    suspend fun sendPasswordRecovery(email: String) {
        client.auth.resetPasswordForEmail(
            email = email,
            redirectUrl = "lexa://auth-callback"
        )
    }

    suspend fun signInWithGoogle() {
        client.auth.signInWith(Google)
    }

    suspend fun signOut() {
        client.auth.signOut()
    }
}
