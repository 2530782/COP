package com.poligono.cop.domain.model

/**
 * Entrevista de trabajo que una empresa agendó en BTP (Bolsa de Trabajo Polígono).
 * BTP es la fuente de verdad: COP la muestra y solo puede pedirle a BTP que la confirme.
 */
data class Entrevista(
    val id: Int,
    val empresa: String,
    val puesto: String,
    val fecha: String,              // "AAAA-MM-DD"
    val hora: String,               // "HH:mm"
    val duracionMinutos: Int,
    val modalidad: String,          // Presencial / En línea / Telefónica
    val lugar: String,
    val enlace: String,
    val notas: String,
    val estado: String,             // Programada / Confirmada / Cambio solicitado / Cancelada / Realizada
    val urlBtp: String
) {
    /** Todavía va a ocurrir (no cancelada ni realizada). */
    val activa: Boolean
        get() = estado != "Cancelada" && estado != "Realizada"

    /** El candidato puede confirmar su asistencia (si además la fecha y hora no han pasado). */
    val confirmable: Boolean
        get() = estado == "Programada" || estado == "Cambio solicitado"
}

/** Lo que muestra la pantalla "Entrevistas de trabajo". */
data class MisEntrevistas(
    val proximas: List<Entrevista>,
    val anteriores: List<Entrevista>
)
