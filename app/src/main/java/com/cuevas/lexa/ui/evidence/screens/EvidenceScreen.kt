package com.cuevas.lexa.ui.evidence.screens

import android.Manifest
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import java.io.File
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.Dialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.cuevas.lexa.ui.components.ProcessOverlay
import com.cuevas.lexa.data.remote.CasesRemoteDataSource
import com.cuevas.lexa.data.remote.EvidenceRemoteDataSource
import com.cuevas.lexa.data.remote.model.CaseRecord
import com.cuevas.lexa.data.remote.model.EvidenceRecord
import com.cuevas.lexa.data.remote.model.NewEvidence
import com.cuevas.lexa.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.security.MessageDigest
import java.time.Instant
import java.util.UUID

private data class CaptureLocation(val latitude: Double, val longitude: Double)

@Composable
fun EvidenceScreen(
    ownerId: String,
    pendingDocumentUri: Uri?,
    pendingCaptureUri: Uri?,
    onPickDocument: () -> Unit,
    onTakePhoto: (Uri) -> Unit,
    onDocumentHandled: () -> Unit,
    onCaptureHandled: () -> Unit
) {
    val context = LocalContext.current
    val activityScope = remember(context) { context.findComponentActivity()?.lifecycleScope }
    val evidenceSource = remember { EvidenceRemoteDataSource() }
    val casesSource = remember { CasesRemoteDataSource() }
    // Los datos del formulario deben sobrevivir al retorno desde Cámara/Archivos,
    // ya que Android puede recrear la Activity mientras otra app está abierta.
    var cases by remember { mutableStateOf<List<CaseRecord>>(emptyList()) }
    // La selección del expediente se guarda fuera del estado de Compose para
    // sobrevivir incluso si Android destruye el proceso al abrir Cámara o Archivos.
    val selectionPreferences = remember(ownerId) {
        context.getSharedPreferences("lexa_evidence_form", Context.MODE_PRIVATE)
    }
    var selectedCaseId by remember(ownerId) {
        mutableStateOf(selectionPreferences.getString("selected_case_$ownerId", null))
    }
    val selectedCase = cases.firstOrNull { it.id == selectedCaseId }
    var evidenceItems by remember { mutableStateOf<List<EvidenceRecord>>(emptyList()) }
    var selectedUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var selectedName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedMime by rememberSaveable { mutableStateOf<String?>(null) }
    var notes by rememberSaveable { mutableStateOf("") }
    var locationLatitude by rememberSaveable { mutableStateOf<Double?>(null) }
    var locationLongitude by rememberSaveable { mutableStateOf<Double?>(null) }
    val location = if (locationLatitude != null && locationLongitude != null)
        CaptureLocation(locationLatitude!!, locationLongitude!!) else null
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var preparingFile by remember { mutableStateOf(false) }
    var savingStage by remember { mutableStateOf("Preparando archivo…") }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var successMessage by rememberSaveable { mutableStateOf<String?>(null) }
    var showImagePreview by rememberSaveable { mutableStateOf(false) }
    var savedImagePreviewUri by remember { mutableStateOf<Uri?>(null) }
    var savedImagePreviewName by remember { mutableStateOf<String?>(null) }
    var openingEvidenceId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(pendingDocumentUri) {
        val uri = pendingDocumentUri ?: return@LaunchedEffect
        preparingFile = true
        selectedUri = null
        selectedName = null
        selectedMime = null
        errorMessage = null
        successMessage = null
        try {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val prepared = withContext(Dispatchers.IO) {
                val name = queryDisplayName(context, uri)
                    ?.takeIf { it.isNotBlank() }
                    ?: "archivo_${System.currentTimeMillis()}"
                val rawMime = context.contentResolver.getType(uri)
                    ?.substringBefore(';')
                    ?.trim()
                    ?.lowercase()
                val mime = rawMime ?: mimeFromFileName(name)
                require(mime in listOf("image/jpeg", "image/png", "image/webp", "application/pdf")) {
                    "Formato no admitido (${mime ?: "desconocido"}). Usa JPG, PNG, WEBP o PDF."
                }
                val localUri = copyEvidenceToPrivateStorage(context, uri, name)
                Triple(localUri, name, mime)
            }
            selectedUri = prepared.first
            selectedName = prepared.second
            selectedMime = prepared.third
            successMessage = "Archivo preparado. Toca la vista previa para revisarlo antes de subirlo."
        } catch (error: Exception) {
            errorMessage = error.message ?: "No se pudo preparar el archivo seleccionado."
        } finally {
            preparingFile = false
            onDocumentHandled()
        }
    }
    LaunchedEffect(pendingCaptureUri) {
        val uri = pendingCaptureUri ?: return@LaunchedEffect
        selectedUri = uri
        selectedName = uri.lastPathSegment?.substringAfterLast('/')
            ?.takeIf { it.isNotBlank() }
            ?: "captura_lexa_${System.currentTimeMillis()}.jpg"
        selectedMime = "image/jpeg"
        errorMessage = null
        successMessage = "Fotografía lista para revisar. Pulsa Guardar evidencia para subirla."
        onCaptureHandled()
    }

    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            readLastLocation(context).also { latest ->
                locationLatitude = latest?.latitude
                locationLongitude = latest?.longitude
            }
            if (locationLatitude == null || locationLongitude == null) errorMessage = "No hay una ubicación reciente disponible."
        } else errorMessage = "Permiso denegado. Puedes guardar la evidencia sin GPS."
    }

    LaunchedEffect(ownerId) {
        loading = true

        // Carga los expedientes de forma independiente: un fallo al consultar
        // las evidencias no debe dejar bloqueado el formulario ni el registro.
        runCatching {
            withTimeout(15_000) {
                withContext(Dispatchers.IO) { casesSource.getCases() }
            }
        }.onSuccess { cases = it }
            .onFailure {
                errorMessage = "No se pudieron cargar los expedientes: ${it.message ?: "Error de conexión"}"
            }

        // El indicador de REGISTRO corresponde únicamente a esta consulta.
        // Siempre se apaga, incluso si Supabase no responde.
        loading = false
        runCatching {
            withTimeout(15_000) {
                withContext(Dispatchers.IO) { evidenceSource.getEvidence() }
            }
        }.onSuccess { evidenceItems = it }
            .onFailure {
                errorMessage = "No se pudo consultar el registro de evidencias: ${it.message ?: "Tiempo de espera agotado"}"
            }
    }

    if (showImagePreview && selectedUri != null) {
        Dialog(onDismissRequest = { showImagePreview = false }) {
            Surface(color = LexaSurface, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("VISTA AMPLIADA", color = LexaText, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        IconButton(onClick = { showImagePreview = false }) {
                            Icon(Icons.Filled.Close, contentDescription = "Cerrar vista previa", tint = LexaMuted)
                        }
                    }
                    AsyncImage(
                        model = selectedUri,
                        contentDescription = "Imagen ampliada",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp)
                    )
                    Text(selectedName.orEmpty(), color = LexaMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
    }

    savedImagePreviewUri?.let { imageUri ->
        Dialog(onDismissRequest = {
            savedImagePreviewUri = null
            savedImagePreviewName = null
        }) {
            Surface(
                color = LexaSurface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "EVIDENCIA GUARDADA",
                            color = LexaText,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            savedImagePreviewUri = null
                            savedImagePreviewName = null
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = "Cerrar vista previa", tint = LexaMuted)
                        }
                    }
                    AsyncImage(
                        model = imageUri,
                        contentDescription = "Imagen de evidencia guardada",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp)
                    )
                    Text(
                        savedImagePreviewName.orEmpty(),
                        color = LexaMuted,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .background(LexaBackground).padding(horizontal = 24.dp)
            .padding(top = 30.dp, bottom = 28.dp)
    ) {
        Text("LEXA", color = LexaAccent, fontSize = 11.sp, letterSpacing = 2.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(9.dp))
        Text("Evidencias", color = LexaText, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(7.dp))
        Text("Resguarda documentos y registros de tus expedientes.", color = LexaMuted, fontSize = 13.sp)
        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = LexaAccent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("Almacenamiento privado por cuenta", color = LexaMuted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(22.dp))

        Surface(color = LexaSurface, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(17.dp)) {
                Text("NUEVA EVIDENCIA", color = LexaMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Spacer(Modifier.height(14.dp))
                Box {
                    Surface(
                        color = LexaSurfaceSecondary.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().clickable { expanded = true }
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.AttachFile, contentDescription = null, tint = LexaAccent)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                selectedCase?.let { c -> c.caseNumber?.takeIf { n -> n.isNotBlank() }?.let { n -> "$n · ${c.title}" } ?: c.title }
                                    ?: "Selecciona un expediente",
                                color = if (selectedCase == null) LexaMuted else LexaText,
                                fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        cases.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item.title) },
                                onClick = {
                                    selectedCaseId = item.id
                                    selectionPreferences.edit()
                                        .putString("selected_case_$ownerId", item.id)
                                        .apply()
                                    expanded = false
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = notes, onValueChange = { notes = it }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("Descripción o contexto") },
                    placeholder = { Text("Describe qué contiene este archivo...") },
                    minLines = 2, maxLines = 4, shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        enabled = !preparingFile && !saving,
                        onClick = {
                            val directory = File(context.filesDir, "evidence/captures").apply { mkdirs() }
                            val file = File(directory, "lexa_capture_${System.currentTimeMillis()}.jpg")
                            val captureUri = FileProvider.getUriForFile(
                                context, "${context.packageName}.fileprovider", file
                            )
                            onTakePhoto(captureUri)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = LexaAccent)
                        Spacer(Modifier.width(6.dp))
                        Text("Cámara", color = LexaText)
                    }
                    OutlinedButton(
                        enabled = !preparingFile && !saving,
                        onClick = onPickDocument,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.AttachFile, contentDescription = null, tint = LexaAccent)
                        Spacer(Modifier.width(6.dp))
                        Text("Archivos", color = LexaText)
                    }
                }
                if (preparingFile) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = LexaAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Preparando archivo y generando vista previa…", color = LexaMuted, fontSize = 11.sp)
                    }
                }
                selectedUri?.let { previewUri ->
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        color = LexaSurfaceSecondary.copy(alpha = 0.42f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, LexaBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "VISTA PREVIA",
                                    color = LexaMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        selectedUri = null
                                        selectedName = null
                                        selectedMime = null
                                        showImagePreview = false
                                        successMessage = null
                                        errorMessage = null
                                    },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Quitar archivo", tint = LexaMuted)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            if (selectedMime?.startsWith("image/") == true) {
                                AsyncImage(
                                    model = previewUri,
                                    contentDescription = "Toca para ampliar la imagen",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(190.dp)
                                        .background(LexaBackground, RoundedCornerShape(10.dp))
                                        .clickable { showImagePreview = true }
                                )
                                TextButton(onClick = { showImagePreview = true }) {
                                    Text("Ampliar imagen", color = LexaAccent)
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 15.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        if (selectedMime == "application/pdf") Icons.Filled.PictureAsPdf else Icons.Filled.AttachFile,
                                        contentDescription = null,
                                        tint = LexaAccent,
                                        modifier = Modifier.size(38.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            selectedName ?: "Archivo seleccionado",
                                            color = LexaText,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            if (selectedMime == "application/pdf") "PDF listo para revisar"
                                            else selectedMime ?: "Tipo de archivo",
                                            color = LexaMuted,
                                            fontSize = 10.sp
                                        )
                                        if (selectedMime == "application/pdf") {
                                            TextButton(
                                                onClick = {
                                                    runCatching {
                                                        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                                            setDataAndType(previewUri, "application/pdf")
                                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                        }
                                                        viewIntent.clipData = ClipData.newUri(context.contentResolver, selectedName, previewUri)
                                                context.startActivity(Intent.createChooser(viewIntent, "Abrir documento"))
                                                    }.onFailure {
                                                        errorMessage = "No hay una aplicación disponible para visualizar PDF."
                                                    }
                                                },
                                                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp)
                                            ) {
                                                Text("Abrir documento", color = LexaAccent)
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(5.dp))
                            Text(
                                selectedName ?: "Archivo seleccionado",
                                color = LexaMuted,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = {
                    val permission = Manifest.permission.ACCESS_COARSE_LOCATION
                    if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
                        readLastLocation(context).also { latest ->
                            locationLatitude = latest?.latitude
                            locationLongitude = latest?.longitude
                        }
                        if (locationLatitude == null || locationLongitude == null) errorMessage = "No hay una ubicación reciente disponible."
                    } else locationPermission.launch(permission)
                }) {
                    Icon(Icons.Filled.GpsFixed, contentDescription = null, tint = LexaAccent)
                    Text(if (location == null) "  Registrar ubicación" else "  Ubicación registrada", color = LexaText)
                }
                location?.let { Text("GPS aproximado: %.5f, %.5f".format(it.latitude, it.longitude), color = LexaMuted, fontSize = 10.sp) }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val uri = selectedUri
                        val case = selectedCase
                        if (uri == null || case == null) {
                            errorMessage = "Selecciona un expediente y un archivo."
                            return@Button
                        }
                        val uploadScope = activityScope
                        if (uploadScope == null) {
                            errorMessage = "No se pudo iniciar el proceso de guardado. Vuelve a abrir la pantalla."
                            return@Button
                        }
                        uploadScope.launch {
                            saving = true
                            savingStage = "Leyendo archivo…"
                            errorMessage = null
                            successMessage = null
                            try {
                                val (bytes, hash) = withContext(Dispatchers.IO) {
                                    val fileBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                                        ?: throw IllegalStateException("No se pudo leer el archivo seleccionado.")
                                    require(fileBytes.isNotEmpty()) { "El archivo está vacío." }
                                    require(fileBytes.size <= 20 * 1024 * 1024) { "El archivo supera el límite de 20 MB." }
                                    val digest = MessageDigest.getInstance("SHA-256")
                                        .digest(fileBytes)
                                        .joinToString("") { b -> "%02x".format(b) }
                                    fileBytes to digest
                                }
                                val mime = selectedMime ?: context.contentResolver.getType(uri) ?: "application/octet-stream"
                                require(mime in listOf("image/jpeg", "image/png", "image/webp", "application/pdf")) {
                                    "Formato no admitido. Usa JPG, PNG, WEBP o PDF."
                                }
                                val fileName = selectedName ?: "evidencia_${System.currentTimeMillis()}"
                                val path = "$ownerId/${UUID.randomUUID()}_${fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")}"

                                savingStage = "Subiendo archivo a almacenamiento…"
                                withTimeout(60_000) {
                                    withContext(Dispatchers.IO) { evidenceSource.uploadEvidence(path, bytes, mime) }
                                }

                                savingStage = "Registrando evidencia en el expediente…"
                                withTimeout(30_000) {
                                    withContext(Dispatchers.IO) {
                                        evidenceSource.createEvidence(
                                            NewEvidence(
                                            ownerId = ownerId, caseId = case.id, filePath = path, fileName = fileName,
                                            mimeType = mime, fileSize = bytes.size.toLong(), sha256 = hash,
                                            notes = notes.trim().ifBlank { null }, latitude = location?.latitude,
                                            longitude = location?.longitude, capturedAt = Instant.now().toString()
                                            )
                                        )
                                    }
                                }

                                successMessage = "Evidencia guardada y vinculada al expediente."
                                selectedUri = null
                                selectedName = null
                                selectedMime = null
                                notes = ""
                                locationLatitude = null
                                locationLongitude = null

                                savingStage = "Actualizando registro…"
                                runCatching {
                                    withTimeout(15_000) {
                                        withContext(Dispatchers.IO) { evidenceSource.getEvidence() }
                                    }
                                }.onSuccess { evidenceItems = it }
                                    .onFailure {
                                        errorMessage = "La evidencia se guardó, pero no se pudo actualizar la lista. Vuelve a entrar o actualiza la pantalla."
                                    }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (error: Exception) {
                                errorMessage = when (error) {
                                    is kotlinx.coroutines.TimeoutCancellationException ->
                                        "La operación tardó demasiado (${savingStage.lowercase()}). Revisa tu conexión e inténtalo de nuevo."
                                    else -> error.message ?: "No se pudo guardar la evidencia."
                                }
                            } finally {
                                saving = false
                                savingStage = "Preparando archivo…"
                            }
                        }
                    },
                    enabled = !saving && !preparingFile && selectedUri != null && cases.isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LexaAccent, contentColor = LexaText),
                    modifier = Modifier.fillMaxWidth().height(49.dp)
                ) {
                    if (saving) CircularProgressIndicator(color = LexaText, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    else Icon(Icons.Filled.UploadFile, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (saving) savingStage else "Guardar evidencia", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (!errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(9.dp))
                    Text(errorMessage.orEmpty(), color = androidx.compose.ui.graphics.Color(0xFFFCA5A5), fontSize = 11.sp)
                }
                if (!successMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(9.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = LexaSuccess, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(successMessage.orEmpty(), color = LexaSuccess, fontSize = 11.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("REGISTRO", color = LexaMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            Spacer(Modifier.weight(1f))
            Text("${evidenceItems.size} ARCHIVO(S)", color = LexaMuted, fontSize = 10.sp)
        }
        Spacer(Modifier.height(12.dp))
        when {
            loading -> Box(Modifier.fillMaxWidth().padding(25.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LexaAccent, strokeWidth = 2.dp)
            }
            evidenceItems.isEmpty() -> Text("Todavía no hay evidencias registradas.", color = LexaMuted, fontSize = 12.sp)
            else -> evidenceItems.forEach { item ->
                Surface(color = LexaSurface.copy(alpha = 0.8f), shape = RoundedCornerShape(13.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text(item.fileName, color = LexaText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Text(cases.firstOrNull { it.id == item.caseId }?.title ?: "Expediente", color = LexaMuted, fontSize = 11.sp)
                        Spacer(Modifier.height(7.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = LexaAccent, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("SHA-256 · ${item.sha256.take(16)}…", color = LexaMuted, fontSize = 9.sp)
                        }
                        TextButton(
                            enabled = openingEvidenceId == null,
                            onClick = {
                                val openingScope = activityScope
                                if (openingScope == null) {
                                    errorMessage = "No se pudo iniciar la vista previa. Vuelve a abrir la pantalla."
                                    return@TextButton
                                }
                                openingScope.launch {
                                    openingEvidenceId = item.id
                                    errorMessage = null
                                    try {
                                        val downloadedFile = withTimeout(60_000) {
                                            withContext(Dispatchers.IO) {
                                                val bytes = evidenceSource.downloadEvidence(item.filePath)
                                                require(bytes.isNotEmpty()) { "El archivo descargado está vacío." }
                                                val extension = when (item.mimeType) {
                                                    "application/pdf" -> ".pdf"
                                                    "image/jpeg" -> ".jpg"
                                                    "image/png" -> ".png"
                                                    "image/webp" -> ".webp"
                                                    else -> ".bin"
                                                }
                                                val directory = File(context.filesDir, "evidence/downloaded").apply { mkdirs() }
                                                val safeId = item.id.replace(Regex("[^A-Za-z0-9_-]"), "_")
                                                File(directory, "$safeId$extension").also { file ->
                                                    file.outputStream().use { output -> output.write(bytes) }
                                                }
                                            }
                                        }
                                        val localUri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            downloadedFile
                                        )
                                        if (item.mimeType.startsWith("image/")) {
                                            savedImagePreviewUri = localUri
                                            savedImagePreviewName = item.fileName
                                        } else {
                                            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                                setDataAndType(localUri, item.mimeType)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                clipData = ClipData.newUri(context.contentResolver, item.fileName, localUri)
                                            }
                                            context.startActivity(Intent.createChooser(viewIntent, "Abrir documento"))
                                        }
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (error: Exception) {
                                        errorMessage = error.message ?: "No se pudo recuperar la evidencia guardada."
                                    } finally {
                                        openingEvidenceId = null
                                    }
                                }
                            }
                        ) {
                            if (openingEvidenceId == item.id) {
                                CircularProgressIndicator(
                                    color = LexaAccent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(7.dp))
                                Text("Abriendo…", color = LexaAccent)
                            } else {
                                Text("Ver archivo", color = LexaAccent)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    val activeProcess = when {
        saving -> savingStage
        preparingFile -> "Preparando archivo…"
        openingEvidenceId != null -> "Recuperando evidencia…"
        else -> null
    }
    activeProcess?.let { ProcessOverlay(it) }
}

private fun mimeFromFileName(name: String): String? = when (name.substringAfterLast('.', "").lowercase()) {
    "jpg", "jpeg" -> "image/jpeg"
    "png" -> "image/png"
    "webp" -> "image/webp"
    "pdf" -> "application/pdf"
    else -> null
}

private fun copyEvidenceToPrivateStorage(context: Context, source: Uri, displayName: String): Uri {
    val directory = File(context.filesDir, "evidence/drafts").apply { mkdirs() }
    val extension = displayName.substringAfterLast('.', "").takeIf { it.isNotBlank() }?.let { ".$it" }.orEmpty()
    val destination = File(directory, "picked_" + UUID.randomUUID() + extension)
    try {
        val input = context.contentResolver.openInputStream(source)
            ?: throw IllegalStateException("No se pudo abrir el archivo seleccionado.")
        input.use { sourceStream ->
            destination.outputStream().use { output ->
                val buffer = ByteArray(8192)
                var total = 0L
                while (true) {
                    val count = sourceStream.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= 20L * 1024 * 1024) { "El archivo supera el límite de 20 MB." }
                    output.write(buffer, 0, count)
                }
                require(total > 0) { "El archivo está vacío." }
            }
        }
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", destination)
    } catch (error: Exception) {
        destination.delete()
        throw error
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String? =
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }

private fun Context.findComponentActivity(): ComponentActivity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is ComponentActivity) return current
        current = current.baseContext
    }
    return current as? ComponentActivity
}

@Suppress("MissingPermission")
private fun readLastLocation(context: Context): CaptureLocation? = try {
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val last = manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
        ?: manager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
    last?.let { CaptureLocation(it.latitude, it.longitude) }
} catch (_: SecurityException) {
    null
}
