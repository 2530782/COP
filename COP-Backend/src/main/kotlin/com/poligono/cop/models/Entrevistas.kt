package com.poligono.cop.models

import kotlinx.serialization.Serializable

/*
 * Integración BTP -> COP: entrevistas de trabajo.
 * La entrevista se agenda, cambia, confirma y cancela SOLO en BTP (Bolsa de Trabajo Polígono).
 * COP solo la guarda para mostrarla, de solo lectura, al propio candidato.
 */

/** Modalidades y estados que manda BTP (mismo texto que se muestra en la app). */
object ValoresEntrevista {
    val MODALIDADES = setOf("Presencial", "En línea", "Telefónica")
    val ESTADOS = setOf("Programada", "Confirmada", "Cambio solicitado", "Cancelada", "Realizada")
}

/** PUT /integracion/btp/entrevistas/{id}: cuerpo que manda BTP (contrato acordado con BTP). */
@Serializable
data class EntrevistaBtpRequest(
    val correoCandidato: String,
    val empresa: String,
    val puesto: String,
    val fecha: String,                 // "AAAA-MM-DD", hora de Tulancingo
    val hora: String,                  // "HH:mm", hora de Tulancingo
    val duracionMinutos: Int = 30,
    val modalidad: String,
    val lugar: String = "",
    val enlace: String = "",
    val notas: String = "",
    val estado: String,
    val urlBtp: String = ""
)

/** GET /entrevistas: lo que ve el candidato en la app. No incluye su correo. */
@Serializable
data class EntrevistaDto(
    val id: Int,
    val empresa: String,
    val puesto: String,
    val fecha: String,
    val hora: String,
    val duracionMinutos: Int,
    val modalidad: String,
    val lugar: String,
    val enlace: String,
    val notas: String,
    val estado: String,
    val urlBtp: String
)
