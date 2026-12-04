package com.poligono.cop.domain.model

/**
 * Entrevista de trabajo que una empresa agendó en BTP (Bolsa de Trabajo Polígono).
 * En COP es de solo lectura: se confirma, cambia o cancela en BTP.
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
    /** Programada, confirmada o con cambio solicitado: todavía va a ocurrir. */
    val activa: Boolean
        get() = estado != "Cancelada" && estado != "Realizada"
}
