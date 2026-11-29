package com.cuevas.lexa.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cuevas.lexa.ui.theme.LexaAccent
import com.cuevas.lexa.ui.theme.LexaBackground
import com.cuevas.lexa.ui.theme.LexaBorder
import com.cuevas.lexa.ui.theme.LexaMuted
import com.cuevas.lexa.ui.theme.LexaSurface
import com.cuevas.lexa.ui.theme.LexaSurfaceSecondary
import com.cuevas.lexa.ui.theme.LexaText

private enum class AuthMode {
    SignIn, SignUp, Recovery
}

/**
 * Presentation layer for the LEXA authentication flow.
 * All authentication actions are injected by the caller; this screen does not
 * store credentials or pretend a sign-in succeeded.
 */
@Composable
fun AuthScreen(
    onSignIn: (email: String, password: String) -> Unit,
    onSignUp: (name: String, email: String, password: String) -> Unit,
    onGoogleSignIn: () -> Unit,
    onPasswordRecovery: (email: String) -> Unit,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    infoMessage: String? = null
) {
    var mode by rememberSaveable { mutableStateOf(AuthMode.SignIn) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var validationMessage by rememberSaveable { mutableStateOf<String?>(null) }

    val isRecovery = mode == AuthMode.Recovery
    val isSignUp = mode == AuthMode.SignUp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LexaBackground)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 26.dp, vertical = 30.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "LEXA",
                color = LexaText,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.4.sp
            )
            Spacer(Modifier.width(9.dp))
            Box(
                Modifier
                    .size(5.dp)
                    .background(LexaAccent, CircleShape)
            )
            Spacer(Modifier.weight(1f))
            Text(
                "ESPACIO JURÍDICO",
                color = LexaMuted,
                fontSize = 9.sp,
                letterSpacing = 1.1.sp
            )
        }

        Spacer(Modifier.height(58.dp))

        if (isRecovery) {
            IconButton(
                onClick = {
                    mode = AuthMode.SignIn
                    validationMessage = null
                },
                modifier = Modifier
                    .size(42.dp)
                    .background(LexaSurface, CircleShape)
            ) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Volver", tint = LexaText)
            }
            Spacer(Modifier.height(28.dp))
        }

        Text(
            when (mode) {
                AuthMode.SignIn -> "Tu espacio,\nconectado contigo."
                AuthMode.SignUp -> "Comienza a\ntrabajar con orden."
                AuthMode.Recovery -> "Recupera tu\nacceso a LEXA."
            },
            color = LexaText,
            fontSize = 31.sp,
            lineHeight = 37.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(11.dp))
        Text(
            when (mode) {
                AuthMode.SignIn -> "Ingresa para continuar con tus asuntos y documentos."
                AuthMode.SignUp -> "Crea tu cuenta para organizar tu trabajo jurídico."
                AuthMode.Recovery -> "Te enviaremos instrucciones para restablecer tu contraseña."
            },
            color = LexaMuted,
            fontSize = 13.sp,
            lineHeight = 20.sp
        )

        Spacer(Modifier.height(34.dp))

        if (isSignUp) {
            AuthField(
                value = name,
                onValueChange = { name = it; validationMessage = null },
                label = "Nombre completo",
                leadingIcon = { Icon(Icons.Filled.PersonOutline, null) },
                keyboardType = KeyboardType.Text
            )
            Spacer(Modifier.height(13.dp))
        }

        AuthField(
            value = email,
            onValueChange = { email = it.trim(); validationMessage = null },
            label = "Correo electrónico",
            leadingIcon = { Icon(Icons.Filled.MailOutline, null) },
            keyboardType = KeyboardType.Email
        )

        if (!isRecovery) {
            Spacer(Modifier.height(13.dp))
            AuthField(
                value = password,
                onValueChange = { password = it; validationMessage = null },
                label = "Contraseña",
                leadingIcon = { Icon(Icons.Filled.Lock, null) },
                keyboardType = KeyboardType.Password,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingContent = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (passwordVisible) "Ocultar contraseña" else "Mostrar contraseña",
                            tint = LexaMuted
                        )
                    }
                }
            )
        }

        if (mode == AuthMode.SignIn) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = {
                        mode = AuthMode.Recovery
                        validationMessage = null
                    }
                ) {
                    Text("¿Olvidaste tu contraseña?", color = LexaAccent, fontSize = 12.sp)
                }
            }
        } else {
            Spacer(Modifier.height(20.dp))
        }

        val visibleError = validationMessage ?: errorMessage
        if (!visibleError.isNullOrBlank()) {
            Text(
                visibleError,
                color = Color(0xFFFCA5A5),
                fontSize = 12.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }
        if (!infoMessage.isNullOrBlank()) {
            Text(
                infoMessage,
                color = LexaAccent,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        Button(
            onClick = {
                validationMessage = when {
                    email.isBlank() || !email.contains("@") -> "Escribe un correo electrónico válido."
                    isSignUp && name.isBlank() -> "Escribe tu nombre para crear la cuenta."
                    !isRecovery && password.length < 8 -> "La contraseña debe tener al menos 8 caracteres."
                    else -> null
                }
                if (validationMessage == null) {
                    when (mode) {
                        AuthMode.SignIn -> onSignIn(email, password)
                        AuthMode.SignUp -> onSignUp(name.trim(), email, password)
                        AuthMode.Recovery -> onPasswordRecovery(email)
                    }
                }
            },
            enabled = !isLoading,
            shape = RoundedCornerShape(13.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = LexaAccent,
                contentColor = Color.White,
                disabledContainerColor = LexaAccent.copy(alpha = 0.45f),
                disabledContentColor = Color.White.copy(alpha = 0.7f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Text(
                when (mode) {
                    AuthMode.SignIn -> if (isLoading) "Iniciando sesión…" else "Iniciar sesión"
                    AuthMode.SignUp -> if (isLoading) "Creando cuenta…" else "Crear cuenta"
                    AuthMode.Recovery -> if (isLoading) "Enviando…" else "Enviar instrucciones"
                },
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (!isRecovery) {
            Spacer(Modifier.height(23.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(Modifier.weight(1f), color = LexaBorder)
                Text(
                    "  o continúa con  ",
                    color = LexaMuted,
                    fontSize = 11.sp
                )
                HorizontalDivider(Modifier.weight(1f), color = LexaBorder)
            }
            Spacer(Modifier.height(18.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !isLoading, onClick = onGoogleSignIn),
                shape = RoundedCornerShape(13.dp),
                color = LexaSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, LexaBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("G", color = LexaText, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(11.dp))
                    Text("Continuar con Google", color = LexaText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
        }

        Spacer(Modifier.height(28.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                when (mode) {
                    AuthMode.SignIn -> "¿Aún no tienes cuenta?"
                    AuthMode.SignUp -> "¿Ya tienes una cuenta?"
                    AuthMode.Recovery -> "¿Recordaste tu contraseña?"
                },
                color = LexaMuted,
                fontSize = 12.sp
            )
            TextButton(
                onClick = {
                    mode = when (mode) {
                        AuthMode.SignIn, AuthMode.Recovery -> AuthMode.SignUp
                        AuthMode.SignUp -> AuthMode.SignIn
                    }
                    validationMessage = null
                }
            ) {
                Text(
                    when (mode) {
                        AuthMode.SignIn -> "Crear cuenta"
                        AuthMode.SignUp -> "Iniciar sesión"
                        AuthMode.Recovery -> "Volver"
                    },
                    color = LexaAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            "Al continuar, tus datos se utilizarán para proteger y gestionar tu espacio de trabajo.",
            color = LexaMuted.copy(alpha = 0.75f),
            fontSize = 10.sp,
            lineHeight = 15.sp
        )
    }
}

@Composable
private fun AuthField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    leadingIcon: @Composable () -> Unit,
    keyboardType: KeyboardType,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingContent: (@Composable () -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        leadingIcon = leadingIcon,
        trailingIcon = trailingContent,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = visualTransformation,
        shape = RoundedCornerShape(13.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = LexaText,
            unfocusedTextColor = LexaText,
            focusedContainerColor = LexaSurface.copy(alpha = 0.45f),
            unfocusedContainerColor = LexaSurface.copy(alpha = 0.35f),
            focusedBorderColor = LexaAccent,
            unfocusedBorderColor = LexaBorder,
            focusedLabelColor = LexaAccent,
            unfocusedLabelColor = LexaMuted,
            focusedLeadingIconColor = LexaAccent,
            unfocusedLeadingIconColor = LexaMuted,
            cursorColor = LexaAccent
        )
    )
}
