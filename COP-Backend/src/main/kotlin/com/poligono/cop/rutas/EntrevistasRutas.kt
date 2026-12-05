package com.poligono.cop.rutas

import com.poligono.cop.Configuracion
import com.poligono.cop.data.Bitacora
import com.poligono.cop.data.EntrevistaBtpRepositorio
import com.poligono.cop.models.ConfirmacionEntrevistaResponse
import com.poligono.cop.models.EntrevistaBtpRequest
import com.poligono.cop.models.EntrevistaDto
import com.poligono.cop.models.EntrevistasResponse
import com.poligono.cop.models.Roles
import com.poligono.cop.models.UsuarioDto
import com.poligono.cop.models.ValoresEntrevista
import com.poligono.cop.services.ClienteBtp
import com.poligono.cop.services.ErrorNegocio
import com.poligono.cop.services.Fechas
import com.poligono.cop.services.ResultadoConfirmacion
import com.poligono.cop.usuarioActual
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import java.security.MessageDigest
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/*
 * Entrevistas de trabajo de BTP (Bolsa de Trabajo Polígono).
 *
 * BTP -> COP (sin sesión, con el encabezado X-Clave-Integracion = BTP_CLAVE_INTEGRACION):
 *   PUT    /integracion/btp/entrevistas/{id}   crea o actualiza   -> 204
 *   DELETE /integracion/btp/entrevistas/{id}   borra              -> 204 (aunque no exista)
 *
 * App (con sesión, solo rol USUARIO):
 *   GET  /entrevistas                    las del propio candidato (por el correo de su cuenta)
 *   POST /entrevistas/{id}/confirmar     COP le pide a BTP confirmar la asistencia
 *
 * El Centro (administrador, personal y especialistas) no ve estas entrevistas, y no se escriben
 * en la bitácora: son un asunto entre la empresa y el candidato.
 */

/** Rutas que usa BTP (se protegen con la clave de integración, no con sesión). */
fun Route.rutasIntegracionBtp() {

    put("/integracion/btp/entrevistas/{id}") {
        validarClaveDeBtp(call)

        val id = idDeLaRuta(call)
        val peticion = call.receive<EntrevistaBtpRequest>()

        EntrevistaBtpRepositorio.guardar(id, validar(peticion), System.currentTimeMillis())

        call.respond(HttpStatusCode.NoContent)
    }

    delete("/integracion/btp/entrevistas/{id}") {
        validarClaveDeBtp(call)

        EntrevistaBtpRepositorio.borrar(idDeLaRuta(call))

        // Si no existía, también es correcto: BTP puede repetir el envío
        call.respond(HttpStatusCode.NoContent)
    }
}

