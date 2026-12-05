package com.poligono.cop.composeApp.tema

import com.poligono.cop.plataforma.guardarLocal
import com.poligono.cop.plataforma.leerLocal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Cómo se ve la app. SISTEMA sigue el modo oscuro del teléfono. */
enum class ModoTema(val etiqueta: String) {
    SISTEMA("Como el teléfono"),
    CLARO("Claro"),
    OSCURO("Oscuro")
}

/** Modo elegido por el usuario; se guarda en el teléfono y se aplica al momento. */
object PreferenciaTema {

    private const val CLAVE = "modo_tema"

    private val _modo = MutableStateFlow(leerGuardado())
    val modo: StateFlow<ModoTema> = _modo.asStateFlow()

    fun cambiar(nuevo: ModoTema) {
        guardarLocal(CLAVE, nuevo.name)
        _modo.value = nuevo
    }

    private fun leerGuardado(): ModoTema {
        val guardado = leerLocal(CLAVE)
        return ModoTema.entries.firstOrNull { it.name == guardado } ?: ModoTema.SISTEMA
    }
}
