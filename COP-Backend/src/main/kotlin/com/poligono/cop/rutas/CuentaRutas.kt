package com.poligono.cop.rutas

import com.poligono.cop.consulta
import com.poligono.cop.data.Bitacora
import com.poligono.cop.data.NotificacionRepositorio
import com.poligono.cop.data.UsuarioRepositorio
import com.poligono.cop.models.ActualizarCorreoRequest
import com.poligono.cop.models.CambiarContrasenaRequest
import com.poligono.cop.models.ContrasenaTemporalResponse
import com.poligono.cop.models.PacienteDto
import com.poligono.cop.models.RespuestaOk
import com.poligono.cop.models.Roles
import com.poligono.cop.parametro
import com.poligono.cop.requerirRol
import com.poligono.cop.seguridad.Contrasenas
import com.poligono.cop.services.AuthService
import com.poligono.cop.services.ErrorNegocio
import com.poligono.cop.usuarioActual
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.put

/**
 * "Mi cuenta": cualquier persona con sesión (paciente, especialista, personal o administrador)
 * consulta sus datos, registra su correo y cambia su propia contraseña. Requiere sesión.
 */
fun Route.rutasCuenta(auth: AuthService) {

    get("/cuenta") {
        call.respond(call.usuarioActual())
    }

    put("/cuenta/correo") {
        val usuario = call.usuarioActual()
        val peticion = call.receive<ActualizarCorreoRequest>()

        auth.actualizarCorreo(usuario.username, peticion.correo)

        val actualizado = UsuarioRepositorio.buscar(usuario.username)
            ?: throw ErrorNegocio(HttpStatusCode.NotFound, "La cuenta no existe.")

        call.respond(actualizado.aPublico())
    }

    put("/cuenta/contrasena") {
        val usuario = call.usuarioActual()
        val peticion = call.receive<CambiarContrasenaRequest>()

        auth.cambiarContrasena(usuario.username, peticion.actual, peticion.nueva)

        call.respond(RespuestaOk(mensaje = "Tu contraseña se cambió. La próxima vez entra con la nueva."))
    }
}

/**
 * Pacientes que olvidaron su contraseña y no tienen correo: acuden o llaman al Centro,
 * el administrador o el personal los busca y les da una contraseña temporal.
 * Solo funciona con cuentas de paciente (nunca con las del Centro). Requiere sesión.
 */
fun Route.rutasPacientes() {

    get("/pacientes") {
        call.usuarioActual().requerirRol(*Roles.PERSONAL_DEL_CENTRO)

        val pacientes = UsuarioRepositorio.buscarPacientes(call.consulta("buscar") ?: "")
            .map { p ->
                PacienteDto(
                    username = p.username,
                    nombre = p.nombre,
                    telefono = p.telefono,
                    correo = p.correo,
                    activo = p.activo
                )
            }

        call.respond(pacientes)
    }

    post("/pacientes/{username}/contrasena-temporal") {
        val quien = call.usuarioActual()
        quien.requerirRol(*Roles.PERSONAL_DEL_CENTRO)

        val paciente = UsuarioRepositorio.buscar(call.parametro("username"))

        if (paciente == null || paciente.rol != Roles.USUARIO) {
            throw ErrorNegocio(HttpStatusCode.NotFound, "El paciente no existe.")
        }

        val temporal = Contrasenas.temporal()
        UsuarioRepositorio.cambiarContrasena(paciente.username, Contrasenas.cifrar(temporal))

        // Queda registro de quién la cambió, y el paciente recibe un aviso en la app
        Bitacora.info("Contraseña temporal para ${paciente.username} generada por ${quien.username}")
        NotificacionRepositorio.crear(
            username = paciente.username,
            citaId = null,
            titulo = "Tu contraseña se restableció en el Centro",
            mensaje = "El personal del Centro te dio una contraseña temporal. " +
                "Cámbiala por una tuya en Mi cuenta y contraseña."
        )

        call.respond(
            ContrasenaTemporalResponse(
                mensaje = "Dale esta contraseña a ${paciente.nombre} en persona o por teléfono. " +
                    "Al entrar, que la cambie en Mi cuenta y contraseña.",
                contrasenaTemporal = temporal
            )
        )
    }
}
