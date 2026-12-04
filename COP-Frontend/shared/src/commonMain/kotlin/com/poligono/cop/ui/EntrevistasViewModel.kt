package com.poligono.cop.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.poligono.cop.di.Dependencias
import com.poligono.cop.domain.model.Entrevista
import com.poligono.cop.domain.repository.CopRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** "Entrevistas de trabajo": las que la empresa agendó en BTP (solo lectura). */
data class EntrevistasUiState(
    val cargando: Boolean = true,
    val entrevistas: List<Entrevista> = emptyList(),
    val error: String? = null
)

class EntrevistasViewModel(
    private val repository: CopRepository = Dependencias.repository
) : ViewModel() {

    private val _estado = MutableStateFlow(EntrevistasUiState())
    val estado: StateFlow<EntrevistasUiState> = _estado.asStateFlow()

    init {
        cargar()
    }

    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }

            repository.obtenerEntrevistas()
                .onSuccess { lista ->
                    _estado.update { it.copy(cargando = false, entrevistas = lista) }
                }
                .onFailure { error ->
                    _estado.update { it.copy(cargando = false, error = error.message) }
                }
        }
    }
}
