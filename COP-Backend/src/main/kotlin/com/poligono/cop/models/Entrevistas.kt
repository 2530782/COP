package com.poligono.cop.models

import kotlinx.serialization.Serializable

/*
 * Integración BTP <-> COP: entrevistas de trabajo.
 * BTP (Bolsa de Trabajo Polígono) es la fuente de verdad: ahí se agenda, reprograma y cancela.
 * COP solo la muestra al propio candidato y puede PEDIRLE a BTP que la confirme.
 */

/** Modalidades y estados del contrato con BTP (mismo texto que se muestra en la app). */
object ValoresEntrevista {
    val MODALIDADES = setOf("Presencial", "En línea", "Telefónica")
    val ESTADOS = setOf("Programada", "Confirmada", "Cambio solicitado", "Cancelada", "Realizada")

    /** Estados en los que el candidato todavía puede confirmar su asistencia. */
    val CONFIRMABLES = setOf("Programada", "Cambio solicitado")
}

/** PUT /integracion/btp/entrevistas/{id}: cuerpo que manda BTP (contrato fijo de BTP). */
@Serializable
data class EntrevistaBtpRequest(
    val correoCandidato: String,
    val empresa: String,
    val puesto: String,
    val fecha: String,                 // "AAAA-MM-DD", hora de Tulancingo
    val hora: String,                  // "HH:mm", hora de Tulancingo
    val duracionMinutos: Int,
    val modalidad: String,
    val lugar: String? = null,
    val enlace: String? = null,
    val notas: String? = null,
    val estado: String,
    val urlBtp: String? = null
)

/** Una entrevista como la ve el candidato en la app (no incluye su correo). */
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

/** GET /entrevistas: separadas en próximas y anteriores (hora de Tulancingo). */
@Serializable
data class EntrevistasResponse(
    val proximas: List<EntrevistaDto>,
    val anteriores: List<EntrevistaDto>
)

/** POST /entrevistas/{id}/confirmar: lo que la app le muestra al candidato. */
@Serializable
data class ConfirmacionEntrevistaResponse(
    /** Estado que guardó COP según BTP, o null si la entrevista ya no existe. */
    val estado: String?,
    val mensaje: String,
    /** true si BTP dijo que ya no existe (o se quitó el permiso) y COP borró su copia. */
    val borrada: Boolean = false
)

/** Cuerpo que COP manda a BTP para confirmar. */
@Serializable
data class ConfirmacionParaBtp(
    val correoCandidato: String
)

/** BTP siempre responde { "estado", "mensaje" }. */
@Serializable
data class RespuestaDeBtp(
    val estado: String? = null,
    val mensaje: String? = null
)
