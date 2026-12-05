package com.poligono.cop.data

import com.poligono.cop.models.EntrevistaBtpRequest
import com.poligono.cop.models.EntrevistaDto
import java.sql.ResultSet

/**
 * Entrevistas de trabajo que llegan de BTP (tabla entrevistas_btp).
 * Solo las consulta el propio candidato; el Centro no las ve.
 */
object EntrevistaBtpRepositorio {

    private fun mapear(rs: ResultSet): EntrevistaDto {
        return EntrevistaDto(
            id = rs.getInt("id_btp"),
            empresa = rs.getString("empresa"),
            puesto = rs.getString("puesto"),
            fecha = rs.getString("fecha"),
            hora = rs.getString("hora"),
            duracionMinutos = rs.getInt("duracion_minutos"),
            modalidad = rs.getString("modalidad"),
            lugar = rs.getString("lugar") ?: "",
            enlace = rs.getString("enlace") ?: "",
            notas = rs.getString("notas") ?: "",
            estado = rs.getString("estado"),
            urlBtp = rs.getString("url_btp") ?: ""
        )
    }

    /**
     * Crea la entrevista o, si ya existe ese id de BTP, la actualiza (nunca la duplica).
     * Se guarda aunque todavía no exista una cuenta con ese correo.
     */
    fun guardar(
        idBtp: Int,
        e: EntrevistaBtpRequest,
        ahora: Long
    ) {
        val existe = BaseDatos.entero("SELECT COUNT(*) FROM entrevistas_btp WHERE id_btp = ?", idBtp) > 0

        if (existe) {
            BaseDatos.ejecutar(
                """
                UPDATE entrevistas_btp SET
                    correo_candidato = ?, empresa = ?, puesto = ?, fecha = ?, hora = ?,
                    duracion_minutos = ?, modalidad = ?, lugar = ?, enlace = ?, notas = ?,
                    estado = ?, url_btp = ?, actualizado = ?
                WHERE id_btp = ?
                """.trimIndent(),
                e.correoCandidato,
                e.empresa,
                e.puesto,
                e.fecha,
                e.hora,
                e.duracionMinutos,
                e.modalidad,
                e.lugar ?: "",
                e.enlace ?: "",
                e.notas ?: "",
                e.estado,
                e.urlBtp ?: "",
                ahora,
                idBtp
            )
        } else {
            BaseDatos.ejecutar(
                """
                INSERT INTO entrevistas_btp
                    (id_btp, correo_candidato, empresa, puesto, fecha, hora, duracion_minutos,
                     modalidad, lugar, enlace, notas, estado, url_btp, actualizado)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
                idBtp,
                e.correoCandidato,
                e.empresa,
                e.puesto,
                e.fecha,
                e.hora,
                e.duracionMinutos,
                e.modalidad,
                e.lugar ?: "",
                e.enlace ?: "",
                e.notas ?: "",
                e.estado,
                e.urlBtp ?: "",
                ahora
            )
        }
    }

    /** Borra la entrevista. Regresa cuántas filas se borraron (0 si no existía). */
    fun borrar(idBtp: Int): Int {
        return BaseDatos.ejecutar("DELETE FROM entrevistas_btp WHERE id_btp = ?", idBtp)
    }

    /** Correo (en minúsculas) del candidato de esa entrevista, o null si no existe. */
    fun correoDe(idBtp: Int): String? {
        return BaseDatos.consultar("SELECT correo_candidato FROM entrevistas_btp WHERE id_btp = ?", idBtp) {
            it.getString("correo_candidato")
        }.firstOrNull()
    }

    fun buscar(idBtp: Int): EntrevistaDto? {
        return BaseDatos.consultar("SELECT * FROM entrevistas_btp WHERE id_btp = ?", idBtp) {
            mapear(it)
        }.firstOrNull()
    }

    /** Guarda el estado que respondió BTP (COP nunca lo cambia por su cuenta). */
    fun cambiarEstado(
        idBtp: Int,
        estado: String,
        ahora: Long
    ) {
        BaseDatos.ejecutar(
            "UPDATE entrevistas_btp SET estado = ?, actualizado = ? WHERE id_btp = ?",
            estado,
            ahora,
            idBtp
        )
    }

    /** Todas las entrevistas de un correo (ya en minúsculas), ordenadas por fecha y hora. */
    fun deCorreo(correo: String): List<EntrevistaDto> {
        return BaseDatos.consultar(
            "SELECT * FROM entrevistas_btp WHERE correo_candidato = ? ORDER BY fecha, hora",
            correo
        ) { mapear(it) }
    }
}