/** Rutas de la app (dentro de authenticate(SESION)). */
fun Route.rutasEntrevistas() {

    get("/entrevistas") {
        val correo = correoDelCandidato(call.usuarioActual())
        val ahora = Fechas.ahora()

        val todas = if (correo.isBlank()) emptyList() else EntrevistaBtpRepositorio.deCorreo(correo)

        // Próximas: de ahora en adelante (la más cercana arriba). Anteriores: la más reciente arriba.
        val proximas = todas.filter { !yaPaso(it, ahora) }
        val anteriores = todas
            .filter { yaPaso(it, ahora) }
            .reversed()

        call.respond(EntrevistasResponse(proximas = proximas, anteriores = anteriores))
    }

    post("/entrevistas/{id}/confirmar") {
        val correo = correoDelCandidato(call.usuarioActual())
        val id = idDeLaRuta(call)

        // Solo el dueño de la entrevista; si no es suya, como si no existiera (y sin llamar a BTP)
        if (correo.isBlank() || EntrevistaBtpRepositorio.correoDe(id) != correo) {
            throw ErrorNegocio(HttpStatusCode.NotFound, "La entrevista no existe.")
        }

        if (Configuracion.btpClaveRetorno == null) {
            throw ErrorNegocio(HttpStatusCode.ServiceUnavailable, "La confirmación con BTP no está configurada en COP.")
        }

        val ahora = System.currentTimeMillis()

        val respuesta = when (val resultado = ClienteBtp.confirmar(id, correo)) {
            is ResultadoConfirmacion.Aceptada -> {
                val estado = resultado.estado.takeIf { it in ValoresEntrevista.ESTADOS } ?: "Confirmada"
                EntrevistaBtpRepositorio.cambiarEstado(id, estado, ahora)
                ConfirmacionEntrevistaResponse(estado = estado, mensaje = resultado.mensaje)
            }

            is ResultadoConfirmacion.NoExiste -> {
                EntrevistaBtpRepositorio.borrar(id)
                ConfirmacionEntrevistaResponse(estado = null, mensaje = resultado.mensaje, borrada = true)
            }

            is ResultadoConfirmacion.NoSePuede -> {
                val estado = resultado.estado?.takeIf { it in ValoresEntrevista.ESTADOS }
                if (estado != null) {
                    EntrevistaBtpRepositorio.cambiarEstado(id, estado, ahora)
                }
                ConfirmacionEntrevistaResponse(
                    estado = estado ?: EntrevistaBtpRepositorio.buscar(id)?.estado,
                    mensaje = resultado.mensaje
                )
            }

            ResultadoConfirmacion.Fallo -> {
                throw ErrorNegocio(HttpStatusCode.BadGateway, "No se pudo confirmar ahora. Intenta más tarde.")
            }
        }

        call.respond(respuesta)
    }
}

// ---------- Apoyo ----------

/** Solo pacientes: el Centro no ve entrevistas (403). Regresa el correo en minúsculas. */
private fun correoDelCandidato(usuario: UsuarioDto): String {
    if (usuario.rol != Roles.USUARIO) {
        throw ErrorNegocio(HttpStatusCode.Forbidden, "Las entrevistas de trabajo solo las ve el propio candidato.")
    }

    return usuario.correo.trim().lowercase()
}

/** ¿La fecha y hora de la entrevista ya pasaron? (hora de Tulancingo) */
private fun yaPaso(
    e: EntrevistaDto,
    ahora: LocalDateTime
): Boolean {
    val momento = runCatching {
        LocalDateTime.of(LocalDate.parse(e.fecha), LocalTime.parse(e.hora))
    }.getOrNull() ?: return false

    return momento.isBefore(ahora)
}

private fun validarClaveDeBtp(call: ApplicationCall) {
    val esperada = Configuracion.btpClaveIntegracion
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
    if (e.duracionMinutos !in 5..480) {
        throw ErrorNegocio(HttpStatusCode.BadRequest, "La duración debe ser de 5 a 480 minutos.")
    }
    if (e.modalidad !in ValoresEntrevista.MODALIDADES) {
        throw ErrorNegocio(HttpStatusCode.BadRequest, "Modalidad no válida.")
    }
    if (e.estado !in ValoresEntrevista.ESTADOS) {
        throw ErrorNegocio(HttpStatusCode.BadRequest, "Estado no válido.")
    }

    return e.copy(
        correoCandidato = correo.take(256),
        empresa = e.empresa.trim().take(150),
        puesto = e.puesto.trim().take(150),
        lugar = e.lugar?.trim()?.take(250),
        enlace = soloWeb(e.enlace),
        notas = e.notas?.trim()?.take(500),
        urlBtp = soloWeb(e.urlBtp)
    )
}

/** Solo enlaces http/https; cualquier otra cosa (ej. "javascript:") se guarda vacía. */
private fun soloWeb(texto: String?): String {
    val limpio = (texto ?: "").trim().take(400)
    val esWeb = limpio.startsWith("https://", ignoreCase = true) || limpio.startsWith("http://", ignoreCase = true)

    return if (esWeb) limpio else ""
}
