package com.cuevas.lexa

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cuevas.lexa.data.supabase.SupabaseClientProvider
import io.github.jan.supabase.auth.handleDeeplinks
import com.cuevas.lexa.ui.auth.AuthRoot
import com.cuevas.lexa.ui.theme.LEXATheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (SupabaseClientProvider.isConfigured) {
            SupabaseClientProvider.client.handleDeeplinks(intent)
        }

        setContent {
            LEXATheme {
                AuthRoot()
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (SupabaseClientProvider.isConfigured) {
            SupabaseClientProvider.client.handleDeeplinks(intent)
        }
    }
}
