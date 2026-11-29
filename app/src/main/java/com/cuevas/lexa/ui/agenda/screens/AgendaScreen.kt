package com.cuevas.lexa.ui.agenda.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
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
import androidx.core.content.ContextCompat
import com.cuevas.lexa.data.notifications.AgendaNotifications
import com.cuevas.lexa.ui.components.ProcessOverlay
import com.cuevas.lexa.data.remote.AgendaRemoteDataSource
import com.cuevas.lexa.data.remote.CasesRemoteDataSource
import com.cuevas.lexa.data.remote.model.AgendaRecord
import com.cuevas.lexa.data.remote.model.CaseRecord
import com.cuevas.lexa.data.remote.model.NewAgendaItem
import com.cuevas.lexa.ui.theme.LexaAccent
import com.cuevas.lexa.ui.theme.LexaBackground
import com.cuevas.lexa.ui.theme.LexaBorder
import com.cuevas.lexa.ui.theme.LexaMuted
import com.cuevas.lexa.ui.theme.LexaSuccess
import com.cuevas.lexa.ui.theme.LexaSurface
import com.cuevas.lexa.ui.theme.LexaSurfaceSecondary
import com.cuevas.lexa.ui.theme.LexaText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val agendaDateFormatter = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM · HH:mm", Locale("es", "MX"))
private val agendaShortDateFormatter = DateTimeFormatter.ofPattern("EEE d MMM · HH:mm", Locale("es", "MX"))

