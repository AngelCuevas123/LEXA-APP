package com.cuevas.lexa.ui.cases.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.cuevas.lexa.ui.theme.LexaAccent
import com.cuevas.lexa.ui.theme.LexaMuted
import com.cuevas.lexa.ui.theme.LexaSurface
import com.cuevas.lexa.ui.theme.LexaText

@Composable
fun CreateCaseDialog(
    isSaving: Boolean,
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onSave: (
        clientName: String,
        clientEmail: String,
        clientPhone: String,
        title: String,
        caseNumber: String,
        area: String,
        description: String
    ) -> Unit
) {
    var clientName by remember { mutableStateOf("") }
    var clientEmail by remember { mutableStateOf("") }
    var clientPhone by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var caseNumber by remember { mutableStateOf("") }
    var area by remember { mutableStateOf("General") }
    var description by remember { mutableStateOf("") }
    val valid = clientName.trim().length >= 2 && title.trim().length >= 3

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = LexaSurface,
        titleContentColor = LexaText,
        textContentColor = LexaMuted,
        title = { Text("Nuevo expediente") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 470.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("DATOS DEL CLIENTE", color = LexaAccent)
                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("Nombre completo *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = clientEmail,
                    onValueChange = { clientEmail = it },
                    label = { Text("Correo electrónico") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = clientPhone,
                    onValueChange = { clientPhone = it },
                    label = { Text("Teléfono") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("DATOS DEL ASUNTO", color = LexaAccent)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nombre del asunto *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = caseNumber,
                    onValueChange = { caseNumber = it },
                    label = { Text("Número de expediente") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = area,
                    onValueChange = { area = it },
                    label = { Text("Área jurídica") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descripción (opcional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("* Campos obligatorios", color = LexaMuted)
                if (!errorMessage.isNullOrBlank()) {
                    Text(errorMessage, color = Color(0xFFFCA5A5))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(clientName, clientEmail, clientPhone, title, caseNumber, area, description)
                },
                enabled = valid && !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = LexaAccent, contentColor = Color.White)
            ) {
                Text(if (isSaving) "Guardando..." else "Crear expediente")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("Cancelar", color = LexaMuted)
            }
        }
    )
}
