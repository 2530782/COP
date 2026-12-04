package com.poligono.cop.rutas

import com.poligono.cop.Configuracion
import com.poligono.cop.data.Bitacora
import com.poligono.cop.data.EntrevistaBtpRepositorio
import com.poligono.cop.models.EntrevistaBtpRequest
import com.poligono.cop.models.EntrevistaDto
import com.poligono.cop.models.RespuestaOk
import com.poligono.cop.models.Roles
import com.poligono.cop.models.ValoresEntrevista
import com.poligono.cop.services.ErrorNegocio
import com.poligono.cop.services.Fechas
import com.poligono.cop.usuarioActual
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.put
import java.security.MessageDigest
import java.time.LocalDate
import java.time.LocalTime

/*
 * Entrevistas de trabajo de BTP (Bolsa de Trabajo Polígono).
 *
 *   PUT    /integracion/btp/entrevistas/{id}   (solo BTP)  crea o actualiza
 *   DELETE /integracion/btp/entrevistas/{id}   (solo BTP)  borra (cancelada o sin permiso)
 *   GET    /entrevistas                        (con sesión) las del propio candidato
 *
 * BTP se identifica con el encabezado "X-Clave-Integracion", igual a la variable de entorno
 * CLAVE_INTEGRACION_BTP. El Centro (administrador, personal y especialistas) NO ve las entrevistas:
 * son un asunto entre la empresa y el candidato.
 */

/** Rutas que usa BTP (sin sesión de COP; se protegen con la clave de integración). */
fun Route.rutasIntegracionBtp() {

    put("/integracion/btp/entrevistas/{id}") {
        validarClaveDeBtp(call)

        val id = idDeLaRuta(call)
        val peticion = call.receive<EntrevistaBtpRequest>()
        val limpia = validar(peticion)

        EntrevistaBtpRepositorio.guardar(id, limpia, System.currentTimeMillis())

        // Bitácora sin datos personales: solo el id y el estado
        Bitacora.info("BTP envió la entrevista $id (${limpia.estado})")

        call.respond(RespuestaOk(mensaje = "Entrevista $id guardada en COP."))
    }

    delete("/integracion/btp/entrevistas/{id}") {
        validarClaveDeBtp(call)

        val id = idDeLaRuta(call)
        EntrevistaBtpRepositorio.borrar(id)
        Bitacora.info("BTP borró la entrevista $id")

        // Si no existía, también es correcto: el resultado es el mismo (ya no está)
        call.respond(HttpStatusCode.NoContent)
    }
}

/** Ruta de la app (requiere sesión). */
fun Route.rutasEntrevistas() {

    get("/entrevistas") {
        val usuario = call.usuarioActual()

        // Solo pacientes con correo; el personal del Centro nunca ve entrevistas
        if (usuario.rol != Roles.USUARIO || usuario.correo.isBlank()) {
            call.respond(emptyList<EntrevistaDto>())
            return@get
        }

        val hoy = Fechas.hoy()
        val todas = EntrevistaBtpRepositorio.deCorreo(
            correo = usuario.correo.trim().lowercase(),
            desde = hoy.minusDays(30).toString()
        )

        val hoyTexto = hoy.toString()

        // Primero las de hoy en adelante (las más cercanas arriba), después las pasadas (las más recientes arriba).
        // Las canceladas solo se muestran si eran para hoy o después, para que el candidato se entere.
        val proximas = todas.filter { it.fecha >= hoyTexto }
        val pasadas = todas
            .filter { it.fecha < hoyTexto && it.estado != "Cancelada" }
            .sortedWith(compareByDescending<EntrevistaDto> { it.fecha }.thenByDescending { it.hora })

        call.respond(proximas + pasadas)
    }
}

// ---------- Validaciones ----------

private fun validarClaveDeBtp(call: ApplicationCall) {
    val esperada = Configuracion.claveIntegracionBtp
        ?: throw ErrorNegocio(HttpStatusCode.ServiceUnavailable, "La integración con BTP no está configurada en COP.")

    val recibida = call.request.headers["X-Clave-Integracion"] ?: ""

    // Comparación en tiempo constante (no da pistas de cuántas letras coinciden)
    val iguales = MessageDigest.isEqual(
        recibida.toByteArray(Charsets.UTF_8),
        esperada.toByteArray(Charsets.UTF_8)
    )

    if (!iguales) {
        Bitacora.info("Petición de BTP con clave de integración incorrecta")
        throw ErrorNegocio(HttpStatusCode.Unauthorized, "Clave de integración incorrecta.")
    }
}

private fun idDeLaRuta(call: ApplicationCall): Int {
    return call.parameters["id"]?.toIntOrNull()?.takeIf { it > 0 }
        ?: throw ErrorNegocio(HttpStatusCode.BadRequest, "El id de la entrevista debe ser un número positivo.")
}

private fun validar(e: EntrevistaBtpRequest): EntrevistaBtpRequest {
    val correo = e.correoCandidato.trim().lowercase()

    if (!Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$""").matches(correo)) {
        throw ErrorNegocio(HttpStatusCode.BadRequest, "El correo del candidato no es válido.")
    }
    if (e.empresa.isBlank() || e.puesto.isBlank()) {
        throw ErrorNegocio(HttpStatusCode.BadRequest, "Faltan la empresa o el puesto.")
    }

    // Fecha y hora: formato exacto (AAAA-MM-DD y HH:mm) y que existan
    val fechaValida = Regex("""\d{4}-\d{2}-\d{2}""").matches(e.fecha) &&
        runCatching { LocalDate.parse(e.fecha) }.isSuccess
    val horaValida = Regex("""\d{2}:\d{2}""").matches(e.hora) &&
        runCatching { LocalTime.parse(e.hora) }.isSuccess

    if (!fechaValida) {
        throw ErrorNegocio(HttpStatusCode.BadRequest, "La fecha debe tener el formato AAAA-MM-DD.")
    }
    if (!horaValida) {
        throw ErrorNegocio(HttpStatusCode.BadRequest, "La hora debe tener el formato HH:mm.")
    }
    if (e.modalidad !in ValoresEntrevista.MODALIDADES) {
        throw ErrorNegocio(HttpStatusCode.BadRequest, "Modalidad no válida: ${e.modalidad.take(30)}.")
    }
    if (e.estado !in ValoresEntrevista.ESTADOS) {
        throw ErrorNegocio(HttpStatusCode.BadRequest, "Estado no válido: ${e.estado.take(30)}.")
    }

    return e.copy(
        correoCandidato = correo.take(150),
        empresa = e.empresa.trim().take(150),
        puesto = e.puesto.trim().take(150),
        duracionMinutos = e.duracionMinutos.coerceIn(5, 480),
        lugar = e.lugar.trim().take(250),
        enlace = soloWeb(e.enlace),
        notas = e.notas.trim().take(500),
        urlBtp = soloWeb(e.urlBtp)
    )
}

/** Solo enlaces http/https; cualquier otra cosa (ej. "javascript:") se guarda vacía. */
private fun soloWeb(texto: String): String {
    val limpio = texto.trim().take(400)
    val esWeb = limpio.startsWith("https://", ignoreCase = true) || limpio.startsWith("http://", ignoreCase = true)

    return if (esWeb) limpio else ""
}
