package com.cuevas.lexa

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import com.cuevas.lexa.data.supabase.SupabaseClientProvider
import io.github.jan.supabase.auth.handleDeeplinks
import com.cuevas.lexa.ui.auth.AuthRoot
import com.cuevas.lexa.ui.theme.LEXATheme

class MainActivity : ComponentActivity() {
    private val pendingEvidenceUri = mutableStateOf<Uri?>(null)
    private lateinit var evidencePicker: ActivityResultLauncher<Array<String>>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        evidencePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            pendingEvidenceUri.value = uri
        }

        if (SupabaseClientProvider.isConfigured) {
            SupabaseClientProvider.client.handleDeeplinks(intent)
        }

        setContent {
            LEXATheme {
                AuthRoot(
                    pendingEvidenceUri = pendingEvidenceUri.value,
                    onPickEvidence = {
                        evidencePicker.launch(arrayOf("image/*", "application/pdf"))
                    },
                    onEvidenceHandled = {
                        pendingEvidenceUri.value = null
                    }
                )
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
