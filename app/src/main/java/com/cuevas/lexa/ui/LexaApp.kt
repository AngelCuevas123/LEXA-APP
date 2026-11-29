package com.cuevas.lexa.ui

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
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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

private enum class LexaDestination(val label: String, val icon: ImageVector) {
    Home("Inicio", Icons.Filled.Home),
    Cases("Expedientes", Icons.Filled.FolderOpen),
    Evidence("Evidencias", Icons.Filled.CameraAlt),
    Agenda("Agenda", Icons.Filled.CalendarMonth),
    Settings("Ajustes", Icons.Filled.Settings)
}

@Composable
fun LexaApp(displayName: String = "Usuario") {
    var selected by rememberSaveable { mutableStateOf(LexaDestination.Home.name) }
    val destination = LexaDestination.valueOf(selected)

    Scaffold(
        containerColor = LexaBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            FloatingNavigationBar(selected = destination, onSelect = { selected = it.name })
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
                        onOpenCases = { selected = LexaDestination.Cases.name },
                        onOpenEvidence = { selected = LexaDestination.Evidence.name },
                        onOpenAgenda = { selected = LexaDestination.Agenda.name }
                    )
                    LexaDestination.Cases -> ModuleScreen(
                        title = "Expedientes",
                        subtitle = "Clientes, asuntos y seguimiento en un solo espacio.",
                        icon = Icons.Filled.FolderOpen,
                        action = "Nuevo expediente",
                        emptyTitle = "Todavía no hay expedientes",
                        emptyDescription = "Los asuntos que registres aparecerán aquí."
                    )
                    LexaDestination.Evidence -> ModuleScreen(
                        title = "Evidencias",
                        subtitle = "Documentos y registros vinculados a tus expedientes.",
                        icon = Icons.Filled.CameraAlt,
                        action = "Agregar evidencia",
                        emptyTitle = "Sin evidencias",
                        emptyDescription = "Los archivos que incorpores se organizarán en esta sección."
                    )
                    LexaDestination.Agenda -> ModuleScreen(
                        title = "Agenda",
                        subtitle = "Audiencias, citas y fechas que requieren tu atención.",
                        icon = Icons.Filled.CalendarMonth,
                        action = "Nueva actividad",
                        emptyTitle = "Agenda despejada",
                        emptyDescription = "Tus próximos compromisos aparecerán aquí."
                    )
                    LexaDestination.Settings -> SettingsScreen()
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
            .padding(top = 22.dp, bottom = 28.dp)
    ) {
        // Brand bar: independent from the greeting so it stays balanced.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 3.dp, height = 25.dp)
                        .clip(CircleShape)
                        .background(LexaAccent)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "LEXA",
                    color = LexaText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.2.sp
                )
                Spacer(Modifier.width(11.dp))
                Box(Modifier.width(1.dp).height(17.dp).background(LexaBorder))
                Spacer(Modifier.width(10.dp))
                Text(
                    "ESPACIO JURÍDICO",
                    color = LexaMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.1.sp,
                    maxLines = 1
                )
            }
            Surface(
                shape = CircleShape,
                color = Color(0x662B3544),
                border = BorderStroke(1.dp, Color(0x553E4A5C)),
                modifier = Modifier.size(43.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.NotificationsNone,
                        contentDescription = "Notificaciones",
                        tint = LexaText,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(38.dp))
        Text(
            "BIENVENIDO DE NUEVO",
            color = LexaAccent,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.8.sp
        )
        Spacer(Modifier.height(9.dp))
        Text(
            "Hola,",
            color = LexaMuted,
            fontSize = 17.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            displayName,
            color = LexaText,
            fontSize = 31.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(5.dp))
        Text(
            "Este es tu espacio de trabajo.",
            color = LexaMuted,
            fontSize = 13.sp
        )

        Spacer(Modifier.height(36.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "VISTA GENERAL",
                color = LexaMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.7.sp,
                modifier = Modifier.weight(1f)
            )
            Text("RESUMEN", color = LexaMuted.copy(alpha = 0.7f), fontSize = 9.sp, letterSpacing = 1.sp)
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Metric("00", "Expedientes", Modifier.weight(1f))
            Box(Modifier.width(1.dp).height(35.dp).background(LexaBorder))
            Metric("00", "Pendientes", Modifier.weight(1f).padding(start = 17.dp))
            Box(Modifier.width(1.dp).height(35.dp).background(LexaBorder))
            Metric("00", "Archivos", Modifier.weight(1f).padding(start = 17.dp))
        }
        Spacer(Modifier.height(13.dp))
        Text("Tu actividad reciente aparecerá en este resumen.", color = LexaMuted, fontSize = 11.sp)
        Spacer(Modifier.height(27.dp))
        Hairline()
        Spacer(Modifier.height(25.dp))

        Column {
            Text("Accesos", color = LexaText, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(3.dp))
            Text("Entra directamente a tus herramientas.", color = LexaMuted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(14.dp))
        WorkspaceLink(Icons.Filled.FolderOpen, "Expedientes", "Clientes y asuntos", onOpenCases)
        WorkspaceLink(Icons.Filled.CameraAlt, "Evidencias", "Documentos y registros", onOpenEvidence)
        WorkspaceLink(Icons.Filled.CalendarMonth, "Agenda", "Citas y fechas importantes", onOpenAgenda)

        Spacer(Modifier.height(14.dp))
        Hairline()
        Spacer(Modifier.height(24.dp))
        Text(
            "PRÓXIMO COMPROMISO",
            color = LexaMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp
        )
        Spacer(Modifier.height(12.dp))
        Text("Sin actividades próximas", color = LexaText, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(4.dp))
        Text(
            "Cuando registres una cita o audiencia, aparecerá en este espacio.",
            color = LexaMuted,
            fontSize = 12.sp,
            lineHeight = 18.sp
        )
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
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .background(Color(0x66232D3A))
            .padding(horizontal = 14.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = LexaAccent, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = LexaText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(detail, color = LexaMuted, fontSize = 11.sp)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = LexaMuted, modifier = Modifier.size(18.dp))
    }
    Spacer(Modifier.height(7.dp))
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
private fun SettingsScreen() {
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
