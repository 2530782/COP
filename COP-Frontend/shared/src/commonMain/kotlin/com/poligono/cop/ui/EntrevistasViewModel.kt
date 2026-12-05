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

/** "Entrevistas de trabajo": las que la empresa agendó en BTP. */
data class EntrevistasUiState(
    val cargando: Boolean = true,
    val proximas: List<Entrevista> = emptyList(),
    val anteriores: List<Entrevista> = emptyList(),
    /** Id de la entrevista que se está confirmando (puede tardar hasta un minuto). */
    val confirmando: Int? = null,
    val mensaje: String? = null,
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
                .onSuccess { mias ->
                    _estado.update {
                        it.copy(
                            cargando = false,
                            proximas = mias.proximas,
                            anteriores = mias.anteriores
                        )
                    }
                }
                .onFailure { error ->
                    _estado.update { it.copy(cargando = false, error = error.message) }
                }
        }
    }

    /** COP le pide a BTP confirmar; el estado que se muestra es el que responde BTP. */
    fun confirmar(entrevista: Entrevista) {
        if (_estado.value.confirmando != null) {
            return
        }

        viewModelScope.launch {
            _estado.update { it.copy(confirmando = entrevista.id, mensaje = null, error = null) }

            repository.confirmarEntrevista(entrevista.id)
                .onSuccess { texto ->
                    _estado.update { it.copy(confirmando = null, mensaje = texto) }
                }
                .onFailure { error ->
                    _estado.update { it.copy(confirmando = null, error = error.message) }
                }

            // Se vuelve a pedir la lista para mostrar lo que guardó COP
            cargar()
        }
    }
}
