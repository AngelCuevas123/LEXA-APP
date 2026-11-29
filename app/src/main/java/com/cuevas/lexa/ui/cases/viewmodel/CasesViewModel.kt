package com.cuevas.lexa.ui.cases.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cuevas.lexa.data.remote.model.CaseRecord
import com.cuevas.lexa.data.repository.CasesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CasesUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val cases: List<CaseRecord> = emptyList(),
    val clientNames: Map<String, String> = emptyMap(),
    val error: String? = null,
    val message: String? = null
)

class CasesViewModel(
    private val repository: CasesRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(CasesUiState())
    val uiState: StateFlow<CasesUiState> = _uiState.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            runCatching {
                val clients = repository.getClients()
                val cases = repository.getCases()
                cases to clients.associate { it.id to it.fullName }
            }.onSuccess { (cases, clientNames) ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    cases = cases,
                    clientNames = clientNames,
                    error = null
                )
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = error.message ?: "No fue posible cargar los expedientes."
                )
            }
        }
    }

    fun createCase(
        ownerId: String,
        clientName: String,
        clientEmail: String,
        clientPhone: String,
        title: String,
        caseNumber: String,
        area: String,
        description: String
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, error = null, message = null)
            runCatching {
                repository.createCase(
                    ownerId = ownerId,
                    clientName = clientName,
                    clientEmail = clientEmail,
                    clientPhone = clientPhone,
                    title = title,
                    caseNumber = caseNumber,
                    area = area,
                    description = description
                )
            }.onSuccess {
                _uiState.value = _uiState.value.copy(isSaving = false, message = "Expediente creado correctamente.")
                load()
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    isSaving = false,
                    error = error.message ?: "No fue posible crear el expediente."
                )
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(error = null, message = null)
    }
}

class CasesViewModelFactory(
    private val repository: CasesRepository = CasesRepository()
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CasesViewModel::class.java)) {
            return CasesViewModel(repository) as T
        }
        throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
    }
}
