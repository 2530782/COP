package com.poligono.cop.domain.model

/** Paciente tal como lo ve el personal del Centro al buscarlo (pantalla "Pacientes"). */
data class Paciente(
    val username: String,
    val nombre: String,
    val telefono: String = "",
    val correo: String = "",
    val activo: Boolean = true
)
