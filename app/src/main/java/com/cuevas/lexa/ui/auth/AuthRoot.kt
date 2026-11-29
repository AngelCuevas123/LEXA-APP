package com.cuevas.lexa.ui.auth

import android.net.Uri
import androidx.compose.foundation.background
import io.github.jan.supabase.auth.auth
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.cuevas.lexa.data.supabase.SupabaseAuthRepository
import com.cuevas.lexa.data.supabase.SupabaseClientProvider
import com.cuevas.lexa.ui.LexaApp
import com.cuevas.lexa.ui.theme.LexaAccent
import com.cuevas.lexa.ui.theme.LexaBackground
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.launch

@Composable
fun AuthRoot(
    pendingEvidenceUri: Uri?,
    pendingCapturedEvidenceUri: Uri?,
    onPickEvidence: () -> Unit,
    onTakeEvidencePhoto: (Uri) -> Unit,
    onEvidenceHandled: () -> Unit,
    onCaptureHandled: () -> Unit
) {
    if (!SupabaseClientProvider.isConfigured) {
        AuthScreen(
            onSignIn = { _, _ -> },
            onSignUp = { _, _, _ -> },
            onGoogleSignIn = { },
            onPasswordRecovery = { },
            errorMessage = "Falta configurar Supabase en local.properties."
        )
        return
    }

    val client = remember { SupabaseClientProvider.client }
    val repository = remember { SupabaseAuthRepository() }
    val scope = rememberCoroutineScope()

    var sessionStatus by remember { mutableStateOf<SessionStatus>(SessionStatus.Initializing) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var signOutError by remember { mutableStateOf<String?>(null) }
    // Mantiene la sección activa aunque LexaApp se recomponga al volver de una actividad externa.
    var selectedDestination by rememberSaveable { mutableStateOf("Home") }
    // Conserva el espacio autenticado durante la reinicialización transitoria de Supabase
    // (por ejemplo, cuando Android recrea la Activity al volver de Cámara o Archivos).
    var lastOwnerId by rememberSaveable { mutableStateOf<String?>(null) }
    var lastDisplayName by rememberSaveable { mutableStateOf("Usuario") }

    val handleSignOut: () -> Unit = {
        signOutError = null
        scope.launch {
            runCatching { repository.signOut() }
                .onFailure { signOutError = it.message ?: "No se pudo cerrar la sesión." }
        }
    }

    LaunchedEffect(client) {
        client.auth.sessionStatus.collect { status ->
            sessionStatus = status
        }
    }

    when (val status = sessionStatus) {
        SessionStatus.Initializing -> {
            if (!lastOwnerId.isNullOrBlank()) {
                LexaApp(
                    displayName = lastDisplayName,
                    ownerId = lastOwnerId.orEmpty(),
                    selectedDestination = selectedDestination,
                    onDestinationSelected = { selectedDestination = it },
                    signOutError = signOutError,
                    onSignOut = handleSignOut,
                    pendingEvidenceUri = pendingEvidenceUri,
                    pendingCapturedEvidenceUri = pendingCapturedEvidenceUri,
                    onPickEvidence = onPickEvidence,
                    onTakeEvidencePhoto = onTakeEvidencePhoto,
                    onEvidenceHandled = onEvidenceHandled,
                    onCaptureHandled = onCaptureHandled
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize().background(LexaBackground),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = LexaAccent, strokeWidth = 2.dp)
                }
            }
        }

        is SessionStatus.Authenticated -> {
            val email = status.session.user?.email.orEmpty()
            val ownerId = status.session.user?.id.orEmpty()
            val displayName = email.substringBefore("@").ifBlank { "Usuario" }
            SideEffect {
                lastOwnerId = ownerId
                lastDisplayName = displayName
            }
            LexaApp(
                displayName = displayName,
                ownerId = ownerId,
                selectedDestination = selectedDestination,
                onDestinationSelected = { selectedDestination = it },
                signOutError = signOutError,
                onSignOut = handleSignOut,
                pendingEvidenceUri = pendingEvidenceUri,
                pendingCapturedEvidenceUri = pendingCapturedEvidenceUri,
                onPickEvidence = onPickEvidence,
                onTakeEvidencePhoto = onTakeEvidencePhoto,
                onEvidenceHandled = onEvidenceHandled,
                onCaptureHandled = onCaptureHandled
            )
        }

        is SessionStatus.NotAuthenticated,
        is SessionStatus.RefreshFailure -> {
            SideEffect {
                lastOwnerId = null
                lastDisplayName = "Usuario"
                selectedDestination = "Home"
            }
            AuthScreen(
                onSignIn = { email, password ->
                    scope.launch {
                        isLoading = true
                        errorMessage = null
                        infoMessage = null
                        runCatching { repository.signIn(email, password) }
                            .onFailure { errorMessage = it.message ?: "No se pudo iniciar sesión." }
                        isLoading = false
                    }
                },
                onSignUp = { name, email, password ->
                    scope.launch {
                        isLoading = true
                        errorMessage = null
                        infoMessage = null
                        runCatching { repository.signUp(name, email, password) }
                            .onSuccess {
                                infoMessage = "Cuenta creada. Si la confirmación por correo está activa, revisa tu bandeja para verificarla."
                            }
                            .onFailure { errorMessage = it.message ?: "No se pudo crear la cuenta." }
                        isLoading = false
                    }
                },
                onGoogleSignIn = {
                    scope.launch {
                        isLoading = true
                        errorMessage = null
                        infoMessage = null
                        runCatching { repository.signInWithGoogle() }
                            .onFailure { errorMessage = it.message ?: "No se pudo iniciar el acceso con Google." }
                        isLoading = false
                    }
                },
                onPasswordRecovery = { email ->
                    scope.launch {
                        isLoading = true
                        errorMessage = null
                        infoMessage = null
                        runCatching { repository.sendPasswordRecovery(email) }
                            .onSuccess { infoMessage = "Si el correo está registrado, recibirás instrucciones para recuperar el acceso." }
                            .onFailure { errorMessage = it.message ?: "No se pudo enviar el correo de recuperación." }
                        isLoading = false
                    }
                },
                isLoading = isLoading,
                errorMessage = errorMessage,
                infoMessage = infoMessage
            )
        }
    }
}
