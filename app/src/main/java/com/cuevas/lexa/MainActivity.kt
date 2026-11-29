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
    private val pendingCapturedEvidenceUri = mutableStateOf<Uri?>(null)
    private val cameraRequestUri = mutableStateOf<Uri?>(null)
    private lateinit var evidencePicker: ActivityResultLauncher<Array<String>>
    private lateinit var evidenceCamera: ActivityResultLauncher<Uri>

    private val cameraPreferences by lazy {
        getSharedPreferences("lexa_capture_state", MODE_PRIVATE)
    }

    private companion object {
        const val PREF_CAMERA_REQUEST_URI = "camera_request_uri"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        evidencePicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            pendingEvidenceUri.value = uri
        }

        cameraRequestUri.value = cameraPreferences.getString(PREF_CAMERA_REQUEST_URI, null)?.let(Uri::parse)
        evidenceCamera = registerForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
            val outputUri = cameraRequestUri.value
                ?: cameraPreferences.getString(PREF_CAMERA_REQUEST_URI, null)?.let(Uri::parse)
            pendingCapturedEvidenceUri.value = if (saved) outputUri else null
            cameraRequestUri.value = null
            cameraPreferences.edit().remove(PREF_CAMERA_REQUEST_URI).commit()
        }

        if (SupabaseClientProvider.isConfigured) {
            SupabaseClientProvider.client.handleDeeplinks(intent)
        }

        setContent {
            LEXATheme {
                AuthRoot(
                    pendingEvidenceUri = pendingEvidenceUri.value,
                    pendingCapturedEvidenceUri = pendingCapturedEvidenceUri.value,
                    onPickEvidence = {
                        evidencePicker.launch(arrayOf("image/*", "application/pdf"))
                    },
                    onTakeEvidencePhoto = { uri ->
                        cameraRequestUri.value = uri
                        cameraPreferences.edit()
                            .putString(PREF_CAMERA_REQUEST_URI, uri.toString())
                            .commit()
                        evidenceCamera.launch(uri)
                    },
                    onEvidenceHandled = {
                        pendingEvidenceUri.value = null
                    },
                    onCaptureHandled = {
                        pendingCapturedEvidenceUri.value = null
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
