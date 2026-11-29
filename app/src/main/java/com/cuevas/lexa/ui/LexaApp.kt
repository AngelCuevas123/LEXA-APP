package com.cuevas.lexa.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cuevas.lexa.ui.theme.LexaAccent
import com.cuevas.lexa.ui.theme.LexaBackground
import com.cuevas.lexa.ui.theme.LexaBorder
import com.cuevas.lexa.ui.theme.LexaMuted
import com.cuevas.lexa.ui.theme.LexaSurface
import com.cuevas.lexa.ui.theme.LexaSurfaceSecondary
import com.cuevas.lexa.ui.theme.LexaText
import com.cuevas.lexa.ui.cases.screens.CasesScreen
import com.cuevas.lexa.ui.evidence.screens.EvidenceScreen

private enum class LexaDestination(val label: String, val icon: ImageVector) {
    Home("Inicio", Icons.Filled.Home),
    Cases("Expedientes", Icons.Filled.FolderOpen),
    Evidence("Evidencias", Icons.Filled.CameraAlt),
    Agenda("Agenda", Icons.Filled.CalendarMonth),
    Settings("Ajustes", Icons.Filled.Settings)
}

@Composable
fun LexaApp(
    displayName: String = "Usuario",
    ownerId: String,
    selectedDestination: String,
    onDestinationSelected: (String) -> Unit,
    onSignOut: () -> Unit = {},
    signOutError: String? = null
) {
    // El estado de navegación vive en AuthRoot para sobrevivir al desmontaje temporal de esta pantalla.
    val destination = LexaDestination.values().firstOrNull { it.name == selectedDestination }
        ?: LexaDestination.Home

    // Keep the picker registered above AnimatedContent, whose child screens can be recreated.
    var pendingEvidenceDocument by rememberSaveable { mutableStateOf<Uri?>(null) }
    val evidenceDocumentPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        pendingEvidenceDocument = uri
    }

    Scaffold(
        containerColor = LexaBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            FloatingNavigationBar(selected = destination, onSelect = { onDestinationSelected(it.name) })
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(LexaBackground)
        ) {
            AnimatedContent(
                targetState = destination,
                transitionSpec = {
                    (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 22 }) togetherWith
                        (fadeOut(tween(150)) + slideOutHorizontally(tween(190)) { -it / 28 })
                },
                label = "lexa_screen_transition"
            ) { screen ->
                when (screen) {
                    LexaDestination.Home -> HomeScreen(
                        displayName = displayName,
                        onOpenCases = { onDestinationSelected(LexaDestination.Cases.name) },
                        onOpenEvidence = { onDestinationSelected(LexaDestination.Evidence.name) },
                        onOpenAgenda = { onDestinationSelected(LexaDestination.Agenda.name) }
                    )
                    LexaDestination.Cases -> CasesScreen(ownerId = ownerId)
                    LexaDestination.Evidence -> EvidenceScreen(
                        ownerId = ownerId,
                        pendingDocumentUri = pendingEvidenceDocument,
                        onPickDocument = {
                            evidenceDocumentPicker.launch(arrayOf("image/*", "application/pdf"))
                        },
                        onDocumentHandled = { pendingEvidenceDocument = null }
                    )
                    LexaDestination.Agenda -> ModuleScreen(
                        title = "Agenda",
                        subtitle = "Audiencias, citas y fechas que requieren tu atención.",
                        icon = Icons.Filled.CalendarMonth,
                        action = "Nueva actividad",
                        emptyTitle = "Agenda despejada",
                        emptyDescription = "Tus próximos compromisos aparecerán aquí."
                    )
                    LexaDestination.Settings -> SettingsScreen(onSignOut = onSignOut, signOutError = signOutError)
                }
            }
        }
    }
}

