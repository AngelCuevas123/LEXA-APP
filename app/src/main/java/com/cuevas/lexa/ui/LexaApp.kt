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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
fun LexaApp() {
    var selected by rememberSaveable { mutableStateOf(LexaDestination.Home.name) }
    val destination = LexaDestination.valueOf(selected)

    Scaffold(
        containerColor = LexaBackground,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            FloatingNavigationBar(
                selected = destination,
                onSelect = { selected = it.name }
            )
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
                    (fadeIn(tween(220)) + slideInHorizontally(
                        animationSpec = tween(260),
                        initialOffsetX = { it / 18 }
                    )) togetherWith (fadeOut(tween(140)) + slideOutHorizontally(
                        animationSpec = tween(180),
                        targetOffsetX = { -it / 24 }
                    ))
                },
                label = "lexa_screen_transition"
            ) { screen ->
                when (screen) {
                    LexaDestination.Home -> HomeScreen(
                        onOpenCases = { selected = LexaDestination.Cases.name },
                        onOpenEvidence = { selected = LexaDestination.Evidence.name },
                        onOpenAgenda = { selected = LexaDestination.Agenda.name }
                    )
                    LexaDestination.Cases -> ModuleScreen(
                        title = "Expedientes",
                        subtitle = "Organiza tus asuntos y mantén la información de cada cliente en un solo lugar.",
                        icon = Icons.Filled.FolderOpen,
                        action = "Nuevo expediente",
                        emptyTitle = "Aún no hay expedientes",
                        emptyDescription = "Cuando registres un asunto, aparecerá aquí."
                    )
                    LexaDestination.Evidence -> ModuleScreen(
                        title = "Evidencias",
                        subtitle = "Documenta archivos, fotografías y registros asociados a tus asuntos.",
                        icon = Icons.Filled.CameraAlt,
                        action = "Registrar evidencia",
                        emptyTitle = "Tu archivo está vacío",
                        emptyDescription = "Las evidencias que captures o importes se organizarán aquí."
                    )
                    LexaDestination.Agenda -> ModuleScreen(
                        title = "Agenda",
                        subtitle = "Ten presentes tus citas, audiencias y fechas importantes.",
                        icon = Icons.Filled.CalendarMonth,
                        action = "Nueva actividad",
                        emptyTitle = "No tienes actividades",
                        emptyDescription = "Tus próximos compromisos aparecerán en esta sección."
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
            color = Color(0xFF202A38),
            border = BorderStroke(1.dp, Color(0xFF344154)),
            shadowElevation = 14.dp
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
                            rotation.animateTo(0f, animationSpec = spring(dampingRatio = 0.42f, stiffness = 420f))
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
                            .background(if (isSelected) Color(0xFF38243A) else Color.Transparent)
                            .animateContentSize(animationSpec = spring(stiffness = 500f))
                            .padding(horizontal = if (isSelected) 15.dp else 13.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = null,
                            tint = itemColor,
                            modifier = Modifier
                                .size(22.dp)
                                .scale(scale)
                                .rotate(rotation.value)
                        )
                        if (isSelected) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = destination.label,
                                color = LexaText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    onOpenCases: () -> Unit,
    onOpenEvidence: () -> Unit,
    onOpenAgenda: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp)
            .padding(top = 22.dp, bottom = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "LEXA",
                    color = LexaAccent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp
                )
                Text(
                    "Tu espacio jurídico",
                    color = LexaText,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Surface(
                shape = CircleShape,
                color = LexaSurface,
                border = BorderStroke(1.dp, LexaBorder),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.NotificationsNone,
                        contentDescription = "Notificaciones",
                        tint = LexaText,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(28.dp))
        Text("Hola 👋", color = LexaMuted, fontSize = 14.sp)
        Text(
            "¿Qué vamos a resolver hoy?",
            color = LexaText,
            fontSize = 21.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(18.dp))

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = LexaSurface,
            border = BorderStroke(1.dp, LexaBorder)
        ) {
            Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("RESUMEN GENERAL", color = LexaMuted, fontSize = 10.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text("Tu actividad", color = LexaText, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Surface(shape = CircleShape, color = Color(0xFF38243A)) {
                        Icon(Icons.Filled.FolderOpen, null, tint = LexaAccent, modifier = Modifier.padding(10.dp).size(20.dp))
                    }
                }
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SummaryMetric("Expedientes", "0", Modifier.weight(1f))
                    SummaryMetric("Pendientes", "0", Modifier.weight(1f))
                    SummaryMetric("Evidencias", "0", Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Tus registros aparecerán aquí conforme uses LEXA.",
                    color = LexaMuted,
                    fontSize = 11.sp
                )
            }
        }

        Spacer(Modifier.height(28.dp))
        SectionHeading("Accesos rápidos", "Ir a una sección")
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickAction(
                title = "Expedientes",
                detail = "Casos y clientes",
                icon = Icons.Filled.FolderOpen,
                modifier = Modifier.weight(1f),
                onClick = onOpenCases
            )
            QuickAction(
                title = "Evidencias",
                detail = "Archivos y fotos",
                icon = Icons.Filled.CameraAlt,
                modifier = Modifier.weight(1f),
                onClick = onOpenEvidence
            )
        }
        Spacer(Modifier.height(12.dp))
        QuickAction(
            title = "Agenda",
            detail = "Citas y fechas importantes",
            icon = Icons.Filled.CalendarMonth,
            modifier = Modifier.fillMaxWidth(),
            onClick = onOpenAgenda,
            horizontal = true
        )

        Spacer(Modifier.height(28.dp))
        SectionHeading("Próximamente", "Tu siguiente actividad")
        Spacer(Modifier.height(14.dp))
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = LexaSurface,
            border = BorderStroke(1.dp, LexaBorder)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(14.dp), color = LexaSurfaceSecondary) {
                    Icon(Icons.Filled.CalendarMonth, null, tint = LexaMuted, modifier = Modifier.padding(12.dp).size(22.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Sin actividades programadas", color = LexaText, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Spacer(Modifier.height(3.dp))
                    Text("Cuando agregues una actividad, la verás aquí.", color = LexaMuted, fontSize = 12.sp)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun SummaryMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(value, color = LexaText, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text(label, color = LexaMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SectionHeading(title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(title, color = LexaText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text(subtitle, color = LexaMuted, fontSize = 11.sp)
    }
}

@Composable
private fun QuickAction(
    title: String,
    detail: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    horizontal: Boolean = false
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = LexaSurface,
        border = BorderStroke(1.dp, LexaBorder)
    ) {
        if (horizontal) {
            Row(
                modifier = Modifier.padding(17.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionIcon(icon)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, color = LexaText, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text(detail, color = LexaMuted, fontSize = 11.sp)
                }
                Icon(Icons.Filled.ChevronRight, null, tint = LexaMuted)
            }
        } else {
            Column(Modifier.padding(16.dp)) {
                ActionIcon(icon)
                Spacer(Modifier.height(17.dp))
                Text(title, color = LexaText, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Spacer(Modifier.height(3.dp))
                Text(detail, color = LexaMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun ActionIcon(icon: ImageVector) {
    Surface(shape = RoundedCornerShape(13.dp), color = Color(0xFF38243A)) {
        Icon(icon, null, tint = LexaAccent, modifier = Modifier.padding(11.dp).size(21.dp))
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
            .padding(horizontal = 22.dp)
            .padding(top = 28.dp, bottom = 20.dp)
    ) {
        Text("LEXA / ESPACIO DE TRABAJO", color = LexaAccent, fontSize = 10.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(9.dp))
        Text(title, color = LexaText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        Text(subtitle, color = LexaMuted, fontSize = 13.sp, lineHeight = 19.sp)
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { },
            enabled = false,
            shape = RoundedCornerShape(15.dp),
            colors = ButtonDefaults.buttonColors(containerColor = LexaAccent, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            Icon(Icons.Filled.Add, null)
            Spacer(Modifier.width(8.dp))
            Text("$action · Próximamente", fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(28.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = LexaSurface,
            border = BorderStroke(1.dp, LexaBorder)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(shape = CircleShape, color = LexaSurfaceSecondary) {
                    Icon(icon, null, tint = LexaAccent, modifier = Modifier.padding(19.dp).size(30.dp))
                }
                Spacer(Modifier.height(18.dp))
                Text(emptyTitle, color = LexaText, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(7.dp))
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
            .padding(horizontal = 22.dp)
            .padding(top = 28.dp, bottom = 20.dp)
    ) {
        Text("LEXA / PERSONALIZACIÓN", color = LexaAccent, fontSize = 10.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(9.dp))
        Text("Ajustes", color = LexaText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Configura tu espacio de trabajo y seguridad.", color = LexaMuted, fontSize = 13.sp)
        Spacer(Modifier.height(25.dp))
        Text("PREFERENCIAS", color = LexaMuted, fontSize = 10.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        SettingsRow(Icons.Filled.Lock, "Privacidad y seguridad", "Bloqueo biométrico y protección")
        SettingsRow(Icons.Filled.NotificationsNone, "Notificaciones", "Recordatorios y avisos")
        SettingsRow(Icons.Filled.Settings, "Apariencia", "Interfaz y preferencias visuales")
        Spacer(Modifier.height(24.dp))
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = LexaSurface,
            border = BorderStroke(1.dp, LexaBorder)
        ) {
            Column(Modifier.padding(18.dp)) {
                Text("LEXA", color = LexaAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Spacer(Modifier.height(5.dp))
                Text("Versión 1.0.0 · Construyendo tu espacio jurídico.", color = LexaMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun SettingsRow(icon: ImageVector, title: String, description: String) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(bottom = 9.dp),
        shape = RoundedCornerShape(17.dp),
        color = LexaSurface,
        border = BorderStroke(1.dp, LexaBorder)
    ) {
        Row(
            modifier = Modifier.padding(15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = LexaAccent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = LexaText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(description, color = LexaMuted, fontSize = 11.sp)
            }
            Icon(Icons.Filled.ChevronRight, null, tint = LexaMuted)
        }
    }
}