@Composable
fun AgendaScreen(ownerId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val agendaSource = remember { AgendaRemoteDataSource() }
    val casesSource = remember { CasesRemoteDataSource() }

    var agendaItems by remember { mutableStateOf<List<AgendaRecord>>(emptyList()) }
    var cases by remember { mutableStateOf<List<CaseRecord>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var busyEventId by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var deletingItem by remember { mutableStateOf<AgendaRecord?>(null) }
    var selectedFilter by rememberSaveable { mutableStateOf("Próximos") }
    var notificationsAllowed by remember { mutableStateOf(hasNotificationPermission(context)) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsAllowed = granted
        if (granted) {
            agendaItems.filterNot { it.isCompleted }.forEach { item ->
                AgendaNotifications.schedule(
                    context = context,
                    eventId = item.id,
                    title = item.title,
                    caseTitle = cases.firstOrNull { it.id == item.caseId }?.title,
                    dueAt = item.dueAt,
                    reminderAt = item.reminderAt
                )
            }
            infoMessage = "Notificaciones activadas para tus próximos recordatorios."
        } else {
            infoMessage = "Puedes usar Agenda, pero Android no permitirá mostrar avisos hasta que habilites las notificaciones."
        }
    }

    LaunchedEffect(ownerId) {
        isLoading = true
        AgendaNotifications.createChannel(context)
        val caseResult = runCatching {
            withTimeout(20_000) { withContext(Dispatchers.IO) { casesSource.getCases() } }
        }
        caseResult.onSuccess { cases = it }
            .onFailure { errorMessage = "No se pudieron cargar los expedientes: ${it.message ?: "Error de conexión"}" }

        val agendaResult = runCatching {
            withTimeout(20_000) { withContext(Dispatchers.IO) { agendaSource.getAgendaItems() } }
        }
        agendaResult.onSuccess { loaded ->
            agendaItems = loaded.sortedBy { it.dueAt }
            if (hasNotificationPermission(context)) {
                loaded.filterNot { it.isCompleted }.forEach { item ->
                    AgendaNotifications.schedule(
                        context = context,
                        eventId = item.id,
                        title = item.title,
                        caseTitle = cases.firstOrNull { it.id == item.caseId }?.title,
                        dueAt = item.dueAt,
                        reminderAt = item.reminderAt
                    )
                }
            }
        }.onFailure {
            errorMessage = "No se pudo cargar la agenda: ${it.message ?: "Error de conexión"}"
        }
        isLoading = false
    }

    val today = LocalDate.now()
    val filteredItems = agendaItems.filter { item ->
        when (selectedFilter) {
            "Completados" -> item.isCompleted
            "Todos" -> true
            else -> !item.isCompleted
        }
    }.sortedBy { it.dueAt }

    Column(
        modifier = Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(LexaBackground)
            .padding(horizontal = 24.dp)
            .padding(top = 30.dp, bottom = 28.dp)
    ) {
        Text("LEXA", color = LexaAccent, fontSize = 11.sp, letterSpacing = 2.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(9.dp))
        Text("Agenda", color = LexaText, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(7.dp))
        Text("Audiencias, citas y pendientes importantes de tus expedientes.", color = LexaMuted, fontSize = 13.sp)
        Spacer(Modifier.height(20.dp))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsAllowed) {
            Surface(
                color = LexaSurface,
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, LexaBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = LexaAccent)
                    Spacer(Modifier.size(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Activa tus recordatorios", color = LexaText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("Permite las notificaciones para recibir avisos de tus pendientes.", color = LexaMuted, fontSize = 10.sp)
                    }
                    TextButton(onClick = { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                        Text("Activar", color = LexaAccent, fontSize = 11.sp)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        Button(
            onClick = {
                errorMessage = null
                infoMessage = null
                showCreateDialog = true
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = LexaAccent, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text("Nuevo pendiente", fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("Próximos", "Completados", "Todos").forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter, fontSize = 11.sp) }
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        when {
            isLoading -> Box(Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LexaAccent, strokeWidth = 2.dp)
            }
            filteredItems.isEmpty() -> {
                Surface(
                    color = LexaSurface.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = LexaAccent, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.height(12.dp))
                        Text(
                            when (selectedFilter) {
                                "Completados" -> "Todavía no completas pendientes"
                                "Todos" -> "Tu agenda está despejada"
                                else -> "No tienes pendientes próximos"
                            },
                            color = LexaText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Agrega una audiencia, cita o tarea y LEXA te ayudará a recordarla.", color = LexaMuted, fontSize = 11.sp)
                    }
                }
            }
            else -> {
                Text("${filteredItems.size} ACTIVIDAD(ES)", color = LexaMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Spacer(Modifier.height(10.dp))
                filteredItems.forEach { item ->
                    AgendaItemCard(
                        item = item,
                        caseTitle = cases.firstOrNull { it.id == item.caseId }?.title,
                        busy = busyEventId == item.id,
                        onToggleComplete = {
                            scope.launch {
                                busyEventId = item.id
                                errorMessage = null
                                runCatching {
                                    withContext(Dispatchers.IO) { agendaSource.setCompleted(item.id, !item.isCompleted) }
                                }.onSuccess {
                                    agendaItems = agendaItems.map { current ->
                                        if (current.id == item.id) current.copy(isCompleted = !item.isCompleted) else current
                                    }
                                    if (!item.isCompleted) AgendaNotifications.cancel(context, item.id)
                                    else AgendaNotifications.schedule(
                                        context, item.id, item.title,
                                        cases.firstOrNull { it.id == item.caseId }?.title,
                                        item.dueAt, item.reminderAt
                                    )
                                }.onFailure {
                                    errorMessage = "No se pudo actualizar el pendiente: ${it.message ?: "Error de conexión"}"
                                }
                                busyEventId = null
                            }
                        },
                        onDelete = { deletingItem = item }
                    )
                    Spacer(Modifier.height(9.dp))
                }
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(errorMessage.orEmpty(), color = Color(0xFFFCA5A5), fontSize = 11.sp)
        }
        if (!infoMessage.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(infoMessage.orEmpty(), color = LexaSuccess, fontSize = 11.sp)
        }
    }

    if (showCreateDialog) {
        CreateAgendaDialog(
            cases = cases,
            isSaving = isSaving,
            onDismiss = { if (!isSaving) showCreateDialog = false },
            onSave = { title, description, caseId, dueAt, reminderMinutes ->
                scope.launch {
                    isSaving = true
                    errorMessage = null
                    val reminderAt = if (reminderMinutes >= 0) {
                        dueAt.minusSeconds(reminderMinutes.toLong() * 60L).toString()
                    } else null
                    runCatching {
                        withTimeout(30_000) {
                            withContext(Dispatchers.IO) {
                                agendaSource.createAgendaItem(
                                    NewAgendaItem(
                                        ownerId = ownerId,
                                        caseId = caseId,
                                        title = title,
                                        description = description.ifBlank { null },
                                        dueAt = dueAt.toString(),
                                        reminderAt = reminderAt
                                    )
                                )
                            }
                        }
                    }.onSuccess { saved ->
                        agendaItems = (agendaItems + saved).sortedBy { it.dueAt }
                        val selectedCaseTitle = cases.firstOrNull { it.id == saved.caseId }?.title
                        if (notificationsAllowed || hasNotificationPermission(context)) {
                            AgendaNotifications.schedule(context, saved.id, saved.title, selectedCaseTitle, saved.dueAt, saved.reminderAt)
                            infoMessage = if (saved.reminderAt == null) "Pendiente guardado sin recordatorio." else "Pendiente guardado y recordatorio programado."
                        } else {
                            infoMessage = "Pendiente guardado. Activa las notificaciones para recibir el recordatorio."
                        }
                        showCreateDialog = false
                    }.onFailure {
                        errorMessage = "No se pudo guardar el pendiente: ${it.message ?: "Error de conexión"}"
                    }
                    isSaving = false
                }
            }
        )
    }

    deletingItem?.let { item ->
        AlertDialog(
            onDismissRequest = { deletingItem = null },
            title = { Text("Eliminar pendiente") },
            text = { Text("Se eliminará «${item.title}» de tu agenda.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        deletingItem = null
                        busyEventId = item.id
                        runCatching { withContext(Dispatchers.IO) { agendaSource.deleteAgendaItem(item.id) } }
                            .onSuccess {
                                agendaItems = agendaItems.filterNot { it.id == item.id }
                                AgendaNotifications.cancel(context, item.id)
                            }
                            .onFailure { errorMessage = "No se pudo eliminar el pendiente: ${it.message ?: "Error de conexión"}" }
                        busyEventId = null
                    }
                }) { Text("Eliminar", color = Color(0xFFFCA5A5)) }
            },
            dismissButton = { TextButton(onClick = { deletingItem = null }) { Text("Cancelar", color = LexaMuted) } }
        )
    }
}

    if (isSaving) ProcessOverlay("Guardando pendiente…")

@Composable
private fun AgendaItemCard(
    item: AgendaRecord,
    caseTitle: String?,
    busy: Boolean,
    onToggleComplete: () -> Unit,
    onDelete: () -> Unit
) {
    val due = runCatching { Instant.parse(item.dueAt).atZone(ZoneId.systemDefault()) }.getOrNull()
    val localDate = due?.toLocalDate()
    val today = LocalDate.now()
    val dayLabel = when {
        localDate == null -> "FECHA"
        item.isCompleted -> "COMPLETADO"
        localDate.isBefore(today) -> "VENCIDO"
        localDate == today -> "HOY"
        localDate == today.plusDays(1) -> "MAÑANA"
        else -> due?.format(agendaShortDateFormatter)?.uppercase(Locale("es", "MX")) ?: "FECHA"
    }
    Surface(
        color = LexaSurface.copy(alpha = if (item.isCompleted) 0.48f else 0.88f),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, LexaBorder.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = if (item.isCompleted) LexaSuccess.copy(alpha = 0.15f) else LexaAccent.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(dayLabel, color = if (item.isCompleted) LexaSuccess else LexaAccent, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDelete, enabled = !busy, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Eliminar pendiente", tint = LexaMuted, modifier = Modifier.size(18.dp))
                }
            }
            Text(
                item.title,
                color = if (item.isCompleted) LexaMuted else LexaText,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(5.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Schedule, contentDescription = null, tint = LexaMuted, modifier = Modifier.size(14.dp))
                Spacer(Modifier.size(5.dp))
                Text(due?.format(agendaDateFormatter)?.replaceFirstChar { it.titlecase(Locale("es", "MX")) } ?: "Fecha no disponible", color = LexaMuted, fontSize = 10.sp)
            }
            if (!caseTitle.isNullOrBlank()) {
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = LexaMuted, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.size(5.dp))
                    Text(caseTitle, color = LexaMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (!item.description.isNullOrBlank()) {
                Spacer(Modifier.height(7.dp))
                Text(item.description, color = LexaMuted, fontSize = 11.sp)
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onToggleComplete,
                enabled = !busy,
                shape = RoundedCornerShape(10.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 5.dp)
            ) {
                if (busy) CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                else Icon(if (item.isCompleted) Icons.Filled.Alarm else Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.size(6.dp))
                Text(if (item.isCompleted) "Reabrir pendiente" else "Marcar como completado", fontSize = 10.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateAgendaDialog(
    cases: List<CaseRecord>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String?, Instant, Int) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var selectedCaseId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedDate by rememberSaveable { mutableStateOf(LocalDate.now().plusDays(1).toString()) }
    var selectedTime by rememberSaveable { mutableStateOf("09:00") }
    var reminderMinutes by rememberSaveable { mutableStateOf(1440) }
    var showCaseMenu by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val selectedCase = cases.firstOrNull { it.id == selectedCaseId }
    val date = LocalDate.parse(selectedDate)
    val localDue = LocalDateTime.of(date, java.time.LocalTime.parse(selectedTime))
    val dueAt = localDue.atZone(ZoneId.systemDefault()).toInstant()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo pendiente", color = LexaText, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("¿Qué tienes pendiente?") },
                    placeholder = { Text("Ej. Preparar audiencia") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Notas (opcional)") },
                    placeholder = { Text("Sala, documentos o detalles importantes") },
                    minLines = 2,
                    maxLines = 3
                )
                Box {
                    OutlinedButton(onClick = { showCaseMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.size(7.dp))
                        Text(
                            selectedCase?.let { it.caseNumber?.takeIf { number -> number.isNotBlank() }?.let { number -> "$number · ${it.title}" } ?: it.title }
                                ?: "Vincular a un expediente (opcional)",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(expanded = showCaseMenu, onDismissRequest = { showCaseMenu = false }) {
                        DropdownMenuItem(text = { Text("Sin expediente") }, onClick = { selectedCaseId = null; showCaseMenu = false })
                        cases.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                onClick = { selectedCaseId = item.id; showCaseMenu = false }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showDatePicker = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(5.dp))
                        Text(date.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale("es", "MX"))), fontSize = 11.sp)
                    }
                    OutlinedButton(onClick = { showTimePicker = true }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(5.dp))
                        Text(selectedTime, fontSize = 11.sp)
                    }
                }
                Text("Recordatorio", color = LexaMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    listOf(
                        "Un día antes" to 1440,
                        "Una hora antes" to 60,
                        "15 minutos antes" to 15,
                        "A la hora del evento" to 0,
                        "Sin recordatorio" to -1
                    ).forEach { (label, minutes) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { reminderMinutes = minutes },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            androidx.compose.material3.RadioButton(
                                selected = reminderMinutes == minutes,
                                onClick = { reminderMinutes = minutes }
                            )
                            Text(label, color = LexaText, fontSize = 12.sp)
                        }
                    }
                }
                if (dueAt.isBefore(Instant.now())) {
                    Text("Selecciona una fecha y hora futura.", color = Color(0xFFFCA5A5), fontSize = 11.sp)
                }
                if (!validationError.isNullOrBlank()) {
                    Text(validationError.orEmpty(), color = Color(0xFFFCA5A5), fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSaving,
                onClick = {
                    if (title.trim().length < 3) {
                        validationError = "Escribe un nombre de al menos 3 caracteres."
                    } else if (!dueAt.isAfter(Instant.now())) {
                        validationError = "La fecha y hora deben estar en el futuro."
                    } else {
                        onSave(title.trim(), description.trim(), selectedCaseId, dueAt, reminderMinutes)
                    }
                }
            ) {
                if (isSaving) CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                else Text("Guardar", color = LexaAccent)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !isSaving) { Text("Cancelar", color = LexaMuted) } },
        containerColor = LexaSurface,
        titleContentColor = LexaText,
        textContentColor = LexaMuted
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : androidx.compose.material3.SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val candidate = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    return !candidate.isBefore(LocalDate.now())
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        selectedDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    }
                    showDatePicker = false
                }) { Text("Aceptar", color = LexaAccent) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("Cancelar", color = LexaMuted) } }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val parts = selectedTime.split(":")
        val timeState = rememberTimePickerState(
            initialHour = parts[0].toInt(),
            initialMinute = parts[1].toInt(),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Hora del pendiente", color = LexaText) },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    selectedTime = "%02d:%02d".format(timeState.hour, timeState.minute)
                    showTimePicker = false
                }) { Text("Aceptar", color = LexaAccent) }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("Cancelar", color = LexaMuted) } },
            containerColor = LexaSurface
        )
    }
}

private fun hasNotificationPermission(context: android.content.Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