@Composable
private fun FloatingNavigationBar(
    selected: LexaDestination,
    onSelect: (LexaDestination) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0xE6222B38),
            border = BorderStroke(1.dp, Color(0x663E4A5C)),
            shadowElevation = 12.dp
        ) {
            Row(
                modifier = Modifier.padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                LexaDestination.values().forEach { destination ->
                    val isSelected = selected == destination
                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 1.08f else 1f,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = 420f),
                        label = "nav_scale"
                    )
                    var tapCount by remember(destination) { mutableIntStateOf(0) }
                    val rotation = remember(destination) { Animatable(0f) }
                    LaunchedEffect(tapCount) {
                        if (tapCount > 0) {
                            rotation.snapTo(-12f)
                            rotation.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = 420f))
                        }
                    }
                    val itemColor by animateColorAsState(
                        targetValue = if (isSelected) LexaAccent else LexaMuted,
                        animationSpec = tween(180),
                        label = "nav_color"
                    )
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { tapCount++; onSelect(destination) }
                            .semantics { contentDescription = destination.label }
                            .background(if (isSelected) Color(0x443D2940) else Color.Transparent)
                            .animateContentSize(spring(stiffness = 500f))
                            .padding(horizontal = if (isSelected) 15.dp else 13.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = null,
                            tint = itemColor,
                            modifier = Modifier.size(22.dp).scale(scale).rotate(rotation.value)
                        )
                        if (isSelected) {
                            Spacer(Modifier.width(8.dp))
                            Text(destination.label, color = LexaText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    displayName: String,
    onOpenCases: () -> Unit,
    onOpenEvidence: () -> Unit,
    onOpenAgenda: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 24.dp, bottom = 30.dp)
    ) {
        // Marca discreta: el contenido, no el encabezado, lleva el peso visual.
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
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(LexaAccent)
            )
            Spacer(Modifier.weight(1f))
            Text(
                "ESPACIO JURÍDICO",
                color = LexaMuted,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.15.sp
            )
        }

        Spacer(Modifier.height(48.dp))
        Text(
            "Hola,",
            color = LexaMuted,
            fontSize = 17.sp,
            fontWeight = FontWeight.Normal
        )
        Spacer(Modifier.height(2.dp))
        Text(
            displayName,
            color = LexaText,
            fontSize = 34.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Aquí tienes lo que necesitas tener a la mano.",
            color = LexaMuted,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )

        Spacer(Modifier.height(42.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "HERRAMIENTAS",
                color = LexaMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.6.sp
            )
            Spacer(Modifier.weight(1f))
            Text("03", color = LexaMuted.copy(alpha = 0.65f), fontSize = 10.sp)
        }
        Spacer(Modifier.height(10.dp))
        Hairline()
        WorkspaceLink(Icons.Filled.FolderOpen, "Expedientes", "Clientes y asuntos", onOpenCases)
        Hairline()
        WorkspaceLink(Icons.Filled.CameraAlt, "Evidencias", "Documentos y registros", onOpenEvidence)
        Hairline()
        WorkspaceLink(Icons.Filled.CalendarMonth, "Agenda", "Citas y fechas importantes", onOpenAgenda)
        Hairline()

        Spacer(Modifier.height(38.dp))
        Text(
            "PARA HOY",
            color = LexaMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.6.sp
        )
        Spacer(Modifier.height(15.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(13.dp))
                .background(LexaSurface.copy(alpha = 0.58f))
                .padding(horizontal = 16.dp, vertical = 17.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(LexaSurfaceSecondary.copy(alpha = 0.8f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = LexaAccent,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Agenda despejada",
                    color = LexaText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    "Tus próximos compromisos aparecerán aquí.",
                    color = LexaMuted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }

        Spacer(Modifier.height(35.dp))
        Text(
            "ACTIVIDAD RECIENTE",
            color = LexaMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.6.sp
        )
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .width(2.dp)
                    .height(30.dp)
                    .clip(CircleShape)
                    .background(LexaBorder)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                "Todavía no hay movimientos registrados.",
                color = LexaMuted,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun Metric(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(value, color = LexaText, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
        Text(label, color = LexaMuted, fontSize = 10.sp)
    }
}

@Composable
private fun Hairline() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(LexaBorder.copy(alpha = 0.65f)))
}

@Composable
private fun WorkspaceLink(icon: ImageVector, title: String, detail: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(LexaSurfaceSecondary.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = LexaAccent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = LexaText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text(detail, color = LexaMuted, fontSize = 11.sp)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = LexaMuted, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun ModuleScreen(
    title: String,
    subtitle: String,
    icon: ImageVector,
    action: String,
    emptyTitle: String,
    emptyDescription: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 30.dp, bottom = 24.dp)
    ) {
        Text("LEXA", color = LexaAccent, fontSize = 11.sp, letterSpacing = 2.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(9.dp))
        Text(title, color = LexaText, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(7.dp))
        Text(subtitle, color = LexaMuted, fontSize = 13.sp, lineHeight = 19.sp)
        Spacer(Modifier.height(23.dp))
        Button(
            onClick = { },
            enabled = false,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = LexaAccent.copy(alpha = 0.45f),
                contentColor = LexaText,
                disabledContainerColor = LexaSurfaceSecondary.copy(alpha = 0.65f),
                disabledContentColor = LexaMuted
            ),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(action, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(48.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, contentDescription = null, tint = LexaMuted.copy(alpha = 0.8f), modifier = Modifier.size(34.dp))
                Spacer(Modifier.height(17.dp))
                Text(emptyTitle, color = LexaText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(emptyDescription, color = LexaMuted, fontSize = 12.sp, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
private fun SettingsScreen(onSignOut: () -> Unit, signOutError: String?) {
    var showSignOutConfirmation by rememberSaveable { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 30.dp, bottom = 24.dp)
    ) {
        Text("LEXA", color = LexaAccent, fontSize = 11.sp, letterSpacing = 2.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(9.dp))
        Text("Ajustes", color = LexaText, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Text("Preferencias de tu espacio de trabajo.", color = LexaMuted, fontSize = 13.sp)
        Spacer(Modifier.height(29.dp))
        Text("CUENTA Y SEGURIDAD", color = LexaMuted, fontSize = 10.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        SettingsRow(Icons.Filled.Lock, "Privacidad y seguridad", "Acceso biométrico y protección")
        SettingsRow(Icons.Filled.NotificationsNone, "Notificaciones", "Recordatorios de agenda")
        Spacer(Modifier.height(22.dp))
        Hairline()
        Spacer(Modifier.height(22.dp))
        Text("APLICACIÓN", color = LexaMuted, fontSize = 10.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        SettingsRow(Icons.Filled.Settings, "Apariencia", "Preferencias visuales")
        Spacer(Modifier.height(30.dp))
        Text("LEXA · Versión 1.0.0", color = LexaMuted, fontSize = 11.sp)
        Spacer(Modifier.height(28.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(15.dp))
                .background(Color(0x3323232B))
                .clickable { showSignOutConfirmation = true }
                .padding(horizontal = 14.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Logout, contentDescription = null, tint = LexaAccent, modifier = Modifier.size(21.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Cerrar sesión", color = LexaText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("Salir de tu cuenta en este dispositivo", color = LexaMuted, fontSize = 11.sp)
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = LexaMuted, modifier = Modifier.size(18.dp))
        }
    }

    if (showSignOutConfirmation) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirmation = false },
            containerColor = LexaSurface,
            titleContentColor = LexaText,
            textContentColor = LexaMuted,
            title = { Text("¿Cerrar sesión?") },
            text = {
                Column {
                    Text("Tendrás que volver a iniciar sesión para acceder a LEXA.")
                    if (!signOutError.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(signOutError, color = Color(0xFFFCA5A5), fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onSignOut) {
                    Text("Cerrar sesión", color = LexaAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirmation = false }) {
                    Text("Cancelar", color = LexaMuted)
                }
            }
        )
    }
}

@Composable
private fun SettingsRow(icon: ImageVector, title: String, description: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(Color(0x66232D3A))
            .padding(horizontal = 14.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = LexaAccent, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = LexaText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(description, color = LexaMuted, fontSize = 11.sp)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = LexaMuted, modifier = Modifier.size(18.dp))
    }
    Spacer(Modifier.height(7.dp))
}
