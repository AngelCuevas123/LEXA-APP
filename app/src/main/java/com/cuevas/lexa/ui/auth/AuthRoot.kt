package com.cuevas.lexa.ui.auth

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cuevas.lexa.data.security.SecurityPreferences
import com.cuevas.lexa.data.supabase.SupabaseAuthRepository
import com.cuevas.lexa.data.supabase.SupabaseClientProvider
import com.cuevas.lexa.ui.LexaApp
import com.cuevas.lexa.ui.components.ProcessOverlay
import com.cuevas.lexa.ui.theme.LexaAccent
import com.cuevas.lexa.ui.theme.LexaBackground
import com.cuevas.lexa.ui.theme.LexaMuted
import com.cuevas.lexa.ui.theme.LexaSurface
import com.cuevas.lexa.ui.theme.LexaText
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.launch

@Composable
fun AuthRoot(
    pendingEvidenceUri: Uri?,
    pendingCapturedEvidenceUri: Uri?,
    isLightTheme: Boolean,
    onThemeChanged: (Boolean) -> Unit,
    onRequestBiometric: (String, String, (Boolean, String?) -> Unit) -> Unit,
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

    val context = LocalContext.current
    val client = remember { SupabaseClientProvider.client }
    val repository = remember { SupabaseAuthRepository() }
    val scope = rememberCoroutineScope()

    var sessionStatus by remember { mutableStateOf<SessionStatus>(SessionStatus.Initializing) }
    var isLoading by remember { mutableStateOf(false) }
    var loadingMessage by remember { mutableStateOf("Procesando…") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var signOutError by remember { mutableStateOf<String?>(null) }
    var passwordRecoveryMessage by remember { mutableStateOf<String?>(null) }

    var selectedDestination by rememberSaveable { mutableStateOf("Home") }
    var lastOwnerId by rememberSaveable { mutableStateOf<String?>(null) }
    var lastDisplayName by rememberSaveable { mutableStateOf("Usuario") }
    var lastEmail by rememberSaveable { mutableStateOf("") }

    // Deliberately not saveable: a newly created Activity must pass the biometric gate again.
    var unlockedOwnerId by remember { mutableStateOf<String?>(null) }
    var biometricChallengeOwner by remember { mutableStateOf<String?>(null) }
    var biometricMessage by remember { mutableStateOf<String?>(null) }
    var biometricPromptActive by remember { mutableStateOf(false) }
    var biometricAttempt by remember { mutableIntStateOf(0) }

    val activeSessionOwnerId = (sessionStatus as? SessionStatus.Authenticated)
        ?.session?.user?.id
    val ownerToProtect = activeSessionOwnerId
        ?: if (sessionStatus is SessionStatus.Initializing) lastOwnerId else null
    val biometricEnabled = ownerToProtect?.let {
        SecurityPreferences.isBiometricEnabled(context, it)
    } == true

    LaunchedEffect(activeSessionOwnerId, sessionStatus) {
        if (sessionStatus is SessionStatus.NotAuthenticated ||
            sessionStatus is SessionStatus.RefreshFailure
        ) {
            unlockedOwnerId = null
            biometricChallengeOwner = null
            biometricMessage = null
            biometricPromptActive = false
        }
    }

    LaunchedEffect(ownerToProtect, biometricEnabled, biometricAttempt) {
        val protectedOwner = ownerToProtect
        if (protectedOwner != null && biometricEnabled &&
            unlockedOwnerId != protectedOwner && biometricChallengeOwner != protectedOwner
        ) {
            biometricChallengeOwner = protectedOwner
            biometricPromptActive = true
            biometricMessage = null
            onRequestBiometric(
                "Desbloquear LEXA",
                "Confirma tu identidad para acceder a tu espacio jurídico"
            ) { success, message ->
                biometricPromptActive = false
                if (success) {
                    unlockedOwnerId = protectedOwner
                    biometricMessage = null
                } else {
                    biometricMessage = message ?: "No se pudo confirmar tu identidad. Inténtalo de nuevo."
                }
            }
        }
    }

    val handleSignOut: () -> Unit = {
        signOutError = null
        loadingMessage = "Cerrando sesión…"
        isLoading = true
        scope.launch {
            runCatching { repository.signOut() }
                .onFailure { signOutError = it.message ?: "No se pudo cerrar la sesión." }
            isLoading = false
        }
    }

    LaunchedEffect(client) {
        client.auth.sessionStatus.collect { status ->
            sessionStatus = status
        }
    }

    if (biometricEnabled && ownerToProtect != null && unlockedOwnerId != ownerToProtect) {
        BiometricLockScreen(
            isAuthenticating = biometricPromptActive,
            message = biometricMessage,
            onRetry = {
                biometricChallengeOwner = null
                biometricAttempt++
            },
            onUsePassword = {
                loadingMessage = "Preparando acceso con contraseña…"
                isLoading = true
                scope.launch {
                    val protectedOwner = ownerToProtect
                    if (protectedOwner != null) {
                        SecurityPreferences.setBiometricEnabled(context, protectedOwner, false)
                    }
                    runCatching { repository.signOut() }
                        .onFailure {
                            if (protectedOwner != null) {
                                SecurityPreferences.setBiometricEnabled(context, protectedOwner, true)
                            }
                            biometricMessage = it.message ?: "No se pudo cambiar al acceso con contraseña."
                        }
                    isLoading = false
                }
            }
        )
    } else {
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
                        onCaptureHandled = onCaptureHandled,
                        isLightTheme = isLightTheme,
                        onThemeChanged = onThemeChanged,
                        onRequestBiometric = onRequestBiometric,
                        onBiometricEnabledChanged = { enabled ->
                            if (enabled) unlockedOwnerId = lastOwnerId
                        },
                        onPasswordRecovery = {
                            scope.launch {
                                isLoading = true
                                loadingMessage = "Enviando enlace seguro…"
                                passwordRecoveryMessage = null
                                runCatching {
                                    require(lastEmail.isNotBlank()) { "Vuelve a iniciar sesión para recuperar tu contraseña." }
                                    repository.sendPasswordRecovery(lastEmail)
                                }.onSuccess {
                                    passwordRecoveryMessage = "Enviamos las instrucciones al correo de tu cuenta."
                                }.onFailure {
                                    passwordRecoveryMessage = it.message ?: "No se pudo enviar el enlace de recuperación."
                                }
                                isLoading = false
                            }
                        },
                        passwordRecoveryMessage = passwordRecoveryMessage
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize().background(LexaBackground),
                        contentAlignment = Alignment.Center
                    ) {
                        ProcessOverlay("Restaurando tu sesión…")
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
                    lastEmail = email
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
                    onCaptureHandled = onCaptureHandled,
                    isLightTheme = isLightTheme,
                    onThemeChanged = onThemeChanged,
                    onRequestBiometric = onRequestBiometric,
                    onBiometricEnabledChanged = { enabled ->
                        if (enabled) unlockedOwnerId = ownerId
                    },
                    onPasswordRecovery = {
                        scope.launch {
                            isLoading = true
                            loadingMessage = "Enviando enlace seguro…"
                            passwordRecoveryMessage = null
                            runCatching {
                                repository.sendPasswordRecovery(email)
                            }.onSuccess {
                                passwordRecoveryMessage = "Enviamos las instrucciones al correo de tu cuenta."
                            }.onFailure {
                                passwordRecoveryMessage = it.message ?: "No se pudo enviar el enlace de recuperación."
                            }
                            isLoading = false
                        }
                    },
                    passwordRecoveryMessage = passwordRecoveryMessage
                )
            }

            is SessionStatus.NotAuthenticated,
            is SessionStatus.RefreshFailure -> {
                SideEffect {
                    lastOwnerId = null
                    lastDisplayName = "Usuario"
                    lastEmail = ""
                    selectedDestination = "Home"
                }
                AuthScreen(
                    onSignIn = { email, password ->
                        scope.launch {
                            isLoading = true
                            loadingMessage = "Iniciando sesión…"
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
                            loadingMessage = "Creando tu espacio…"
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
                            loadingMessage = "Conectando con Google…"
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
                            loadingMessage = "Enviando enlace de recuperación…"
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

    if (isLoading) ProcessOverlay(loadingMessage)
}

@Composable
private fun BiometricLockScreen(
    isAuthenticating: Boolean,
    message: String?,
    onRetry: () -> Unit,
    onUsePassword: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize().background(LexaBackground).padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = LexaSurface,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.size(70.dp).background(
                        LexaAccent.copy(alpha = 0.13f),
                        androidx.compose.foundation.shape.CircleShape
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("L", color = LexaAccent, fontSize = 38.sp, fontWeight = FontWeight.Light)
                }
                Spacer(Modifier.height(23.dp))
                Text("Bienvenido de nuevo", color = LexaText, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Confirma tu identidad con tu rostro o huella para abrir LEXA.",
                    color = LexaMuted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
                if (isAuthenticating) {
                    Spacer(Modifier.height(18.dp))
                    CircularProgressIndicator(color = LexaAccent, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Esperando verificación…", color = LexaMuted, fontSize = 10.sp)
                } else {
                    if (!message.isNullOrBlank()) {
                        Spacer(Modifier.height(15.dp))
                        Text(message, color = Color(0xFFDC6B78), fontSize = 11.sp, textAlign = TextAlign.Center)
                    }
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = LexaAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Intentar de nuevo", color = Color.White)
                    }
                    TextButton(onClick = onUsePassword) {
                        Text("Entrar con contraseña", color = LexaMuted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
