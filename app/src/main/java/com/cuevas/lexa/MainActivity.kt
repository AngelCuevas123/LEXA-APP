package com.cuevas.lexa

import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.core.view.WindowInsetsControllerCompat
import com.cuevas.lexa.data.supabase.SupabaseClientProvider
import com.cuevas.lexa.ui.auth.AuthRoot
import com.cuevas.lexa.ui.components.LexaLaunchIntro
import com.cuevas.lexa.ui.theme.LEXATheme
import io.github.jan.supabase.auth.handleDeeplinks
import kotlinx.coroutines.delay

class MainActivity : FragmentActivity() {
    private val pendingEvidenceUri = mutableStateOf<Uri?>(null)
    private val pendingCapturedEvidenceUri = mutableStateOf<Uri?>(null)
    private val cameraRequestUri = mutableStateOf<Uri?>(null)
    private val isLightTheme = mutableStateOf(false)

    private lateinit var evidencePicker: ActivityResultLauncher<Array<String>>
    private lateinit var evidenceCamera: ActivityResultLauncher<Uri>
    private lateinit var biometricPrompt: BiometricPrompt
    private var biometricResultCallback: ((Boolean, String?) -> Unit)? = null

    private val cameraPreferences by lazy {
        getSharedPreferences("lexa_capture_state", MODE_PRIVATE)
    }
    private val themePreferences by lazy {
        getSharedPreferences("lexa_display_preferences", MODE_PRIVATE)
    }

    private companion object {
        const val PREF_CAMERA_REQUEST_URI = "camera_request_uri"
        const val PREF_LIGHT_THEME = "light_theme"
        const val BIOMETRIC_WEAK = BiometricManager.Authenticators.BIOMETRIC_WEAK
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        isLightTheme.value = themePreferences.getBoolean(PREF_LIGHT_THEME, false)
        updateSystemBarAppearance(isLightTheme.value)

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

        biometricPrompt = BiometricPrompt(
            this,
            mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    biometricResultCallback?.invoke(true, null)
                    biometricResultCallback = null
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    biometricResultCallback?.invoke(false, errString.toString())
                    biometricResultCallback = null
                }
            }
        )

        if (SupabaseClientProvider.isConfigured) {
            SupabaseClientProvider.client.handleDeeplinks(intent)
        }

        setContent {
            LEXATheme(lightTheme = isLightTheme.value) {
                var showIntro by remember { mutableStateOf(savedInstanceState == null) }
                LaunchedEffect(Unit) {
                    if (showIntro) {
                        delay(3550)
                        showIntro = false
                    }
                }

                if (!showIntro) {
                    AuthRoot(
                        pendingEvidenceUri = pendingEvidenceUri.value,
                        pendingCapturedEvidenceUri = pendingCapturedEvidenceUri.value,
                        isLightTheme = isLightTheme.value,
                        onThemeChanged = { enabled ->
                            themePreferences.edit().putBoolean(PREF_LIGHT_THEME, enabled).apply()
                            isLightTheme.value = enabled
                            updateSystemBarAppearance(enabled)
                        },
                        onRequestBiometric = { title, subtitle, callback ->
                            authenticateBiometric(title, subtitle, callback)
                        },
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
                AnimatedVisibility(
                    visible = showIntro,
                    exit = fadeOut(animationSpec = tween(650))
                ) {
                    LexaLaunchIntro()
                }
            }
        }
    }

    private fun updateSystemBarAppearance(light: Boolean) {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = light
            isAppearanceLightNavigationBars = light
        }
    }

    private fun authenticateBiometric(
        title: String,
        subtitle: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val availability = BiometricManager.from(this).canAuthenticate(BIOMETRIC_WEAK)
        if (availability != BiometricManager.BIOMETRIC_SUCCESS) {
            val message = when (availability) {
                BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> "Este dispositivo no cuenta con sensor biométrico."
                BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> "El sensor biométrico no está disponible en este momento."
                BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> "Configura tu huella o rostro en los ajustes del dispositivo."
                else -> "No se puede utilizar la autenticación biométrica en este dispositivo."
            }
            onResult(false, message)
            return
        }

        biometricResultCallback = onResult
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(BIOMETRIC_WEAK)
            .setNegativeButtonText("Cancelar")
            .build()
        biometricPrompt.authenticate(promptInfo)
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (SupabaseClientProvider.isConfigured) {
            SupabaseClientProvider.client.handleDeeplinks(intent)
        }
    }
}
