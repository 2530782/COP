package com.poligono.cop.data.dto

import kotlinx.serialization.Serializable

/** GET /entrevistas: entrevista de trabajo que la empresa agendó en BTP (solo lectura). */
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
