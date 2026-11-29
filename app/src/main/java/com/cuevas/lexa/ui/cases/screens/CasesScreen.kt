package com.cuevas.lexa.ui.cases.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cuevas.lexa.ui.components.ProcessOverlay
import com.cuevas.lexa.ui.cases.components.CaseCard
import com.cuevas.lexa.ui.cases.components.CreateCaseDialog
import com.cuevas.lexa.ui.cases.viewmodel.CasesViewModel
import com.cuevas.lexa.ui.cases.viewmodel.CasesViewModelFactory
import com.cuevas.lexa.ui.theme.LexaAccent
import com.cuevas.lexa.ui.theme.LexaMuted
import com.cuevas.lexa.ui.theme.LexaText

@Composable
fun CasesScreen(ownerId: String) {
    val factory = remember { CasesViewModelFactory() }
    val viewModel: CasesViewModel = viewModel(factory = factory)
    val state by viewModel.uiState.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(ownerId) {
        viewModel.load()
    }
    LaunchedEffect(state.message) {
        if (state.message != null) {
            showCreateDialog = false
            viewModel.clearMessages()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp)
            .padding(top = 30.dp, bottom = 18.dp)
    ) {
        Text("LEXA", color = LexaAccent, fontSize = 11.sp, letterSpacing = 2.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(9.dp))
        Text("Expedientes", color = LexaText, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(7.dp))
        Text("Clientes, asuntos y seguimiento en un solo espacio.", color = LexaMuted, fontSize = 13.sp)
        Spacer(Modifier.height(22.dp))

        Button(
            onClick = { viewModel.clearMessages(); showCreateDialog = true },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = LexaAccent, contentColor = Color.White),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text("  Nuevo expediente", fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(20.dp))
        when {
            state.isLoading && state.cases.isEmpty() -> {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = LexaAccent, strokeWidth = 2.dp)
                }
            }
            state.error != null && state.cases.isEmpty() -> {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No se pudieron cargar los expedientes", color = LexaText, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(7.dp))
                        Text(state.error.orEmpty(), color = LexaMuted, fontSize = 11.sp)
                        Spacer(Modifier.height(14.dp))
                        OutlinedButton(onClick = viewModel::load) {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Text("  Reintentar")
                        }
                    }
                }
            }
            state.cases.isEmpty() -> {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = LexaMuted, modifier = Modifier.padding(bottom = 14.dp))
                        Text("Todavía no hay expedientes", color = LexaText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text("Crea el primero para comenzar a organizar tus asuntos.", color = LexaMuted, fontSize = 12.sp)
                    }
                }
            }
            else -> {
                Text("${state.cases.size} EXPEDIENTE(S)", color = LexaMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.cases, key = { it.id }) { case ->
                        CaseCard(
                            case = case,
                            clientName = state.clientNames[case.clientId] ?: "Cliente"
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateCaseDialog(
            isSaving = state.isSaving,
            errorMessage = state.error,
            onDismiss = {
                showCreateDialog = false
                viewModel.clearMessages()
            },
            onSave = { clientName, clientEmail, clientPhone, title, caseNumber, area, description ->
                viewModel.createCase(
                    ownerId = ownerId,
                    clientName = clientName,
                    clientEmail = clientEmail,
                    clientPhone = clientPhone,
                    title = title,
                    caseNumber = caseNumber,
                    area = area.ifBlank { "General" },
                    description = description
                )
            }
        )
    }
}

    if (state.isSaving) ProcessOverlay("Guardando expediente…")
