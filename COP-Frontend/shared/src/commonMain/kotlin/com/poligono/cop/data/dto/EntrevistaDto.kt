package com.poligono.cop.data.dto

import kotlinx.serialization.Serializable

/** Entrevista de trabajo que la empresa agendó en BTP. */
@Serializable
data class EntrevistaDto(
    val id: Int,
    val empresa: String,
    val puesto: String,
    val fecha: String,
    val hora: String,
    val duracionMinutos: Int = 30,
    val modalidad: String,
    val lugar: String = "",
    val enlace: String = "",
    val notas: String = "",
    val estado: String,
    val urlBtp: String = ""
)

/** GET /entrevistas */
@Serializable
data class EntrevistasDto(
    val proximas: List<EntrevistaDto> = emptyList(),
    val anteriores: List<EntrevistaDto> = emptyList()
)

/** POST /entrevistas/{id}/confirmar */
@Serializable
data class ConfirmacionEntrevistaDto(
    val estado: String? = null,
    val mensaje: String,
    val borrada: Boolean = false
)
