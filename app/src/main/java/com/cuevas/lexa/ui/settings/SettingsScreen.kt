package com.cuevas.lexa.ui.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.cuevas.lexa.data.notifications.AgendaNotifications
import com.cuevas.lexa.data.remote.AgendaRemoteDataSource
import com.cuevas.lexa.data.security.SecurityPreferences
import com.cuevas.lexa.ui.theme.LexaAccent
import com.cuevas.lexa.ui.theme.LexaBackground
import com.cuevas.lexa.ui.theme.LexaBorder
import com.cuevas.lexa.ui.theme.LexaMuted
import com.cuevas.lexa.ui.theme.LexaSurface
import com.cuevas.lexa.ui.theme.LexaSurfaceSecondary
import com.cuevas.lexa.ui.theme.LexaText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    ownerId: String,
    isLightTheme: Boolean,
    onThemeChanged: (Boolean) -> Unit,
    onRequestBiometric: (String, String, (Boolean, String?) -> Unit) -> Unit,
    onBiometricEnabledChanged: (Boolean) -> Unit,
    onPasswordRecovery: () -> Unit,
    passwordRecoveryMessage: String?,
    signOutError: String?,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val agendaSource = remember { AgendaRemoteDataSource() }

    var biometricEnabled by remember(ownerId) {
        mutableStateOf(SecurityPreferences.isBiometricEnabled(context, ownerId))
    }
    var biometricError by remember { mutableStateOf<String?>(null) }
    var showPasswordConfirmation by rememberSaveable { mutableStateOf(false) }
    var showSignOutConfirmation by rememberSaveable { mutableStateOf(false) }
    var notificationsEnabled by remember { mutableStateOf(isNotificationAccessAllowed(context)) }
    var notificationMessage by remember { mutableStateOf<String?>(null) }

    val biometricAvailability = remember(context) {
        BiometricManager.from(context).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
    }
    val biometricAvailable = biometricAvailability == BiometricManager.BIOMETRIC_SUCCESS

    fun rescheduleAgendaReminders() {
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) { agendaSource.getAgendaItems() }
            }.onSuccess { items ->
                items.filterNot { it.isCompleted }.forEach { item ->
                    AgendaNotifications.schedule(
                        context = context,
                        eventId = item.id,
                        title = item.title,
                        caseTitle = null,
                        dueAt = item.dueAt,
                        reminderAt = item.reminderAt
                    )
                }
                notificationMessage = "Los recordatorios de Agenda están sincronizados."
            }.onFailure {
                notificationMessage = "No se pudieron actualizar los recordatorios. Abre Agenda para volver a sincronizarlos."
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsEnabled = isNotificationAccessAllowed(context)
        if (granted && notificationsEnabled) {
            rescheduleAgendaReminders()
        } else {
            notificationMessage = "Android no autorizó las notificaciones. Puedes habilitarlas desde los ajustes del dispositivo."
        }
    }

    val notificationSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        notificationsEnabled = isNotificationAccessAllowed(context)
        if (notificationsEnabled) rescheduleAgendaReminders()
    }

    fun openSystemNotificationSettings() {
        val intent = Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
        }
        notificationSettingsLauncher.launch(intent)
    }

    LaunchedEffect(ownerId) {
        AgendaNotifications.createChannel(context)
        if (isNotificationAccessAllowed(context)) rescheduleAgendaReminders()
    }

    Column(
        modifier = Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(LexaBackground)
            .padding(horizontal = 24.dp)
            .padding(top = 30.dp, bottom = 32.dp)
    ) {
        Text("LEXA", color = LexaAccent, fontSize = 11.sp, letterSpacing = 2.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(9.dp))
        Text("Ajustes", color = LexaText, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(7.dp))
        Text("Protege tu espacio y adapta LEXA a tu forma de trabajar.", color = LexaMuted, fontSize = 13.sp, lineHeight = 19.sp)

        Spacer(Modifier.height(27.dp))
        SectionLabel("PRIVACIDAD Y SEGURIDAD")
        SettingsPanel {
            SettingsPreferenceRow(
                icon = Icons.Filled.Fingerprint,
                title = "Acceso biométrico",
                description = if (biometricEnabled) "Se solicitará tu rostro o huella al volver a abrir LEXA."
                    else "Desbloquea LEXA con el sensor de huella o reconocimiento facial."
            ) {
                Switch(
                    checked = biometricEnabled,
                    enabled = biometricAvailable || biometricEnabled,
                    onCheckedChange = { enabled ->
                        biometricError = null
                        if (!enabled) {
                            SecurityPreferences.setBiometricEnabled(context, ownerId, false)
                            biometricEnabled = false
                            onBiometricEnabledChanged(false)
                        } else {
                            onRequestBiometric(
                                "Activar acceso biométrico",
                                "Confirma tu identidad para proteger LEXA"
                            ) { success, message ->
                                if (success) {
                                    SecurityPreferences.setBiometricEnabled(context, ownerId, true)
                                    biometricEnabled = true
                                    onBiometricEnabledChanged(true)
                                } else {
                                    biometricError = message ?: "No se pudo validar la identidad."
                                }
                            }
                        }
                    }
                )
            }
            if (!biometricAvailable && !biometricEnabled) {
                Text(
                    biometricUnavailableMessage(biometricAvailability),
                    color = LexaMuted,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(start = 48.dp, end = 12.dp, bottom = 10.dp)
                )
            }
            if (!biometricError.isNullOrBlank()) {
                Text(
                    biometricError.orEmpty(),
                    color = Color(0xFFDC6B78),
                    fontSize = 11.sp,
                    modifier = Modifier.padding(start = 48.dp, end = 12.dp, bottom = 10.dp)
                )
            }
            SettingsPreferenceRow(
                icon = Icons.Filled.Password,
                title = "Contraseña de la cuenta",
                description = "Recibe un enlace seguro para restablecer tu contraseña."
            ) {
                TextButton(onClick = { showPasswordConfirmation = true }) {
                    Text("Restablecer", color = LexaAccent, fontSize = 11.sp)
                }
            }
            if (!passwordRecoveryMessage.isNullOrBlank()) {
                Text(
                    passwordRecoveryMessage.orEmpty(),
                    color = LexaAccent,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(start = 48.dp, end = 12.dp, bottom = 12.dp)
                )
            }
            Text(
                "LEXA no guarda tu contraseña de Supabase en el dispositivo. El acceso biométrico solo desbloquea la sesión ya iniciada.",
                color = LexaMuted,
                fontSize = 10.sp,
                lineHeight = 15.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }

        Spacer(Modifier.height(24.dp))
        SectionLabel("NOTIFICACIONES")
        SettingsPanel {
            SettingsPreferenceRow(
                icon = Icons.Filled.NotificationsNone,
                title = "Recordatorios de Agenda",
                description = if (notificationsEnabled) "Las notificaciones están habilitadas en Android."
                    else "Activa los avisos de audiencias, citas y pendientes."
            ) {
                Switch(
                    checked = notificationsEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            openSystemNotificationSettings()
                        }
                    }
                )
            }
            TextButton(
                onClick = { openSystemNotificationSettings() },
                modifier = Modifier.padding(start = 47.dp, bottom = 5.dp)
            ) {
                Text("Administrar en Android", color = LexaAccent, fontSize = 11.sp)
            }
            if (!notificationMessage.isNullOrBlank()) {
                Text(
                    notificationMessage.orEmpty(),
                    color = LexaMuted,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }

        Spacer(Modifier.height(24.dp))
        SectionLabel("APARIENCIA")
        SettingsPanel {
            SettingsPreferenceRow(
                icon = Icons.Filled.Brightness6,
                title = "Apariencia clara",
                description = if (isLightTheme) "Estás usando el tema claro." else "Activa un fondo claro para toda la aplicación."
            ) {
                Switch(checked = isLightTheme, onCheckedChange = onThemeChanged)
            }
            Text(
                "El cambio se aplica de inmediato y se conserva cuando vuelvas a abrir LEXA.",
                color = LexaMuted,
                fontSize = 10.sp,
                lineHeight = 15.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            }
        }

        Spacer(Modifier.height(30.dp))
        Text("LEXA · Versión 1.0.0", color = LexaMuted, fontSize = 11.sp)
        Spacer(Modifier.height(18.dp))
        Surface(
            color = LexaSurface,
            shape = RoundedCornerShape(15.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, LexaBorder),
            modifier = Modifier.fillMaxWidth().clickable { showSignOutConfirmation = true }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Logout, contentDescription = null, tint = LexaAccent, modifier = Modifier.size(21.dp))
                Spacer(Modifier.size(13.dp))
                Column(Modifier.weight(1f)) {
                    Text("Cerrar sesión", color = LexaText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Text("Salir de tu cuenta en este dispositivo", color = LexaMuted, fontSize = 11.sp)
                }
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = LexaMuted, modifier = Modifier.size(18.dp))
            }
        }
        if (!signOutError.isNullOrBlank()) {
            Spacer(Modifier.height(9.dp))
            Text(signOutError.orEmpty(), color = Color(0xFFDC6B78), fontSize = 11.sp)
        }
    }

    if (showPasswordConfirmation) {
        AlertDialog(
            onDismissRequest = { showPasswordConfirmation = false },
            title = { Text("Restablecer contraseña", color = LexaText) },
            text = { Text("Enviaremos a tu correo registrado un enlace para crear una contraseña nueva.", color = LexaMuted) },
            confirmButton = {
                TextButton(onClick = {
                    showPasswordConfirmation = false
                    onPasswordRecovery()
                }) { Text("Enviar enlace", color = LexaAccent) }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordConfirmation = false }) { Text("Cancelar", color = LexaMuted) }
            },
            containerColor = LexaSurface
        )
    }

    if (showSignOutConfirmation) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirmation = false },
            title = { Text("¿Cerrar sesión?", color = LexaText) },
            text = {
                Column {
                    Text("Tendrás que volver a iniciar sesión para acceder a LEXA.", color = LexaMuted)
                    if (!signOutError.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(signOutError.orEmpty(), color = Color(0xFFDC6B78), fontSize = 11.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showSignOutConfirmation = false
                    onSignOut()
                }) { Text("Cerrar sesión", color = LexaAccent) }
            },
            dismissButton = { TextButton(onClick = { showSignOutConfirmation = false }) { Text("Cancelar", color = LexaMuted) } },
            containerColor = LexaSurface
        )
    }
}

@Composable
private fun SettingsPanel(content: @Composable () -> Unit) {
    Surface(
        color = LexaSurface,
        shape = RoundedCornerShape(17.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, LexaBorder.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column { content() }
    }
}

@Composable
private fun SettingsPreferenceRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    control: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(34.dp).background(LexaSurfaceSecondary, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = LexaAccent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.size(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = LexaText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(3.dp))
            Text(description, color = LexaMuted, fontSize = 10.sp, lineHeight = 14.sp)
        }
        Spacer(Modifier.size(8.dp))
        control()
    }
}

@Composable
private fun SectionLabel(label: String) {
    Text(label, color = LexaMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
    Spacer(Modifier.height(10.dp))
}

private fun isNotificationAccessAllowed(context: Context): Boolean {
    val runtimePermissionGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    return runtimePermissionGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
}

private fun biometricUnavailableMessage(status: Int): String = when (status) {
    BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> "Este dispositivo no tiene un sensor biométrico compatible."
    BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> "El sensor biométrico no está disponible en este momento."
    BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> "Primero registra tu huella o rostro en los ajustes del dispositivo."
    else -> "No se encontró un método biométrico compatible."
}
